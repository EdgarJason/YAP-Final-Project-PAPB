package com.example.yap_finalprojectpapb

import android.net.Uri
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import com.example.yap_finalprojectpapb.data.ApkBuildGateway
import com.example.yap_finalprojectpapb.data.GatewaySettingsStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.UUID

class CloudDownloadDeviceTest {
    @Test fun existingDeviceOwnerCanFetchReadyJobAndDownloadVerifiedApk(): Unit = runBlocking {
        val args = InstrumentationRegistry.getArguments()
        assumeTrue(args.getString("cloudDeviceDownload") == "true")
        val id = UUID.fromString(args.getString("cloudJobId")).toString()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val gateway = ApkBuildGateway(GatewaySettingsStore(context))
        val settings = gateway.session()
        Log.i("YAP_CLOUD_LIVE", "Device status request $id")
        val job = gateway.status(settings, id)
        assertEquals("ready", job.status)
        val html = gateway.preview(settings, id)
        assertFalse(html.isNullOrBlank())
        val output = File(context.getExternalFilesDir(null), "cloud-device-$id").apply { mkdirs() }
        File(output, "preview.html").writeText(html!!)
        gateway.download(context, settings, job, Uri.fromFile(File(output, "result.apk")))
        File(output, "evidence.txt").writeText("job=$id\nstatus=${job.status}\nsize=${job.size}\nsha256=${job.sha256}\n")
        Log.i("YAP_CLOUD_LIVE", "Device verified download PASS $id output=${output.absolutePath}")
    }
}
