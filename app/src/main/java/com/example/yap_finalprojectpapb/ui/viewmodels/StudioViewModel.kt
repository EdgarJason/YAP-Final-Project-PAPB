package com.example.yap_finalprojectpapb.ui.viewmodels

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.yap_finalprojectpapb.data.*
import com.example.yap_finalprojectpapb.data.notification.AndroidBuildNotifier
import com.example.yap_finalprojectpapb.domain.repository.BuildNotifier
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class StudioUiState(
    val prompt: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val apk: ApkBuild? = null,
    val downloading: Boolean = false,
    val downloadMessage: String? = null,
    val reply: String? = null,
    val conversationId: String = "",
    val activeTurnId: String? = null,
    val turns: List<StudioTurn> = emptyList(),
    val conversations: List<StudioConversation> = emptyList(),
    val previewHtml: String? = null,
    val previewJobId: String? = null,
    val previewLoading: Boolean = false,
    val previewMessage: String? = null,
    val downloadingTurnId: String? = null
)

class StudioViewModel(
    application: Application,
    private val notifier: BuildNotifier
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        notifier = AndroidBuildNotifier(application)
    )

    private val settingsStore = GatewaySettingsStore(application)
    private val store = StudioConversationStore(application)
    private val apkGateway = ApkBuildGateway(settingsStore)
    private val mutableState = MutableStateFlow(StudioUiState())
    val state = mutableState.asStateFlow()
    private val requests = mutableMapOf<String, Job>()
    private var previewRequest: Job? = null
    private var downloadRequest: Job? = null

    init {
        notifier.ensureChannel()
        val saved = store.load()
        mutableState.value = StudioUiState(conversations = saved.conversations)
        openConversation(saved.activeId, saved.activeTurnId)
    }

    private fun publish(next: StudioUiState) {
        val turns = next.turns.map {
            if (it.id == next.activeTurnId) it.copy(apk = next.apk, reply = next.reply, error = next.error) else it
        }
        val conversations = next.conversations.map {
            if (it.id == next.conversationId) it.copy(turns = turns, updated = turns.lastOrNull()?.created ?: it.updated) else it
        }
        val saved = next.copy(turns = turns, conversations = conversations)
        store.save(SavedConversations(saved.conversationId, conversations, saved.activeTurnId))
        mutableState.value = saved
    }

    fun openConversation(id: String, turnId: String? = null) {
        val conversation = state.value.conversations.find { it.id == id } ?: return
        previewRequest?.cancel()
        downloadRequest?.cancel()
        val turn = conversation.turns.find { it.id == turnId } ?: conversation.turns.lastOrNull()
        publish(StudioUiState(
            conversationId = id, conversations = state.value.conversations,
            turns = conversation.turns, activeTurnId = turn?.id,
            prompt = turn?.prompt.orEmpty(), apk = turn?.apk, reply = turn?.reply, error = turn?.error,
            loading = turn?.let { requests[it.id]?.isActive } == true
        ))
        conversation.turns.filter { it.reply == null && it.error == null &&
            it.apk?.status !in listOf("ready", "responded", "failed", "awaiting_answer") }.forEach { pollBuild(it.id) }
        loadPreview()
    }

    fun buildApk(prompt: String, attachment: StudioAttachment? = null) {
        if (state.value.downloading || (prompt.isBlank() && attachment == null) || prompt.length > 6000) return
        val text = prompt.trim().ifBlank { "Tolong baca lampiran ini dan bantu saya merancang aplikasi. Tanyakan jika instruksinya belum jelas." }
        val greeting = attachment == null && text.lowercase().matches(Regex("(hi|hai|halo|hello|hei|hey)(\\s+(yap|muse))?[!.,?\\s]*"))
        val reply = if (greeting) "Halo! Jelaskan aplikasi yang ingin kamu buat. Kamu bisa meminta revisi di percakapan ini, lalu mencoba hasilnya di tab Preview." else null
        val turn = StudioTurn(UUID.randomUUID().toString(), text, reply = reply, attachment = attachment)
        publish(state.value.copy(
            prompt = text, activeTurnId = turn.id, turns = state.value.turns + turn,
            apk = null, reply = reply, error = null, downloadMessage = null, loading = false
        ))
        if (reply == null) pollBuild(turn.id)
    }

    fun answerBuild(answer: String) {
        val question = state.value.apk?.clarification ?: return
        if (state.value.loading || state.value.apk?.status != "awaiting_answer" ||
            answer.isBlank() || answer.length > 1200) return
        val turnId = state.value.activeTurnId ?: return
        pollBuild(turnId, question.id to answer.trim())
    }

    private fun updateTurn(turnId: String, loading: Boolean? = null, update: (StudioTurn) -> StudioTurn) {
        val current = state.value
        val conversation = current.conversations.firstOrNull { chat -> chat.turns.any { it.id == turnId } } ?: return
        val updated = conversation.turns.map { if (it.id == turnId) update(it) else it }
        val conversations = current.conversations.map { if (it.id == conversation.id) it.copy(turns = updated) else it }
        val next = current.copy(conversations = conversations, turns = if (current.conversationId == conversation.id) updated else current.turns)
        val turn = updated.first { it.id == turnId }
        publish(if (current.activeTurnId == turnId) next.copy(
            apk = turn.apk, error = turn.error, reply = turn.reply, loading = loading ?: next.loading
        ) else next)
    }

    private fun pollBuild(turnId: String, answer: Pair<String, String>? = null) {
        if (requests[turnId]?.isActive == true) return
        val turns = state.value.conversations.firstOrNull { chat -> chat.turns.any { it.id == turnId } }?.turns ?: return
        val turn = turns.first { it.id == turnId }
        val context = turn.submissionContext ?: turns.takeWhile { it.id != turn.id }.joinToString("\n\n") {
            "Pengguna: ${it.prompt}\nBalasan: ${it.reply ?: it.apk?.message ?: it.apk?.status.orEmpty()}" +
                (it.apk?.let { job -> "\nJob sebelumnya: ${job.id}" }.orEmpty()) +
                (it.apk?.clarification?.let { q -> "\nKlarifikasi: ${q.question}\nJawaban: ${q.answer.orEmpty()}" }.orEmpty())
        }.takeLast(12_000)
        updateTurn(turnId, loading = true) { it.copy(error = null, submissionContext = context) }
        val request = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                val session = apkGateway.session()
                check(turn.gatewayUrl == null || turn.gatewayUrl == session.url) {
                    "Gunakan alamat gateway percakapan ini untuk melanjutkan tugas."
                }
                updateTurn(turnId) { it.copy(gatewayUrl = session.url) }
                var job = when {
                    answer != null -> apkGateway.answer(session, turn.id, answer.first, answer.second)
                    turn.apk != null -> apkGateway.status(session, turn.id)
                    else -> apkGateway.submit(session, turn.id, turn.prompt, context, turn.attachment,
                        turn.attachment?.file(getApplication()))
                }
                repeat(180) {
                    currentCoroutineContext().ensureActive()
                    check(job.id == turn.id) { "ID respons tugas tidak sesuai." }
                    val waiting = job.status in listOf("queued", "building")
                    updateTurn(turnId, loading = waiting) { it.copy(apk = job) }
                    when (job.status) {
                        "ready", "awaiting_answer", "responded" -> {
                            if (job.status == "ready") {
                                if (state.value.activeTurnId == turnId) loadPreview(turnId)
                                notifier.notifyBuildReady(turn.prompt)
                            } else if (job.status == "awaiting_answer") {
                                notifier.notifyAwaitingAnswer(turn.prompt)
                            }
                            return@launch
                        }
                        "failed" -> error("Tugas gagal di worker Muse. Kamu bisa mencoba lagi.")
                        "queued", "building" -> Unit
                        else -> error("Status tugas tidak dikenal.")
                    }
                    delay(5_000)
                    job = apkGateway.status(session, turn.id)
                }
                error("Hasil belum siap. Pilih Coba lagi untuk melanjutkan pengecekan.")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                currentCoroutineContext().ensureActive()
                val errMsg = if (error is IllegalStateException) {
                    error.message ?: "Tugas gagal."
                } else {
                    "Tidak dapat menghubungi layanan YAP. Coba lagi untuk melanjutkan tugas yang sama."
                }
                notifier.notifyBuildFailed(turn.prompt, errMsg)
                updateTurn(turnId, loading = false) { it.copy(error = errMsg) }
            } finally {
                requests.remove(turnId)
            }
        }
        requests[turnId] = request
        request.start()
    }

    fun loadPreview(turnId: String? = null) {
        val turn = state.value.turns.lastOrNull { it.apk?.status == "ready" && (turnId == null || it.id == turnId) } ?: return
        val conversationId = state.value.conversationId
        previewRequest?.cancel()

        if (state.value.previewHtml != null && (turnId == null || state.value.previewJobId == turn.id)) {
            return
        }

        mutableState.value = state.value.copy(previewLoading = true, previewHtml = null, previewMessage = null)
        previewRequest = viewModelScope.launch {
            try {
                val session = apkGateway.session()
                check(turn.gatewayUrl == session.url) { "Gateway pratinjau berbeda." }
                val html = apkGateway.preview(session, turn.id)
                currentCoroutineContext().ensureActive()
                if (state.value.conversationId == conversationId) mutableState.value = state.value.copy(
                    previewLoading = false, previewHtml = html, previewJobId = turn.id,
                    previewMessage = if (html == null) "Pratinjau web tidak tersedia untuk APK ini." else null)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (state.value.conversationId == conversationId) mutableState.value = state.value.copy(
                    previewLoading = false, previewHtml = null, previewJobId = turn.id,
                    previewMessage = "Pratinjau belum dapat dimuat. Periksa koneksi dan coba lagi.")
            }
        }
    }

    fun saveApk(destination: Uri, turnId: String? = state.value.activeTurnId) {
        val turn = state.value.turns.find { it.id == turnId && it.apk?.status == "ready" } ?: return
        if (state.value.downloading) return
        val conversationId = state.value.conversationId
        mutableState.value = state.value.copy(downloading = true, downloadingTurnId = turn.id, downloadMessage = null)
        downloadRequest = viewModelScope.launch {
            try {
                val session = apkGateway.session()
                check(session.url == turn.gatewayUrl) { "Gateway unduhan berbeda." }
                apkGateway.download(getApplication(), session, checkNotNull(turn.apk), destination)
                if (state.value.conversationId == conversationId) mutableState.value = state.value.copy(
                    downloading = false, downloadMessage = "APK tersimpan. Buka file untuk memasangnya.")
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) {
                if (state.value.conversationId == conversationId) mutableState.value = state.value.copy(
                    downloading = false, downloadMessage = "Unduhan gagal. Coba unduh kembali.")
            }
        }
    }

    fun retry(turnId: String? = state.value.activeTurnId) {
        if (state.value.downloading) return
        val turn = state.value.turns.find { it.id == turnId } ?: return
        if (requests[turn.id]?.isActive == true) return
        publish(state.value.copy(activeTurnId = turn.id, prompt = turn.prompt, apk = turn.apk, reply = turn.reply, error = turn.error))
        if (state.value.apk?.status == "failed") buildApk(state.value.prompt, turn.attachment) else pollBuild(turn.id)
    }

    fun reset() {
        previewRequest?.cancel()
        downloadRequest?.cancel()
        val empty = state.value.conversations.find { it.turns.isEmpty() }
        val conversation = empty ?: StudioConversation(UUID.randomUUID().toString())
        val conversations = if (empty == null) state.value.conversations + conversation else state.value.conversations
        publish(StudioUiState(conversationId = conversation.id, conversations = conversations))
    }
}
