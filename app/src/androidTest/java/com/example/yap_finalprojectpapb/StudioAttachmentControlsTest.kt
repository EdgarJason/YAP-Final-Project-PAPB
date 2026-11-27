package com.example.yap_finalprojectpapb

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.app.ActivityOptionsCompat
import com.example.yap_finalprojectpapb.data.appendStudioDictation
import com.example.yap_finalprojectpapb.ui.screens.StudioAttachmentControls
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class StudioAttachmentControlsTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun showsAttachmentSourcesAndSensorControls() {
        compose.runOnIdle {
            compose.activity.setContent {
                MaterialTheme {
                    Column { StudioAttachmentControls(true, null, {}, {}, onDictation = { true }) }
                }
            }
        }
        compose.onNodeWithContentDescription("Dikte ke teks").assertIsDisplayed().assertIsEnabled()
        compose.onNodeWithContentDescription("Tambah lampiran").performClick()
        compose.onNodeWithText("Ambil foto").assertIsDisplayed()
        compose.onNodeWithText("Pilih foto").assertIsDisplayed()
        compose.onNodeWithText("Pilih dokumen").assertIsDisplayed()
        compose.onNodeWithText("Rekam lampiran suara").assertIsDisplayed()
    }

    @Test fun dictationAppendsIndonesianTextAndKeepsRecordingAvailable() {
        val owner = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
                    val intent = contract.createIntent(compose.activity, input)
                    assertEquals(RecognizerIntent.ACTION_RECOGNIZE_SPEECH, intent.action)
                    assertEquals("id-ID", intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))
                    dispatchResult(requestCode, Activity.RESULT_OK, Intent().putStringArrayListExtra(
                        RecognizerIntent.EXTRA_RESULTS, arrayListOf("kalkulator sederhana")
                    ))
                }
            }
        }
        compose.runOnIdle {
            compose.activity.setContent {
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                    MaterialTheme {
                        var draft by remember { mutableStateOf("Buat") }
                        Column {
                            StudioAttachmentControls(true, null, {}, {},
                                onDictation = { transcript ->
                                    appendStudioDictation(draft, transcript, 6000)?.let { draft = it; true } ?: false
                                },
                                textInput = { OutlinedTextField(draft, { draft = it }) }
                            )
                        }
                    }
                }
            }
        }
        val input = compose.onNode(hasSetTextAction())
        val mic = compose.onNodeWithContentDescription("Dikte ke teks")
        check(mic.fetchSemanticsNode().boundsInRoot.top >= input.fetchSemanticsNode().boundsInRoot.bottom)
        mic.performClick()
        compose.onNode(hasSetTextAction()).assertTextContains("Buat kalkulator sederhana")
        compose.onNode(hasSetTextAction()).performTextReplacement("Buat kalkulator offline")
        compose.onNode(hasSetTextAction()).assertTextContains("Buat kalkulator offline")
    }
}
