package com.example.system

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object TimeUtils {
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE // yyyy-MM-dd
    private val shortDayFormatter = DateTimeFormatter.ofPattern("EEE")

    fun todayKey(date: LocalDate = LocalDate.now()): String = date.format(dateFormatter)

    fun yesterdayKey(date: LocalDate = LocalDate.now()): String =
        date.minusDays(1).format(dateFormatter)

    fun lastNDaysKeys(days: Int, endDate: LocalDate = LocalDate.now()): List<String> {
        return (0 until days).map { offset ->
            endDate.minusDays(offset.toLong()).format(dateFormatter)
        }.reversed()
    }

    fun shortLabelForDateKey(dateKey: String): String {
        return runCatching {
            val d = LocalDate.parse(dateKey, dateFormatter)
            d.format(shortDayFormatter)
        }.getOrDefault(dateKey.takeLast(2))
    }

    fun startOfDayMillis(date: LocalDate = LocalDate.now()): Long {
        return date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    fun endOfDayMillis(date: LocalDate = LocalDate.now()): Long {
        return date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - 1L
    }

    fun millisUntilMidnight(now: LocalDateTime = LocalDateTime.now()): Long {
        val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay()
        return Duration.between(now, nextMidnight).toMillis().coerceAtLeast(0L)
    }

    fun currentMinuteOfDay(now: LocalTime = LocalTime.now()): Int {
        return now.hour * 60 + now.minute
    }

    fun isMinuteInWindow(minuteOfDay: Int, startMinute: Int, endMinute: Int): Boolean {
        return if (startMinute <= endMinute) {
            minuteOfDay in startMinute..endMinute
        } else {
            // Overnight window e.g. 22:00 (1320) to 07:00 (420)
            minuteOfDay >= startMinute || minuteOfDay <= endMinute
        }
    }

    fun formatMinuteOfDay(minuteOfDay: Int): String {
        val clamped = ((minuteOfDay % 1440) + 1440) % 1440
        val h = clamped / 60
        val m = clamped % 60
        return String.format("%02d:%02d", h, m)
    }

    fun formatDurationMillis(millis: Long): String {
        val totalMinutes = (millis / 60_000L).coerceAtLeast(0L)
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            totalMinutes > 0 -> "${totalMinutes}m"
            millis >= 1_000L -> "${millis / 1_000L}s"
            else -> "0m"
        }
    }

    fun formatCountdownMillis(millis: Long): String {
        val totalSeconds = (millis / 1_000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return String.format("%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe >= 1_073_741_824L -> String.format("%.2f GB", safe / 1_073_741_824.0)
            safe >= 1_048_576L -> String.format("%.1f MB", safe / 1_048_576.0)
            safe >= 1_024L -> "${safe / 1_024L} KB"
            else -> "$safe B"
        }
    }

    fun formatClockTime(epochMillis: Long): String {
        if (epochMillis <= 0L) return "--:--"
        return runCatching {
            val instant = java.time.Instant.ofEpochMilli(epochMillis)
            val ldt = LocalDateTime.ofInstant(instant, ZoneId.systemDefault())
            ldt.format(DateTimeFormatter.ofPattern("hh:mm a"))
        }.getOrDefault("--:--")
    }
}
