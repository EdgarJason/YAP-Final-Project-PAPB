package com.example.yap_finalprojectpapb.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.yap_finalprojectpapb.R
import com.example.yap_finalprojectpapb.domain.model.CommunityPost
import com.example.yap_finalprojectpapb.ui.components.AnimatedLikeButton
import com.example.yap_finalprojectpapb.ui.components.AppButton
import com.example.yap_finalprojectpapb.ui.components.AppTextField
import com.example.yap_finalprojectpapb.ui.components.MascotMood
import com.example.yap_finalprojectpapb.ui.components.UserAvatar
import com.example.yap_finalprojectpapb.ui.components.YapMascot
import com.example.yap_finalprojectpapb.ui.theme.BlueDark
import com.example.yap_finalprojectpapb.ui.theme.BlueDarker
import com.example.yap_finalprojectpapb.ui.theme.BlueLight
import com.example.yap_finalprojectpapb.ui.theme.BlueLightActive
import com.example.yap_finalprojectpapb.ui.theme.BlueNormal
import com.example.yap_finalprojectpapb.ui.theme.Neutral200
import com.example.yap_finalprojectpapb.ui.theme.Neutral500
import com.example.yap_finalprojectpapb.ui.theme.Neutral900
import com.example.yap_finalprojectpapb.ui.theme.NeutralWhite
import com.example.yap_finalprojectpapb.ui.theme.PlusJakartaSansFamily
import com.example.yap_finalprojectpapb.ui.theme.RedLight
import com.example.yap_finalprojectpapb.ui.theme.RedNormal
import com.example.yap_finalprojectpapb.ui.viewmodels.AuthViewModel
import com.example.yap_finalprojectpapb.ui.viewmodels.CommunityTab
import com.example.yap_finalprojectpapb.ui.viewmodels.CommunityViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityScreen(
    communityViewModel: CommunityViewModel,
    authViewModel: AuthViewModel,
    onBackClick: () -> Unit,
    onCreatePostClick: () -> Unit,
    onPostClick: (String) -> Unit,
    onTryPromptClick: (String) -> Unit
) {
    val uiState by communityViewModel.uiState.collectAsState()
    val authState by authViewModel.uiState.collectAsState()
    val currentUid = authState.userProfile?.uid ?: FirebaseAuth.getInstance().currentUser?.uid
    val context = LocalContext.current

    var showSearch by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.successMessage) {
        val msg = uiState.successMessage ?: return@LaunchedEffect
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        communityViewModel.clearFeedback()
    }

    LaunchedEffect(currentUid) {
        if (!currentUid.isNullOrBlank() && uiState.errorMessage != null) {
            communityViewModel.retryObservePosts()
        }
    }

    val visiblePosts = remember(
        uiState.posts,
        uiState.selectedTab,
        uiState.searchQuery,
        currentUid
    ) {
        uiState.visiblePosts(currentUid)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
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
                        text = "Community",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = BlueDarker
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        modifier = Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp),
                        onClick = {
                            if (showSearch) {
                                showSearch = false
                                communityViewModel.setSearchQuery("")
                            } else {
                                showSearch = true
                            }
                        }
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (showSearch) R.drawable.ic_x else R.drawable.ic_search
                            ),
                            contentDescription = if (showSearch) "Tutup pencarian" else "Cari thread",
                            tint = BlueDarker,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        modifier = Modifier.sizeIn(minWidth = 44.dp, minHeight = 44.dp),
                        onClick = onCreatePostClick
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_square_pen),
                            contentDescription = "Bagikan Prompt",
                            tint = BlueDarker,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = Neutral200)

            AnimatedVisibility(visible = showSearch) {
                CommunitySearchBar(
                    initialQuery = uiState.searchQuery,
                    onQueryChange = communityViewModel::setSearchQuery
                )
            }

            // Underline Tab Bar (Terbaru | Populer | Promptku) dengan transisi halus
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                CommunityTab.entries.forEach { tab ->
                    val selected = uiState.selectedTab == tab
                    val labelColor by animateColorAsState(
                        targetValue = if (selected) BlueDarker else Neutral500,
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                        label = "tabLabelColor"
                    )
                    val indicatorWidth by animateDpAsState(
                        targetValue = if (selected) 56.dp else 0.dp,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        label = "tabIndicatorWidth"
                    )
                    Column(
                        modifier = Modifier
                            .clickable { communityViewModel.setTab(tab) }
                            .padding(top = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = tab.label,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = labelColor
                        )
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .height(2.5.dp)
                                .width(indicatorWidth)
                                .background(
                                    color = BlueNormal,
                                    shape = RoundedCornerShape(2.dp)
                                )
                        )
                    }
                }
            }
            HorizontalDivider(color = Neutral200)

            uiState.errorMessage?.let { error ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = RedLight,
                    border = BorderStroke(1.dp, RedNormal.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = error,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            color = RedNormal,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = communityViewModel::retryObservePosts) {
                            Text(
                                text = "Coba Lagi",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = BlueDark
                            )
                        }
                    }
                }
            }

            val pullRefreshState = rememberPullToRefreshState()
            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = communityViewModel::refreshPosts,
                state = pullRefreshState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                indicator = {
                    PullToRefreshDefaults.Indicator(
                        state = pullRefreshState,
                        isRefreshing = uiState.isRefreshing,
                        modifier = Modifier.align(Alignment.TopCenter),
                        containerColor = NeutralWhite,
                        color = BlueNormal
                    )
                }
            ) {
                when {
                    uiState.isLoading && uiState.posts.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = BlueNormal)
                        }
                    }

                    visiblePosts.isEmpty() -> {
                        CommunityEmptyState(
                            tab = uiState.selectedTab,
                            hasSearchQuery = uiState.searchQuery.isNotBlank(),
                            onCreatePostClick = onCreatePostClick
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp)
                        ) {
                            items(visiblePosts, key = { it.id }) { post ->
                                Column(modifier = Modifier.animateItem()) {
                                    CommunityThreadRow(
                                        post = post,
                                        isLiked = currentUid != null && post.likedByUids.contains(currentUid),
                                        onPostClick = { onPostClick(post.id) },
                                        onLikeClick = {
                                            communityViewModel.toggleLike(post.id, currentUid.orEmpty())
                                        },
                                        onTryPromptClick = { onTryPromptClick(post.promptText) }
                                    )
                                    HorizontalDivider(color = Neutral200)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommunitySearchBar(
    initialQuery: String,
    onQueryChange: (String) -> Unit
) {
    var localQuery by rememberSaveable { mutableStateOf(initialQuery) }

    LaunchedEffect(initialQuery) {
        if (initialQuery.isEmpty() && localQuery.isNotEmpty()) {
            localQuery = ""
        }
    }

    LaunchedEffect(localQuery) {
        delay(120L)
        onQueryChange(localQuery)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        AppTextField(
            value = localQuery,
            onValueChange = { localQuery = it },
            placeholder = "Cari prompt atau nama penulis...",
            trailingIcon = {
                if (localQuery.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            localQuery = ""
                            onQueryChange("")
                        }
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_x),
                            contentDescription = "Hapus pencarian",
                            tint = Neutral500,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        )
    }
}

@Composable
private fun CommunityThreadRow(
    post: CommunityPost,
    isLiked: Boolean,
    onPostClick: () -> Unit,
    onLikeClick: () -> Unit,
    onTryPromptClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPostClick)
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left Avatar + lightweight Thread hairline
        Column(
            modifier = Modifier.width(40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            UserAvatar(
                photoUrl = post.authorPhotoUrl,
                name = post.authorName,
                size = 40.dp,
                fontSize = 14.sp
            )
            if (post.repliesCount > 0) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .width(2.dp)
                        .height(34.dp)
                        .background(Neutral200, RoundedCornerShape(2.dp))
                )
            }
        }

        // Right Content
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = post.authorName,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Neutral900,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = formatRelativeTime(post.createdAt),
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    color = Neutral500
                )
            }

            Spacer(Modifier.height(4.dp))

            Text(
                text = post.caption,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                color = Neutral900
            )

            Spacer(Modifier.height(10.dp))

            // Prompt Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = BlueLight,
                border = BorderStroke(1.dp, BlueLightActive)
            ) {
                Column(modifier = Modifier.padding(13.dp)) {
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

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = "\"${post.promptText}\"",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Medium,
                        color = BlueDarker,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (post.allowRemix) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = BlueLightActive)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onTryPromptClick)
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Coba di Studio",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BlueDark
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = "Coba di Studio",
                                    tint = BlueDark,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Likes & Replies Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                AnimatedLikeButton(
                    isLiked = isLiked,
                    count = post.likesCount,
                    onClick = onLikeClick
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Balasan",
                        tint = Neutral500,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (post.repliesCount == 0) "Balas" else "${post.repliesCount} balasan",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Neutral500
                    )
                }
            }
        }
    }
}

@Composable
private fun CommunityEmptyState(
    tab: CommunityTab,
    hasSearchQuery: Boolean,
    onCreatePostClick: () -> Unit
) {
    val (title, subtitle) = when {
        hasSearchQuery -> "Thread Tidak Ditemukan" to "Coba kata kunci lain untuk mencari prompt."
        tab == CommunityTab.PROMPTKU -> "Belum Ada Prompt yang Kamu Bagikan" to "Bagikan hasil prompt Studio pertamamu agar pengguna lain bisa ikut mencoba."
        else -> "Belum Ada Thread di Community" to "Jadilah yang pertama membagikan prompt terbaikmu."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        YapMascot(
            mood = MascotMood.Wink,
            size = 104.dp,
            showSpeechBubble = false
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = BlueDarker,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 13.5.sp,
            color = Neutral500,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
        if (!hasSearchQuery) {
            Spacer(Modifier.height(22.dp))
            AppButton(
                text = "Bagikan Prompt",
                onClick = onCreatePostClick,
                fullWidth = false
            )
        }
    }
}

internal fun formatRelativeTime(timestampMillis: Long): String {
    if (timestampMillis <= 0L) return "Baru saja"
    val diff = (System.currentTimeMillis() - timestampMillis).coerceAtLeast(0L)
    val minutes = diff / 60_000L
    val hours = diff / 3_600_000L
    val days = diff / 86_400_000L
    return when {
        minutes < 1L -> "Baru saja"
        minutes < 60L -> "$minutes mnt"
        hours < 24L -> "$hours jam"
        days < 7L -> "$days hr"
        else -> SimpleDateFormat("dd MMM", Locale.forLanguageTag("id")).format(Date(timestampMillis))
    }
}
