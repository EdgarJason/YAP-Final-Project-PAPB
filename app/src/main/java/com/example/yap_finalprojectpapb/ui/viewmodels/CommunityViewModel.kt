package com.example.yap_finalprojectpapb.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yap_finalprojectpapb.data.repository.CommunityRepositoryImpl
import com.example.yap_finalprojectpapb.domain.model.CommunityPost
import com.example.yap_finalprojectpapb.domain.model.CommunityReply
import com.example.yap_finalprojectpapb.domain.repository.CommunityRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

enum class CommunityTab(val label: String) {
    TERBARU("Terbaru"),
    POPULER("Populer"),
    PROMPTKU("Promptku")
}

data class CommunityUiState(
    val posts: List<CommunityPost> = emptyList(),
    val selectedTab: CommunityTab = CommunityTab.TERBARU,
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val selectedPostId: String? = null,
    val replies: List<CommunityReply> = emptyList(),
    val isRepliesLoading: Boolean = false,
    val isRepliesRefreshing: Boolean = false,
    val draftPrompt: String = ""
) {
    fun visiblePosts(currentUid: String?): List<CommunityPost> {
        val query = searchQuery.trim()
        val tabFiltered = when (selectedTab) {
            CommunityTab.TERBARU -> posts.sortedByDescending { it.createdAt }
            CommunityTab.POPULER -> posts.sortedWith(
                compareByDescending<CommunityPost> { it.likesCount }
                    .thenByDescending { it.createdAt }
            )
            CommunityTab.PROMPTKU -> {
                if (currentUid.isNullOrBlank()) emptyList()
                else posts.filter { it.authorUid == currentUid }.sortedByDescending { it.createdAt }
            }
        }
        if (query.isEmpty()) return tabFiltered
        return tabFiltered.filter { post ->
            post.caption.contains(query, ignoreCase = true) ||
                post.promptText.contains(query, ignoreCase = true) ||
                post.authorName.contains(query, ignoreCase = true)
        }
    }
}

class CommunityViewModel(
    private val repository: CommunityRepository,
    private val coroutineContext: CoroutineContext = EmptyCoroutineContext
) : ViewModel() {

    constructor() : this(repository = CommunityRepositoryImpl())

    private val _uiState = MutableStateFlow(CommunityUiState())
    val uiState: StateFlow<CommunityUiState> = _uiState.asStateFlow()

    private var postsJob: Job? = null
    private var repliesJob: Job? = null

    init {
        observePosts()
    }

    fun retryObservePosts() {
        observePosts()
    }

    fun refreshPosts() {
        if (_uiState.value.isRefreshing) return
        _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
        viewModelScope.launch(coroutineContext) {
            runCatching {
                repository.fetchPosts()
            }.onSuccess { fetched ->
                _uiState.update {
                    it.copy(
                        posts = fetched,
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = null
                    )
                }
                if (postsJob?.isActive != true) {
                    observePosts()
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isRefreshing = false,
                        errorMessage = mapError(error)
                    )
                }
            }
        }
    }

    fun refreshThread(postId: String) {
        if (_uiState.value.isRepliesRefreshing || postId.isBlank()) return
        _uiState.update { it.copy(isRepliesRefreshing = true, errorMessage = null) }
        viewModelScope.launch(coroutineContext) {
            runCatching {
                val freshPosts = repository.fetchPosts()
                val freshReplies = repository.fetchReplies(postId)
                freshPosts to freshReplies
            }.onSuccess { (freshPosts, freshReplies) ->
                _uiState.update {
                    it.copy(
                        posts = freshPosts,
                        replies = freshReplies,
                        isRepliesLoading = false,
                        isRepliesRefreshing = false,
                        errorMessage = null
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isRepliesRefreshing = false,
                        errorMessage = mapError(error)
                    )
                }
            }
        }
    }

    private fun observePosts() {
        postsJob?.cancel()
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        postsJob = viewModelScope.launch(coroutineContext) {
            repository.observePosts()
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = mapError(error)
                        )
                    }
                }
                .collect { posts ->
                    _uiState.update {
                        it.copy(
                            posts = posts,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
        }
    }

    fun setTab(tab: CommunityTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectPost(postId: String) {
        if (postId.isBlank()) return
        if (_uiState.value.selectedPostId == postId && repliesJob?.isActive == true) return
        repliesJob?.cancel()
        _uiState.update {
            it.copy(
                selectedPostId = postId,
                replies = emptyList(),
                isRepliesLoading = true,
                errorMessage = null
            )
        }
        repliesJob = viewModelScope.launch(coroutineContext) {
            repository.observeReplies(postId)
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isRepliesLoading = false,
                            errorMessage = mapError(error)
                        )
                    }
                }
                .collect { replies ->
                    _uiState.update {
                        it.copy(
                            replies = replies,
                            isRepliesLoading = false
                        )
                    }
                }
        }
    }

    fun clearSelectedPost() {
        repliesJob?.cancel()
        _uiState.update {
            it.copy(
                selectedPostId = null,
                replies = emptyList(),
                isRepliesLoading = false
            )
        }
    }

    fun prepareSharePrompt(prompt: String) {
        _uiState.update { it.copy(draftPrompt = prompt.trim()) }
    }

    fun clearDraftPrompt() {
        _uiState.update { it.copy(draftPrompt = "") }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    fun onAuthSessionReset() {
        repliesJob?.cancel()
        _uiState.update {
            it.copy(
                selectedPostId = null,
                replies = emptyList(),
                isRepliesLoading = false,
                draftPrompt = "",
                errorMessage = null,
                successMessage = null
            )
        }
        observePosts()
    }

    fun createPost(
        authorUid: String,
        authorName: String,
        authorPhotoUrl: String,
        caption: String,
        promptText: String,
        allowRemix: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        if (_uiState.value.isSubmitting) return
        viewModelScope.launch(coroutineContext) {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            runCatching {
                repository.createPost(
                    authorUid = authorUid,
                    authorName = authorName,
                    authorPhotoUrl = authorPhotoUrl,
                    caption = caption,
                    promptText = promptText,
                    allowRemix = allowRemix
                )
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        draftPrompt = "",
                        successMessage = "Thread berhasil dibagikan ke Community."
                    )
                }
                onSuccess()
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = mapError(error)
                    )
                }
            }
        }
    }

    fun toggleLike(postId: String, uid: String) {
        if (uid.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Silakan login untuk menyukai thread.") }
            return
        }
        val previousPosts = _uiState.value.posts
        val targetPost = previousPosts.find { it.id == postId }
        if (targetPost != null) {
            val nextLikes = if (targetPost.likedByUids.contains(uid)) {
                targetPost.likedByUids.filterNot { it == uid }
            } else {
                targetPost.likedByUids + uid
            }
            _uiState.update { state ->
                state.copy(
                    posts = state.posts.map { post ->
                        if (post.id == postId) {
                            post.copy(likedByUids = nextLikes, likesCount = nextLikes.size)
                        } else {
                            post
                        }
                    }
                )
            }
        }
        viewModelScope.launch(coroutineContext) {
            runCatching {
                repository.toggleLike(postId, uid)
            }.onFailure { error ->
                _uiState.update { state ->
                    val rolledBack = if (targetPost != null) {
                        state.posts.map { post -> if (post.id == postId) targetPost else post }
                    } else {
                        state.posts
                    }
                    state.copy(
                        posts = rolledBack,
                        errorMessage = mapError(error)
                    )
                }
            }
        }
    }

    fun addReply(
        postId: String,
        authorUid: String,
        authorName: String,
        authorPhotoUrl: String,
        text: String,
        onSuccess: () -> Unit = {}
    ) {
        if (_uiState.value.isSubmitting) return
        viewModelScope.launch(coroutineContext) {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            runCatching {
                repository.addReply(
                    postId = postId,
                    authorUid = authorUid,
                    authorName = authorName,
                    authorPhotoUrl = authorPhotoUrl,
                    text = text
                )
            }.onSuccess {
                _uiState.update { it.copy(isSubmitting = false) }
                onSuccess()
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = mapError(error)
                    )
                }
            }
        }
    }

    fun deletePost(postId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch(coroutineContext) {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            runCatching {
                repository.deletePost(postId)
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        successMessage = "Thread berhasil dihapus."
                    )
                }
                onSuccess()
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = mapError(error)
                    )
                }
            }
        }
    }

    fun deleteReply(postId: String, replyId: String) {
        viewModelScope.launch(coroutineContext) {
            runCatching {
                repository.deleteReply(postId, replyId)
            }.onFailure { error ->
                _uiState.update { it.copy(errorMessage = mapError(error)) }
            }
        }
    }

    private fun mapError(error: Throwable): String {
        val firestoreError = error as? FirebaseFirestoreException
        return when (firestoreError?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Akses Firestore ditolak. Pastikan Firestore Rules untuk community_posts sudah diatur."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Koneksi ke Firestore terputus. Periksa jaringan internet kamu."
            else -> error.message?.takeIf { it.isNotBlank() } ?: "Terjadi kesalahan. Coba lagi."
        }
    }
}
