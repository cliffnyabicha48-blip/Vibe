package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MediaEncoder
import com.example.data.Story
import com.example.data.StoryInteraction
import com.example.data.VibePresets
import com.example.ui.components.AvatarBadge
import com.example.ui.components.BackdropArtwork
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import kotlinx.coroutines.delay

@Composable
fun StoryViewerOverlay(
    stories: List<Story>,
    initialStoryId: String,
    currentUserId: String,
    interaction: StoryInteraction?,
    onSelectStory: (Story) -> Unit,
    onReact: (Story, String) -> Unit,
    onVotePoll: (Story, String) -> Unit,
    onReply: (Story, String) -> Unit,
    onDelete: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val currentIndex = stories.indexOfFirst { it.id == initialStoryId }.let { if (it >= 0) it else 0 }
    val story = stories.getOrNull(currentIndex) ?: run {
        onClose()
        return
    }

    var progress by remember(story.id) { mutableFloatStateOf(0f) }
    var paused by remember { mutableStateOf(false) }
    var replyText by remember { mutableStateOf("") }
    var floatingEmoji by remember(story.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(story.id, paused) {
        if (!paused) {
            while (progress < 1f) {
                delay(50L)
                progress = (progress + 0.01f).coerceAtMost(1f)
            }
            if (currentIndex < stories.lastIndex) {
                onSelectStory(stories[currentIndex + 1])
            } else {
                onClose()
            }
        }
    }

    LaunchedEffect(floatingEmoji) {
        if (floatingEmoji != null) {
            delay(1100L)
            floatingEmoji = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .pointerInput(story.id, stories.size) {
                detectTapGestures(
                    onPress = {
                        paused = true
                        tryAwaitRelease()
                        paused = false
                    },
                    onTap = { offset ->
                        if (offset.x < size.width * 0.32f) {
                            if (currentIndex > 0) {
                                onSelectStory(stories[currentIndex - 1])
                            } else {
                                progress = 0f
                            }
                        } else {
                            if (currentIndex < stories.lastIndex) {
                                onSelectStory(stories[currentIndex + 1])
                            } else {
                                onClose()
                            }
                        }
                    }
                )
            }
    ) {
        BackdropArtwork(
            backdropKey = story.backdropKey,
            mediaBase64 = story.mediaBase64,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBg.copy(alpha = 0.65f),
                            Color.Transparent,
                            ObsidianBg.copy(alpha = 0.85f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top segment bars + author header
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    stories.forEachIndexed { idx, _ ->
                        val barProgress = when {
                            idx < currentIndex -> 1f
                            idx == currentIndex -> progress
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.3f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(barProgress)
                                    .background(Color.White)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AvatarBadge(
                            name = story.authorName,
                            photoUrl = story.authorPhotoUrl,
                            size = 42.dp,
                            hasStoryRing = true
                        )
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = story.authorName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = MediaEncoder.formatRelativeTime(story.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.7f)
                                )
                            }
                            if (story.vibeTag.isNotBlank()) {
                                Text(
                                    text = story.vibeTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanSecondary
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = ObsidianBg.copy(alpha = 0.55f),
                            shape = CircleShape
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Visibility,
                                    contentDescription = "Story views",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = story.viewCount.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                        if (story.userId == currentUserId) {
                            IconButton(
                                onClick = { onDelete(story.id) },
                                modifier = Modifier.testTag("delete_story_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete story",
                                    tint = Color.White
                                )
                            }
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("close_story_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close story",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            // Center-bottom caption + interactive Poll + Reactions + Reply bar
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                AnimatedVisibility(
                    visible = floatingEmoji != null,
                    enter = fadeIn() + slideInVertically { it },
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = floatingEmoji ?: "",
                        style = MaterialTheme.typography.displayLarge
                    )
                }

                if (story.caption.isNotBlank()) {
                    Surface(
                        color = ObsidianBg.copy(alpha = 0.58f),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = story.caption,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                // Interactive Live Poll Sticker
                if (!story.pollQuestion.isNullOrBlank() &&
                    !story.pollOptionA.isNullOrBlank() &&
                    !story.pollOptionB.isNullOrBlank()
                ) {
                    val totalVotes = (story.pollVotesA + story.pollVotesB).coerceAtLeast(1L)
                    val voted = interaction?.pollChoice
                    Surface(
                        color = SurfaceCard.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, CyanSecondary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "LIVE POLL • ${story.pollQuestion}",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberTertiary
                            )
                            PollOptionBar(
                                label = story.pollOptionA,
                                votes = story.pollVotesA,
                                totalVotes = totalVotes,
                                selected = voted == "A",
                                showResults = voted != null || story.userId == currentUserId,
                                accent = CoralPrimary,
                                onClick = { onVotePoll(story, "A") }
                            )
                            PollOptionBar(
                                label = story.pollOptionB,
                                votes = story.pollVotesB,
                                totalVotes = totalVotes,
                                selected = voted == "B",
                                showResults = voted != null || story.userId == currentUserId,
                                accent = CyanSecondary,
                                onClick = { onVotePoll(story, "B") }
                            )
                        }
                    }
                }

                // Quick reaction strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VibePresets.quickReactions.forEach { emoji ->
                            Surface(
                                color = ObsidianBg.copy(alpha = 0.65f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                modifier = Modifier
                                    .size(44.dp)
                                    .clickable {
                                        floatingEmoji = emoji
                                        onReact(story, emoji)
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = emoji, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }
                    Surface(
                        color = CoralPrimary.copy(alpha = 0.25f),
                        shape = CircleShape
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = "Story reactions",
                                tint = CoralPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = story.reactionCount.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                }

                // Reply in chat bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        placeholder = {
                            Text(
                                text = "Reply to ${story.authorName}...",
                                color = Color.White.copy(alpha = 0.65f)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanSecondary,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = ObsidianBg.copy(alpha = 0.55f),
                            unfocusedContainerColor = ObsidianBg.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("story_reply_input")
                    )
                    Surface(
                        color = CoralPrimary,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("story_reply_send")
                            .clickable(enabled = replyText.isNotBlank()) {
                                val text = replyText.trim()
                                if (text.isNotEmpty()) {
                                    replyText = ""
                                    onReply(story, text)
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send story reply",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PollOptionBar(
    label: String,
    votes: Long,
    totalVotes: Long,
    selected: Boolean,
    showResults: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val pct = if (showResults && totalVotes > 0L) (votes.toFloat() / totalVotes.toFloat()) else 0f
    val animPct by animateFloatAsState(
        targetValue = pct,
        animationSpec = spring(),
        label = "poll_pct"
    )
    Surface(
        color = ObsidianBg.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accent else Color.White.copy(alpha = 0.16f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (showResults) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animPct)
                        .background(accent.copy(alpha = 0.35f))
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = Color.White
                )
                if (showResults) {
                    Text(
                        text = "${(pct * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent
                    )
                }
            }
        }
    }
}
