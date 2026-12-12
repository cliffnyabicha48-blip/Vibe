package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CallSession
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.MediaEncoder
import com.example.data.PublicProfile
import com.example.data.UiState
import com.example.data.VibePresets
import com.example.ui.VibeViewModel
import com.example.ui.components.AnimatedSpectrumBars
import com.example.ui.components.AvatarBadge
import com.example.ui.components.PulseAuraRing
import com.example.ui.components.rememberDecodedBase64Bitmap
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ConnectScreen(
    viewModel: VibeViewModel
) {
    val context = LocalContext.current
    val profilesState by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val chatsState by viewModel.chats.collectAsStateWithLifecycle()
    val callsState by viewModel.calls.collectAsStateWithLifecycle()
    val activeChatId by viewModel.activeChatId.collectAsStateWithLifecycle()

    val profiles = (profilesState as? UiState.Success)?.data.orEmpty()
    val chats = (chatsState as? UiState.Success)?.data.orEmpty()
    val calls = (callsState as? UiState.Success)?.data.orEmpty()

    val activeChat = chats.firstOrNull { it.id == activeChatId }
    if (activeChat != null) {
        ChatThreadView(
            chat = activeChat,
            profiles = profiles,
            viewModel = viewModel,
            onBack = { viewModel.closeChat() }
        )
        return
    }

    var tabIndex by remember { mutableIntStateOf(0) }
    var dialNumber by remember { mutableStateOf("") }
    var showDialPad by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(top = 12.dp)
    ) {
        // Header + Quick External Phone/SMS Dialer Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Connect",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White
                )
                Text(
                    text = "Real-time text, media & live calls",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyanSecondary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = SurfaceElevated,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable { showDialPad = !showDialPad }
                        .testTag("toggle_dialpad_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Dialpad, contentDescription = "Phone & SMS dialer", tint = AmberTertiary)
                    }
                }
                Surface(
                    color = CoralPrimary,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable { viewModel.startInAppCall(null, "AUDIO") }
                        .testTag("voice_booth_call_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Call, contentDescription = "Start Voice Booth call", tint = Color.White)
                    }
                }
            }
        }

        if (showDialPad) {
            Surface(
                color = SurfaceCard,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, AmberTertiary.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Phone & SMS Handoff",
                        style = MaterialTheme.typography.labelLarge,
                        color = AmberTertiary
                    )
                    OutlinedTextField(
                        value = dialNumber,
                        onValueChange = { dialNumber = it },
                        placeholder = { Text("Enter phone number...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${dialNumber.trim()}"))
                                context.startActivity(intent)
                            },
                            enabled = dialNumber.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldOnline),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Call")
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${dialNumber.trim()}"))
                                context.startActivity(intent)
                            },
                            enabled = dialNumber.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SMS")
                        }
                    }
                }
            }
        }

        // Incoming / Active Call Alert Banner
        val activeRing = calls.firstOrNull {
            (it.status == "RINGING" || it.status == "CONNECTED") && it.calleeId == viewModel.currentUserId
        }
        if (activeRing != null) {
            Surface(
                color = EmeraldOnline.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, EmeraldOnline),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeRing.status == "RINGING") "Incoming ${activeRing.callType} Call" else "Ongoing Call",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldOnline
                        )
                        Text(
                            text = activeRing.callerName,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (activeRing.status == "RINGING") {
                            Button(
                                onClick = { viewModel.answerCall(activeRing.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldOnline)
                            ) { Text("Answer") }
                            OutlinedButton(onClick = { viewModel.declineCall(activeRing.id) }) {
                                Text("Decline")
                            }
                        } else {
                            Button(
                                onClick = { viewModel.openCallRoom(activeRing.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldOnline)
                            ) { Text("Return") }
                        }
                    }
                }
            }
        }

        // Creator Mood Radar
        Text(
            text = "Creator Mood Radar",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item(key = "self_notes") {
                RadarCreatorCard(
                    name = "Vibe Notes",
                    vibeStatus = "📝 Personal Studio",
                    photoUrl = null,
                    online = true,
                    onText = { viewModel.openChatWithPeer(null) },
                    onCall = { viewModel.startInAppCall(null, "AUDIO") },
                    onWave = { viewModel.openChatWithPeer(null) }
                )
            }
            items(profiles.filter { it.userId != viewModel.currentUserId }, key = { it.userId }) { peer ->
                RadarCreatorCard(
                    name = peer.displayName,
                    vibeStatus = peer.vibeStatus,
                    photoUrl = peer.photoUrl,
                    online = peer.online,
                    onText = { viewModel.openChatWithPeer(peer) },
                    onCall = { viewModel.startInAppCall(peer, "AUDIO") },
                    onWave = { viewModel.sendWaveToPeer(peer) {} }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        ) {
            SegmentedButton(
                selected = tabIndex == 0,
                onClick = { tabIndex = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
            ) {
                Text("Messages (${chats.size})")
            }
            SegmentedButton(
                selected = tabIndex == 1,
                onClick = { tabIndex = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ) {
                Text("Calls (${calls.size})")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (tabIndex == 0) {
            when (chatsState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CoralPrimary)
                }
                is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text((chatsState as UiState.Error).message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    if (chats.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Forum, contentDescription = null, tint = CyanSecondary, modifier = Modifier.size(44.dp))
                                Text("No conversations yet", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Tap any creator above or open your Personal Vibe Notes to start texting and sharing media in real time.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { viewModel.openChatWithPeer(null) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary),
                                    modifier = Modifier.testTag("start_notes_chat_button")
                                ) {
                                    Text("Open Vibe Notes Chat")
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(chats, key = { it.id }) { chat ->
                                val title = resolveChatTitle(chat, viewModel.currentUserId)
                                val isTyping = !chat.typingUserId.isNullOrBlank() && chat.typingUserId != viewModel.currentUserId
                                Surface(
                                    color = SurfaceCard,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { viewModel.openChatById(chat.id) }
                                        .testTag("chat_row_${chat.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        AvatarBadge(name = title, photoUrl = null, size = 48.dp, online = true)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = MediaEncoder.formatRelativeTime(chat.updatedAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = if (isTyping) "Typing..." else chat.lastMessageText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isTyping) CyanSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(calls, key = { it.id }) { call ->
                    val peerName = if (call.callerId == viewModel.currentUserId) call.calleeName else call.callerName
                    Surface(
                        color = SurfaceCard,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = SurfaceElevated,
                                    shape = CircleShape,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (call.callType == "VIDEO") Icons.Rounded.Videocam else Icons.Rounded.Call,
                                            contentDescription = null,
                                            tint = if (call.status == "DECLINED") MaterialTheme.colorScheme.error else EmeraldOnline
                                        )
                                    }
                                }
                                Column {
                                    Text(peerName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${call.callType} • ${call.status} • ${MediaEncoder.formatDuration(call.durationSeconds)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (call.status == "RINGING" || call.status == "CONNECTED") {
                                Button(onClick = { viewModel.openCallRoom(call.id) }) {
                                    Text("Join")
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
private fun RadarCreatorCard(
    name: String,
    vibeStatus: String,
    photoUrl: String?,
    online: Boolean,
    onText: () -> Unit,
    onCall: () -> Unit,
    onWave: () -> Unit
) {
    Surface(
        color = SurfaceCard,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, SurfaceElevated),
        modifier = Modifier.width(168.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AvatarBadge(name = name, photoUrl = photoUrl, size = 38.dp, online = online)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = vibeStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = SurfaceElevated,
                    shape = CircleShape,
                    modifier = Modifier.size(36.dp).clickable(onClick = onText)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Forum, contentDescription = "Text $name", tint = CyanSecondary, modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    color = SurfaceElevated,
                    shape = CircleShape,
                    modifier = Modifier.size(36.dp).clickable(onClick = onCall)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Call, contentDescription = "Call $name", tint = EmeraldOnline, modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    color = CoralPrimary.copy(alpha = 0.2f),
                    shape = CircleShape,
                    modifier = Modifier.size(36.dp).clickable(onClick = onWave)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.WavingHand, contentDescription = "Wave $name", tint = CoralPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatThreadView(
    chat: ChatThread,
    profiles: List<PublicProfile>,
    viewModel: VibeViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val messagesState by viewModel.activeMessages.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var messageText by remember { mutableStateOf("") }
    var reactTargetId by remember { mutableStateOf<String?>(null) }

    val peerId = chat.participantUids.firstOrNull { it != viewModel.currentUserId }
    val peerProfile = profiles.firstOrNull { it.userId == peerId }
    val title = resolveChatTitle(chat, viewModel.currentUserId)
    val isPeerTyping = !chat.typingUserId.isNullOrBlank() && chat.typingUserId != viewModel.currentUserId

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val base64 = MediaEncoder.encodeUriToBase64(context, uri)
                if (base64 != null) {
                    viewModel.sendMessage(
                        chat = chat,
                        text = "Shared a photo",
                        messageType = "MEDIA",
                        mediaBase64 = base64
                    )
                }
            }
        }
    }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .imePadding()
    ) {
        // Chat Header with Audio & Video Call Buttons
        Surface(
            color = SurfaceCard,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    AvatarBadge(
                        name = title,
                        photoUrl = peerProfile?.photoUrl,
                        size = 40.dp,
                        online = peerProfile?.online ?: true
                    )
                    Column {
                        Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = if (isPeerTyping) "typing..." else (peerProfile?.vibeStatus ?: "Live real-time thread"),
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanSecondary
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = { viewModel.startInAppCall(peerProfile, "AUDIO") },
                        modifier = Modifier.testTag("chat_audio_call_button")
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = "Voice call", tint = EmeraldOnline)
                    }
                    IconButton(
                        onClick = { viewModel.startInAppCall(peerProfile, "VIDEO") },
                        modifier = Modifier.testTag("chat_video_call_button")
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = "Video call", tint = CoralPrimary)
                    }
                }
            }
        }

        // Messages List
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(messages, key = { it.id }) { msg ->
                    val isMine = msg.senderId == viewModel.currentUserId
                    val decodedImage = rememberDecodedBase64Bitmap(msg.mediaBase64)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                    ) {
                        Surface(
                            color = if (isMine) CoralPrimary else SurfaceElevated,
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = if (isMine) 18.dp else 4.dp,
                                bottomEnd = if (isMine) 4.dp else 18.dp
                            ),
                            modifier = Modifier
                                .widthIn(max = 290.dp)
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = { reactTargetId = msg.id }
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!msg.attachmentTitle.isNullOrBlank()) {
                                    Surface(
                                        color = ObsidianBg.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = msg.attachmentTitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyanSecondary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (decodedImage != null) {
                                    Image(
                                        bitmap = decodedImage,
                                        contentDescription = "Shared chat photo",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = MediaEncoder.formatRelativeTime(msg.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                    if (!msg.reactionEmoji.isNullOrBlank()) {
                                        Text(text = msg.reactionEmoji, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }

                        if (reactTargetId == msg.id) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                VibePresets.quickReactions.forEach { emoji ->
                                    Surface(
                                        color = SurfaceCard,
                                        shape = CircleShape,
                                        modifier = Modifier.clickable {
                                            viewModel.reactToMessage(chat.id, msg.id, emoji)
                                            reactTargetId = null
                                        }
                                    ) {
                                        Text(
                                            text = emoji,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Composer with Photo Picker + Message Input + Send
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceCard)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = SurfaceElevated,
                shape = CircleShape,
                modifier = Modifier
                    .size(46.dp)
                    .clickable {
                        mediaPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .testTag("chat_media_picker_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Share media", tint = CyanSecondary)
                }
            }

            OutlinedTextField(
                value = messageText,
                onValueChange = {
                    if (it.length <= 1000) {
                        messageText = it
                        viewModel.setTyping(chat.id, it.isNotBlank())
                    }
                },
                placeholder = { Text("Message...") },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanSecondary,
                    unfocusedBorderColor = SurfaceElevated
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input")
            )

            Surface(
                color = CoralPrimary,
                shape = CircleShape,
                modifier = Modifier
                    .size(46.dp)
                    .testTag("chat_send_button")
                    .clickable(enabled = messageText.isNotBlank()) {
                        val clean = messageText.trim()
                        if (clean.isNotEmpty()) {
                            viewModel.sendMessage(chat, clean)
                            messageText = ""
                        }
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun CallRoomOverlay(
    call: CallSession,
    currentUserId: String,
    onToggleMute: () -> Unit,
    onToggleCamera: () -> Unit,
    onSendPulse: (String) -> Unit,
    onEndCall: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val peerName = if (call.callerId == currentUserId) call.calleeName else call.callerName
    var elapsedSec by remember(call.id) { mutableLongStateOf(call.durationSeconds) }

    LaunchedEffect(call.id, call.status) {
        if (call.status == "CONNECTED") {
            while (true) {
                delay(1000L)
                elapsedSec += 1L
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF10182B), ObsidianBg, Color(0xFF1E0B1A))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = SurfaceElevated,
                    shape = CircleShape
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = EmeraldOnline, modifier = Modifier.size(16.dp))
                        Text(
                            text = "VIBE LIVE ${call.callType} ROOM",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldOnline
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(peerName, style = MaterialTheme.typography.headlineLarge, color = Color.White)
                Text(
                    text = when (call.status) {
                        "RINGING" -> "Ringing..."
                        "CONNECTED" -> "Connected • ${MediaEncoder.formatDuration(elapsedSec)}"
                        else -> call.status
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = CyanSecondary
                )
            }

            // Center pulsing avatar aura + live emoji pulse
            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center
            ) {
                PulseAuraRing(
                    active = call.status == "RINGING" || (call.status == "CONNECTED" && !call.muted),
                    color = if (call.status == "CONNECTED") EmeraldOnline else CoralPrimary,
                    modifier = Modifier.fillMaxSize()
                )
                AvatarBadge(
                    name = peerName,
                    photoUrl = null,
                    size = 128.dp,
                    hasStoryRing = true
                )
                if (!call.livePulseEmoji.isNullOrBlank()) {
                    Surface(
                        color = ObsidianBg.copy(alpha = 0.8f),
                        shape = CircleShape,
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Text(
                            text = call.livePulseEmoji,
                            style = MaterialTheme.typography.headlineLarge,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                AnimatedSpectrumBars(
                    active = call.status == "CONNECTED" && !call.muted,
                    barColor = EmeraldOnline
                )

                // Live In-Call Emoji Pulse Bar (unique creative touch!)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    VibePresets.quickReactions.forEach { emoji ->
                        Surface(
                            color = SurfaceElevated,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(46.dp)
                                .clickable { onSendPulse(emoji) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }

                // Call Controls
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (call.muted) CoralPrimary else SurfaceElevated,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(58.dp)
                            .clickable(onClick = onToggleMute)
                            .testTag("call_mute_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (call.muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                contentDescription = "Toggle mute",
                                tint = Color.White
                            )
                        }
                    }

                    Surface(
                        color = Color(0xFFEF4444),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(68.dp)
                            .clickable { onEndCall(elapsedSec) }
                            .testTag("call_end_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = "End call",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Surface(
                        color = if (call.cameraEnabled) CyanSecondary else SurfaceElevated,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(58.dp)
                            .clickable(onClick = onToggleCamera)
                            .testTag("call_camera_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (call.cameraEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                                contentDescription = "Toggle camera",
                                tint = if (call.cameraEnabled) ObsidianBg else Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun resolveChatTitle(chat: ChatThread, currentUserId: String): String {
    val otherEntry = chat.participantNames.entries.firstOrNull { it.key != currentUserId }
    return otherEntry?.value
        ?: chat.participantNames[currentUserId]
        ?: "Vibe Chat"
}
