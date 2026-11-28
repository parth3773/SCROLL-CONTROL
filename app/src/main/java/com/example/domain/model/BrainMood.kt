package com.example.domain.model

import androidx.compose.ui.graphics.Color

enum class BrainConditionState(
    val badgeText: String,
    val title: String,
    val accentColor: Color,
    val accentHex: Int
) {
    THRIVING(
        badgeText = "HAPPY",
        title = "Happy & Sharp Brain",
        accentColor = Color(0xFF10B981),
        accentHex = 0xFF10B981.toInt()
    ),
    HAPPY(
        badgeText = "GOOD",
        title = "Happy Brain",
        accentColor = Color(0xFF06B6D4),
        accentHex = 0xFF06B6D4.toInt()
    ),
    SAD(
        badgeText = "SAD",
        title = "Sad Brain",
        accentColor = Color(0xFFF97316),
        accentHex = 0xFFF97316.toInt()
    ),
    OVERLOADED(
        badgeText = "TIRED",
        title = "Brain Exhausted",
        accentColor = Color(0xFFEF4444),
        accentHex = 0xFFEF4444.toInt()
    )
}

data class BrainConditionSnapshot(
    val watchedCount: Int,
    val targetCount: Int,
    val instagramReels: Int,
    val youtubeShorts: Int,
    val facebookReels: Int,
    val spotlightCount: Int,
    val state: BrainConditionState,
    val progressFraction: Float,
    val progressPercent: Int,
    val statusMessage: String
)

object BrainMoodEvaluator {

    fun evaluate(
        instagramReels: Int,
        youtubeShorts: Int,
        facebookReels: Int = 0,
        spotlightCount: Int = 0,
        targetCount: Int = 100
    ): BrainConditionSnapshot {
        val safeTarget = targetCount.coerceAtLeast(1)
        val total = (instagramReels + youtubeShorts + facebookReels + spotlightCount).coerceAtLeast(0)
        val ratio = total.toFloat() / safeTarget.toFloat()
        val pct = (ratio * 100f).toInt().coerceAtLeast(0)

        // Happy all the way up to target (e.g. 0..99 when target=100), then Sad at/past target (100+)
        val state = when {
            total < (safeTarget * 0.60f) -> BrainConditionState.THRIVING
            total < safeTarget -> BrainConditionState.HAPPY
            total < (safeTarget * 1.30f) -> BrainConditionState.SAD
            else -> BrainConditionState.OVERLOADED
        }

        val remaining = (safeTarget - total).coerceAtLeast(0)
        val over = (total - safeTarget).coerceAtLeast(0)

        val message = when (state) {
            BrainConditionState.THRIVING ->
                if (total == 0) {
                    "Brain is super fresh! $safeTarget reels/shorts target today."
                } else {
                    "Brain is happy & sharp! $remaining left before limit."
                }
            BrainConditionState.HAPPY ->
                if (ratio >= 0.85f) {
                    "Almost at $safeTarget! Only $remaining left — slow down."
                } else {
                    "Brain is happy! Keep pacing ($remaining left today)."
                }
            BrainConditionState.SAD ->
                if (over == 0) {
                    "Target $safeTarget reached! Brain is getting sad — take a break."
                } else {
                    "Sad brain! $over over your $safeTarget limit. Rest your eyes."
                }
            BrainConditionState.OVERLOADED ->
                "Brain exhausted! $over over target — lock Reels & Shorts now."
        }

        return BrainConditionSnapshot(
            watchedCount = total,
            targetCount = safeTarget,
            instagramReels = instagramReels.coerceAtLeast(0),
            youtubeShorts = youtubeShorts.coerceAtLeast(0),
            facebookReels = facebookReels.coerceAtLeast(0),
            spotlightCount = spotlightCount.coerceAtLeast(0),
            state = state,
            progressFraction = ratio.coerceIn(0f, 1f),
            progressPercent = pct,
            statusMessage = message
        )
    }
}
