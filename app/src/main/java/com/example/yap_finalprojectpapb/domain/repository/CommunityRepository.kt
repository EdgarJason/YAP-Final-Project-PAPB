package com.example.yap_finalprojectpapb.domain.repository

import com.example.yap_finalprojectpapb.domain.model.CommunityPost
import com.example.yap_finalprojectpapb.domain.model.CommunityReply
import kotlinx.coroutines.flow.Flow

interface CommunityRepository {
    fun observePosts(): Flow<List<CommunityPost>>
    fun observeReplies(postId: String): Flow<List<CommunityReply>>
    suspend fun fetchPosts(): List<CommunityPost>
    suspend fun fetchReplies(postId: String): List<CommunityReply>
    suspend fun createPost(
        authorUid: String,
        authorName: String,
        authorPhotoUrl: String,
        caption: String,
        promptText: String,
        allowRemix: Boolean
    ): String

    suspend fun toggleLike(postId: String, uid: String)
    suspend fun addReply(
        postId: String,
        authorUid: String,
        authorName: String,
        authorPhotoUrl: String,
        text: String
    ): String

    suspend fun deletePost(postId: String)
    suspend fun deleteReply(postId: String, replyId: String)
}
