package com.example.yap_finalprojectpapb.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.serialization.Serializable
import java.io.File
import java.util.UUID

const val studioAttachmentLimit = 2 * 1024 * 1024

val studioPhotoTypes = arrayOf("image/jpeg", "image/png", "image/webp")
val studioDocumentTypes = arrayOf(
    "application/pdf", "text/plain", "text/csv",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
)

@Serializable
data class StudioAttachment(val id: String, val name: String, val mimeType: String) {
    fun file(context: Context): File {
        check(UUID.fromString(id).toString() == id)
        return File(context.noBackupFilesDir, "studio-attachments/$id")
    }
}

fun copyStudioAttachment(context: Context, uri: Uri, name: String? = null, mimeType: String? = null): StudioAttachment {
    val resolver = context.contentResolver
    val type = mimeType ?: resolver.getType(uri)
    check(type != null && (type in studioPhotoTypes || type in studioDocumentTypes || type == "audio/mp4")) {
        "Format lampiran ini belum didukung."
    }
    val displayName = name ?: resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
        if (it.moveToFirst()) it.getString(0) else null
    }
    val cleanName = displayName.orEmpty().filter { it >= ' ' && it != '\u007f' && it != '/' && it != '\\' }
        .trim().take(120).takeUnless { it.isBlank() || it == "." || it == ".." } ?: "Lampiran"
    val attachment = StudioAttachment(UUID.randomUUID().toString(), cleanName, type)
    val destination = attachment.file(context)
    destination.parentFile?.mkdirs()
    try {
        checkNotNull(resolver.openInputStream(uri)) { "Lampiran tidak bisa dibuka." }.use { input ->
            destination.outputStream().use { output ->
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    check(total <= studioAttachmentLimit) { "Ukuran lampiran maksimal 2 MB." }
                    output.write(buffer, 0, count)
                }
                check(total > 0) { "Lampiran ini kosong." }
            }
        }
        return attachment
    } catch (error: Exception) {
        destination.delete()
        throw error
    }
}
