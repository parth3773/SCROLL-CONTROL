package com.example.system

import com.example.domain.model.ContentCategory
import com.example.domain.model.ContentKind

data class UiNodeSignals(
    val packageName: String,
    val className: String = "",
    val viewIds: List<String> = emptyList(),
    val visibleTexts: List<String> = emptyList(),
    val contentDescriptions: List<String> = emptyList(),
    val scrollFromIndex: Int = -1,
    val scrollToIndex: Int = -1,
    val scrollDeltaY: Int = 0
)

enum class CountQuality {
    NONE,
    DETECTED,
    ESTIMATED
}

data class ClassificationResult(
    val category: ContentCategory?,
    val itemSignature: String?,
    val isScrollTransition: Boolean
)

class ContentClassifier {

    fun classify(signals: UiNodeSignals): ClassificationResult {
        val pkg = signals.packageName
        if (pkg.isBlank()) return ClassificationResult(null, null, false)

        val joinedIds = signals.viewIds.joinToString(" ").lowercase()
        val joinedTexts = (signals.visibleTexts + signals.contentDescriptions)
            .joinToString(" | ")
            .lowercase()

        val category = when (pkg) {
            "com.instagram.android" -> classifyInstagram(joinedIds, joinedTexts)
            "com.google.android.youtube" -> classifyYouTube(joinedIds, joinedTexts)
            "com.facebook.katana", "com.facebook.lite" -> classifyFacebook(joinedIds, joinedTexts)
            "com.instagram.barcelona" -> ContentCategory.THREADS_POSTS
            "com.twitter.android" -> ContentCategory.X_POSTS
            "com.reddit.frontpage" -> ContentCategory.REDDIT_POSTS
            "com.snapchat.android" -> classifySnapchat(joinedIds, joinedTexts)
            else -> classifyOther(pkg, joinedIds, joinedTexts)
        } ?: return ClassificationResult(null, null, false)

        val signature = extractContentSignature(category, signals)
        val isScrollTransition =
            (signals.scrollFromIndex >= 0 && signals.scrollToIndex >= 0 && signals.scrollFromIndex != signals.scrollToIndex) ||
                kotlin.math.abs(signals.scrollDeltaY) >= 180

        return ClassificationResult(
            category = category,
            itemSignature = signature,
            isScrollTransition = isScrollTransition
        )
    }

    private fun classifyInstagram(ids: String, texts: String): ContentCategory {
        return when {
            ids.contains("clips_viewer") ||
                ids.contains("clips_video") ||
                ids.contains("reel_viewer_video") ||
                (texts.contains("reels") && (texts.contains("audio") || texts.contains("remix") || texts.contains("original audio"))) ->
                ContentCategory.INSTAGRAM_REELS

            ids.contains("reel_viewer") ||
                ids.contains("story_item") ||
                ids.contains("stories_ring") ||
                texts.contains("send message") && texts.contains("story") ->
                ContentCategory.INSTAGRAM_STORIES

            else -> ContentCategory.INSTAGRAM_POSTS
        }
    }

    private fun classifyYouTube(ids: String, texts: String): ContentCategory {
        return when {
            ids.contains("reel_watch") ||
                ids.contains("reel_recycler") ||
                ids.contains("shorts_player") ||
                ids.contains("reel_player") ||
                (texts.contains("shorts") && texts.contains("remix")) ->
                ContentCategory.YOUTUBE_SHORTS

            else -> ContentCategory.YOUTUBE_VIDEOS
        }
    }

    private fun classifyFacebook(ids: String, texts: String): ContentCategory {
        return when {
            ids.contains("fb_shorts") || ids.contains("reels") || texts.contains("reels") ->
                ContentCategory.FACEBOOK_REELS

            ids.contains("story_viewer") || ids.contains("stories_tray") ->
                ContentCategory.FACEBOOK_STORIES

            ids.contains("video_player") || ids.contains("watch_feed") ->
                ContentCategory.FACEBOOK_VIDEOS

            else -> ContentCategory.FACEBOOK_POSTS
        }
    }

    private fun classifySnapchat(ids: String, texts: String): ContentCategory {
        return when {
            ids.contains("spotlight") || texts.contains("spotlight") ->
                ContentCategory.SNAPCHAT_SPOTLIGHT

            else -> ContentCategory.SNAPCHAT_STORIES
        }
    }

    private fun classifyOther(pkg: String, ids: String, texts: String): ContentCategory? {
        val socialHints = setOf(
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill",
            "com.pinterest",
            "com.tumblr",
            "com.discord"
        )
        return if (pkg in socialHints || ids.contains("feed") || texts.contains("reels") || texts.contains("for you")) {
            ContentCategory.OTHER_APPS
        } else {
            null
        }
    }

    private fun extractContentSignature(
        category: ContentCategory,
        signals: UiNodeSignals
    ): String? {
        // Choose meaningful non-boilerplate text / content descriptions that identify the current post/reel/video
        val ignoreTokens = setOf(
            "like", "comment", "share", "send", "home", "search", "profile",
            "reels", "shorts", "stories", "follow", "following", "subscribe",
            "more", "menu", "back", "close", "mute", "unmute"
        )
        val meaningful = (signals.contentDescriptions + signals.visibleTexts)
            .map { it.trim() }
            .filter { token ->
                token.length in 4..120 &&
                    token.lowercase() !in ignoreTokens &&
                    !token.all { ch -> ch.isDigit() || ch == ':' || ch == '/' || ch == '.' }
            }
            .distinct()
            .take(3)

        if (meaningful.isNotEmpty()) {
            return "${category.name}:${meaningful.joinToString("|")}"
        }
        return null
    }
}

class ScrollItemDeduplicator(
    private val maxCacheSize: Int = 64,
    private val minEstimateIntervalMs: Long = 1800L
) {
    private val seenSignatures = LinkedHashSet<String>()
    private val lastCountTimestampByCategory = HashMap<ContentCategory, Long>()

    @Synchronized
    fun evaluateItem(
        result: ClassificationResult,
        nowMillis: Long = System.currentTimeMillis()
    ): CountQuality {
        val category = result.category ?: return CountQuality.NONE
        val sig = result.itemSignature

        if (sig != null) {
            if (seenSignatures.contains(sig)) {
                return CountQuality.NONE
            }
            if (seenSignatures.size >= maxCacheSize) {
                val oldest = seenSignatures.firstOrNull()
                if (oldest != null) seenSignatures.remove(oldest)
            }
            seenSignatures.add(sig)
            lastCountTimestampByCategory[category] = nowMillis
            return CountQuality.DETECTED
        }

        // Obfuscated/restricted UI node fallback: only increment estimated count on real scroll transition
        // with cooldown so micro-swipes and touches never inflate counts
        if (result.isScrollTransition) {
            val lastMs = lastCountTimestampByCategory[category] ?: 0L
            val requiredCooldown = when (category.contentKind) {
                ContentKind.REELS, ContentKind.STORIES, ContentKind.VIDEOS -> minEstimateIntervalMs
                ContentKind.POSTS -> 1200L
            }
            if (nowMillis - lastMs >= requiredCooldown) {
                lastCountTimestampByCategory[category] = nowMillis
                return CountQuality.ESTIMATED
            }
        }

        return CountQuality.NONE
    }

    @Synchronized
    fun clear() {
        seenSignatures.clear()
        lastCountTimestampByCategory.clear()
    }
}
