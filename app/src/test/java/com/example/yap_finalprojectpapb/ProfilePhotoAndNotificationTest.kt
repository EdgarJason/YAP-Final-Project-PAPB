package com.example.yap_finalprojectpapb

import com.example.yap_finalprojectpapb.domain.repository.BuildNotifier
import com.example.yap_finalprojectpapb.ui.components.extractBase64FromDataUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfilePhotoAndNotificationTest {

    private class FakeBuildNotifier : BuildNotifier {
        var channelEnsured = false
        val events = mutableListOf<String>()

        override fun ensureChannel() {
            channelEnsured = true
        }

        override fun notifyBuildReady(prompt: String) {
            events += "ready:${prompt.trim()}"
        }

        override fun notifyBuildFailed(prompt: String, reason: String) {
            events += "failed:${prompt.trim()}:$reason"
        }

        override fun notifyAwaitingAnswer(prompt: String) {
            events += "awaiting:${prompt.trim()}"
        }
    }

    @Test
    fun extractBase64FromDataUriHandlesValidAndInvalidInputs() {
        assertEquals("abc123==", extractBase64FromDataUri("data:image/jpeg;base64,abc123=="))
        assertEquals("xyz", extractBase64FromDataUri("data:image/png;base64,xyz"))
        assertNull(extractBase64FromDataUri("https://lh3.googleusercontent.com/photo.jpg"))
        assertNull(extractBase64FromDataUri("data:image/jpeg;base64,"))
        assertNull(extractBase64FromDataUri(""))
    }

    @Test
    fun buildNotifierTracksLifecycleEvents() {
        val notifier = FakeBuildNotifier()
        notifier.ensureChannel()
        notifier.notifyAwaitingAnswer("  Buat kalkulator  ")
        notifier.notifyBuildReady("Buat kalkulator")
        notifier.notifyBuildFailed("Buat game", "Timeout")

        assertTrue(notifier.channelEnsured)
        assertEquals(
            listOf(
                "awaiting:Buat kalkulator",
                "ready:Buat kalkulator",
                "failed:Buat game:Timeout"
            ),
            notifier.events
        )
    }
}
