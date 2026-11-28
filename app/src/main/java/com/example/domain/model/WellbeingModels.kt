package com.example.domain.model

import android.graphics.drawable.Drawable

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    DARK("Dark Mode"),
    LIGHT("Light Mode")
}

enum class FocusPresetType(val label: String, val defaultMinutes: Int) {
    STUDY("Study Mode", 50),
    WORK("Work Mode", 90),
    SLEEP("Sleep Mode", 480),
    CUSTOM("Custom Focus", 30)
}

enum class ReportPeriod(val label: String, val days: Int) {
    TODAY("Today", 1),
    YESTERDAY("Yesterday", 1),
    LAST_7_DAYS("7 Days", 7),
    LAST_30_DAYS("30 Days", 30),
    MONTHLY("Monthly", 30)
}

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val icon: Drawable? = null,
    val isSocialOrDistracting: Boolean = false,
    val todayUsageMillis: Long = 0L
)

data class CategoryTrackerRow(
    val category: ContentCategory,
    val detectedCount: Int,
    val estimatedCount: Int,
    val usageSeconds: Long,
    val sessionsCount: Int,
    val dailyLimit: Int,
    val isLimitEnabled: Boolean,
    val blockOnLimit: Boolean
) {
    val totalCount: Int get() = detectedCount + estimatedCount
    val hasEstimatedData: Boolean get() = estimatedCount > 0
    val remainingCount: Int get() = (dailyLimit - totalCount).coerceAtLeast(0)
    val isLimitReached: Boolean get() = isLimitEnabled && dailyLimit > 0 && totalCount >= dailyLimit
    val progressFraction: Float
        get() = if (dailyLimit <= 0) 0f else (totalCount.toFloat() / dailyLimit.toFloat()).coerceIn(0f, 1f)
}

data class DashboardSummary(
    val totalScreenTimeMillis: Long = 0L,
    val totalReelsWatched: Int = 0,
    val totalPostsScrolled: Int = 0,
    val totalStoriesViewed: Int = 0,
    val totalVideosWatched: Int = 0,
    val dailyGoalMinutes: Int = 180,
    val remainingAllowedMinutes: Int = 180,
    val dailyReelsShortsTarget: Int = 100,
    val instagramReelsToday: Int = 0,
    val youtubeShortsToday: Int = 0,
    val facebookReelsToday: Int = 0,
    val spotlightToday: Int = 0,
    val lockedAppsCount: Int = 0,
    val lockedAppNames: List<String> = emptyList(),
    val timeWastedMillis: Long = 0L,
    val focusMinutesToday: Int = 0,
    val dailyFocusGoalMinutes: Int = 60,
    val stepsToday: Int = 0,
    val dailyStepGoal: Int = 8000,
    val unlockCountToday: Int = 0,
    val chargingCountToday: Int = 0,
    val notificationsToday: Int = 0,
    val callsToday: Int = 0,
    val touchCountToday: Int = 0,
    val totalDataBytesToday: Long = 0L,
    val wellbeingScore: Int = 100
) {
    val goalProgressFraction: Float
        get() {
            val goalMs = dailyGoalMinutes.coerceAtLeast(1) * 60_000L
            return (totalScreenTimeMillis.toFloat() / goalMs.toFloat()).coerceIn(0f, 1f)
        }
}

data class ReportAppRow(
    val packageName: String,
    val appName: String,
    val totalMillis: Long,
    val launchCount: Int = 0,
    val mobileBytes: Long = 0L,
    val wifiBytes: Long = 0L,
    val batteryDrainPercent: Float = 0f,
    val notificationsCount: Int = 0,
    val isDistracting: Boolean
) {
    val totalDataBytes: Long get() = mobileBytes + wifiBytes
}

data class DailyChartPoint(
    val dateKey: String,
    val shortLabel: String,
    val totalMillis: Long,
    val distractingMillis: Long,
    val totalItems: Int
)

data class ReportSnapshot(
    val period: ReportPeriod = ReportPeriod.TODAY,
    val totalScreenTimeMillis: Long = 0L,
    val timeWastedMillis: Long = 0L,
    val mostUsedAppName: String? = null,
    val mostUsedAppMillis: Long = 0L,
    val improvementPercentage: Float? = null,
    val appBreakdown: List<ReportAppRow> = emptyList(),
    val categoryBreakdown: List<CategoryTrackerRow> = emptyList(),
    val dailyTrend: List<DailyChartPoint> = emptyList()
)

data class PermissionStatus(
    val usageAccessGranted: Boolean = false,
    val accessibilityGranted: Boolean = false,
    val overlayGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val batteryOptimizationIgnored: Boolean = false,
    val notificationListenerGranted: Boolean = false,
    val activityRecognitionGranted: Boolean = false,
    val phoneStateGranted: Boolean = false
) {
    val corePermissionsReady: Boolean get() = usageAccessGranted && accessibilityGranted
    val grantedCount: Int
        get() = listOf(
            usageAccessGranted,
            accessibilityGranted,
            overlayGranted,
            notificationsGranted,
            batteryOptimizationIgnored,
            notificationListenerGranted,
            activityRecognitionGranted,
            phoneStateGranted
        ).count { it }

    val totalCount: Int get() = 8
}

data class BatteryLiveState(
    val levelPercent: Int = 0,
    val isCharging: Boolean = false,
    val temperatureCelsius: Float = 0f
)

sealed class BlockReason {
    data class CategoryLimitReached(
        val category: ContentCategory,
        val currentCount: Int,
        val limit: Int,
        val hasEstimated: Boolean
    ) : BlockReason()

    data class AppDailyLimitReached(
        val packageName: String,
        val appName: String,
        val usedMinutes: Int,
        val limitMinutes: Int
    ) : BlockReason()

    data class AppOutsideSchedule(
        val packageName: String,
        val appName: String,
        val allowedWindowText: String
    ) : BlockReason()

    data class FocusModeBlocked(
        val packageName: String,
        val appName: String,
        val focusModeName: String,
        val endsAtMillis: Long
    ) : BlockReason()
}
