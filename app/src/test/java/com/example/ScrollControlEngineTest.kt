package com.example

import com.example.data.local.ActiveFocusState
import com.example.data.local.AppLockRuleEntity
import com.example.data.local.CategoryLimitEntity
import com.example.domain.model.BlockReason
import com.example.domain.model.ContentCategory
import com.example.system.ContentClassifier
import com.example.system.CountQuality
import com.example.system.LockEvaluator
import com.example.system.ScrollItemDeduplicator
import com.example.system.TimeUtils
import com.example.system.UiNodeSignals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class ScrollControlEngineTest {

    private val classifier = ContentClassifier()

    @Test
    fun `classifier detects Instagram Reels vs Stories vs Posts`() {
        val reelResult = classifier.classify(
            UiNodeSignals(
                packageName = "com.instagram.android",
                viewIds = listOf("com.instagram.android:id/clips_viewer_video_layout"),
                visibleTexts = listOf("creator_one", "Original audio")
            )
        )
        assertEquals(ContentCategory.INSTAGRAM_REELS, reelResult.category)

        val storyResult = classifier.classify(
            UiNodeSignals(
                packageName = "com.instagram.android",
                viewIds = listOf("com.instagram.android:id/reel_viewer_root"),
                visibleTexts = listOf("Send message", "Story")
            )
        )
        assertEquals(ContentCategory.INSTAGRAM_STORIES, storyResult.category)

        val postResult = classifier.classify(
            UiNodeSignals(
                packageName = "com.instagram.android",
                viewIds = listOf("com.instagram.android:id/row_feed_photo_profile_name"),
                visibleTexts = listOf("Liked by alex and others")
            )
        )
        assertEquals(ContentCategory.INSTAGRAM_POSTS, postResult.category)
    }

    @Test
    fun `classifier detects YouTube Shorts, Reddit, X, Threads, and Snapchat`() {
        assertEquals(
            ContentCategory.YOUTUBE_SHORTS,
            classifier.classify(
                UiNodeSignals(
                    packageName = "com.google.android.youtube",
                    viewIds = listOf("com.google.android.youtube:id/reel_watch_fragment_root")
                )
            ).category
        )
        assertEquals(
            ContentCategory.YOUTUBE_VIDEOS,
            classifier.classify(
                UiNodeSignals(
                    packageName = "com.google.android.youtube",
                    viewIds = listOf("com.google.android.youtube:id/watch_while_time_bar_view")
                )
            ).category
        )
        assertEquals(
            ContentCategory.REDDIT_POSTS,
            classifier.classify(UiNodeSignals(packageName = "com.reddit.frontpage")).category
        )
        assertEquals(
            ContentCategory.X_POSTS,
            classifier.classify(UiNodeSignals(packageName = "com.twitter.android")).category
        )
        assertEquals(
            ContentCategory.THREADS_POSTS,
            classifier.classify(UiNodeSignals(packageName = "com.instagram.barcelona")).category
        )
        assertEquals(
            ContentCategory.SNAPCHAT_SPOTLIGHT,
            classifier.classify(
                UiNodeSignals(
                    packageName = "com.snapchat.android",
                    viewIds = listOf("com.snapchat.android:id/spotlight_player")
                )
            ).category
        )
    }

    @Test
    fun `deduplicator counts distinct items once and applies cooldown for estimated scrolls`() {
        val deduplicator = ScrollItemDeduplicator(minEstimateIntervalMs = 2000L)
        val reel1 = classifier.classify(
            UiNodeSignals(
                packageName = "com.instagram.android",
                viewIds = listOf("clips_viewer"),
                visibleTexts = listOf("@alice_travels")
            )
        )
        val reel2 = classifier.classify(
            UiNodeSignals(
                packageName = "com.instagram.android",
                viewIds = listOf("clips_viewer"),
                visibleTexts = listOf("@bob_cooks")
            )
        )

        assertEquals(CountQuality.DETECTED, deduplicator.evaluateItem(reel1, 1000L))
        // Repeated events for same reel must NOT increment
        assertEquals(CountQuality.NONE, deduplicator.evaluateItem(reel1, 1300L))
        // Distinct reel increments detected
        assertEquals(CountQuality.DETECTED, deduplicator.evaluateItem(reel2, 1600L))

        // Obfuscated scroll without signature falls back to ESTIMATED only after cooldown
        val obfuscatedScroll = classifier.classify(
            UiNodeSignals(
                packageName = "com.instagram.android",
                viewIds = listOf("clips_viewer"),
                scrollDeltaY = 420
            )
        )
        assertEquals(CountQuality.NONE, deduplicator.evaluateItem(obfuscatedScroll, 2000L))
        assertEquals(CountQuality.ESTIMATED, deduplicator.evaluateItem(obfuscatedScroll, 4000L))
    }

    @Test
    fun `lock evaluator enforces focus mode, app limits, schedules, and category limits`() {
        val now = 10_000L
        val focusBlock = LockEvaluator.evaluateBlock(
            packageName = "com.instagram.android",
            appName = "Instagram",
            detectedCategory = ContentCategory.INSTAGRAM_REELS,
            categoryTotalCount = 2,
            categoryLimit = null,
            appLockRule = null,
            appTodayUsageMillis = 0L,
            activeFocus = ActiveFocusState(
                isActive = true,
                modeName = "Study Mode",
                endsAtMillis = now + 60_000L,
                blockedPackages = setOf("com.instagram.android")
            ),
            scheduledFocusModes = emptyList(),
            nowMillis = now
        )
        assertTrue(focusBlock is BlockReason.FocusModeBlocked)

        val appLimitBlock = LockEvaluator.evaluateBlock(
            packageName = "com.instagram.android",
            appName = "Instagram",
            detectedCategory = null,
            categoryTotalCount = 0,
            categoryLimit = null,
            appLockRule = AppLockRuleEntity(
                packageName = "com.instagram.android",
                appName = "Instagram",
                dailyLimitMinutes = 30,
                lockOnLimitReached = true
            ),
            appTodayUsageMillis = 31 * 60_000L,
            activeFocus = ActiveFocusState(),
            scheduledFocusModes = emptyList(),
            nowMillis = now
        )
        assertTrue(appLimitBlock is BlockReason.AppDailyLimitReached)

        val scheduleBlock = LockEvaluator.evaluateBlock(
            packageName = "com.instagram.android",
            appName = "Instagram",
            detectedCategory = null,
            categoryTotalCount = 0,
            categoryLimit = null,
            appLockRule = AppLockRuleEntity(
                packageName = "com.instagram.android",
                appName = "Instagram",
                scheduleEnabled = true,
                allowedStartMinuteOfDay = 18 * 60,
                allowedEndMinuteOfDay = 21 * 60
            ),
            appTodayUsageMillis = 5 * 60_000L,
            activeFocus = ActiveFocusState(),
            scheduledFocusModes = emptyList(),
            nowMillis = now,
            currentTime = LocalTime.of(10, 0)
        )
        assertTrue(scheduleBlock is BlockReason.AppOutsideSchedule)

        val catLimitBlock = LockEvaluator.evaluateBlock(
            packageName = "com.instagram.android",
            appName = "Instagram",
            detectedCategory = ContentCategory.INSTAGRAM_REELS,
            categoryTotalCount = 20,
            categoryLimit = CategoryLimitEntity(
                categoryName = ContentCategory.INSTAGRAM_REELS.name,
                dailyLimit = 20,
                isEnabled = true,
                blockOnLimit = true
            ),
            appLockRule = null,
            appTodayUsageMillis = 5 * 60_000L,
            activeFocus = ActiveFocusState(),
            scheduledFocusModes = emptyList(),
            nowMillis = now
        )
        assertTrue(catLimitBlock is BlockReason.CategoryLimitReached)

        val allowed = LockEvaluator.evaluateBlock(
            packageName = "com.instagram.android",
            appName = "Instagram",
            detectedCategory = ContentCategory.INSTAGRAM_REELS,
            categoryTotalCount = 5,
            categoryLimit = CategoryLimitEntity(
                categoryName = ContentCategory.INSTAGRAM_REELS.name,
                dailyLimit = 20,
                isEnabled = true,
                blockOnLimit = true
            ),
            appLockRule = null,
            appTodayUsageMillis = 5 * 60_000L,
            activeFocus = ActiveFocusState(),
            scheduledFocusModes = emptyList(),
            nowMillis = now
        )
        assertNull(allowed)
    }

    @Test
    fun `time utils handles overnight windows accurately`() {
        // 22:30 (1350) to 07:00 (420)
        assertTrue(TimeUtils.isMinuteInWindow(23 * 60, 22 * 60 + 30, 7 * 60))
        assertTrue(TimeUtils.isMinuteInWindow(6 * 60, 22 * 60 + 30, 7 * 60))
        assertFalse(TimeUtils.isMinuteInWindow(14 * 60, 22 * 60 + 30, 7 * 60))
    }

    @Test
    fun `social categories have distinct colors and valid default limits`() {
        val social = ContentCategory.socialCategories
        assertEquals(14, social.size)
        val distinctColors = social.map { it.color }.toSet()
        assertEquals(14, distinctColors.size)
        assertTrue(social.all { it.defaultDailyLimit > 0 })
    }

    @Test
    fun `scheduled focus mode blocks apps during active day and window`() {
        val monday = java.time.LocalDate.of(2026, 11, 23) // Monday
        val mode = com.example.data.local.FocusModeConfigEntity(
            id = "preset_study",
            name = "Study Mode",
            presetType = "STUDY",
            durationMinutes = 50,
            blockedPackagesCsv = "com.instagram.android,com.google.android.youtube",
            scheduleEnabled = true,
            scheduleStartMinute = 16 * 60,
            scheduleEndMinute = 18 * 60,
            daysMask = 0b1111111
        )
        val block = LockEvaluator.evaluateBlock(
            packageName = "com.instagram.android",
            appName = "Instagram",
            detectedCategory = null,
            categoryTotalCount = 0,
            categoryLimit = null,
            appLockRule = null,
            appTodayUsageMillis = 0L,
            activeFocus = ActiveFocusState(),
            scheduledFocusModes = listOf(mode),
            nowMillis = 10_000L,
            currentTime = LocalTime.of(16, 30),
            currentDate = monday
        )
        assertTrue(block is BlockReason.FocusModeBlocked)
    }

    @Test
    fun `time utils formats bytes and invalid clock timestamps properly`() {
        assertEquals("0 B", TimeUtils.formatBytes(-50L))
        assertEquals("512 B", TimeUtils.formatBytes(512L))
        assertEquals("2 KB", TimeUtils.formatBytes(2_048L))
        assertEquals("5.0 MB", TimeUtils.formatBytes(5L * 1_048_576L))
        assertEquals("1.50 GB", TimeUtils.formatBytes((1.5 * 1_073_741_824L).toLong()))
        assertEquals("--:--", TimeUtils.formatClockTime(0L))
        assertTrue(TimeUtils.formatClockTime(1_700_000_000_000L).contains(":"))
    }

    @Test
    fun `permission status computes granted and total counts accurately`() {
        val status = com.example.domain.model.PermissionStatus(
            usageAccessGranted = true,
            accessibilityGranted = true,
            overlayGranted = false,
            notificationsGranted = true,
            batteryOptimizationIgnored = true,
            notificationListenerGranted = false,
            activityRecognitionGranted = true,
            phoneStateGranted = false
        )
        assertEquals(8, status.totalCount)
        assertEquals(5, status.grantedCount)
        assertTrue(status.corePermissionsReady)
    }

    @Test
    fun `brain mood evaluator stays happy under target 100 and turns sad at 100+`() {
        val fresh = com.example.domain.model.BrainMoodEvaluator.evaluate(
            instagramReels = 10,
            youtubeShorts = 15,
            targetCount = 100
        )
        assertEquals(25, fresh.watchedCount)
        assertEquals(com.example.domain.model.BrainConditionState.THRIVING, fresh.state)

        val almostAtLimit = com.example.domain.model.BrainMoodEvaluator.evaluate(
            instagramReels = 50,
            youtubeShorts = 49,
            targetCount = 100
        )
        assertEquals(99, almostAtLimit.watchedCount)
        assertEquals(com.example.domain.model.BrainConditionState.HAPPY, almostAtLimit.state)

        val limitHit = com.example.domain.model.BrainMoodEvaluator.evaluate(
            instagramReels = 60,
            youtubeShorts = 40,
            targetCount = 100
        )
        assertEquals(100, limitHit.watchedCount)
        assertEquals(com.example.domain.model.BrainConditionState.SAD, limitHit.state)

        val fried = com.example.domain.model.BrainMoodEvaluator.evaluate(
            instagramReels = 80,
            youtubeShorts = 55,
            targetCount = 100
        )
        assertEquals(135, fried.watchedCount)
        assertEquals(com.example.domain.model.BrainConditionState.OVERLOADED, fried.state)
    }
}
