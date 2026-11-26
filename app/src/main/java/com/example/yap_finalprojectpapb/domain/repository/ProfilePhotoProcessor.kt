package com.example.yap_finalprojectpapb.domain.repository

import android.net.Uri

interface ProfilePhotoProcessor {
    suspend fun processImageToDataUri(uri: Uri): String
}
