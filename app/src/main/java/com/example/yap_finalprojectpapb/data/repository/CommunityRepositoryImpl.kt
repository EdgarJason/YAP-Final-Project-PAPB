package com.example.yap_finalprojectpapb.data.repository

import com.example.yap_finalprojectpapb.domain.model.CommunityPost
import com.example.yap_finalprojectpapb.domain.model.CommunityReply
import com.example.yap_finalprojectpapb.domain.repository.CommunityRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class CommunityRepositoryImpl(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : CommunityRepository {

    companion object {
        const val POSTS_COLLECTION = "community_posts"
        const val REPLIES_SUBCOLLECTION = "replies"
        private const val MAX_CAPTION_LENGTH = 600
        private const val MAX_PROMPT_LENGTH = 6000
        private const val MAX_REPLY_LENGTH = 600
        private const val MAX_PHOTO_URL_LENGTH = 80_000
    }

    override fun observePosts(): Flow<List<CommunityPost>> =
        observeQueryWithAuth(
            queryProvider = {
                firestore.collection(POSTS_COLLECTION)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
            },
            mapper = { snapshot ->
                snapshot.documents.mapNotNull { it.toCommunityPost() }
            }
        )

    override fun observeReplies(postId: String): Flow<List<CommunityReply>> {
        val cleanPostId = postId.trim()
        if (cleanPostId.isEmpty()) {
            return callbackFlow {
                trySend(emptyList())
                awaitClose {}
            }
        }
        return observeQueryWithAuth(
            queryProvider = {
                firestore.collection(POSTS_COLLECTION)
                    .document(cleanPostId)
                    .collection(REPLIES_SUBCOLLECTION)
                    .orderBy("createdAt", Query.Direction.ASCENDING)
            },
            mapper = { snapshot ->
                snapshot.documents.mapNotNull { it.toCommunityReply(cleanPostId) }
            }
        )
    }

    private fun <T> observeQueryWithAuth(
        queryProvider: () -> Query,
        mapper: (QuerySnapshot) -> List<T>
    ): Flow<List<T>> = callbackFlow {
        var firestoreListener: ListenerRegistration? = null
        var activeUid: String? = null

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val currentUser = firebaseAuth.currentUser
            if (currentUser == null) {
                firestoreListener?.remove()
                firestoreListener = null
                activeUid = null
                trySend(emptyList())
                return@AuthStateListener
            }

            if (activeUid == currentUser.uid && firestoreListener != null) {
                return@AuthStateListener
            }

            firestoreListener?.remove()
            activeUid = currentUser.uid
            firestoreListener = queryProvider().addSnapshotListener { snapshot, error ->
                if (error != null) {
                    // Ignore transient PERMISSION_DENIED during logout/account-switch teardown
                    if (firebaseAuth.currentUser == null) {
                        trySend(emptyList())
                    } else {
                        close(error)
                    }
                    return@addSnapshotListener
                }
                val mapped = snapshot?.let(mapper).orEmpty()
                trySend(mapped)
            }
        }

        auth.addAuthStateListener(authListener)
        awaitClose {
            firestoreListener?.remove()
            auth.removeAuthStateListener(authListener)
        }
    }

    override suspend fun fetchPosts(): List<CommunityPost> {
        if (auth.currentUser == null) return emptyList()
        return fetchQueryWithServerFallback(
            query = firestore.collection(POSTS_COLLECTION)
                .orderBy("createdAt", Query.Direction.DESCENDING),
            mapper = { snapshot -> snapshot.documents.mapNotNull { it.toCommunityPost() } }
        )
    }

    override suspend fun fetchReplies(postId: String): List<CommunityReply> {
        val cleanPostId = postId.trim()
        if (auth.currentUser == null || cleanPostId.isEmpty()) return emptyList()
        return fetchQueryWithServerFallback(
            query = firestore.collection(POSTS_COLLECTION)
                .document(cleanPostId)
                .collection(REPLIES_SUBCOLLECTION)
                .orderBy("createdAt", Query.Direction.ASCENDING),
            mapper = { snapshot -> snapshot.documents.mapNotNull { it.toCommunityReply(cleanPostId) } }
        )
    }

    private suspend fun <T> fetchQueryWithServerFallback(
        query: Query,
        mapper: (QuerySnapshot) -> List<T>
    ): List<T> {
        val snapshot = try {
            query.get(Source.SERVER).await()
        } catch (error: FirebaseFirestoreException) {
            if (error.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                query.get().await()
            } else {
                throw error
            }
        }
        return mapper(snapshot)
    }

    override suspend fun createPost(
        authorUid: String,
        authorName: String,
        authorPhotoUrl: String,
        caption: String,
        promptText: String,
        allowRemix: Boolean
    ): String {
        val cleanUid = authorUid.trim()
        val cleanName = authorName.trim().ifEmpty { "Pengguna YAP" }
        val cleanCaption = caption.trim()
        val cleanPrompt = promptText.trim()
        require(cleanUid.isNotEmpty()) { "Silakan login terlebih dahulu." }
        require(cleanCaption.isNotEmpty()) { "Cerita singkat tentang hasil prompt wajib diisi." }
        require(cleanCaption.length <= MAX_CAPTION_LENGTH) {
            "Caption maksimal $MAX_CAPTION_LENGTH karakter."
        }
        require(cleanPrompt.isNotEmpty()) { "Prompt yang dibagikan wajib diisi." }
        require(cleanPrompt.length <= MAX_PROMPT_LENGTH) {
            "Prompt maksimal $MAX_PROMPT_LENGTH karakter."
        }

        val docRef = firestore.collection(POSTS_COLLECTION).document()
        val safePhotoUrl = authorPhotoUrl.trim().takeIf { it.length <= MAX_PHOTO_URL_LENGTH }.orEmpty()
        val payload = hashMapOf(
            "authorUid" to cleanUid,
            "authorName" to cleanName,
            "authorPhotoUrl" to safePhotoUrl,
            "caption" to cleanCaption,
            "promptText" to cleanPrompt,
            "allowRemix" to allowRemix,
            "likesCount" to 0,
            "likedByUids" to emptyList<String>(),
            "repliesCount" to 0,
            "createdAt" to System.currentTimeMillis()
        )
        docRef.set(payload).await()
        return docRef.id
    }

    override suspend fun toggleLike(postId: String, uid: String) {
        val cleanPostId = postId.trim()
        val cleanUid = uid.trim()
        require(cleanPostId.isNotEmpty() && cleanUid.isNotEmpty()) { "Sesi tidak valid." }

        val postRef = firestore.collection(POSTS_COLLECTION).document(cleanPostId)
        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(postRef)
            if (!snapshot.exists()) {
                error("Thread tidak ditemukan.")
            }
            val currentLikes = snapshot.extractStringList("likedByUids").toMutableList()
            if (currentLikes.contains(cleanUid)) {
                currentLikes.removeAll { it == cleanUid }
            } else {
                currentLikes.add(cleanUid)
            }
            transaction.update(
                postRef,
                mapOf(
                    "likedByUids" to currentLikes,
                    "likesCount" to currentLikes.size
                )
            )
        }.await()
    }

    override suspend fun addReply(
        postId: String,
        authorUid: String,
        authorName: String,
        authorPhotoUrl: String,
        text: String
    ): String {
        val cleanPostId = postId.trim()
        val cleanUid = authorUid.trim()
        val cleanName = authorName.trim().ifEmpty { "Pengguna YAP" }
        val cleanText = text.trim()
        require(cleanPostId.isNotEmpty() && cleanUid.isNotEmpty()) { "Silakan login terlebih dahulu." }
        require(cleanText.isNotEmpty()) { "Balasan tidak boleh kosong." }
        require(cleanText.length <= MAX_REPLY_LENGTH) {
            "Balasan maksimal $MAX_REPLY_LENGTH karakter."
        }

        val postRef = firestore.collection(POSTS_COLLECTION).document(cleanPostId)
        val replyRef = postRef.collection(REPLIES_SUBCOLLECTION).document()
        val safePhotoUrl = authorPhotoUrl.trim().takeIf { it.length <= MAX_PHOTO_URL_LENGTH }.orEmpty()
        val replyPayload = hashMapOf(
            "authorUid" to cleanUid,
            "authorName" to cleanName,
            "authorPhotoUrl" to safePhotoUrl,
            "text" to cleanText,
            "createdAt" to System.currentTimeMillis()
        )

        firestore.runTransaction { transaction ->
            val parentSnapshot = transaction.get(postRef)
            if (!parentSnapshot.exists()) {
                error("Thread sudah dihapus.")
            }
            val currentCount = (parentSnapshot.getLong("repliesCount") ?: 0L).coerceAtLeast(0L)
            transaction.set(replyRef, replyPayload)
            transaction.update(postRef, "repliesCount", currentCount + 1L)
        }.await()

        return replyRef.id
    }

    override suspend fun deletePost(postId: String) {
        val cleanPostId = postId.trim()
        if (cleanPostId.isEmpty()) return
        firestore.collection(POSTS_COLLECTION)
            .document(cleanPostId)
            .delete()
            .await()
    }

    override suspend fun deleteReply(postId: String, replyId: String) {
        val cleanPostId = postId.trim()
        val cleanReplyId = replyId.trim()
        if (cleanPostId.isEmpty() || cleanReplyId.isEmpty()) return

        val postRef = firestore.collection(POSTS_COLLECTION).document(cleanPostId)
        val replyRef = postRef.collection(REPLIES_SUBCOLLECTION).document(cleanReplyId)

        firestore.runTransaction { transaction ->
            val parentSnapshot = transaction.get(postRef)
            if (!parentSnapshot.exists()) return@runTransaction
            val currentCount = (parentSnapshot.getLong("repliesCount") ?: 0L).coerceAtLeast(0L)
            transaction.delete(replyRef)
            transaction.update(postRef, "repliesCount", (currentCount - 1L).coerceAtLeast(0L))
        }.await()
    }

    private fun DocumentSnapshot.toCommunityPost(): CommunityPost? {
        if (!exists()) return null
        val likedUids = extractStringList("likedByUids")
        return CommunityPost(
            id = id,
            authorUid = getString("authorUid").orEmpty(),
            authorName = getString("authorName").orEmpty().ifBlank { "Pengguna YAP" },
            authorPhotoUrl = getString("authorPhotoUrl").orEmpty(),
            caption = getString("caption").orEmpty(),
            promptText = getString("promptText").orEmpty(),
            allowRemix = getBoolean("allowRemix") ?: true,
            likesCount = (getLong("likesCount")?.toInt() ?: likedUids.size).coerceAtLeast(0),
            likedByUids = likedUids,
            repliesCount = (getLong("repliesCount")?.toInt() ?: 0).coerceAtLeast(0),
            createdAt = getLong("createdAt") ?: 0L
        )
    }

    private fun DocumentSnapshot.toCommunityReply(postId: String): CommunityReply? {
        if (!exists()) return null
        return CommunityReply(
            id = id,
            postId = postId,
            authorUid = getString("authorUid").orEmpty(),
            authorName = getString("authorName").orEmpty().ifBlank { "Pengguna YAP" },
            authorPhotoUrl = getString("authorPhotoUrl").orEmpty(),
            text = getString("text").orEmpty(),
            createdAt = getLong("createdAt") ?: 0L
        )
    }

    private fun DocumentSnapshot.extractStringList(field: String): List<String> {
        val raw = get(field) as? List<*> ?: return emptyList()
        return raw.mapNotNull { (it as? String)?.takeIf { uid -> uid.isNotBlank() } }.distinct()
    }
}
