package com.example.system

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import java.time.LocalDate

data class AppUsageStatResult(
    val usageMillis: Long,
    val launchCount: Int
)

class UsageStatsHelper(private val context: Context) {

    fun queryDailyAppUsage(date: LocalDate = LocalDate.now()): Map<String, AppUsageStatResult> {
        if (!PermissionHelper.hasUsageStatsPermission(context)) return emptyMap()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyMap()

        val startMs = TimeUtils.startOfDayMillis(date)
        val endMs = if (date == LocalDate.now()) {
            System.currentTimeMillis()
        } else {
            TimeUtils.endOfDayMillis(date)
        }
        if (endMs <= startMs) return emptyMap()

        val eventTotals = queryFromUsageEvents(usm, startMs, endMs)
        if (eventTotals.isNotEmpty()) return eventTotals

        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startMs, endMs).orEmpty()
        val fallback = HashMap<String, AppUsageStatResult>()
        for (item in stats) {
            val pkg = item.packageName ?: continue
            if (pkg == context.packageName) continue
            val total = item.totalTimeInForeground
            if (total > 0L) {
                val prev = fallback[pkg]
                fallback[pkg] = AppUsageStatResult(
                    usageMillis = (prev?.usageMillis ?: 0L) + total,
                    launchCount = prev?.launchCount ?: 0
                )
            }
        }
        return fallback
    }

    fun queryDailyAppUsageMillis(date: LocalDate = LocalDate.now()): Map<String, Long> {
        return queryDailyAppUsage(date).mapValues { it.value.usageMillis }
    }

    private fun queryFromUsageEvents(
        usm: UsageStatsManager,
        startMs: Long,
        endMs: Long
    ): Map<String, AppUsageStatResult> {
        val events = runCatching { usm.queryEvents(startMs, endMs) }.getOrNull() ?: return emptyMap()
        val activeStartByPkg = HashMap<String, Long>()
        val totals = HashMap<String, Long>()
        val launches = HashMap<String, Int>()
        val event = UsageEvents.Event()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            if (pkg == context.packageName) continue

            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    if (!activeStartByPkg.containsKey(pkg)) {
                        activeStartByPkg[pkg] = event.timeStamp
                        launches[pkg] = (launches[pkg] ?: 0) + 1
                    }
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    val started = activeStartByPkg.remove(pkg)
                    if (started != null && event.timeStamp > started) {
                        val delta = (event.timeStamp - started).coerceAtMost(6 * 3600_000L)
                        totals[pkg] = (totals[pkg] ?: 0L) + delta
                    }
                }
            }
        }

        for ((pkg, started) in activeStartByPkg) {
            if (endMs > started) {
                val delta = (endMs - started).coerceAtMost(2 * 3600_000L)
                totals[pkg] = (totals[pkg] ?: 0L) + delta
            }
        }

        val merged = HashMap<String, AppUsageStatResult>()
        for ((pkg, ms) in totals) {
            if (ms >= 1_000L) {
                merged[pkg] = AppUsageStatResult(
                    usageMillis = ms,
                    launchCount = launches[pkg] ?: 1
                )
            }
        }
        return merged
    }
}
