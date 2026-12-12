package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String? = null,
    val phone: String? = null,
    val savedReelIds: List<String> = emptyList(),
    val streakCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReelSignal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reelId: String = "",
    val authorId: String = "",
    val tags: List<String> = emptyList(),
    val soundtrackMood: String = "",
    val watchTimeMs: Long = 0L,
    val liked: Boolean = false,
    val commented: Boolean = false,
    val completedLoopCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class RecommendedReel(
    val reel: Reel,
    val score: Double,
    val reason: String,
    val matchPercent: Int,
    val userWatchMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val photoUrl: String? = null,
    val bio: String? = null,
    val vibeStatus: String = "🎧 In the Zone",
    val online: Boolean = true,
    val discoverable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Story(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorPhotoUrl: String? = null,
    val caption: String = "",
    val mediaBase64: String? = null,
    val backdropKey: String = "sunset",
    val vibeTag: String = "🔥 Hyped",
    val pollQuestion: String? = null,
    val pollOptionA: String? = null,
    val pollOptionB: String? = null,
    val pollVotesA: Long = 0L,
    val pollVotesB: Long = 0L,
    val reactionCount: Long = 0L,
    val viewCount: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoryInteraction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storyId: String = "",
    val authorId: String = "",
    val reactionEmoji: String? = null,
    val pollChoice: String? = null,
    val viewed: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Reel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorPhotoUrl: String? = null,
    val title: String = "",
    val caption: String = "",
    val videoUrl: String? = null,
    val mediaBase64: String? = null,
    val backdropKey: String = "synth",
    val soundtrackMood: String = "Midnight Synth • 118 BPM",
    val tags: List<String> = emptyList(),
    val likeCount: Long = 0L,
    val commentCount: Long = 0L,
    val shareCount: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReelComment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reelId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorPhotoUrl: String? = null,
    val text: String = "",
    val replyToName: String? = null,
    val likeCount: Long = 0L,
    val pinned: Boolean = false,
    val reelVisibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReelLike(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reelId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    val typingUserId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val participantUids: List<String> = emptyList(),
    val text: String = "",
    val messageType: String = "TEXT",
    val attachmentTitle: String? = null,
    val mediaBase64: String? = null,
    val reactionEmoji: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallSession(
    @DocumentId val id: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val calleeId: String = "",
    val calleeName: String = "",
    val participantUids: List<String> = emptyList(),
    val callType: String = "AUDIO",
    val status: String = "RINGING",
    val durationSeconds: Long = 0L,
    val muted: Boolean = false,
    val cameraEnabled: Boolean = false,
    val livePulseEmoji: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object VibePresets {
    val backdrops = listOf(
        "sunset" to "Twilight Roof",
        "synth" to "Prism Synth",
        "coastal" to "Biolume Coast",
        "neon_coral" to "Coral Pulse",
        "electric_cyan" to "Cyan Orbit"
    )

    val vibeMoods = listOf(
        "🎧 In the Zone",
        "🔥 Hyped",
        "☕ Coffee Run",
        "🎬 Filming",
        "🌙 Late Night",
        "✈️ Exploring"
    )

    val soundtracks = listOf(
        "Midnight Synth • 118 BPM",
        "Lo-Fi Rain • 84 BPM",
        "Neon Pulse • 126 BPM",
        "Acoustic Dawn • 96 BPM",
        "Velvet Bass • 110 BPM"
    )

    val quickReactions = listOf("❤️", "🔥", "😂", "🤯", "👏")
}
