package com.example.system

import com.example.data.local.ActiveFocusState
import com.example.data.local.AppLockRuleEntity
import com.example.data.local.CategoryLimitEntity
import com.example.data.local.FocusModeConfigEntity
import com.example.domain.model.BlockReason
import com.example.domain.model.ContentCategory
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

object LockEvaluator {

    fun evaluateBlock(
        packageName: String,
        appName: String,
        detectedCategory: ContentCategory?,
        categoryTotalCount: Int,
        categoryLimit: CategoryLimitEntity?,
        appLockRule: AppLockRuleEntity?,
        appTodayUsageMillis: Long,
        activeFocus: ActiveFocusState,
        scheduledFocusModes: List<FocusModeConfigEntity>,
        nowMillis: Long = System.currentTimeMillis(),
        currentTime: LocalTime = LocalTime.now(),
        currentDate: LocalDate = LocalDate.now()
    ): BlockReason? {
        // 1. Active manual Focus Mode
        if (activeFocus.isActive && activeFocus.endsAtMillis > nowMillis) {
            if (packageName in activeFocus.blockedPackages) {
                return BlockReason.FocusModeBlocked(
                    packageName = packageName,
                    appName = appName,
                    focusModeName = activeFocus.modeName,
                    endsAtMillis = activeFocus.endsAtMillis
                )
            }
        }

        // 2. Scheduled Focus Mode
        val minuteOfDay = TimeUtils.currentMinuteOfDay(currentTime)
        val dayBit = dayOfWeekMaskBit(currentDate.dayOfWeek)
        for (mode in scheduledFocusModes) {
            if (!mode.scheduleEnabled) continue
            if ((mode.daysMask and dayBit) == 0) continue
            if (!TimeUtils.isMinuteInWindow(minuteOfDay, mode.scheduleStartMinute, mode.scheduleEndMinute)) continue
            val blocked = mode.blockedPackagesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            if (packageName in blocked) {
                val estimatedEnd = estimateScheduleEndMillis(nowMillis, minuteOfDay, mode.scheduleEndMinute)
                return BlockReason.FocusModeBlocked(
                    packageName = packageName,
                    appName = appName,
                    focusModeName = "${mode.name} (Scheduled)",
                    endsAtMillis = estimatedEnd
                )
            }
        }

        // 3. App Locker Rules (Schedule window & Daily usage limit)
        if (appLockRule != null && appLockRule.isEnabled) {
            if (appLockRule.scheduleEnabled &&
                !TimeUtils.isMinuteInWindow(
                    minuteOfDay,
                    appLockRule.allowedStartMinuteOfDay,
                    appLockRule.allowedEndMinuteOfDay
                )
            ) {
                val window = "${TimeUtils.formatMinuteOfDay(appLockRule.allowedStartMinuteOfDay)} – ${
                    TimeUtils.formatMinuteOfDay(appLockRule.allowedEndMinuteOfDay)
                }"
                return BlockReason.AppOutsideSchedule(
                    packageName = packageName,
                    appName = appLockRule.appName,
                    allowedWindowText = window
                )
            }

            val usedMinutes = (appTodayUsageMillis / 60_000L).toInt()
            if (appLockRule.lockOnLimitReached &&
                appLockRule.dailyLimitMinutes > 0 &&
                usedMinutes >= appLockRule.dailyLimitMinutes
            ) {
                return BlockReason.AppDailyLimitReached(
                    packageName = packageName,
                    appName = appLockRule.appName,
                    usedMinutes = usedMinutes,
                    limitMinutes = appLockRule.dailyLimitMinutes
                )
            }
        }

        // 4. Category Daily Limit
        if (detectedCategory != null &&
            categoryLimit != null &&
            categoryLimit.isEnabled &&
            categoryLimit.blockOnLimit &&
            categoryLimit.dailyLimit > 0 &&
            categoryTotalCount >= categoryLimit.dailyLimit
        ) {
            return BlockReason.CategoryLimitReached(
                category = detectedCategory,
                currentCount = categoryTotalCount,
                limit = categoryLimit.dailyLimit,
                hasEstimated = false
            )
        }

        return null
    }

    fun dayOfWeekMaskBit(day: DayOfWeek): Int = 1 shl (day.value - 1)

    private fun estimateScheduleEndMillis(
        nowMillis: Long,
        currentMinute: Int,
        endMinute: Int
    ): Long {
        val diffMinutes = if (endMinute >= currentMinute) {
            endMinute - currentMinute
        } else {
            (1440 - currentMinute) + endMinute
        }.coerceAtLeast(1)
        return nowMillis + diffMinutes * 60_000L
    }
}
