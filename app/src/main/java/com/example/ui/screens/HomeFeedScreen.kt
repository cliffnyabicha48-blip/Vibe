package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MediaEncoder
import com.example.data.PublicProfile
import com.example.data.Reel
import com.example.data.Story
import com.example.data.UiState
import com.example.ui.VibeViewModel
import com.example.ui.components.AvatarBadge
import com.example.ui.components.BackdropArtwork
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated

@Composable
fun HomeFeedScreen(
    viewModel: VibeViewModel,
    onOpenReels: () -> Unit,
    onOpenCreate: (Int) -> Unit,
    onOpenInbox: () -> Unit,
    onRemixReel: (Reel) -> Unit
) {
    val context = LocalContext.current
    val storiesState by viewModel.stories.collectAsStateWithLifecycle()
    val reelsState by viewModel.reels.collectAsStateWithLifecycle()
    val myAccountState by viewModel.myAccount.collectAsStateWithLifecycle()
    val profilesState by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val commentsReelId by viewModel.commentsReelId.collectAsStateWithLifecycle()
    val commentsState by viewModel.activeReelComments.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val stories = (storiesState as? UiState.Success)?.data.orEmpty()
    val reels = (reelsState as? UiState.Success)?.data.orEmpty()
    val profiles = (profilesState as? UiState.Success)?.data.orEmpty()
    val savedIds = (myAccountState as? UiState.Success)?.data?.savedReelIds.orEmpty()
    val myProfile = profiles.firstOrNull { it.userId == viewModel.currentUserId }

    var shareTargetReel by remember { mutableStateOf<Reel?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Instagram / Facebook Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Vibe",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onOpenCreate(1) },
                    modifier = Modifier.testTag("home_top_create_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddBox,
                        contentDescription = "Create post",
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = onOpenInbox,
                    modifier = Modifier.testTag("home_top_inbox_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forum,
                        contentDescription = "Messages & Calls",
                        tint = Color.White
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Instagram Stories Ring Bar
            item(key = "stories_ring_bar") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stories_tray")
                ) {
                    item(key = "your_story") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .width(70.dp)
                                .clickable { onOpenCreate(0) }
                                .testTag("add_story_button")
                        ) {
                            Box(modifier = Modifier.size(64.dp)) {
                                AvatarBadge(
                                    name = myProfile?.displayName ?: "You",
                                    photoUrl = myProfile?.photoUrl,
                                    size = 64.dp
                                )
                                Surface(
                                    color = CyanSecondary,
                                    shape = CircleShape,
                                    border = BorderStroke(2.dp, ObsidianBg),
                                    modifier = Modifier
                                        .size(22.dp)
                                        .align(Alignment.BottomEnd)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Add story",
                                            tint = ObsidianBg,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Your Story",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    items(stories, key = { it.id }) { story ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .width(70.dp)
                                .clickable { viewModel.openStory(story) }
                                .testTag("story_item_${story.id}")
                        ) {
                            AvatarBadge(
                                name = story.authorName,
                                photoUrl = story.authorPhotoUrl,
                                size = 64.dp,
                                hasStoryRing = true
                            )
                            Text(
                                text = story.authorName.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Facebook-Style Quick Composer Card
            item(key = "quick_composer") {
                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .clickable { onOpenCreate(0) }
                        ) {
                            AvatarBadge(
                                name = myProfile?.displayName ?: "You",
                                photoUrl = myProfile?.photoUrl,
                                size = 40.dp
                            )
                            Surface(
                                color = SurfaceElevated,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "What's on your vibe? Post video or story...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = SurfaceElevated)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            QuickComposerAction(
                                icon = Icons.Rounded.Videocam,
                                label = "Video Reel",
                                tint = CoralPrimary,
                                onClick = { onOpenCreate(1) }
                            )
                            QuickComposerAction(
                                icon = Icons.Rounded.AutoAwesome,
                                label = "Story",
                                tint = EmeraldOnline,
                                onClick = { onOpenCreate(0) }
                            )
                            QuickComposerAction(
                                icon = Icons.Rounded.Poll,
                                label = "Live Poll",
                                tint = AmberTertiary,
                                onClick = { onOpenCreate(0) }
                            )
                        }
                    }
                }
            }

            // Empty State with 1-tap Real Video Showcase loader
            if (reelsState is UiState.Success && reels.isEmpty() && stories.isEmpty()) {
                item(key = "empty_home") {
                    Surface(
                        color = SurfaceCard,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, CoralPrimary.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = CoralPrimary, modifier = Modifier.size(44.dp))
                            Text("Welcome to Vibe", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Post your own real video from your phone, or load community video Reels to get started.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { onOpenCreate(1) },
                                colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Post Real Video", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { viewModel.loadStarterShowcase() },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("load_starter_showcase_button")
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("Load Community Video Reels")
                                }
                            }
                        }
                    }
                }
            }

            // Instagram / Facebook Feed Cards for Reels
            items(reels, key = { "reel_${it.id}" }) { reel ->
                val isLiked by viewModel.observeReelLiked(reel.id)
                    .collectAsStateWithLifecycle(initialValue = false)
                val isSaved = reel.id in savedIds

                HomeReelFeedCard(
                    reel = reel,
                    isLiked = isLiked,
                    isSaved = isSaved,
                    onWatchInReels = onOpenReels,
                    onToggleLike = { viewModel.toggleReelLike(reel, isLiked) },
                    onOpenComments = { viewModel.openComments(reel.id) },
                    onShare = { shareTargetReel = reel },
                    onDownload = { viewModel.downloadReelToDevice(context, reel) },
                    onToggleSave = { viewModel.toggleSaveReel(reel.id) }
                )
            }

            // Story Poll Cards (Facebook-style interactive cards when stories have polls)
            items(stories.filter { !it.pollQuestion.isNullOrBlank() }, key = { "poll_${it.id}" }) { story ->
                HomeStoryCard(
                    story = story,
                    onOpenStory = { viewModel.openStory(story) },
                    onVote = { choice -> viewModel.voteStoryPoll(story, choice) }
                )
            }
        }
    }

    // Comments Sheet
    val activeReel = reels.firstOrNull { it.id == commentsReelId }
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
                viewModel.shareReelToPeer(reel, peer, onOpenInbox)
            },
            onDownload = { viewModel.downloadReelToDevice(context, reel) },
            onRemix = { onRemixReel(reel) },
            onCopied = { viewModel.showToast("Copied to clipboard!") }
        )
    }
}

@Composable
private fun QuickComposerAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = Color.White)
    }
}

@Composable
private fun HomeReelFeedCard(
    reel: Reel,
    isLiked: Boolean,
    isSaved: Boolean,
    onWatchInReels: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit,
    onDownload: () -> Unit,
    onToggleSave: () -> Unit
) {
    Surface(
        color = SurfaceCard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            // Card Header (Instagram / Facebook style)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    AvatarBadge(
                        name = reel.authorName,
                        photoUrl = reel.authorPhotoUrl,
                        size = 40.dp,
                        hasStoryRing = true
                    )
                    Column {
                        Text(
                            text = reel.authorName,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${reel.authorHandle} • ${MediaEncoder.formatRelativeTime(reel.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    color = CoralPrimary.copy(alpha = 0.16f),
                    shape = CircleShape,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onWatchInReels)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = CoralPrimary, modifier = Modifier.size(16.dp))
                        Text("Watch Reel", style = MaterialTheme.typography.labelSmall, color = CoralPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Media / Video Preview Surface
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .background(Color.Black)
                    .clickable(onClick = onWatchInReels)
            ) {
                BackdropArtwork(
                    backdropKey = reel.backdropKey,
                    mediaBase64 = reel.mediaBase64,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                            )
                        )
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .size(58.dp)
                        .align(Alignment.Center)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Reel", tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                }
                if (!reel.videoUrl.isNullOrBlank()) {
                    Surface(
                        color = EmeraldOnline.copy(alpha = 0.9f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "VIDEO",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                ) {
                    Text(
                        text = reel.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (reel.caption.isNotBlank()) {
                        Text(
                            text = reel.caption,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Instagram / Facebook Action Bar (Like, Comment, Share, Download, Save)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleLike) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (isLiked) CoralPrimary else Color.White
                        )
                    }
                    Text(reel.likeCount.toString(), style = MaterialTheme.typography.labelMedium, color = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(onClick = onOpenComments) {
                        Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = "Comment", tint = Color.White)
                    }
                    Text(reel.commentCount.toString(), style = MaterialTheme.typography.labelMedium, color = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(onClick = onShare) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Share", tint = Color.White)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDownload) {
                        Icon(Icons.Rounded.Download, contentDescription = "Download video", tint = CyanSecondary)
                    }
                    IconButton(onClick = onToggleSave) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = if (isSaved) AmberTertiary else Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeStoryCard(
    story: Story,
    onOpenStory: () -> Unit,
    onVote: (String) -> Unit
) {
    val total = (story.pollVotesA + story.pollVotesB).coerceAtLeast(1L)
    Surface(
        color = SurfaceCard,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .clickable(onClick = onOpenStory)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AvatarBadge(name = story.authorName, photoUrl = story.authorPhotoUrl, size = 36.dp, hasStoryRing = true)
                Column {
                    Text(story.authorName, style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Text("Live Story Poll • ${story.viewCount} views", style = MaterialTheme.typography.labelSmall, color = CyanSecondary)
                }
            }
            Text(story.pollQuestion ?: story.caption, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onVote("A") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("${story.pollOptionA.orEmpty()} (${(story.pollVotesA * 100 / total)}%)")
                }
                OutlinedButton(
                    onClick = { onVote("B") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("${story.pollOptionB.orEmpty()} (${(story.pollVotesB * 100 / total)}%)")
                }
            }
        }
    }
}
