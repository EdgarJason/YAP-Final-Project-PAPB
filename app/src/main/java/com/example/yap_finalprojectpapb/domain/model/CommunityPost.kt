package com.example.yap_finalprojectpapb.domain.model

data class CommunityPost(
    val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String = "",
    val caption: String = "",
    val promptText: String = "",
    val allowRemix: Boolean = true,
    val likesCount: Int = 0,
    val likedByUids: List<String> = emptyList(),
    val repliesCount: Int = 0,
    val createdAt: Long = 0L
)
