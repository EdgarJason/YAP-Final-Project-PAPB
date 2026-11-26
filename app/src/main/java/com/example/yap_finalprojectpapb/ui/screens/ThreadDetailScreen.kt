package com.example.yap_finalprojectpapb.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.yap_finalprojectpapb.R
import com.example.yap_finalprojectpapb.domain.model.CommunityPost
import com.example.yap_finalprojectpapb.domain.model.CommunityReply
import com.example.yap_finalprojectpapb.ui.components.AppButton
import com.example.yap_finalprojectpapb.ui.components.AppButtonColorStyle
import com.example.yap_finalprojectpapb.ui.components.AppButtonVariant
import com.example.yap_finalprojectpapb.ui.components.UserAvatar
import com.example.yap_finalprojectpapb.ui.theme.BlueDark
import com.example.yap_finalprojectpapb.ui.theme.BlueDarker
import com.example.yap_finalprojectpapb.ui.theme.BlueLight
import com.example.yap_finalprojectpapb.ui.theme.BlueLightActive
import com.example.yap_finalprojectpapb.ui.theme.BlueNormal
import com.example.yap_finalprojectpapb.ui.theme.Neutral100
import com.example.yap_finalprojectpapb.ui.theme.Neutral200
import com.example.yap_finalprojectpapb.ui.theme.Neutral400
import com.example.yap_finalprojectpapb.ui.theme.Neutral500
import com.example.yap_finalprojectpapb.ui.theme.Neutral700
import com.example.yap_finalprojectpapb.ui.theme.Neutral900
import com.example.yap_finalprojectpapb.ui.theme.NeutralWhite
import com.example.yap_finalprojectpapb.ui.theme.PlusJakartaSansFamily
import com.example.yap_finalprojectpapb.ui.theme.RedNormal
import com.example.yap_finalprojectpapb.ui.viewmodels.AuthViewModel
import com.example.yap_finalprojectpapb.ui.viewmodels.CommunityViewModel
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreadDetailScreen(
    postId: String,
    communityViewModel: CommunityViewModel,
    authViewModel: AuthViewModel,
    onBackClick: () -> Unit,
    onTryPromptClick: (String) -> Unit
) {
    val uiState by communityViewModel.uiState.collectAsState()
    val authState by authViewModel.uiState.collectAsState()
    val context = LocalContext.current

    val currentUid = authState.userProfile?.uid
        ?: FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
    val currentName = authState.userProfile?.fullName?.takeIf { it.isNotBlank() } ?: "Pengguna YAP"
    val currentPhotoUrl = authState.userProfile?.photoUrl.orEmpty()

    val post = uiState.posts.find { it.id == postId }
    var replyText by rememberSaveable(postId) { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(postId) {
        communityViewModel.selectPost(postId)
    }

    DisposableEffect(Unit) {
        onDispose { communityViewModel.clearSelectedPost() }
    }

    val copyPrompt: (String) -> Unit = { prompt ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("YAP Prompt", prompt))
        Toast.makeText(context, "Prompt disalin", Toast.LENGTH_SHORT).show()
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        modifier = Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp),
                        onClick = onBackClick
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_chevron_left),
                            contentDescription = "Kembali",
                            tint = BlueDarker,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Thread",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = BlueDarker
                    )
                }

                if (post != null) {
                    Box {
                        IconButton(
                            modifier = Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp),
                            onClick = { showMenu = true }
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ellipsis_vertical),
                                contentDescription = "Opsi Thread",
                                tint = BlueDarker,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.background(NeutralWhite)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Salin Prompt",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 14.sp,
                                        color = BlueDarker
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    copyPrompt(post.promptText)
                                }
                            )
                            if (post.authorUid == currentUid && currentUid.isNotBlank()) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Hapus Thread",
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = RedNormal
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        showDeleteDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = Neutral200)

            if (post == null) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(color = BlueNormal)
                    } else {
                        Text(
                            text = "Thread tidak ditemukan atau sudah dihapus.",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.sp,
                            color = Neutral500
                        )
                    }
                }
            } else {
                val isLiked = currentUid.isNotBlank() && post.likedByUids.contains(currentUid)
                val pullRefreshState = rememberPullToRefreshState()
                PullToRefreshBox(
                    isRefreshing = uiState.isRepliesRefreshing,
                    onRefresh = { communityViewModel.refreshThread(postId) },
                    state = pullRefreshState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    indicator = {
                        PullToRefreshDefaults.Indicator(
                            state = pullRefreshState,
                            isRefreshing = uiState.isRepliesRefreshing,
                            modifier = Modifier.align(Alignment.TopCenter),
                            containerColor = NeutralWhite,
                            color = BlueNormal
                        )
                    }
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)
                    ) {
                        item(key = "main_post") {
                            ThreadMainPostSection(
                                post = post,
                                isLiked = isLiked,
                                repliesCount = maxOf(post.repliesCount, uiState.replies.size),
                                onCopyPrompt = { copyPrompt(post.promptText) },
                                onTryPrompt = { onTryPromptClick(post.promptText) },
                                onToggleLike = { communityViewModel.toggleLike(post.id, currentUid) }
                            )
                        }

                        if (uiState.isRepliesLoading && uiState.replies.isEmpty()) {
                            item(key = "replies_loading") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = BlueNormal,
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.5.dp
                                    )
                                }
                            }
                        } else if (uiState.replies.isEmpty()) {
                            item(key = "replies_empty") {
                                Text(
                                    text = "Belum ada balasan. Bagikan tips atau hasil remix prompt-mu di bawah.",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 13.sp,
                                    color = Neutral500,
                                    modifier = Modifier.padding(vertical = 20.dp)
                                )
                            }
                        } else {
                            itemsIndexed(uiState.replies, key = { _, reply -> reply.id }) { index, reply ->
                                ThreadReplyItem(
                                    reply = reply,
                                    isLast = index == uiState.replies.lastIndex,
                                    canDelete = reply.authorUid == currentUid && currentUid.isNotBlank(),
                                    onDeleteClick = { communityViewModel.deleteReply(post.id, reply.id) }
                                )
                            }
                        }
                    }
                }

                // Sticky Bottom Reply Input
                HorizontalDivider(color = Neutral200)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NeutralWhite)
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { if (it.length <= 600) replyText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                text = "Tulis balasan atau tips prompt...",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.5.sp,
                                color = Neutral500
                            )
                        },
                        textStyle = TextStyle(
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.5.sp,
                            color = Neutral900
                        ),
                        maxLines = 3,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Neutral100,
                            unfocusedContainerColor = Neutral100,
                            focusedBorderColor = BlueNormal,
                            unfocusedBorderColor = BlueLightActive
                        )
                    )

                    val canSend = replyText.isNotBlank() && !uiState.isSubmitting
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (canSend) BlueDark else Neutral400)
                            .clickable(enabled = canSend) {
                                communityViewModel.addReply(
                                    postId = post.id,
                                    authorUid = currentUid,
                                    authorName = currentName,
                                    authorPhotoUrl = currentPhotoUrl,
                                    text = replyText,
                                    onSuccess = { replyText = "" }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_send_horizontal),
                            contentDescription = "Kirim Balasan",
                            tint = NeutralWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    if (showDeleteDialog && post != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = NeutralWhite,
            title = {
                Text(
                    text = "Hapus Thread Ini?",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = RedNormal
                )
            },
            text = {
                Text(
                    text = "Thread dan prompt yang kamu bagikan di Community akan dihapus permanen.",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.sp,
                    color = BlueDarker
                )
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        AppButton(
                            text = "Batal",
                            onClick = { showDeleteDialog = false },
                            variant = AppButtonVariant.Secondary,
                            colorStyle = AppButtonColorStyle.Red
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        AppButton(
                            text = "Hapus",
                            onClick = {
                                showDeleteDialog = false
                                communityViewModel.deletePost(post.id, onSuccess = onBackClick)
                            },
                            variant = AppButtonVariant.Primary,
                            colorStyle = AppButtonColorStyle.Red
                        )
                    }
                }
            }
        )
    }
}

@Composable
private fun ThreadMainPostSection(
    post: CommunityPost,
    isLiked: Boolean,
    repliesCount: Int,
    onCopyPrompt: () -> Unit,
    onTryPrompt: () -> Unit,
    onToggleLike: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UserAvatar(
                photoUrl = post.authorPhotoUrl,
                name = post.authorName,
                size = 40.dp,
                fontSize = 14.sp
            )
            Column {
                Text(
                    text = post.authorName,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Neutral900
                )
                Text(
                    text = formatFullTimestamp(post.createdAt),
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    color = Neutral500
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = post.caption,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 14.5.sp,
            lineHeight = 22.sp,
            color = Neutral900
        )

        Spacer(Modifier.height(12.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = BlueLight,
            border = BorderStroke(1.dp, BlueLightActive)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = BlueDark,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "PROMPT",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            color = BlueDark
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onCopyPrompt)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Salin Prompt",
                            tint = BlueDark,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Salin",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = BlueDark
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "\"${post.promptText}\"",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = BlueDarker
                )

                if (post.allowRemix) {
                    Spacer(Modifier.height(12.dp))
                    AppButton(
                        text = "Coba Prompt Ini di Studio",
                        onClick = onTryPrompt,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                tint = NeutralWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleLike)
                    .padding(vertical = 2.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Suka",
                    tint = if (isLiked) RedNormal else Neutral500,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${post.likesCount} Suka",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isLiked) RedNormal else Neutral500
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "Balasan",
                    tint = Neutral500,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "$repliesCount Balasan",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Neutral500
                )
            }
        }

        HorizontalDivider(color = Neutral200)
    }
}

@Composable
private fun ThreadReplyItem(
    reply: CommunityReply,
    isLast: Boolean,
    canDelete: Boolean,
    onDeleteClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.width(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            UserAvatar(
                photoUrl = reply.authorPhotoUrl,
                name = reply.authorName,
                size = 32.dp,
                fontSize = 12.sp
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .width(2.dp)
                        .height(34.dp)
                        .background(Neutral200, RoundedCornerShape(2.dp))
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = reply.authorName,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Neutral900,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatRelativeTime(reply.createdAt),
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.5.sp,
                        color = Neutral500
                    )
                    if (canDelete) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Hapus Balasan",
                            tint = Neutral500,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable(onClick = onDeleteClick)
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Text(
                text = reply.text,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = Neutral700
            )

            Spacer(Modifier.height(14.dp))
            if (!isLast) {
                HorizontalDivider(color = Neutral200)
            }
        }
    }
}

private fun formatFullTimestamp(timestampMillis: Long): String {
    if (timestampMillis <= 0L) return "Baru saja"
    return SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.forLanguageTag("id"))
        .format(Date(timestampMillis))
}
