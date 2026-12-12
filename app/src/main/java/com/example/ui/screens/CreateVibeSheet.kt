package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MediaEncoder
import com.example.data.VibePresets
import com.example.ui.components.BackdropArtwork
import com.example.ui.components.ExoVideoPlayerBox
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import kotlinx.coroutines.launch

@Composable
fun CreateStudioScreen(
    isBusy: Boolean,
    initialMode: Int = 0,
    remixTitle: String? = null,
    remixSoundtrack: String? = null,
    onConsumeRemix: () -> Unit = {},
    onPublishStory: (
        caption: String,
        backdropKey: String,
        vibeTag: String,
        mediaBase64: String?,
        pollQuestion: String?,
        pollOptionA: String?,
        pollOptionB: String?
    ) -> Unit,
    onPublishReel: (
        title: String,
        caption: String,
        backdropKey: String,
        soundtrackMood: String,
        tagsRaw: String,
        videoUrl: String?,
        mediaBase64: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var modeIndex by remember(initialMode) { mutableIntStateOf(if (remixTitle != null) 1 else initialMode) }
    var selectedBackdrop by remember { mutableStateOf("sunset") }
    var mediaBase64 by remember { mutableStateOf<String?>(null) }
    var isProcessingMedia by remember { mutableStateOf(false) }

    // Story fields
    var storyCaption by remember { mutableStateOf("") }
    var selectedVibeTag by remember { mutableStateOf(VibePresets.vibeMoods.first()) }
    var includePoll by remember { mutableStateOf(false) }
    var pollQuestion by remember { mutableStateOf("") }
    var pollOptionA by remember { mutableStateOf("") }
    var pollOptionB by remember { mutableStateOf("") }

    // Reel fields
    var reelTitle by remember { mutableStateOf("") }
    var reelCaption by remember { mutableStateOf("") }
    var selectedSoundtrack by remember { mutableStateOf(VibePresets.soundtracks.first()) }
    var reelTags by remember { mutableStateOf("vibe, real") }
    var reelVideoUrl by remember { mutableStateOf("") }
    var pickedLocalVideoUri by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(remixTitle, remixSoundtrack) {
        if (!remixTitle.isNullOrBlank()) {
            modeIndex = 1
            reelTitle = "Remix: $remixTitle"
            if (!remixSoundtrack.isNullOrBlank()) {
                selectedSoundtrack = remixSoundtrack
            }
            onConsumeRemix()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingMedia = true
                val encoded = MediaEncoder.encodeUriToBase64(context, uri)
                if (encoded != null) {
                    mediaBase64 = encoded
                    pickedLocalVideoUri = null
                    selectedBackdrop = "photo"
                }
                isProcessingMedia = false
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingMedia = true
                val picked = MediaEncoder.copyPickedVideoAndThumbnail(context, uri)
                if (picked != null) {
                    pickedLocalVideoUri = picked.fileUri
                    reelVideoUrl = picked.fileUri
                    mediaBase64 = picked.thumbnailBase64
                    selectedBackdrop = "video"
                    modeIndex = 1
                }
                isProcessingMedia = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Create",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = modeIndex == 0,
                    onClick = { modeIndex = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) }
                ) {
                    Text("Story")
                }
                SegmentedButton(
                    selected = modeIndex == 1,
                    onClick = { modeIndex = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = { Icon(Icons.Rounded.PlayCircle, contentDescription = null) }
                ) {
                    Text("Reel Video")
                }
            }

            // Live Real Video / Media Preview
            val activePreviewVideo = if (modeIndex == 1) {
                pickedLocalVideoUri ?: reelVideoUrl.trim().takeIf { it.startsWith("https://") || it.startsWith("file://") }
            } else null

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(SurfaceCard)
            ) {
                if (!activePreviewVideo.isNullOrBlank()) {
                    ExoVideoPlayerBox(
                        videoUrl = activePreviewVideo,
                        isPlaying = true,
                        isMuted = true,
                        modifier = Modifier.fillMaxSize(),
                        fallbackBackdropKey = selectedBackdrop,
                        fallbackMediaBase64 = mediaBase64
                    )
                } else {
                    BackdropArtwork(
                        backdropKey = selectedBackdrop,
                        mediaBase64 = mediaBase64,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.8f))
                            )
                        )
                )
                if (!activePreviewVideo.isNullOrBlank()) {
                    Surface(
                        color = EmeraldOnline.copy(alpha = 0.9f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                            Text("REAL VIDEO", style = MaterialTheme.typography.labelSmall, color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (modeIndex == 0) selectedVibeTag else "🎵 $selectedSoundtrack",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanSecondary
                    )
                    Text(
                        text = if (modeIndex == 0) {
                            storyCaption.ifBlank { "Your story preview" }
                        } else {
                            reelTitle.ifBlank { "Pick a video from your phone or paste an MP4 link" }
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
                if (isProcessingMedia) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(ObsidianBg.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = CoralPrimary)
                    }
                }
            }

            // Pick Real Video or Photo buttons (zero-permission Photo Picker)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        videoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanSecondary, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pick_video_button")
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (pickedLocalVideoUri != null) "Change Video" else "Pick Video",
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pick_photo_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (mediaBase64 != null && pickedLocalVideoUri == null) "Change Photo" else "Pick Photo")
                }
            }

            if (pickedLocalVideoUri == null && mediaBase64 == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VibePresets.backdrops.forEach { (key, label) ->
                        FilterChip(
                            selected = selectedBackdrop == key,
                            onClick = { selectedBackdrop = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CoralPrimary.copy(alpha = 0.25f),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            } else {
                FilterChip(
                    selected = false,
                    onClick = {
                        pickedLocalVideoUri = null
                        reelVideoUrl = ""
                        mediaBase64 = null
                        selectedBackdrop = "sunset"
                    },
                    label = { Text("Clear selected media") }
                )
            }

            if (modeIndex == 0) {
                // STORY COMPOSER
                OutlinedTextField(
                    value = storyCaption,
                    onValueChange = { if (it.length <= 280) storyCaption = it },
                    label = { Text("Story caption") },
                    placeholder = { Text("What's happening right now?") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_caption_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VibePresets.vibeMoods.forEach { mood ->
                        FilterChip(
                            selected = selectedVibeTag == mood,
                            onClick = { selectedVibeTag = mood },
                            label = { Text(mood) }
                        )
                    }
                }

                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, if (includePoll) CyanSecondary.copy(alpha = 0.5f) else SurfaceElevated),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Poll, contentDescription = null, tint = AmberTertiary)
                                Column {
                                    Text("Add Live Poll", style = MaterialTheme.typography.titleMedium)
                                    Text("Friends vote directly on your story", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Switch(
                                checked = includePoll,
                                onCheckedChange = { includePoll = it },
                                modifier = Modifier.testTag("story_poll_toggle")
                            )
                        }

                        if (includePoll) {
                            OutlinedTextField(
                                value = pollQuestion,
                                onValueChange = { if (it.length <= 120) pollQuestion = it },
                                label = { Text("Poll question") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = pollOptionA,
                                    onValueChange = { if (it.length <= 60) pollOptionA = it },
                                    label = { Text("Option A") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = pollOptionB,
                                    onValueChange = { if (it.length <= 60) pollOptionB = it },
                                    label = { Text("Option B") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        onPublishStory(
                            storyCaption.ifBlank { selectedVibeTag },
                            selectedBackdrop,
                            selectedVibeTag,
                            mediaBase64,
                            if (includePoll) pollQuestion else null,
                            if (includePoll) pollOptionA else null,
                            if (includePoll) pollOptionB else null
                        )
                        storyCaption = ""
                        mediaBase64 = null
                        pollQuestion = ""
                        pollOptionA = ""
                        pollOptionB = ""
                        includePoll = false
                    },
                    enabled = !isBusy && !isProcessingMedia,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("publish_story_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text("Share Story", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                // REEL PUBLISHER
                OutlinedTextField(
                    value = reelTitle,
                    onValueChange = { if (it.length <= 100) reelTitle = it },
                    label = { Text("Reel title") },
                    placeholder = { Text("Add a headline for your video") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reel_title_input")
                )
                OutlinedTextField(
                    value = reelCaption,
                    onValueChange = { if (it.length <= 300) reelCaption = it },
                    label = { Text("Caption") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (pickedLocalVideoUri == null) {
                    OutlinedTextField(
                        value = reelVideoUrl,
                        onValueChange = { if (it.length <= 500) reelVideoUrl = it },
                        label = { Text("Video URL (HTTPS MP4) or use Pick Video above") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = reelTags,
                    onValueChange = { reelTags = it },
                    label = { Text("Hashtags (comma separated)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VibePresets.soundtracks.forEach { track ->
                        FilterChip(
                            selected = selectedSoundtrack == track,
                            onClick = { selectedSoundtrack = track },
                            label = { Text(track) }
                        )
                    }
                }

                Button(
                    onClick = {
                        val validUrl = pickedLocalVideoUri
                            ?: reelVideoUrl.trim().takeIf { it.startsWith("https://") || it.startsWith("file://") }
                        onPublishReel(
                            reelTitle,
                            reelCaption,
                            selectedBackdrop,
                            selectedSoundtrack,
                            reelTags,
                            validUrl,
                            mediaBase64
                        )
                        reelTitle = ""
                        reelCaption = ""
                        reelVideoUrl = ""
                        pickedLocalVideoUri = null
                        mediaBase64 = null
                    },
                    enabled = !isBusy && !isProcessingMedia && reelTitle.isNotBlank(),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("publish_reel_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text("Post Reel", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
