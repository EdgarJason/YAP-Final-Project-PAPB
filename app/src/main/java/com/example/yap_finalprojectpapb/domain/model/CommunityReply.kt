package com.example.yap_finalprojectpapb.domain.model

data class CommunityReply(
    val id: String = "",
    val postId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String = "",
    val text: String = "",
    val createdAt: Long = 0L
)
