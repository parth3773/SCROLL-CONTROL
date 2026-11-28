package com.example.system

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import java.time.LocalDate

class UsageStatsHelper(private val context: Context) {

    fun queryDailyAppUsageMillis(date: LocalDate = LocalDate.now()): Map<String, Long> {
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

        // Accurate foreground/background event pairing for exact per-day screen time
        val eventTotals = queryFromUsageEvents(usm, startMs, endMs)
        if (eventTotals.isNotEmpty()) return eventTotals

        // Fallback to aggregate stats if events buffer was trimmed for older days
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startMs, endMs).orEmpty()
        val fallback = HashMap<String, Long>()
        for (item in stats) {
            val pkg = item.packageName ?: continue
            if (pkg == context.packageName) continue
            val total = item.totalTimeInForeground
            if (total > 0L) {
                fallback[pkg] = (fallback[pkg] ?: 0L) + total
            }
        }
        return fallback
    }

    private fun queryFromUsageEvents(
        usm: UsageStatsManager,
        startMs: Long,
        endMs: Long
    ): Map<String, Long> {
        val events = runCatching { usm.queryEvents(startMs, endMs) }.getOrNull() ?: return emptyMap()
        val activeStartByPkg = HashMap<String, Long>()
        val totals = HashMap<String, Long>()
        val event = UsageEvents.Event()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            if (pkg == context.packageName) continue

            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    if (!activeStartByPkg.containsKey(pkg)) {
                        activeStartByPkg[pkg] = event.timeStamp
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

        // Credit any currently open foreground app up to endMs (clamped reasonably)
        for ((pkg, started) in activeStartByPkg) {
            if (endMs > started) {
                val delta = (endMs - started).coerceAtMost(2 * 3600_000L)
                totals[pkg] = (totals[pkg] ?: 0L) + delta
            }
        }

        return totals.filterValues { it >= 1_000L }
    }
}
