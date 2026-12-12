package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CallSession
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.PublicProfile
import com.example.data.RecommendedReel
import com.example.data.Reel
import com.example.data.ReelComment
import com.example.data.ReelRecommendationEngine
import com.example.data.ReelSignal
import com.example.data.Story
import com.example.data.StoryInteraction
import com.example.data.UiState
import com.example.data.UserAccount
import com.example.data.VibeRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class VibeViewModel(
    private val repository: VibeRepository,
    val currentUserId: String
) : ViewModel() {

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents = _toastEvents.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _selectedStoryId = MutableStateFlow<String?>(null)
    val selectedStoryId: StateFlow<String?> = _selectedStoryId.asStateFlow()

    private val _commentsReelId = MutableStateFlow<String?>(null)
    val commentsReelId: StateFlow<String?> = _commentsReelId.asStateFlow()

    private val _activeChatId = MutableStateFlow<String?>(null)
    val activeChatId: StateFlow<String?> = _activeChatId.asStateFlow()

    private val _activeCallId = MutableStateFlow<String?>(null)
    val activeCallId: StateFlow<String?> = _activeCallId.asStateFlow()

    init {
        viewModelScope.launch {
            Firebase.auth.currentUser?.let { user ->
                if (user.uid == currentUserId) {
                    repository.ensureSignedInProfiles(user)
                }
            }
        }
    }

    private fun <T> Flow<T>.toUiState(tag: String, errorFallback: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "$tag stream failed", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: errorFallback))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val myAccount: StateFlow<UiState<UserAccount?>> =
        repository.observeMyAccount(currentUserId)
            .toUiState("account", "Unable to load account")

    val publicProfiles: StateFlow<UiState<List<PublicProfile>>> =
        repository.observePublicProfiles()
            .toUiState("profiles", "Unable to load creator directory")

    val stories: StateFlow<UiState<List<Story>>> =
        repository.observeStories()
            .toUiState("stories", "Unable to load stories")

    val reels: StateFlow<UiState<List<Reel>>> =
        repository.observeReels()
            .toUiState("reels", "Unable to load reels")

    private val _feedMode = MutableStateFlow(ReelRecommendationEngine.FeedMode.FOR_YOU)
    val feedMode: StateFlow<ReelRecommendationEngine.FeedMode> = _feedMode.asStateFlow()

    val reelSignals: StateFlow<List<ReelSignal>> =
        repository.observeReelSignals(currentUserId)
            .catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
                ) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val recommendedReels: StateFlow<UiState<List<RecommendedReel>>> =
        combine(reels, reelSignals, _feedMode) { reelsState, signals, mode ->
            when (reelsState) {
                is UiState.Loading -> UiState.Loading
                is UiState.Error -> UiState.Error(reelsState.message)
                is UiState.Success -> UiState.Success(
                    ReelRecommendationEngine.rankReels(
                        reels = reelsState.data,
                        signals = signals,
                        currentUserId = currentUserId,
                        mode = mode
                    )
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val chats: StateFlow<UiState<List<ChatThread>>> =
        repository.observeChats(currentUserId)
            .toUiState("chats", "Unable to load chats")

    val calls: StateFlow<UiState<List<CallSession>>> =
        repository.observeCalls(currentUserId)
            .toUiState("calls", "Unable to load calls")

    val activeStoryInteraction: StateFlow<StoryInteraction?> =
        _selectedStoryId.flatMapLatest { storyId ->
            if (storyId.isNullOrBlank()) flowOf(null)
            else repository.observeStoryInteraction(storyId)
                .catch { error ->
                    if (error is CancellationException &&
                        generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
                    ) throw error
                    emit(null)
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val activeReelComments: StateFlow<UiState<List<ReelComment>>> =
        _commentsReelId.flatMapLatest { reelId ->
            if (reelId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repository.observeReelComments(reelId)
                .map<List<ReelComment>, UiState<List<ReelComment>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load comments"))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val activeMessages: StateFlow<UiState<List<ChatMessage>>> =
        _activeChatId.flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repository.observeMessages(chatId)
                .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load messages"))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    fun observeReelLiked(reelId: String): Flow<Boolean> =
        repository.observeReelLiked(reelId)
            .catch { error ->
                if (error is CancellationException &&
                    generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
                ) throw error
                emit(false)
            }

    // --- STORY ACTIONS ---

    fun openStory(story: Story) {
        _selectedStoryId.value = story.id
        viewModelScope.launch {
            repository.recordStoryView(story)
        }
    }

    fun closeStory() {
        _selectedStoryId.value = null
    }

    fun publishStory(
        caption: String,
        backdropKey: String,
        vibeTag: String,
        mediaBase64: String?,
        pollQuestion: String?,
        pollOptionA: String?,
        pollOptionB: String?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.publishStory(
                caption = caption,
                backdropKey = backdropKey,
                vibeTag = vibeTag,
                mediaBase64 = mediaBase64,
                pollQuestion = pollQuestion,
                pollOptionA = pollOptionA,
                pollOptionB = pollOptionB
            )
            _isBusy.value = false
            res.onSuccess {
                _toastEvents.tryEmit("Story published live!")
                onDone()
            }.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Couldn't publish story")
            }
        }
    }

    fun reactToStory(story: Story, emoji: String) {
        viewModelScope.launch {
            repository.reactToStory(story, emoji)
                .onSuccess { _toastEvents.tryEmit("Sent $emoji") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Reaction failed") }
        }
    }

    fun voteStoryPoll(story: Story, choice: String) {
        viewModelScope.launch {
            repository.voteStoryPoll(story, choice)
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Vote failed") }
        }
    }

    fun deleteStory(storyId: String) {
        viewModelScope.launch {
            repository.deleteStory(storyId)
                .onSuccess {
                    _selectedStoryId.value = null
                    _toastEvents.tryEmit("Story deleted")
                }
        }
    }

    fun replyToStoryInChat(story: Story, replyText: String, onChatOpened: (String) -> Unit) {
        viewModelScope.launch {
            val profiles = (publicProfiles.value as? UiState.Success)?.data.orEmpty()
            val peer = profiles.firstOrNull { it.userId == story.userId }
            val chatRes = repository.getOrCreateChat(peer)
            chatRes.onSuccess { chatId ->
                val participants = if (peer == null || peer.userId == currentUserId) {
                    listOf(currentUserId)
                } else {
                    listOf(currentUserId, peer.userId).sorted()
                }
                repository.sendMessage(
                    chatId = chatId,
                    participantUids = participants,
                    text = replyText,
                    messageType = "STORY_REPLY",
                    attachmentTitle = "Story: ${story.caption.take(40).ifBlank { story.vibeTag }}"
                ).onSuccess {
                    _selectedStoryId.value = null
                    _activeChatId.value = chatId
                    onChatOpened(chatId)
                    _toastEvents.tryEmit("Replied to ${story.authorName}'s story")
                }
            }
        }
    }

    // --- REEL & COMMENT ACTIONS ---

    fun publishReel(
        title: String,
        caption: String,
        backdropKey: String,
        soundtrackMood: String,
        tagsRaw: String,
        videoUrl: String?,
        mediaBase64: String?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val tags = tagsRaw.split(",", " ", "#")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .take(5)
            val res = repository.publishReel(
                title = title,
                caption = caption,
                backdropKey = backdropKey,
                soundtrackMood = soundtrackMood,
                tags = tags,
                videoUrl = videoUrl,
                mediaBase64 = mediaBase64
            )
            _isBusy.value = false
            res.onSuccess {
                _toastEvents.tryEmit("Reel is now live!")
                onDone()
            }.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Couldn't publish reel")
            }
        }
    }

    fun loadStarterShowcase() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.publishStarterShowcase()
            _isBusy.value = false
            res.onSuccess {
                _toastEvents.tryEmit("Starter Vibes added to your feed!")
            }.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Couldn't add starter showcase")
            }
        }
    }

    fun toggleReelLike(reel: Reel, currentlyLiked: Boolean) {
        viewModelScope.launch {
            repository.toggleReelLike(reel, currentlyLiked)
        }
    }

    fun setFeedMode(mode: ReelRecommendationEngine.FeedMode) {
        _feedMode.value = mode
    }

    fun recordReelWatchTime(reel: Reel, deltaMs: Long, completedLoop: Boolean = false) {
        viewModelScope.launch {
            repository.recordReelWatchTime(reel, deltaMs, completedLoop)
        }
    }

    fun toggleSaveReel(reelId: String) {
        val currentSaved = (myAccount.value as? UiState.Success)?.data?.savedReelIds.orEmpty()
        viewModelScope.launch {
            repository.toggleSaveReel(reelId, currentSaved)
                .onSuccess {
                    val saved = reelId !in currentSaved
                    _toastEvents.tryEmit(if (saved) "Saved to Profile" else "Removed from Saved")
                }
        }
    }

    fun openComments(reelId: String) {
        _commentsReelId.value = reelId
    }

    fun closeComments() {
        _commentsReelId.value = null
    }

    fun addComment(reel: Reel, text: String, replyToName: String? = null) {
        viewModelScope.launch {
            repository.addReelComment(reel, text, replyToName)
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Comment failed") }
        }
    }

    fun likeComment(reelId: String, commentId: String) {
        viewModelScope.launch {
            repository.likeReelComment(reelId, commentId)
        }
    }

    fun togglePinComment(reelId: String, comment: ReelComment) {
        viewModelScope.launch {
            repository.togglePinComment(reelId, comment)
        }
    }

    fun deleteComment(reel: Reel, commentId: String) {
        viewModelScope.launch {
            repository.deleteComment(reel, commentId)
        }
    }

    fun shareReelToPeer(reel: Reel, peer: PublicProfile?, onChatOpened: () -> Unit) {
        viewModelScope.launch {
            repository.shareReelToChat(reel, peer)
                .onSuccess { chatId ->
                    _activeChatId.value = chatId
                    _toastEvents.tryEmit("Sent in chat!")
                    onChatOpened()
                }
                .onFailure {
                    _toastEvents.tryEmit(it.localizedMessage ?: "Share failed")
                }
        }
    }

    fun downloadReelToDevice(context: android.content.Context, reel: Reel) {
        viewModelScope.launch {
            _toastEvents.tryEmit("Saving to device...")
            com.example.data.MediaEncoder.saveReelToDevice(
                context = context,
                title = reel.title,
                videoUrl = reel.videoUrl,
                mediaBase64 = reel.mediaBase64
            ).onSuccess { msg ->
                _toastEvents.tryEmit(msg)
            }.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Download failed")
            }
        }
    }

    fun showToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    // --- CHATS & MESSAGES ---

    fun openChatWithPeer(peer: PublicProfile?, onOpened: () -> Unit = {}) {
        viewModelScope.launch {
            repository.getOrCreateChat(peer)
                .onSuccess { chatId ->
                    _activeChatId.value = chatId
                    onOpened()
                }
                .onFailure {
                    _toastEvents.tryEmit(it.localizedMessage ?: "Unable to open chat")
                }
        }
    }

    fun openChatById(chatId: String) {
        _activeChatId.value = chatId
    }

    fun closeChat() {
        _activeChatId.value = null
    }

    fun sendMessage(
        chat: ChatThread,
        text: String,
        messageType: String = "TEXT",
        mediaBase64: String? = null
    ) {
        viewModelScope.launch {
            repository.sendMessage(
                chatId = chat.id,
                participantUids = chat.participantUids,
                text = text,
                messageType = messageType,
                mediaBase64 = mediaBase64
            ).onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Failed to send message")
            }
        }
    }

    fun sendWaveToPeer(peer: PublicProfile, onOpened: () -> Unit) {
        viewModelScope.launch {
            repository.getOrCreateChat(peer)
                .onSuccess { chatId ->
                    val participants = if (peer.userId == currentUserId) listOf(currentUserId)
                    else listOf(currentUserId, peer.userId).sorted()
                    repository.sendMessage(
                        chatId = chatId,
                        participantUids = participants,
                        text = "👋 Sent you a live Vibe Wave!",
                        messageType = "VIBE_AUDIO",
                        attachmentTitle = peer.vibeStatus
                    )
                    _activeChatId.value = chatId
                    onOpened()
                }
        }
    }

    fun reactToMessage(chatId: String, messageId: String, emoji: String) {
        viewModelScope.launch {
            repository.reactToMessage(chatId, messageId, emoji)
        }
    }

    fun setTyping(chatId: String, typing: Boolean) {
        viewModelScope.launch {
            repository.updateTypingStatus(chatId, typing)
        }
    }

    // --- CALLS ---

    fun startInAppCall(callee: PublicProfile?, callType: String) {
        viewModelScope.launch {
            repository.startCall(callee, callType)
                .onSuccess { callId ->
                    _activeCallId.value = callId
                    // If calling self Voice Studio, auto-connect after 1.5s for live testing
                    if (callee == null || callee.userId == currentUserId) {
                        delay(1500L)
                        repository.updateCall(callId, status = "CONNECTED")
                    }
                }
                .onFailure {
                    _toastEvents.tryEmit(it.localizedMessage ?: "Could not start call")
                }
        }
    }

    fun openCallRoom(callId: String) {
        _activeCallId.value = callId
    }

    fun answerCall(callId: String) {
        viewModelScope.launch {
            _activeCallId.value = callId
            repository.updateCall(callId, status = "CONNECTED")
        }
    }

    fun declineCall(callId: String) {
        viewModelScope.launch {
            repository.updateCall(callId, status = "DECLINED")
            if (_activeCallId.value == callId) _activeCallId.value = null
        }
    }

    fun toggleCallMute(call: CallSession) {
        viewModelScope.launch {
            repository.updateCall(call.id, muted = !call.muted)
        }
    }

    fun toggleCallCamera(call: CallSession) {
        viewModelScope.launch {
            repository.updateCall(call.id, cameraEnabled = !call.cameraEnabled)
        }
    }

    fun sendCallPulse(callId: String, emoji: String) {
        viewModelScope.launch {
            repository.updateCall(callId, livePulseEmoji = emoji)
        }
    }

    fun endCall(call: CallSession, elapsedSeconds: Long) {
        viewModelScope.launch {
            repository.updateCall(
                callId = call.id,
                status = "ENDED",
                durationSeconds = elapsedSeconds
            )
            _activeCallId.value = null
            _toastEvents.tryEmit("Call ended (${com.example.data.MediaEncoder.formatDuration(elapsedSeconds)})")
        }
    }

    fun dismissCallOverlay() {
        _activeCallId.value = null
    }

    // --- PROFILE ---

    fun updateProfile(vibeStatus: String, bio: String, phone: String?) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateProfileDetails(vibeStatus, bio, phone)
            _isBusy.value = false
            res.onSuccess {
                _toastEvents.tryEmit("Profile updated!")
            }.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Update failed")
            }
        }
    }

    private companion object {
        const val TAG = "VibeVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
