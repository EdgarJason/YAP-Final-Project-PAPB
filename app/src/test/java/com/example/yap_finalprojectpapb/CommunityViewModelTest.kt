package com.example.yap_finalprojectpapb

import com.example.yap_finalprojectpapb.domain.model.CommunityPost
import com.example.yap_finalprojectpapb.domain.model.CommunityReply
import com.example.yap_finalprojectpapb.domain.repository.CommunityRepository
import com.example.yap_finalprojectpapb.ui.viewmodels.CommunityTab
import com.example.yap_finalprojectpapb.ui.viewmodels.CommunityUiState
import com.example.yap_finalprojectpapb.ui.viewmodels.CommunityViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityViewModelTest {

    private class FakeCommunityRepository(
        initialPosts: List<CommunityPost> = emptyList()
    ) : CommunityRepository {
        private val postsFlow = MutableStateFlow(initialPosts)
        private val repliesMap = MutableStateFlow<Map<String, List<CommunityReply>>>(emptyMap())
        private var nextId = 1

        override fun observePosts(): Flow<List<CommunityPost>> = postsFlow

        override fun observeReplies(postId: String): Flow<List<CommunityReply>> =
            repliesMap.map { it[postId].orEmpty() }

        override suspend fun fetchPosts(): List<CommunityPost> = postsFlow.value

        override suspend fun fetchReplies(postId: String): List<CommunityReply> =
            repliesMap.value[postId].orEmpty()

        fun seedExternalPost(post: CommunityPost) {
            postsFlow.value = listOf(post) + postsFlow.value
        }

        fun seedExternalReply(postId: String, reply: CommunityReply) {
            val current = repliesMap.value[postId].orEmpty()
            repliesMap.value = repliesMap.value + (postId to (current + reply))
        }

        override suspend fun createPost(
            authorUid: String,
            authorName: String,
            authorPhotoUrl: String,
            caption: String,
            promptText: String,
            allowRemix: Boolean
        ): String {
            require(authorUid.isNotBlank()) { "Silakan login terlebih dahulu." }
            require(caption.isNotBlank()) { "Caption wajib diisi." }
            require(promptText.isNotBlank()) { "Prompt wajib diisi." }
            val id = "post-${nextId++}"
            val post = CommunityPost(
                id = id,
                authorUid = authorUid,
                authorName = authorName,
                authorPhotoUrl = authorPhotoUrl,
                caption = caption.trim(),
                promptText = promptText.trim(),
                allowRemix = allowRemix,
                createdAt = 10_000L + nextId
            )
            postsFlow.value = listOf(post) + postsFlow.value
            return id
        }

        override suspend fun toggleLike(postId: String, uid: String) {
            postsFlow.value = postsFlow.value.map { post ->
                if (post.id != postId) return@map post
                val nextLikes = if (post.likedByUids.contains(uid)) {
                    post.likedByUids - uid
                } else {
                    post.likedByUids + uid
                }
                post.copy(likedByUids = nextLikes, likesCount = nextLikes.size)
            }
        }

        override suspend fun addReply(
            postId: String,
            authorUid: String,
            authorName: String,
            authorPhotoUrl: String,
            text: String
        ): String {
            require(text.isNotBlank()) { "Balasan tidak boleh kosong." }
            val id = "reply-${nextId++}"
            val reply = CommunityReply(
                id = id,
                postId = postId,
                authorUid = authorUid,
                authorName = authorName,
                authorPhotoUrl = authorPhotoUrl,
                text = text.trim(),
                createdAt = 20_000L + nextId
            )
            val current = repliesMap.value[postId].orEmpty()
            repliesMap.value = repliesMap.value + (postId to (current + reply))
            postsFlow.value = postsFlow.value.map {
                if (it.id == postId) it.copy(repliesCount = it.repliesCount + 1) else it
            }
            return id
        }

        override suspend fun deletePost(postId: String) {
            postsFlow.value = postsFlow.value.filterNot { it.id == postId }
        }

        override suspend fun deleteReply(postId: String, replyId: String) {
            val updated = repliesMap.value[postId].orEmpty().filterNot { it.id == replyId }
            repliesMap.value = repliesMap.value + (postId to updated)
            postsFlow.value = postsFlow.value.map {
                if (it.id == postId) it.copy(repliesCount = (it.repliesCount - 1).coerceAtLeast(0)) else it
            }
        }
    }

    @Test
    fun visiblePostsRespectsTabsAndSearchQuery() {
        val posts = listOf(
            CommunityPost(
                id = "1",
                authorUid = "u1",
                authorName = "Willy",
                caption = "Pomodoro UAS",
                promptText = "Buatkan web Pomodoro",
                likesCount = 12,
                createdAt = 100L
            ),
            CommunityPost(
                id = "2",
                authorUid = "u2",
                authorName = "Edgar",
                caption = "Catat Pengeluaran Kos",
                promptText = "Aplikasi pengeluaran harian CSV",
                likesCount = 30,
                createdAt = 50L
            ),
            CommunityPost(
                id = "3",
                authorUid = "u1",
                authorName = "Willy",
                caption = "Kalkulator IPK",
                promptText = "Kalkulator IPS dan IPK mahasiswa",
                likesCount = 5,
                createdAt = 200L
            )
        )

        val terbaru = CommunityUiState(posts = posts, selectedTab = CommunityTab.TERBARU).visiblePosts("u1")
        assertEquals(listOf("3", "1", "2"), terbaru.map { it.id })

        val populer = CommunityUiState(posts = posts, selectedTab = CommunityTab.POPULER).visiblePosts("u1")
        assertEquals(listOf("2", "1", "3"), populer.map { it.id })

        val promptku = CommunityUiState(posts = posts, selectedTab = CommunityTab.PROMPTKU).visiblePosts("u1")
        assertEquals(listOf("3", "1"), promptku.map { it.id })

        val searched = CommunityUiState(
            posts = posts,
            selectedTab = CommunityTab.TERBARU,
            searchQuery = "csv"
        ).visiblePosts("u1")
        assertEquals(listOf("2"), searched.map { it.id })
    }

    @Test
    fun createLikeReplyAndDeleteFlowUpdatesState() {
        val repo = FakeCommunityRepository()
        val vm = CommunityViewModel(repo, Dispatchers.Unconfined)
        var published = false

        vm.createPost(
            authorUid = "u1",
            authorName = "Willy",
            authorPhotoUrl = "",
            caption = "Timer fokus belajar",
            promptText = "Buat timer 25 menit",
            allowRemix = true,
            onSuccess = { published = true }
        )

        assertTrue(published)
        assertEquals(1, vm.uiState.value.posts.size)
        val postId = vm.uiState.value.posts.first().id

        vm.toggleLike(postId, "u2")
        assertEquals(1, vm.uiState.value.posts.first().likesCount)
        assertTrue(vm.uiState.value.posts.first().likedByUids.contains("u2"))

        vm.toggleLike(postId, "u2")
        assertEquals(0, vm.uiState.value.posts.first().likesCount)
        assertFalse(vm.uiState.value.posts.first().likedByUids.contains("u2"))

        vm.selectPost(postId)
        vm.addReply(
            postId = postId,
            authorUid = "u3",
            authorName = "Tobias",
            authorPhotoUrl = "",
            text = "Keren banget prompt-nya!"
        )
        assertEquals(1, vm.uiState.value.replies.size)
        assertEquals(1, vm.uiState.value.posts.first().repliesCount)

        vm.deletePost(postId)
        assertTrue(vm.uiState.value.posts.isEmpty())
    }

    @Test
    fun refreshPostsAndRefreshThreadFetchLatestDataAndClearRefreshFlags() {
        val repo = FakeCommunityRepository()
        val vm = CommunityViewModel(repo, Dispatchers.Unconfined)

        val externalPost = CommunityPost(
            id = "ext-1",
            authorUid = "u9",
            authorName = "Other",
            caption = "Baru posting",
            promptText = "Buatkan app notes",
            createdAt = 50_000L
        )
        repo.seedExternalPost(externalPost)

        vm.refreshPosts()
        assertFalse(vm.uiState.value.isRefreshing)
        assertEquals(listOf("ext-1"), vm.uiState.value.posts.map { it.id })

        val externalReply = CommunityReply(
            id = "rep-1",
            postId = "ext-1",
            authorUid = "u8",
            authorName = "Teman",
            text = "Mantap!",
            createdAt = 51_000L
        )
        repo.seedExternalReply("ext-1", externalReply)

        vm.refreshThread("ext-1")
        assertFalse(vm.uiState.value.isRepliesRefreshing)
        assertEquals(listOf("rep-1"), vm.uiState.value.replies.map { it.id })
    }

    @Test
    fun toggleLikeRollsBackOptimisticStateWhenRepositoryFails() {
        val initialPost = CommunityPost(
            id = "p1",
            authorUid = "u1",
            authorName = "Willy",
            caption = "Test",
            promptText = "Prompt",
            likesCount = 1,
            likedByUids = listOf("u1"),
            createdAt = 100L
        )
        val failingRepo = object : CommunityRepository {
            private val postsFlow = MutableStateFlow(listOf(initialPost))
            override fun observePosts(): Flow<List<CommunityPost>> = postsFlow
            override fun observeReplies(postId: String): Flow<List<CommunityReply>> = MutableStateFlow(emptyList())
            override suspend fun fetchPosts(): List<CommunityPost> = postsFlow.value
            override suspend fun fetchReplies(postId: String): List<CommunityReply> = emptyList()
            override suspend fun createPost(
                authorUid: String, authorName: String, authorPhotoUrl: String,
                caption: String, promptText: String, allowRemix: Boolean
            ): String = "id"
            override suspend fun toggleLike(postId: String, uid: String) {
                error("Network failure")
            }
            override suspend fun addReply(
                postId: String, authorUid: String, authorName: String, authorPhotoUrl: String, text: String
            ): String = "r1"
            override suspend fun deletePost(postId: String) {}
            override suspend fun deleteReply(postId: String, replyId: String) {}
        }

        val vm = CommunityViewModel(failingRepo, Dispatchers.Unconfined)
        vm.toggleLike("p1", "u2")

        val rolledBack = vm.uiState.value.posts.first()
        assertEquals(1, rolledBack.likesCount)
        assertEquals(listOf("u1"), rolledBack.likedByUids)
        assertEquals("Network failure", vm.uiState.value.errorMessage)
    }
}
