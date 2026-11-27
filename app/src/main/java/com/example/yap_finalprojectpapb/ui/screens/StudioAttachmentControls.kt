package com.example.yap_finalprojectpapb.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.yap_finalprojectpapb.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
internal fun StudioAttachmentControls(
    enabled: Boolean,
    attachment: StudioAttachment?,
    onAttachment: (StudioAttachment?) -> Unit,
    onBusy: (Boolean) -> Unit,
    allowAttachments: Boolean = true,
    onDictation: (String) -> Boolean,
    textInput: @Composable () -> Unit = {},
    sendAction: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val recorder = remember(context) { StudioVoiceRecorder(context) }
    var recording by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun importAttachment(read: () -> StudioAttachment) {
        importing = true
        onBusy(true)
        message = null
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) { read() }
                onAttachment(file)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: IllegalStateException) {
                message = error.message ?: "Lampiran tidak bisa dibuka."
            } catch (_: Exception) {
                message = "Lampiran tidak bisa dibuka. Pilih file lain."
            } finally {
                importing = false
                onBusy(false)
            }
        }
    }

    fun stopRecording() {
        if (!recording) return
        recording = false
        val audio = recorder.finish()
        if (audio == null) {
            onBusy(false)
            message = "Rekaman terlalu singkat atau gagal. Coba rekam lagi."
        } else importAttachment {
            try { copyStudioAttachment(context, Uri.fromFile(audio), "Pesan suara.m4a", "audio/mp4") }
            finally { audio.delete() }
        }
    }

    fun startRecording() {
        if (recording || importing || !enabled) return
        message = null
        if (recorder.start(::stopRecording)) {
            recording = true
            onBusy(true)
        } else message = "Mikrofon belum bisa digunakan. Coba lagi."
    }

    val microphone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) startRecording() else message = "Izinkan mikrofon untuk merekam suara."
    }
    val dictation = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val transcript = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull { it.isNotBlank() }
            message = when {
                transcript == null -> "Ucapan belum terbaca. Coba dikte lagi."
                !onDictation(transcript) -> "Hasil dikte melebihi batas pesan. Pendekkan teks sebelum mencoba lagi."
                else -> null
            }
        }
    }
    fun launchDictation() {
        message = null
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Ucapkan pesan. Kamu bisa mengeditnya sebelum kirim.")
        }
        try { dictation.launch(intent) } catch (_: ActivityNotFoundException) {
            message = "Pengenalan suara tidak tersedia di HP ini. Kamu masih bisa mengetik."
        } catch (_: SecurityException) {
            message = "Pengenalan suara tidak bisa dibuka. Periksa pengaturan input suara HP."
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importAttachment { copyStudioAttachment(context, uri) }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) importAttachment {
            val photo = File.createTempFile("studio-photo-", ".jpg", context.cacheDir)
            try {
                photo.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) { "Foto gagal disimpan." } }
                copyStudioAttachment(context, Uri.fromFile(photo), "Foto kamera.jpg", "image/jpeg")
            } finally { photo.delete() }
        }
    }

    DisposableEffect(lifecycle, recorder) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && recording) {
                recorder.cancel()
                recording = false
                onBusy(false)
                message = "Rekaman dihentikan saat YAP ditinggalkan."
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            recorder.cancel()
            onBusy(false)
        }
    }

    val canPick = enabled && !recording && !importing
    if (allowAttachments && attachment != null) {
        Row(Modifier.padding(start = 12.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (attachment.mimeType.startsWith("image/")) {
                AsyncImage(model = attachment.file(context), contentDescription = "Foto terlampir", modifier = Modifier.size(36.dp))
                Spacer(Modifier.width(8.dp))
            } else {
                Icon(if (attachment.mimeType.startsWith("audio/")) Icons.Outlined.Mic else Icons.Outlined.Description,
                    contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(attachment.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall)
            IconButton(enabled = canPick, onClick = { onAttachment(null); message = null }) {
                Icon(Icons.Outlined.Close, contentDescription = "Hapus lampiran")
            }
        }
    }

    textInput()
    if (recording) Text("Merekam · maks. 60 detik", Modifier.padding(horizontal = 12.dp),
        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
    if (importing) Text("Menyiapkan lampiran…", Modifier.padding(horizontal = 12.dp),
        style = MaterialTheme.typography.labelMedium)
    message?.let { Text(it, Modifier.padding(horizontal = 12.dp), color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall) }

    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        if (allowAttachments) {
            Box {
                IconButton(onClick = { menu = true }, enabled = canPick) {
                    Icon(Icons.Outlined.AddCircleOutline, contentDescription = "Tambah lampiran")
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Ambil foto") },
                        leadingIcon = { Icon(Icons.Outlined.PhotoCamera, contentDescription = null) }, onClick = {
                            menu = false
                            message = null
                            try { camera.launch(null) } catch (_: ActivityNotFoundException) {
                                message = "Kamera tidak tersedia di perangkat ini."
                            }
                        })
                    DropdownMenuItem(text = { Text("Pilih foto") },
                        leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null) },
                        onClick = { menu = false; picker.launch(studioPhotoTypes) })
                    DropdownMenuItem(text = { Text("Pilih dokumen") },
                        leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null) },
                        onClick = { menu = false; picker.launch(studioDocumentTypes) })
                    DropdownMenuItem(text = { Text("Rekam lampiran suara") },
                        leadingIcon = { Icon(Icons.Outlined.GraphicEq, contentDescription = null) }, onClick = {
                            menu = false
                            val permission = Manifest.permission.RECORD_AUDIO
                            if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
                                startRecording()
                            } else microphone.launch(permission)
                        })
                }
            }
        }
        Spacer(Modifier.weight(1f))
        IconButton(enabled = recording || canPick, onClick = {
            if (recording) stopRecording() else launchDictation()
        }) {
            Icon(if (recording) Icons.Outlined.Stop else Icons.Outlined.Mic,
                contentDescription = if (recording) "Selesaikan rekaman" else "Dikte ke teks",
                tint = if (recording) MaterialTheme.colorScheme.error else LocalContentColor.current)
        }
        sendAction()
    }
}

private class StudioVoiceRecorder(private val context: Context) {
    private var active: MediaRecorder? = null
    private var output: File? = null

    @Suppress("DEPRECATION")
    fun start(onLimit: () -> Unit): Boolean = try {
        val file = File.createTempFile("studio-audio-", ".m4a", context.cacheDir)
        output = file
        val mic = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else MediaRecorder()
        active = mic
        mic.setAudioSource(MediaRecorder.AudioSource.MIC)
        mic.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        mic.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        mic.setAudioEncodingBitRate(64_000)
        mic.setAudioSamplingRate(24_000)
        mic.setMaxDuration(60_000)
        mic.setOnInfoListener { _, what, _ -> if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) onLimit() }
        mic.setOutputFile(file.absolutePath)
        mic.prepare()
        mic.start()
        true
    } catch (_: Exception) {
        cancel()
        false
    }

    fun finish(): File? {
        val mic = active ?: return null
        val file = output
        active = null
        output = null
        return try {
            mic.stop()
            file
        } catch (_: RuntimeException) {
            file?.delete()
            null
        } finally { mic.release() }
    }

    fun cancel() {
        active?.release()
        active = null
        output?.delete()
        output = null
    }
}
