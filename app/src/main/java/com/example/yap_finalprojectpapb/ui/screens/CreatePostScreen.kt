package com.example.yap_finalprojectpapb.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.yap_finalprojectpapb.R
import com.example.yap_finalprojectpapb.data.StudioConversation
import com.example.yap_finalprojectpapb.ui.components.AppButton
import com.example.yap_finalprojectpapb.ui.components.CommunityMultilineInput
import com.example.yap_finalprojectpapb.ui.components.UserAvatar
import com.example.yap_finalprojectpapb.ui.theme.BlueDarker
import com.example.yap_finalprojectpapb.ui.theme.BlueLight
import com.example.yap_finalprojectpapb.ui.theme.BlueLightActive
import com.example.yap_finalprojectpapb.ui.theme.BlueNormal
import com.example.yap_finalprojectpapb.ui.theme.Neutral200
import com.example.yap_finalprojectpapb.ui.theme.Neutral400
import com.example.yap_finalprojectpapb.ui.theme.Neutral500
import com.example.yap_finalprojectpapb.ui.theme.Neutral900
import com.example.yap_finalprojectpapb.ui.theme.NeutralWhite
import com.example.yap_finalprojectpapb.ui.theme.PlusJakartaSansFamily
import com.example.yap_finalprojectpapb.ui.theme.RedNormal
import com.example.yap_finalprojectpapb.ui.viewmodels.AuthViewModel
import com.example.yap_finalprojectpapb.ui.viewmodels.CommunityViewModel
import com.google.firebase.auth.FirebaseAuth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePostScreen(
    communityViewModel: CommunityViewModel,
    authViewModel: AuthViewModel,
    conversations: List<StudioConversation>,
    onBackClick: () -> Unit,
    onPostPublished: () -> Unit
) {
    val uiState by communityViewModel.uiState.collectAsState()
    val authState by authViewModel.uiState.collectAsState()

    val currentUid = authState.userProfile?.uid
        ?: FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
    val userName = authState.userProfile?.fullName?.takeIf { it.isNotBlank() } ?: "Pengguna YAP"
    val photoUrl = authState.userProfile?.photoUrl.orEmpty()

    var showPromptPicker by remember { mutableStateOf(false) }
    var pickedHistoryPrompt by remember { mutableStateOf<String?>(null) }

    val historyPrompts = remember(conversations) {
        conversations
            .sortedByDescending { it.updated }
            .flatMap { it.turns }
            .map { it.prompt.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        color = NeutralWhite
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Topbar bersih tanpa pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    modifier = Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp),
                    onClick = {
                        communityViewModel.clearDraftPrompt()
                        onBackClick()
                    }
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_x),
                        contentDescription = "Tutup",
                        tint = BlueDarker,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Bagikan Prompt",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = BlueDarker
                )
            }

            HorizontalDivider(color = Neutral200)

            CreatePostFormContent(
                modifier = Modifier.weight(1f),
                userName = userName,
                photoUrl = photoUrl,
                initialDraftPrompt = uiState.draftPrompt,
                pickedHistoryPrompt = pickedHistoryPrompt,
                onConsumePickedPrompt = { pickedHistoryPrompt = null },
                onOpenPromptPicker = { showPromptPicker = true },
                isSubmitting = uiState.isSubmitting,
                errorMessage = uiState.errorMessage,
                onSubmit = { caption, promptText, allowRemix ->
                    communityViewModel.createPost(
                        authorUid = currentUid,
                        authorName = userName,
                        authorPhotoUrl = photoUrl,
                        caption = caption,
                        promptText = promptText,
                        allowRemix = allowRemix,
                        onSuccess = onPostPublished
                    )
                }
            )
        }
    }

    if (showPromptPicker) {
        ModalBottomSheet(
            onDismissRequest = { showPromptPicker = false },
            containerColor = NeutralWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Pilih Prompt dari Riwayat Chat",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = BlueDarker
                )
                Spacer(Modifier.height(12.dp))
                if (historyPrompts.isEmpty()) {
                    Text(
                        text = "Belum ada riwayat prompt di Studio. Buat dulu atau tulis manual di kolom prompt.",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.5.sp,
                        color = Neutral500,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(historyPrompts) { item ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        pickedHistoryPrompt = item
                                        showPromptPicker = false
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = BlueLight,
                                border = BorderStroke(1.dp, BlueLightActive)
                            ) {
                                Text(
                                    text = item,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 13.sp,
                                    color = BlueDarker,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatePostFormContent(
    modifier: Modifier = Modifier,
    userName: String,
    photoUrl: String,
    initialDraftPrompt: String,
    pickedHistoryPrompt: String?,
    onConsumePickedPrompt: () -> Unit,
    onOpenPromptPicker: () -> Unit,
    isSubmitting: Boolean,
    errorMessage: String?,
    onSubmit: (caption: String, promptText: String, allowRemix: Boolean) -> Unit
) {
    var caption by rememberSaveable { mutableStateOf("") }
    var promptText by rememberSaveable { mutableStateOf(initialDraftPrompt) }
    var allowRemix by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(initialDraftPrompt) {
        if (initialDraftPrompt.isNotBlank() && promptText.isBlank()) {
            promptText = initialDraftPrompt
        }
    }

    LaunchedEffect(pickedHistoryPrompt) {
        if (pickedHistoryPrompt != null) {
            promptText = pickedHistoryPrompt
            onConsumePickedPrompt()
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Author + Caption
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                UserAvatar(
                    photoUrl = photoUrl,
                    name = userName,
                    size = 40.dp,
                    fontSize = 14.sp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userName,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Neutral900
                    )
                    Spacer(Modifier.height(8.dp))
                    CommunityMultilineInput(
                        value = caption,
                        onValueChange = { if (it.length <= 600) caption = it },
                        placeholder = "Ceritakan singkat hasil aplikasi yang dibuat dari prompt ini...",
                        containerColor = NeutralWhite,
                        textColor = Neutral900,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        minHeight = 96.dp,
                        maxLines = 6,
                        horizontalPadding = 14.dp,
                        verticalPadding = 12.dp
                    )
                }
            }

            // Prompt Attachment Box
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Prompt yang Dibagikan",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = BlueDarker
                    )
                    Text(
                        text = "Ambil dari Riwayat Chat",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = BlueNormal,
                        modifier = Modifier
                            .clickable(onClick = onOpenPromptPicker)
                            .padding(vertical = 2.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                CommunityMultilineInput(
                    value = promptText,
                    onValueChange = { if (it.length <= 6000) promptText = it },
                    placeholder = "Tempel atau tulis prompt Studio yang ingin kamu bagikan...",
                    containerColor = BlueLight,
                    textColor = BlueDarker,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    minHeight = 112.dp,
                    maxLines = 8,
                    horizontalPadding = 14.dp,
                    verticalPadding = 12.dp
                )
            }

            // Remix Toggle
            Column {
                HorizontalDivider(color = Neutral200)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Izinkan \"Coba di Studio\"",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Neutral900
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Pengguna lain bisa langsung menjalankan prompt ini",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = Neutral500
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = allowRemix,
                        onCheckedChange = { allowRemix = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NeutralWhite,
                            checkedTrackColor = BlueNormal,
                            uncheckedThumbColor = NeutralWhite,
                            uncheckedTrackColor = Neutral400,
                            uncheckedBorderColor = Neutral400
                        )
                    )
                }
                HorizontalDivider(color = Neutral200)
            }

            errorMessage?.let { error ->
                Text(
                    text = error,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.sp,
                    color = RedNormal
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            AppButton(
                text = if (isSubmitting) "Memposting..." else "Posting ke Community",
                enabled = !isSubmitting &&
                    caption.isNotBlank() &&
                    promptText.isNotBlank(),
                onClick = { onSubmit(caption, promptText, allowRemix) }
            )
        }
    }
}
