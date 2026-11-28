package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(
    tableName = "category_usage",
    primaryKeys = ["dateKey", "categoryName"]
)
data class CategoryUsageEntity(
    val dateKey: String,
    val categoryName: String,
    val detectedCount: Int = 0,
    val estimatedCount: Int = 0,
    val usageSeconds: Long = 0L,
    val sessionsCount: Int = 0,
    val lastUpdatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "category_limits")
data class CategoryLimitEntity(
    @PrimaryKey val categoryName: String,
    val dailyLimit: Int,
    val isEnabled: Boolean = true,
    val blockOnLimit: Boolean = true
)

@Entity(
    tableName = "app_daily_usage",
    primaryKeys = ["dateKey", "packageName"]
)
data class AppDailyUsageEntity(
    val dateKey: String,
    val packageName: String,
    val appName: String,
    val usageMillis: Long = 0L,
    val launchCount: Int = 0,
    val mobileBytes: Long = 0L,
    val wifiBytes: Long = 0L,
    val batteryDrainPercent: Float = 0f,
    val notificationsCount: Int = 0,
    val isSocialOrDistracting: Boolean = false,
    val lastUpdatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_device_stats")
data class DailyDeviceStatsEntity(
    @PrimaryKey val dateKey: String,
    val stepsCount: Int = 0,
    val screenOnCount: Int = 0,
    val screenOffCount: Int = 0,
    val unlockCount: Int = 0,
    val screenOnSeconds: Long = 0L,
    val screenOffSeconds: Long = 0L,
    val chargingCount: Int = 0,
    val chargingSeconds: Long = 0L,
    val notificationsCount: Int = 0,
    val incomingCallsCount: Int = 0,
    val touchCount: Int = 0,
    val mobileDataBytes: Long = 0L,
    val wifiDataBytes: Long = 0L,
    val lastUpdatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phone_timeline_events")
data class PhoneTimelineEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val eventType: String,
    val title: String,
    val detail: String,
    val startTimeMs: Long,
    val endTimeMs: Long = 0L
)

@Entity(tableName = "app_lock_rules")
data class AppLockRuleEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val intendedMinutesPerDay: Int = 30,
    val dailyLimitMinutes: Int = 30,
    val lockOnLimitReached: Boolean = true,
    val scheduleEnabled: Boolean = false,
    val allowedStartMinuteOfDay: Int = 18 * 60,
    val allowedEndMinuteOfDay: Int = 21 * 60,
    val isEnabled: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "focus_modes")
data class FocusModeConfigEntity(
    @PrimaryKey val id: String,
    val name: String,
    val presetType: String,
    val durationMinutes: Int,
    val blockedPackagesCsv: String,
    val scheduleEnabled: Boolean = false,
    val scheduleStartMinute: Int = 9 * 60,
    val scheduleEndMinute: Int = 12 * 60,
    val daysMask: Int = 0b1111111
)

@Entity(tableName = "focus_sessions")
data class FocusSessionRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val modeName: String,
    val startedAt: Long,
    val endedAt: Long,
    val targetDurationMinutes: Int,
    val completedSeconds: Long,
    val wasEmergencyUnlocked: Boolean = false
)
