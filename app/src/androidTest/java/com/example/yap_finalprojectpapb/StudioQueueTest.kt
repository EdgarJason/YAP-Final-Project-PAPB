package com.example.yap_finalprojectpapb

import android.app.Application
import android.content.SharedPreferences
import androidx.test.platform.app.InstrumentationRegistry
import com.example.yap_finalprojectpapb.data.GatewaySettings
import com.example.yap_finalprojectpapb.data.GatewaySettingsStore
import com.example.yap_finalprojectpapb.domain.repository.BuildNotifier
import com.example.yap_finalprojectpapb.ui.viewmodels.StudioViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

class StudioQueueTest {
    @Test fun acceptsSecondPromptWhileFirstIsQueuedAndKeepsResultsWithTheirTurns() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val prefix = "queue-test-${UUID.randomUUID()}"
        val app = object : Application() {
            init { attachBaseContext(context) }
            override fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
                context.getSharedPreferences("$prefix-$name", mode)
        }
        val notifier = object : BuildNotifier {
            override fun ensureChannel() = Unit
            override fun notifyBuildReady(prompt: String) = Unit
            override fun notifyBuildFailed(prompt: String, reason: String) = Unit
            override fun notifyAwaitingAnswer(prompt: String) = Unit
        }
        val submitted = ConcurrentHashMap<String, String>()
        ServerSocket(0, 8, InetAddress.getByName("127.0.0.1")).use { server ->
            thread(isDaemon = true) {
                while (!server.isClosed) {
                    val client = runCatching { server.accept() }.getOrNull() ?: break
                    client.use { socket ->
                        socket.soTimeout = 8000
                        val reader = socket.getInputStream().bufferedReader()
                        val request = reader.readLine().split(' ')
                        var length = 0
                        while (true) {
                            val header = reader.readLine()
                            if (header.isNullOrEmpty()) break
                            if (header.startsWith("Content-Length:", true)) length = header.substringAfter(':').trim().toInt()
                        }
                        val id = if (request[0] == "POST") {
                            val body = JSONObject(CharArray(length) { reader.read().toChar() }.concatToString())
                            body.getString("id").also { submitted[it] = body.getString("prompt") }
                        } else request[1].substringAfterLast('/')
                        val complete = request[0] == "GET" && submitted.size == 2
                        val payload = JSONObject().put("id", id).put("status", if (complete) "responded" else "queued")
                        if (complete) payload.put("message", "Selesai: ${submitted[id]}")
                        val bytes = payload.toString().toByteArray()
                        socket.getOutputStream().apply {
                            write("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".toByteArray())
                            write(bytes)
                        }
                    }
                }
            }
            lateinit var model: StudioViewModel
            instrumentation.runOnMainSync {
                GatewaySettingsStore(app).save(GatewaySettings("http://127.0.0.1:${server.localPort}", "x".repeat(40)))
                model = StudioViewModel(app, notifier)
                model.buildApk("Buat kalkulator")
            }
            withTimeout(40_000) {
                while (model.state.value.apk?.status != "queued") {
                    check(model.state.value.error == null) { model.state.value.error.orEmpty() }
                    delay(50)
                }
            }
            assertTrue(model.state.value.loading)
            instrumentation.runOnMainSync { model.buildApk("Buat aplikasi catatan") }
            withTimeout(25_000) { while (model.state.value.turns.count { it.apk?.status == "responded" } < 2) delay(50) }
            assertEquals(2, submitted.size)
            val state = model.state.value
            assertEquals(listOf("Selesai: Buat kalkulator", "Selesai: Buat aplikasi catatan"), state.turns.map { it.apk?.message })
            assertEquals(state.turns.last().id, state.activeTurnId)
            assertEquals("Selesai: Buat aplikasi catatan", state.apk?.message)
        }
    }
}
