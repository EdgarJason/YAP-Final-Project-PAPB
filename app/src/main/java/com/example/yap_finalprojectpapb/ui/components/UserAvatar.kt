package com.example.yap_finalprojectpapb.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import coil.compose.AsyncImage
import com.example.yap_finalprojectpapb.ui.theme.BlueLight
import com.example.yap_finalprojectpapb.ui.theme.BlueNormal
import com.example.yap_finalprojectpapb.ui.theme.PlusJakartaSansFamily

private object AvatarBitmapCache {
    private val cache = LruCache<String, ImageBitmap>(24)

    fun get(photoUrl: String): ImageBitmap? =
        cache.get(cacheKey(photoUrl))

    fun put(photoUrl: String, bitmap: ImageBitmap) {
        cache.put(cacheKey(photoUrl), bitmap)
    }

    private fun cacheKey(photoUrl: String): String =
        "${photoUrl.length}:${photoUrl.hashCode()}"
}

internal fun extractBase64FromDataUri(photoUrl: String): String? {
    if (!photoUrl.startsWith("data:image/")) return null
    val commaIndex = photoUrl.indexOf(',')
    if (commaIndex < 0 || commaIndex >= photoUrl.lastIndex) return null
    return photoUrl.substring(commaIndex + 1).takeIf { it.isNotBlank() }
}

@Composable
fun UserAvatar(
    photoUrl: String,
    name: String,
    size: Dp,
    fontSize: TextUnit,
    modifier: Modifier = Modifier
) {
    val initials = remember(name) {
        name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "Y" }
    }

    val decodedBitmap = remember(photoUrl) {
        val base64Part = extractBase64FromDataUri(photoUrl) ?: return@remember null
        AvatarBitmapCache.get(photoUrl)?.let { return@remember it }
        runCatching {
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()?.also { bitmap ->
                AvatarBitmapCache.put(photoUrl, bitmap)
            }
        }.getOrNull()
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(BlueLight),
        contentAlignment = Alignment.Center
    ) {
        when {
            decodedBitmap != null -> {
                Image(
                    bitmap = decodedBitmap,
                    contentDescription = "Foto Profil $name",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }
            photoUrl.isNotBlank() && !photoUrl.startsWith("data:image/") -> {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = "Foto Profil $name",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }
            else -> {
                Text(
                    text = initials,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = fontSize,
                    fontWeight = FontWeight.ExtraBold,
                    color = BlueNormal
                )
            }
        }
    }
}
