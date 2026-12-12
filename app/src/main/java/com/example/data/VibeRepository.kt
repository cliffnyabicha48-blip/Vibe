package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class VibeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun currentDisplayName(): String {
        val user = auth.currentUser
        return user?.displayName?.takeIf { it.isNotBlank() }?.take(60)
            ?: user?.email?.substringBefore("@")?.take(60)
            ?: "Vibe Creator"
    }

    private fun currentHandle(): String {
        val raw = (auth.currentUser?.email?.substringBefore("@")
            ?: currentDisplayName().lowercase().replace(Regex("[^a-z0-9_]"), ""))
            .take(24)
            .ifBlank { "creator" }
        return "@$raw"
    }

    private fun <T> Flow<T>.handleStreamErrors(op: OperationType, path: String, expectedUid: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    // --- PROFILE & ACCOUNT ---

    suspend fun ensureSignedInProfiles(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        try {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val accountPayload = mapOf(
                    "userId" to uid,
                    "email" to user.email?.take(200),
                    "streakCount" to 1L,
                    "savedReelIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(accountPayload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
        }

        return try {
            val pubRef = db.collection("public_profiles").document(uid)
            val pubSnap = pubRef.get().await()
            val name = user.displayName?.trim()?.takeIf { it.isNotBlank() }?.take(60)
                ?: user.email?.substringBefore("@")?.trim()?.takeIf { it.isNotBlank() }?.take(60)
                ?: "Vibe Creator"
            val handleBase = (user.email?.substringBefore("@")
                ?: name.lowercase().replace(Regex("[^a-z0-9_]"), ""))
                .take(24)
                .ifBlank { "creator" }
            val handle = "@$handleBase"
            val photoUrl = user.photoUrl?.toString()?.take(500)?.takeIf { it.isNotBlank() }

            if (!pubSnap.exists()) {
                val pubPayload = mapOf(
                    "userId" to uid,
                    "displayName" to name,
                    "handle" to handle,
                    "photoUrl" to photoUrl,
                    "bio" to "Sharing stories, reels & live vibes",
                    "vibeStatus" to "🎧 In the Zone",
                    "online" to true,
                    "discoverable" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                pubRef.set(pubPayload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "online" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (photoUrl != null) updates["photoUrl"] = photoUrl
                pubRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "public_profiles/$uid")
            Result.failure(e)
        }
    }

    fun observeMyAccount(userId: String): Flow<UserAccount?> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.GET, "users/$uid", uid)
        )
    }

    fun observePublicProfiles(): Flow<List<PublicProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("public_profiles")
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamErrors(OperationType.LIST, "public_profiles", uid)
        )
    }

    suspend fun updateProfileDetails(vibeStatus: String, bio: String, phone: String?): Result<Unit> {
        return try {
            val uid = requireUserId()
            val cleanStatus = vibeStatus.trim().ifBlank { "🎧 In the Zone" }.take(50)
            val cleanBio = bio.trim().take(200)
            db.collection("public_profiles").document(uid).update(
                mapOf(
                    "vibeStatus" to cleanStatus,
                    "bio" to cleanBio,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val cleanPhone = phone?.trim()?.take(40)?.takeIf { it.isNotBlank() }
            if (cleanPhone != null) {
                db.collection("users").document(uid).update(
                    mapOf(
                        "phone" to cleanPhone,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "public_profiles")
            Result.failure(e)
        }
    }

    // --- STORIES ---

    fun observeStories(): Flow<List<Story>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("stories")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Story::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, "stories", uid)
        )
    }

    fun observeStoryInteraction(storyId: String): Flow<StoryInteraction?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("stories").document(storyId)
                .collection("interactions").document(uid)
                .snapshots()
                .map { it.toObject(StoryInteraction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.GET, "stories/$storyId/interactions/$uid", uid)
        )
    }

    suspend fun publishStory(
        caption: String,
        backdropKey: String,
        vibeTag: String,
        mediaBase64: String?,
        pollQuestion: String?,
        pollOptionA: String?,
        pollOptionB: String?
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val docRef = db.collection("stories").document()
            val cleanQuestion = pollQuestion?.trim()?.take(120)?.takeIf { it.isNotBlank() }
            val cleanOptA = pollOptionA?.trim()?.take(60)?.takeIf { it.isNotBlank() }
            val cleanOptB = pollOptionB?.trim()?.take(60)?.takeIf { it.isNotBlank() }
            val hasValidPoll = cleanQuestion != null && cleanOptA != null && cleanOptB != null

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "authorName" to currentDisplayName(),
                "authorHandle" to currentHandle(),
                "caption" to caption.trim().take(280),
                "backdropKey" to backdropKey.take(40).ifBlank { "sunset" },
                "vibeTag" to vibeTag.trim().take(50),
                "pollVotesA" to 0L,
                "pollVotesB" to 0L,
                "reactionCount" to 0L,
                "viewCount" to 0L,
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            auth.currentUser?.photoUrl?.toString()?.take(500)?.let { payload["authorPhotoUrl"] = it }
            mediaBase64?.takeIf { it.length <= 250_000 }?.let { payload["mediaBase64"] = it }
            if (hasValidPoll) {
                payload["pollQuestion"] = cleanQuestion
                payload["pollOptionA"] = cleanOptA
                payload["pollOptionB"] = cleanOptB
            }

            docRef.set(payload).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "streakCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "stories")
            Result.failure(e)
        }
    }

    suspend fun recordStoryView(story: Story): Result<Unit> {
        return try {
            val uid = requireUserId()
            val interRef = db.collection("stories").document(story.id)
                .collection("interactions").document(uid)
            val snap = interRef.get().await()
            if (!snap.exists()) {
                interRef.set(
                    mapOf(
                        "userId" to uid,
                        "storyId" to story.id,
                        "authorId" to story.userId,
                        "viewed" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("stories").document(story.id).update(
                    mapOf(
                        "viewCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "stories/${story.id}")
            Result.failure(e)
        }
    }

    suspend fun reactToStory(story: Story, emoji: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val interRef = db.collection("stories").document(story.id)
                .collection("interactions").document(uid)
            val snap = interRef.get().await()
            if (!snap.exists()) {
                interRef.set(
                    mapOf(
                        "userId" to uid,
                        "storyId" to story.id,
                        "authorId" to story.userId,
                        "reactionEmoji" to emoji.take(16),
                        "viewed" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                interRef.update(
                    mapOf(
                        "reactionEmoji" to emoji.take(16),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            db.collection("stories").document(story.id).update(
                mapOf(
                    "reactionCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "stories/${story.id}")
            Result.failure(e)
        }
    }

    suspend fun voteStoryPoll(story: Story, choice: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(choice == "A" || choice == "B")
            val interRef = db.collection("stories").document(story.id)
                .collection("interactions").document(uid)
            val snap = interRef.get().await()
            val existingChoice = snap.getString("pollChoice")
            if (existingChoice != null) return Result.success(Unit)

            if (!snap.exists()) {
                interRef.set(
                    mapOf(
                        "userId" to uid,
                        "storyId" to story.id,
                        "authorId" to story.userId,
                        "pollChoice" to choice,
                        "viewed" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                interRef.update(
                    mapOf(
                        "pollChoice" to choice,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val field = if (choice == "A") "pollVotesA" else "pollVotesB"
            db.collection("stories").document(story.id).update(
                mapOf(
                    field to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "stories/${story.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteStory(storyId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("stories").document(storyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "stories/$storyId")
            Result.failure(e)
        }
    }

    // --- REELS, RECOMMENDATION SIGNALS & REAL-TIME COMMENTS ---

    fun observeReelSignals(userId: String): Flow<List<ReelSignal>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("users").document(uid).collection("reel_signals")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReelSignal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamErrors(OperationType.LIST, "users/$uid/reel_signals", uid)
        )
    }

    suspend fun recordReelWatchTime(reel: Reel, deltaMs: Long, completedLoop: Boolean): Result<Unit> {
        if (deltaMs <= 0L && !completedLoop) return Result.success(Unit)
        return try {
            val uid = requireUserId()
            val sigRef = db.collection("users").document(uid)
                .collection("reel_signals").document(reel.id)
            val snap = sigRef.get().await()
            val boundedDelta = deltaMs.coerceIn(0L, 120_000L)
            if (!snap.exists()) {
                sigRef.set(
                    mapOf(
                        "userId" to uid,
                        "reelId" to reel.id,
                        "authorId" to reel.userId,
                        "tags" to reel.tags.take(5),
                        "soundtrackMood" to reel.soundtrackMood.take(60),
                        "watchTimeMs" to boundedDelta,
                        "liked" to false,
                        "commented" to false,
                        "completedLoopCount" to if (completedLoop) 1L else 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "watchTimeMs" to FieldValue.increment(boundedDelta),
                    "tags" to reel.tags.take(5),
                    "soundtrackMood" to reel.soundtrackMood.take(60),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (completedLoop) {
                    updates["completedLoopCount"] = FieldValue.increment(1L)
                }
                sigRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/reel_signals/${reel.id}")
            Result.failure(e)
        }
    }

    private suspend fun updateReelSignalFlag(reel: Reel, liked: Boolean? = null, commented: Boolean? = null) {
        val uid = auth.currentUser?.uid ?: return
        try {
            val sigRef = db.collection("users").document(uid)
                .collection("reel_signals").document(reel.id)
            val snap = sigRef.get().await()
            if (!snap.exists()) {
                sigRef.set(
                    mapOf(
                        "userId" to uid,
                        "reelId" to reel.id,
                        "authorId" to reel.userId,
                        "tags" to reel.tags.take(5),
                        "soundtrackMood" to reel.soundtrackMood.take(60),
                        "watchTimeMs" to 0L,
                        "liked" to (liked ?: false),
                        "commented" to (commented ?: false),
                        "completedLoopCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                liked?.let { updates["liked"] = it }
                commented?.let { updates["commented"] = it }
                sigRef.update(updates).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    fun observeReels(): Flow<List<Reel>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("reels")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Reel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, "reels", uid)
        )
    }

    suspend fun publishReel(
        title: String,
        caption: String,
        backdropKey: String,
        soundtrackMood: String,
        tags: List<String>,
        videoUrl: String?,
        mediaBase64: String?
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotBlank()) { "Reel title cannot be blank." }
            val docRef = db.collection("reels").document()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "authorName" to currentDisplayName(),
                "authorHandle" to currentHandle(),
                "title" to cleanTitle,
                "caption" to caption.trim().take(300),
                "backdropKey" to backdropKey.take(40).ifBlank { "synth" },
                "soundtrackMood" to soundtrackMood.take(60).ifBlank { "Midnight Synth • 118 BPM" },
                "tags" to tags.map { it.trim().take(24) }.filter { it.isNotBlank() }.take(5),
                "likeCount" to 0L,
                "commentCount" to 0L,
                "shareCount" to 0L,
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            auth.currentUser?.photoUrl?.toString()?.take(500)?.let { payload["authorPhotoUrl"] = it }
            videoUrl?.trim()?.take(500)
                ?.takeIf { it.startsWith("https://") || it.startsWith("file://") }
                ?.let { payload["videoUrl"] = it }
            mediaBase64?.takeIf { it.length <= 250_000 }?.let { payload["mediaBase64"] = it }

            docRef.set(payload).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "streakCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reels")
            Result.failure(e)
        }
    }

    suspend fun publishStarterShowcase(): Result<Unit> {
        return try {
            publishReel(
                title = "Rooftop Flames & Night Drive",
                caption = "Real street-level footage with full audio. Double-tap to heart or drop a live comment!",
                backdropKey = "sunset",
                soundtrackMood = "Midnight Synth • 118 BPM",
                tags = listOf("street", "night", "live"),
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
                mediaBase64 = null
            ).getOrThrow()
            publishReel(
                title = "Weekend Escape Highlights",
                caption = "Captured on the move. Watch full screen in Reels or share straight to chat!",
                backdropKey = "coastal",
                soundtrackMood = "Lo-Fi Rain • 84 BPM",
                tags = listOf("travel", "escape", "chill"),
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
                mediaBase64 = null
            ).getOrThrow()
            publishReel(
                title = "Golden Hour Crowd Energy",
                caption = "Pure vibes and crisp real motion. Remix or comment in real time!",
                backdropKey = "neon_coral",
                soundtrackMood = "Neon Pulse • 126 BPM",
                tags = listOf("vibes", "music", "fun"),
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoy.mp4",
                mediaBase64 = null
            ).getOrThrow()
            publishStory(
                caption = "Live check-in — what should we film next?",
                backdropKey = "sunset",
                vibeTag = "🎬 Filming",
                mediaBase64 = null,
                pollQuestion = "Next Video Drop?",
                pollOptionA = "Night City",
                pollOptionB = "Beach Sunset"
            ).getOrThrow()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeReelLiked(reelId: String): Flow<Boolean> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("reels").document(reelId)
                .collection("likes").document(uid)
                .snapshots()
                .map { it.exists() }
                .handleStreamErrors(OperationType.GET, "reels/$reelId/likes/$uid", uid)
        )
    }

    suspend fun toggleReelLike(reel: Reel, currentlyLiked: Boolean): Result<Unit> {
        return try {
            val uid = requireUserId()
            val likeRef = db.collection("reels").document(reel.id).collection("likes").document(uid)
            val reelRef = db.collection("reels").document(reel.id)
            if (currentlyLiked) {
                likeRef.delete().await()
                val delta = if (reel.likeCount > 0L) -1L else 0L
                if (delta != 0L) {
                    reelRef.update(
                        mapOf(
                            "likeCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                likeRef.set(
                    mapOf(
                        "userId" to uid,
                        "reelId" to reel.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                reelRef.update(
                    mapOf(
                        "likeCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            updateReelSignalFlag(reel, liked = !currentlyLiked)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reels/${reel.id}")
            Result.failure(e)
        }
    }

    suspend fun toggleSaveReel(reelId: String, currentSaved: List<String>): Result<Unit> {
        return try {
            val uid = requireUserId()
            val updated = if (reelId in currentSaved) {
                currentSaved - reelId
            } else {
                (currentSaved + reelId).takeLast(100)
            }
            db.collection("users").document(uid).update(
                mapOf(
                    "savedReelIds" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users")
            Result.failure(e)
        }
    }

    fun observeReelComments(reelId: String): Flow<List<ReelComment>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("reels").document(reelId).collection("comments")
                .whereEqualTo("reelVisibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReelComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<ReelComment> { it.pinned }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .handleStreamErrors(OperationType.LIST, "reels/$reelId/comments", uid)
        )
    }

    suspend fun addReelComment(reel: Reel, text: String, replyToName: String? = null): Result<Unit> {
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(400)
            require(cleanText.isNotBlank()) { "Comment cannot be blank." }
            val commentRef = db.collection("reels").document(reel.id).collection("comments").document()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "reelId" to reel.id,
                "authorName" to currentDisplayName(),
                "authorHandle" to currentHandle(),
                "text" to cleanText,
                "likeCount" to 0L,
                "pinned" to false,
                "reelVisibility" to reel.visibility,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            auth.currentUser?.photoUrl?.toString()?.take(500)?.let { payload["authorPhotoUrl"] = it }
            replyToName?.trim()?.take(60)?.takeIf { it.isNotBlank() }?.let { payload["replyToName"] = it }

            commentRef.set(payload).await()
            db.collection("reels").document(reel.id).update(
                mapOf(
                    "commentCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            updateReelSignalFlag(reel, commented = true)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reels/${reel.id}/comments")
            Result.failure(e)
        }
    }

    suspend fun likeReelComment(reelId: String, commentId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("reels").document(reelId).collection("comments").document(commentId)
                .update(
                    mapOf(
                        "likeCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reels/$reelId/comments/$commentId")
            Result.failure(e)
        }
    }

    suspend fun togglePinComment(reelId: String, comment: ReelComment): Result<Unit> {
        return try {
            requireUserId()
            db.collection("reels").document(reelId).collection("comments").document(comment.id)
                .update(
                    mapOf(
                        "pinned" to !comment.pinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reels/$reelId/comments/${comment.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteComment(reel: Reel, commentId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("reels").document(reel.id).collection("comments").document(commentId)
                .delete().await()
            if (reel.commentCount > 0L) {
                db.collection("reels").document(reel.id).update(
                    mapOf(
                        "commentCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "reels/${reel.id}/comments/$commentId")
            Result.failure(e)
        }
    }

    // --- CHATS & REAL-TIME TEXT MESSAGING ---

    fun observeChats(userId: String): Flow<List<ChatThread>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("chats")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, "chats", uid)
        )
    }

    suspend fun getOrCreateChat(peer: PublicProfile?): Result<String> {
        return try {
            val uid = requireUserId()
            val myName = currentDisplayName()
            val chatId: String
            val participants: List<String>
            val names: Map<String, String>

            if (peer == null || peer.userId == uid) {
                chatId = "self_$uid"
                participants = listOf(uid)
                names = mapOf(uid to "$myName (Notes)")
            } else {
                val sorted = listOf(uid, peer.userId).sorted()
                chatId = "${sorted[0]}_${sorted[1]}"
                participants = sorted
                names = mapOf(uid to myName, peer.userId to peer.displayName.take(60))
            }

            val chatRef = db.collection("chats").document(chatId)
            val snap = chatRef.get().await()
            if (!snap.exists()) {
                chatRef.set(
                    mapOf(
                        "participantUids" to participants,
                        "participantNames" to names,
                        "lastMessageText" to "Started a new Vibe thread",
                        "lastMessageSenderId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(chatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "chats")
            Result.failure(e)
        }
    }

    fun observeMessages(chatId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .handleStreamErrors(OperationType.LIST, "chats/$chatId/messages", uid)
        )
    }

    suspend fun sendMessage(
        chatId: String,
        participantUids: List<String>,
        text: String,
        messageType: String = "TEXT",
        attachmentTitle: String? = null,
        mediaBase64: String? = null
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotBlank()) { "Message cannot be blank." }
            val msgRef = db.collection("chats").document(chatId).collection("messages").document()
            val payload = mutableMapOf<String, Any>(
                "chatId" to chatId,
                "senderId" to uid,
                "senderName" to currentDisplayName(),
                "participantUids" to participantUids,
                "text" to cleanText,
                "messageType" to messageType,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            attachmentTitle?.trim()?.take(140)?.takeIf { it.isNotBlank() }?.let {
                payload["attachmentTitle"] = it
            }
            mediaBase64?.takeIf { it.length <= 250_000 }?.let {
                payload["mediaBase64"] = it
            }
            msgRef.set(payload).await()
            db.collection("chats").document(chatId).update(
                mapOf(
                    "lastMessageText" to cleanText.take(300),
                    "lastMessageSenderId" to uid,
                    "typingUserId" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats/$chatId/messages")
            Result.failure(e)
        }
    }

    suspend fun reactToMessage(chatId: String, messageId: String, emoji: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("chats").document(chatId).collection("messages").document(messageId)
                .update(
                    mapOf(
                        "reactionEmoji" to emoji.take(16),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages/$messageId")
            Result.failure(e)
        }
    }

    suspend fun updateTypingStatus(chatId: String, typing: Boolean): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("chats").document(chatId).update(
                mapOf(
                    "typingUserId" to if (typing) uid else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun shareReelToChat(reel: Reel, peer: PublicProfile?): Result<String> {
        val chatId = getOrCreateChat(peer).getOrElse { return Result.failure(it) }
        val uid = requireUserId()
        val participants = if (peer == null || peer.userId == uid) listOf(uid) else listOf(uid, peer.userId).sorted()
        sendMessage(
            chatId = chatId,
            participantUids = participants,
            text = "Shared a Reel: ${reel.title}",
            messageType = "REEL_SHARE",
            attachmentTitle = "${reel.authorName} • ${reel.soundtrackMood}"
        ).getOrElse { return Result.failure(it) }
        try {
            db.collection("reels").document(reel.id).update(
                mapOf(
                    "shareCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
        }
        return Result.success(chatId)
    }

    // --- CALLS ---

    fun observeCalls(userId: String): Flow<List<CallSession>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("calls")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, "calls", uid)
        )
    }

    suspend fun startCall(callee: PublicProfile?, callType: String): Result<String> {
        return try {
            val uid = requireUserId()
            val calleeId = callee?.userId ?: uid
            val calleeName = callee?.displayName?.take(60) ?: "${currentDisplayName()} (Voice Studio)"
            val callRef = db.collection("calls").document()
            val payload = mapOf(
                "callerId" to uid,
                "callerName" to currentDisplayName(),
                "calleeId" to calleeId,
                "calleeName" to calleeName,
                "participantUids" to listOf(uid, calleeId),
                "callType" to if (callType == "VIDEO") "VIDEO" else "AUDIO",
                "status" to "RINGING",
                "durationSeconds" to 0L,
                "muted" to false,
                "cameraEnabled" to (callType == "VIDEO"),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            callRef.set(payload).await()
            Result.success(callRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "calls")
            Result.failure(e)
        }
    }

    suspend fun updateCall(
        callId: String,
        status: String? = null,
        durationSeconds: Long? = null,
        muted: Boolean? = null,
        cameraEnabled: Boolean? = null,
        livePulseEmoji: String? = null
    ): Result<Unit> {
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            status?.let { updates["status"] = it }
            durationSeconds?.let { updates["durationSeconds"] = it.coerceIn(0L, 86400L) }
            muted?.let { updates["muted"] = it }
            cameraEnabled?.let { updates["cameraEnabled"] = it }
            livePulseEmoji?.let { updates["livePulseEmoji"] = it.take(16) }

            db.collection("calls").document(callId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "calls/$callId")
            Result.failure(e)
        }
    }
}
