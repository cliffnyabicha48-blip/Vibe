package com.example.data

import kotlin.math.exp
import kotlin.math.ln

object ReelRecommendationEngine {

    enum class FeedMode { FOR_YOU, LATEST }

    fun rankReels(
        reels: List<Reel>,
        signals: List<ReelSignal>,
        currentUserId: String,
        mode: FeedMode,
        nowMs: Long = System.currentTimeMillis()
    ): List<RecommendedReel> {
        if (reels.isEmpty()) return emptyList()

        val signalByReel = signals.associateBy { it.reelId }

        if (mode == FeedMode.LATEST) {
            return reels
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
                .map { reel ->
                    val watchedMs = signalByReel[reel.id]?.watchTimeMs ?: 0L
                    RecommendedReel(
                        reel = reel,
                        score = (reel.createdAt?.seconds ?: 0L).toDouble(),
                        reason = "Latest",
                        matchPercent = 0,
                        userWatchMs = watchedMs
                    )
                }
        }

        // Build user affinity profiles from watch time, likes, comments, and loop completions
        val tagAffinity = mutableMapOf<String, Double>()
        val authorAffinity = mutableMapOf<String, Double>()
        val moodAffinity = mutableMapOf<String, Double>()

        for (sig in signals) {
            val watchSeconds = (sig.watchTimeMs / 1000.0).coerceAtMost(120.0)
            val signalWeight = (watchSeconds * 0.45) +
                (if (sig.liked) 6.0 else 0.0) +
                (if (sig.commented) 8.5 else 0.0) +
                (sig.completedLoopCount * 3.0)

            if (signalWeight > 0.0) {
                sig.tags.forEach { rawTag ->
                    val tag = rawTag.lowercase()
                    tagAffinity[tag] = (tagAffinity[tag] ?: 0.0) + signalWeight
                }
                if (sig.authorId.isNotBlank()) {
                    authorAffinity[sig.authorId] = (authorAffinity[sig.authorId] ?: 0.0) + signalWeight
                }
                if (sig.soundtrackMood.isNotBlank()) {
                    moodAffinity[sig.soundtrackMood] = (moodAffinity[sig.soundtrackMood] ?: 0.0) + signalWeight
                }
            }
        }

        val scored = reels.map { reel ->
            val sig = signalByReel[reel.id]
            val userWatchMs = sig?.watchTimeMs ?: 0L

            // 1. Global community engagement
            val communityScore = ln(
                1.0 + (reel.likeCount * 2.0) + (reel.commentCount * 3.2) + (reel.shareCount * 2.5)
            ) * 2.4

            // 2. Tag affinity match
            var bestTag: String? = null
            var bestTagScore = 0.0
            var totalTagMatch = 0.0
            reel.tags.forEach { rawTag ->
                val w = tagAffinity[rawTag.lowercase()] ?: 0.0
                totalTagMatch += w
                if (w > bestTagScore) {
                    bestTagScore = w
                    bestTag = rawTag
                }
            }
            val normalizedTagScore = ln(1.0 + totalTagMatch) * 3.5

            // 3. Creator affinity
            val creatorRaw = authorAffinity[reel.userId] ?: 0.0
            val creatorScore = ln(1.0 + creatorRaw) * 2.2

            // 4. Soundtrack mood affinity
            val moodRaw = moodAffinity[reel.soundtrackMood] ?: 0.0
            val moodScore = ln(1.0 + moodRaw) * 1.8

            // 5. Freshness time-decay
            val createdMs = (reel.createdAt?.seconds ?: (nowMs / 1000L)) * 1000L
            val ageHours = ((nowMs - createdMs).coerceAtLeast(0L)) / 3_600_000.0
            val freshnessScore = exp(-ageHours / 48.0) * 5.0

            // 6. Novelty / dwell factor so already heavily-watched reels rotate softly without disappearing
            val alreadyWatchedSec = userWatchMs / 1000.0
            val noveltyAdjustment = if (alreadyWatchedSec > 25.0 && reel.userId != currentUserId) {
                -ln(1.0 + (alreadyWatchedSec - 25.0) / 10.0) * 1.4
            } else {
                0.0
            }

            val totalScore = communityScore + normalizedTagScore + creatorScore + moodScore + freshnessScore + noveltyAdjustment

            val reason = when {
                bestTag != null && bestTagScore >= 4.0 -> "For You • #$bestTag"
                creatorRaw >= 6.0 && reel.userId != currentUserId -> "Creator you follow • ${reel.authorHandle}"
                moodRaw >= 4.0 -> "Matches ${reel.soundtrackMood.substringBefore("•").trim()}"
                reel.commentCount >= 2L -> "Active Live Comments"
                ageHours < 6.0 -> "Fresh Vibe"
                else -> "Recommended For You"
            }

            val rawPct = (68 + (totalScore * 2.2).toInt()).coerceIn(65, 99)

            RecommendedReel(
                reel = reel,
                score = totalScore,
                reason = reason,
                matchPercent = rawPct,
                userWatchMs = userWatchMs
            )
        }

        return scored.sortedByDescending { it.score }
    }
}
