package com.example.yap_finalprojectpapb.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import com.example.yap_finalprojectpapb.domain.repository.ProfilePhotoProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class AndroidProfilePhotoProcessor(
    context: Context
) : ProfilePhotoProcessor {

    private val contentResolver = context.applicationContext.contentResolver

    override suspend fun processImageToDataUri(uri: Uri): String = withContext(Dispatchers.IO) {
        val mimeType = contentResolver.getType(uri)
        if (mimeType != null && !mimeType.startsWith("image/")) {
            throw IllegalArgumentException("Format file harus berupa gambar.")
        }

        val decoded = decodeSampledBitmap(uri)
            ?: throw IllegalArgumentException("Gagal membaca file gambar yang dipilih.")
        var cropped: Bitmap? = null
        var scaled: Bitmap? = null

        try {
            val side = min(decoded.width, decoded.height).coerceAtLeast(1)
            val offsetX = (decoded.width - side) / 2
            val offsetY = (decoded.height - side) / 2
            cropped = Bitmap.createBitmap(decoded, offsetX, offsetY, side, side)
            scaled = if (cropped.width != TARGET_SIZE_PX || cropped.height != TARGET_SIZE_PX) {
                Bitmap.createScaledBitmap(cropped, TARGET_SIZE_PX, TARGET_SIZE_PX, true)
            } else {
                cropped
            }

            val bytes = compressToTargetBytes(scaled)
            if (bytes.isEmpty() || bytes.size > MAX_BYTES) {
                throw IllegalArgumentException("Ukuran foto terlalu besar atau format tidak valid.")
            }
            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            "data:image/jpeg;base64,$encoded"
        } finally {
            if (scaled != null && scaled !== cropped && scaled !== decoded) scaled.recycle()
            if (cropped != null && cropped !== decoded) cropped.recycle()
            if (!decoded.isRecycled) decoded.recycle()
        }
    }

    private fun decodeSampledBitmap(uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(contentResolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val width = info.size.width.coerceAtLeast(1)
                val height = info.size.height.coerceAtLeast(1)
                val minDim = min(width, height)
                if (minDim > TARGET_SIZE_PX) {
                    val scale = TARGET_SIZE_PX.toFloat() / minDim.toFloat()
                    val targetW = max(1, (width * scale).roundToInt())
                    val targetH = max(1, (height * scale).roundToInt())
                    decoder.setTargetSize(targetW, targetH)
                }
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (min(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) >= TARGET_SIZE_PX * 2) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        }
    }

    private fun compressToTargetBytes(bitmap: Bitmap): ByteArray {
        for (quality in listOf(82, 68, 55)) {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val data = out.toByteArray()
            if (data.size <= SOFT_LIMIT_BYTES || quality == 55) {
                return data
            }
        }
        return ByteArray(0)
    }

    companion object {
        private const val TARGET_SIZE_PX = 256
        private const val SOFT_LIMIT_BYTES = 95_000
        private const val MAX_BYTES = 200_000
    }
}
