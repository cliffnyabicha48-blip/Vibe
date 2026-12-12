package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MediaEncoder
import com.example.data.RecommendedReel
import com.example.data.Reel
import com.example.data.ReelComment
import com.example.data.ReelRecommendationEngine
import com.example.data.UiState
import com.example.ui.VibeViewModel
import com.example.ui.components.AnimatedSpectrumBars
import com.example.ui.components.AvatarBadge
import com.example.ui.components.BackdropArtwork
import com.example.ui.components.ExoVideoPlayerBox
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import kotlinx.coroutines.delay

@Composable
fun ReelsScreen(
    viewModel: VibeViewModel,
    onNavigateCreate: () -> Unit,
    onRemixReel: (Reel) -> Unit,
    onOpenChatAfterShare: () -> Unit
) {
    val context = LocalContext.current
    val recommendedState by viewModel.recommendedReels.collectAsStateWithLifecycle()
    val feedMode by viewModel.feedMode.collectAsStateWithLifecycle()
    val myAccountState by viewModel.myAccount.collectAsStateWithLifecycle()
    val profilesState by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val commentsReelId by viewModel.commentsReelId.collectAsStateWithLifecycle()
    val commentsState by viewModel.activeReelComments.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val savedIds = (myAccountState as? UiState.Success)?.data?.savedReelIds.orEmpty()
    val profiles = (profilesState as? UiState.Success)?.data.orEmpty()
    var shareTargetReel by remember { mutableStateOf<Reel?>(null) }
    var isMuted by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        when (val state = recommendedState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CoralPrimary)
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            is UiState.Success -> {
                val items = state.data
                if (items.isEmpty()) {
                    EmptyReelsShowcaseCard(
                        isBusy = isBusy,
                        onCreateFirst = onNavigateCreate,
                        onLoadShowcase = { viewModel.loadStarterShowcase() }
                    )
                } else {
                    val pagerState = rememberPagerState(pageCount = { items.size })
                    VerticalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        key = { index -> items[index].reel.id },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("reels_vertical_pager")
                    ) { page ->
                        val rec = items[page]
                        val isCurrentPage = pagerState.settledPage == page
                        val isLiked by viewModel.observeReelLiked(rec.reel.id)
                            .collectAsStateWithLifecycle(initialValue = false)

                        ReelPageItem(
                            recommended = rec,
                            isActive = isCurrentPage,
                            isMuted = isMuted,
                            isLiked = isLiked,
                            isSaved = rec.reel.id in savedIds,
                            onWatchTick = { deltaMs, loopDone ->
                                viewModel.recordReelWatchTime(rec.reel, deltaMs, loopDone)
                            },
                            onToggleLike = { viewModel.toggleReelLike(rec.reel, isLiked) },
                            onOpenComments = { viewModel.openComments(rec.reel.id) },
                            onToggleSave = { viewModel.toggleSaveReel(rec.reel.id) },
                            onShare = { shareTargetReel = rec.reel },
                            onDownload = { viewModel.downloadReelToDevice(context, rec.reel) }
                        )
                    }
                }
            }
        }

        // TikTok-Style Floating Top Switcher ("Latest | For You") + Mute Toggle
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TikTokTopTab(
                    label = "Latest",
                    selected = feedMode == ReelRecommendationEngine.FeedMode.LATEST,
                    onClick = { viewModel.setFeedMode(ReelRecommendationEngine.FeedMode.LATEST) },
                    modifier = Modifier.testTag("feed_tab_latest")
                )
                TikTokTopTab(
                    label = "For You",
                    selected = feedMode == ReelRecommendationEngine.FeedMode.FOR_YOU,
                    onClick = { viewModel.setFeedMode(ReelRecommendationEngine.FeedMode.FOR_YOU) },
                    modifier = Modifier.testTag("feed_tab_for_you")
                )
            }

            Surface(
                color = Color.Black.copy(alpha = 0.45f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable { isMuted = !isMuted }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Toggle audio",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    // Real-Time Comments Modal Bottom Sheet
    val activeReel = (recommendedState as? UiState.Success)?.data
        ?.firstOrNull { it.reel.id == commentsReelId }?.reel
    if (commentsReelId != null && activeReel != null) {
        ReelCommentsSheet(
            reel = activeReel,
            commentsState = commentsState,
            currentUserId = viewModel.currentUserId,
            onDismiss = { viewModel.closeComments() },
            onSendComment = { text, replyTo -> viewModel.addComment(activeReel, text, replyTo) },
            onLikeComment = { commentId -> viewModel.likeComment(activeReel.id, commentId) },
            onPinComment = { comment -> viewModel.togglePinComment(activeReel.id, comment) },
            onDeleteComment = { commentId -> viewModel.deleteComment(activeReel, commentId) }
        )
    }

    // Share & Download Sheet
    shareTargetReel?.let { reel ->
        ShareAndDownloadSheet(
            reel = reel,
            profiles = profiles,
            currentUserId = viewModel.currentUserId,
            onDismiss = { shareTargetReel = null },
            onSendToPeer = { peer ->
                shareTargetReel = null
                viewModel.shareReelToPeer(reel, peer, onOpenChatAfterShare)
            },
            onDownload = { viewModel.downloadReelToDevice(context, reel) },
            onRemix = { onRemixReel(reel) },
            onCopied = { viewModel.showToast("Copied to clipboard!") }
        )
    }
}

@Composable
private fun TikTokTopTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.62f)
        )
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(if (selected) Color.White else Color.Transparent)
        )
    }
}

@Composable
private fun ReelPageItem(
    recommended: RecommendedReel,
    isActive: Boolean,
    isMuted: Boolean,
    isLiked: Boolean,
    isSaved: Boolean,
    onWatchTick: (deltaMs: Long, completedLoop: Boolean) -> Unit,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onToggleSave: () -> Unit,
    onShare: () -> Unit,
    onDownload: () -> Unit
) {
    val reel = recommended.reel
    var isPaused by remember(reel.id) { mutableStateOf(false) }
    var showHeartBurst by remember { mutableStateOf(false) }
    var videoProgress by remember(reel.id) { mutableFloatStateOf(0f) }
    var unpostedWatchMs by remember(reel.id) { mutableLongStateOf(0L) }
    var totalSessionSec by remember(reel.id) { mutableLongStateOf(0L) }

    // Continuous watch-time tracking for personalized recommendation algorithm
    LaunchedEffect(reel.id, isActive, isPaused) {
        if (isActive && !isPaused) {
            while (true) {
                delay(1000L)
                unpostedWatchMs += 1000L
                totalSessionSec += 1L
                if (unpostedWatchMs >= 4000L) {
                    val flush = unpostedWatchMs
                    val loopCompleted = (totalSessionSec % 12L == 0L)
                    unpostedWatchMs = 0L
                    onWatchTick(flush, loopCompleted)
                }
            }
        }
    }

    DisposableEffect(reel.id) {
        onDispose {
            if (unpostedWatchMs >= 1000L) {
                onWatchTick(unpostedWatchMs, false)
            }
        }
    }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(650L)
            showHeartBurst = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(reel.id, isLiked) {
                detectTapGestures(
                    onTap = { isPaused = !isPaused },
                    onDoubleTap = {
                        showHeartBurst = true
                        if (!isLiked) onToggleLike()
                    }
                )
            }
    ) {
        // Only mount ExoPlayer on the currently settled page to guarantee 60fps scrolling & prevent decoder stalls
        if (!reel.videoUrl.isNullOrBlank() && isActive) {
            ExoVideoPlayerBox(
                videoUrl = reel.videoUrl,
                isPlaying = !isPaused,
                isMuted = isMuted,
                modifier = Modifier.fillMaxSize(),
                fallbackBackdropKey = reel.backdropKey,
                fallbackMediaBase64 = reel.mediaBase64,
                onProgressChanged = { videoProgress = it }
            )
        } else {
            BackdropArtwork(
                backdropKey = reel.backdropKey,
                mediaBase64 = reel.mediaBase64,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Top & bottom subtle gradient scrims for crisp readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.42f),
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.86f)
                        )
                    )
                )
        )

        // Pause icon feedback
        AnimatedVisibility(
            visible = isPaused,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.55f),
                shape = CircleShape,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Paused",
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
        }

        // Double-tap heart burst feedback
        AnimatedVisibility(
            visible = showHeartBurst,
            enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = CoralPrimary,
                modifier = Modifier.size(104.dp)
            )
        }

        // Bottom Metadata (left) + TikTok Right Rail (right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp, vertical = 18.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = reel.authorHandle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    if (recommended.matchPercent > 0) {
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = CircleShape
                        ) {
                            Text(
                                text = "${recommended.matchPercent}% match",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = reel.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (reel.caption.isNotBlank()) {
                    Text(
                        text = reel.caption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (reel.tags.isNotEmpty()) {
                    Text(
                        text = reel.tags.take(3).joinToString(" ") { "#$it" },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    AnimatedSpectrumBars(active = isActive && !isPaused)
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = reel.soundtrackMood,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // TikTok Right-Side Action Rail
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AvatarBadge(
                    name = reel.authorName,
                    photoUrl = reel.authorPhotoUrl,
                    size = 46.dp,
                    hasStoryRing = true
                )

                val likeScale by animateFloatAsState(
                    targetValue = if (isLiked) 1.18f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "like_scale"
                )
                TikTokRailButton(
                    icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    label = reel.likeCount.toString(),
                    tint = if (isLiked) CoralPrimary else Color.White,
                    onClick = onToggleLike,
                    modifier = Modifier
                        .scale(likeScale)
                        .testTag("reel_like_${reel.id}")
                )
                TikTokRailButton(
                    icon = Icons.Rounded.ChatBubbleOutline,
                    label = reel.commentCount.toString(),
                    tint = Color.White,
                    onClick = onOpenComments,
                    modifier = Modifier.testTag("reel_comments_${reel.id}")
                )
                TikTokRailButton(
                    icon = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    label = if (isSaved) "Saved" else "Save",
                    tint = if (isSaved) AmberTertiary else Color.White,
                    onClick = onToggleSave,
                    modifier = Modifier.testTag("reel_save_${reel.id}")
                )
                TikTokRailButton(
                    icon = Icons.Rounded.Download,
                    label = "Save",
                    tint = CyanSecondary,
                    onClick = onDownload,
                    modifier = Modifier.testTag("reel_download_${reel.id}")
                )
                TikTokRailButton(
                    icon = Icons.Rounded.Share,
                    label = reel.shareCount.toString(),
                    tint = Color.White,
                    onClick = onShare,
                    modifier = Modifier.testTag("reel_share_${reel.id}")
                )
            }
        }

        // Thin TikTok-style bottom video progress indicator
        if (!reel.videoUrl.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .align(Alignment.BottomCenter)
                    .background(Color.White.copy(alpha = 0.22f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(videoProgress)
                        .background(CoralPrimary)
                )
            }
        }
    }
}

@Composable
private fun TikTokRailButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(32.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

@Composable
private fun EmptyReelsShowcaseCard(
    isBusy: Boolean,
    onCreateFirst: () -> Unit,
    onLoadShowcase: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = SurfaceCard,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, CoralPrimary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = CoralPrimary,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = "No Reels Yet",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Text(
                    text = "Upload a real video from your phone or load community video Reels to watch and interact.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onCreateFirst,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("empty_create_reel_button")
                ) {
                    Text("Upload Video Reel", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onLoadShowcase,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("load_starter_showcase_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Load Real Video Reels")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReelCommentsSheet(
    reel: Reel,
    commentsState: UiState<List<ReelComment>>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onSendComment: (String, String?) -> Unit,
    onLikeComment: (String) -> Unit,
    onPinComment: (ReelComment) -> Unit,
    onDeleteComment: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var commentText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceCard,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "${reel.commentCount} comments",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (commentsState) {
                    is UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = CyanSecondary)
                        }
                    }
                    is UiState.Error -> {
                        Text(commentsState.message, color = MaterialTheme.colorScheme.error)
                    }
                    is UiState.Success -> {
                        val list = commentsState.data
                        if (list.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Be the first to comment!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(bottom = 12.dp)
                            ) {
                                items(list, key = { it.id }) { comment ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        AvatarBadge(
                                            name = comment.authorName,
                                            photoUrl = comment.authorPhotoUrl,
                                            size = 36.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = comment.authorName,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = Color.White
                                                )
                                                if (comment.pinned) {
                                                    Surface(
                                                        color = AmberTertiary.copy(alpha = 0.2f),
                                                        shape = RoundedCornerShape(6.dp)
                                                    ) {
                                                        Text(
                                                            text = "Pinned",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = AmberTertiary,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = MediaEncoder.formatRelativeTime(comment.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (!comment.replyToName.isNullOrBlank()) {
                                                Text(
                                                    text = "Replying to @${comment.replyToName}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = CyanSecondary
                                                )
                                            }
                                            Text(
                                                text = comment.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Color.White.copy(alpha = 0.92f)
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                modifier = Modifier.padding(top = 4.dp)
                                            ) {
                                                Text(
                                                    text = "Reply",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.clickable { replyTarget = comment.authorName }
                                                )
                                                if (reel.userId == currentUserId) {
                                                    Text(
                                                        text = if (comment.pinned) "Unpin" else "Pin",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = AmberTertiary,
                                                        modifier = Modifier.clickable { onPinComment(comment) }
                                                    )
                                                }
                                                if (comment.userId == currentUserId || reel.userId == currentUserId) {
                                                    Text(
                                                        text = "Delete",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.clickable { onDeleteComment(comment.id) }
                                                    )
                                                }
                                            }
                                        }

                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onLikeComment(comment.id) }
                                                .padding(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.FavoriteBorder,
                                                contentDescription = "Like comment",
                                                tint = CoralPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = comment.likeCount.toString(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            replyTarget?.let { target ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Replying to $target", style = MaterialTheme.typography.labelSmall, color = CyanSecondary)
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoralPrimary,
                        modifier = Modifier.clickable { replyTarget = null }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { if (it.length <= 400) commentText = it },
                    placeholder = { Text("Add comment...") },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanSecondary,
                        unfocusedBorderColor = SurfaceElevated
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reel_comment_input")
                )
                IconButton(
                    onClick = {
                        val text = commentText.trim()
                        if (text.isNotEmpty()) {
                            onSendComment(text, replyTarget)
                            commentText = ""
                            replyTarget = null
                        }
                    },
                    enabled = commentText.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(CoralPrimary)
                        .testTag("reel_comment_send")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Post comment",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
