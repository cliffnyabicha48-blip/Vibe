package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Reel
import com.example.data.UiState
import com.example.data.VibePresets
import com.example.ui.VibeViewModel
import com.example.ui.auth.signOut
import com.example.ui.components.AvatarBadge
import com.example.ui.components.BackdropArtwork
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated

@Composable
fun ProfileScreen(
    viewModel: VibeViewModel,
    onOpenReels: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val accountState by viewModel.myAccount.collectAsStateWithLifecycle()
    val profilesState by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val storiesState by viewModel.stories.collectAsStateWithLifecycle()
    val reelsState by viewModel.reels.collectAsStateWithLifecycle()
    val signals by viewModel.reelSignals.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val account = (accountState as? UiState.Success)?.data
    val myProfile = (profilesState as? UiState.Success)?.data?.firstOrNull { it.userId == viewModel.currentUserId }
    val allStories = (storiesState as? UiState.Success)?.data.orEmpty()
    val allReels = (reelsState as? UiState.Success)?.data.orEmpty()

    val myStories = allStories.filter { it.userId == viewModel.currentUserId }
    val myReels = allReels.filter { it.userId == viewModel.currentUserId }
    val savedReels = allReels.filter { it.id in account?.savedReelIds.orEmpty() }

    var showEditPanel by remember { mutableStateOf(false) }
    var selectedStatus by remember(myProfile?.vibeStatus) {
        mutableStateOf(myProfile?.vibeStatus ?: VibePresets.vibeMoods.first())
    }
    var bioText by remember(myProfile?.bio) {
        mutableStateOf(myProfile?.bio ?: "")
    }
    var phoneText by remember(account?.phone) {
        mutableStateOf(account?.phone ?: "")
    }
    var gridTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(myProfile) {
        if (myProfile != null) {
            selectedStatus = myProfile.vibeStatus
            bioText = myProfile.bio ?: ""
        }
    }

    val totalWatchedSec = signals.sumOf { it.watchTimeMs } / 1000L

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Instagram-style Top Bar (@handle + Sign out)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = myProfile?.handle ?: "@creator",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                IconButton(
                    onClick = {
                        signOut(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = onSignedOut
                        )
                    },
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Sign out",
                        tint = Color.White
                    )
                }
            }

            // Avatar + 3 Stats Row (Instagram layout)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AvatarBadge(
                    name = myProfile?.displayName ?: "Vibe",
                    photoUrl = myProfile?.photoUrl,
                    size = 82.dp,
                    hasStoryRing = true,
                    online = true
                )
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ProfileStat(count = myReels.size.toString(), label = "Reels")
                    ProfileStat(count = myStories.size.toString(), label = "Stories")
                    ProfileStat(count = "${account?.streakCount ?: 1}", label = "Streak")
                }
            }

            // Name, Mood Badge, Bio
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = myProfile?.displayName ?: "Vibe Creator",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Surface(
                        color = SurfaceElevated,
                        shape = CircleShape
                    ) {
                        Text(
                            text = myProfile?.vibeStatus ?: "🎧 In the Zone",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (!myProfile?.bio.isNullOrBlank()) {
                    Text(
                        text = myProfile?.bio.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                Text(
                    text = "${totalWatchedSec}s watch time • Personalized For You active",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Edit Profile Pill Button
            OutlinedButton(
                onClick = { showEditPanel = !showEditPanel },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(42.dp)
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (showEditPanel) "Close Editor" else "Edit Profile & Status")
            }

            // Collapsible Edit Profile Card
            AnimatedVisibility(visible = showEditPanel) {
                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VibePresets.vibeMoods.forEach { mood ->
                                FilterChip(
                                    selected = selectedStatus == mood,
                                    onClick = { selectedStatus = mood },
                                    label = { Text(mood) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = bioText,
                            onValueChange = { if (it.length <= 200) bioText = it },
                            label = { Text("Bio") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = phoneText,
                            onValueChange = { if (it.length <= 40) phoneText = it },
                            label = { Text("Phone (optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                viewModel.updateProfile(selectedStatus, bioText, phoneText)
                                showEditPanel = false
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("save_profile_button")
                        ) {
                            Text("Save Changes", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            HorizontalDivider(color = SurfaceElevated)

            // 3-Tab Grid Switcher (Reels | Stories | Saved)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = gridTab == 0,
                    onClick = { gridTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 3)
                ) { Text("Reels") }
                SegmentedButton(
                    selected = gridTab == 1,
                    onClick = { gridTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 3)
                ) { Text("Stories") }
                SegmentedButton(
                    selected = gridTab == 2,
                    onClick = { gridTab = 2 },
                    shape = SegmentedButtonDefaults.itemShape(2, 3)
                ) { Text("Saved") }
            }

            when (gridTab) {
                0 -> ProfileReelGrid(reels = myReels, onOpenReel = onOpenReels)
                1 -> {
                    if (myStories.isEmpty()) {
                        Text(
                            text = "No stories yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    } else {
                        myStories.chunked(3).forEach { rowStories ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                rowStories.forEach { story ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.78f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { viewModel.openStory(story) }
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
                                                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)))
                                                )
                                        )
                                        Text(
                                            text = "${story.viewCount} views",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                                        )
                                    }
                                }
                                repeat(3 - rowStories.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
                else -> ProfileReelGrid(reels = savedReels, onOpenReel = onOpenReels)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ProfileStat(count: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProfileReelGrid(
    reels: List<Reel>,
    onOpenReel: () -> Unit
) {
    if (reels.isEmpty()) {
        Text(
            text = "No videos here yet.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 24.dp)
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            reels.chunked(3).forEach { rowReels ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    rowReels.forEach { reel ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.78f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenReel)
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
                                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)))
                                    )
                            )
                            if (!reel.videoUrl.isNullOrBlank()) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = "Video",
                                    tint = Color.White,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(16.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = reel.likeCount.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    repeat(3 - rowReels.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
