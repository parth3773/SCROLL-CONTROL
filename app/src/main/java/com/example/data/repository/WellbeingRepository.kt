package com.example.data.repository

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.AppDailyUsageEntity
import com.example.data.local.AppLockRuleEntity
import com.example.data.local.CategoryLimitEntity
import com.example.data.local.CategoryUsageEntity
import com.example.data.local.FocusModeConfigEntity
import com.example.data.local.FocusSessionRecordEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.UserPreferences
import com.example.domain.model.CategoryTrackerRow
import com.example.domain.model.ContentCategory
import com.example.domain.model.ContentKind
import com.example.domain.model.DailyChartPoint
import com.example.domain.model.DashboardSummary
import com.example.domain.model.FocusPresetType
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.ReportAppRow
import com.example.domain.model.ReportPeriod
import com.example.domain.model.ReportSnapshot
import com.example.domain.model.ThemeMode
import com.example.system.InstalledAppsProvider
import com.example.system.PermissionHelper
import com.example.system.TimeUtils
import com.example.system.UsageStatsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDate

class WellbeingRepository(
    private val context: Context,
    private val database: AppDatabase,
    val preferences: PreferencesManager,
    private val usageStatsHelper: UsageStatsHelper,
    val installedAppsProvider: InstalledAppsProvider
) {
    private val categoryUsageDao = database.categoryUsageDao()
    private val categoryLimitDao = database.categoryLimitDao()
    private val appDailyUsageDao = database.appDailyUsageDao()
    private val appLockRuleDao = database.appLockRuleDao()
    private val focusModeDao = database.focusModeDao()

    val userPreferencesFlow: Flow<UserPreferences> = preferences.preferencesFlow
    val appLockRulesFlow: Flow<List<AppLockRuleEntity>> = appLockRuleDao.observeAll()
    val focusModesFlow: Flow<List<FocusModeConfigEntity>> = focusModeDao.observeModes()
    val recentFocusSessionsFlow: Flow<List<FocusSessionRecordEntity>> = focusModeDao.observeRecentSessions()

    suspend fun ensureDefaultsSeeded() = withContext(Dispatchers.IO) {
        val defaultLimits = ContentCategory.entries.map { cat ->
            CategoryLimitEntity(
                categoryName = cat.name,
                dailyLimit = cat.defaultDailyLimit,
                isEnabled = cat != ContentCategory.OTHER_APPS,
                blockOnLimit = true
            )
        }
        categoryLimitDao.insertAllIgnore(defaultLimits)

        val defaultSocialCsv = ContentCategory.knownSocialPackages.joinToString(",")
        val defaultWorkCsv = (ContentCategory.knownSocialPackages + setOf(
            "com.zhiliaoapp.musically",
            "com.netflix.mediaclient",
            "tv.twitch.android.app",
            "com.discord"
        )).joinToString(",")

        val presets = listOf(
            FocusModeConfigEntity(
                id = "preset_study",
                name = "Study Mode",
                presetType = FocusPresetType.STUDY.name,
                durationMinutes = 50,
                blockedPackagesCsv = defaultSocialCsv,
                scheduleEnabled = false,
                scheduleStartMinute = 16 * 60,
                scheduleEndMinute = 18 * 60
            ),
            FocusModeConfigEntity(
                id = "preset_work",
                name = "Work Mode",
                presetType = FocusPresetType.WORK.name,
                durationMinutes = 90,
                blockedPackagesCsv = defaultWorkCsv,
                scheduleEnabled = false,
                scheduleStartMinute = 9 * 60,
                scheduleEndMinute = 12 * 60
            ),
            FocusModeConfigEntity(
                id = "preset_sleep",
                name = "Sleep Mode",
                presetType = FocusPresetType.SLEEP.name,
                durationMinutes = 480,
                blockedPackagesCsv = defaultWorkCsv,
                scheduleEnabled = false,
                scheduleStartMinute = 22 * 60 + 30,
                scheduleEndMinute = 7 * 60
            )
        )
        focusModeDao.insertModesIgnore(presets)
    }

    suspend fun syncSystemUsageStats(daysBack: Int = 7) = withContext(Dispatchers.IO) {
        if (!PermissionHelper.hasUsageStatsPermission(context)) return@withContext
        val today = LocalDate.now()
        for (offset in 0 until daysBack) {
            val targetDate = today.minusDays(offset.toLong())
            val dateKey = TimeUtils.todayKey(targetDate)
            val usageByPkg = usageStatsHelper.queryDailyAppUsageMillis(targetDate)
            if (usageByPkg.isEmpty()) continue

            val entities = usageByPkg.map { (pkg, millis) ->
                val existing = appDailyUsageDao.getOne(dateKey, pkg)
                val appName = existing?.appName ?: installedAppsProvider.getAppName(pkg)
                AppDailyUsageEntity(
                    dateKey = dateKey,
                    packageName = pkg,
                    appName = appName,
                    usageMillis = maxOf(millis, existing?.usageMillis ?: 0L),
                    launchCount = existing?.launchCount ?: 0,
                    isSocialOrDistracting = installedAppsProvider.isDistractingPackage(pkg),
                    lastUpdatedAt = System.currentTimeMillis()
                )
            }
            appDailyUsageDao.upsertAll(entities)
        }
    }

    suspend fun recordCategoryActivity(
        category: ContentCategory,
        addDetected: Int,
        addEstimated: Int,
        addSeconds: Long,
        addSessions: Int
    ) {
        val dateKey = TimeUtils.todayKey()
        categoryUsageDao.incrementCategoryStats(
            dateKey = dateKey,
            categoryName = category.name,
            addDetected = addDetected,
            addEstimated = addEstimated,
            addSeconds = addSeconds,
            addSessions = addSessions
        )
    }

    suspend fun recordAppForegroundTime(
        packageName: String,
        appName: String,
        addMillis: Long
    ) {
        if (addMillis <= 0L) return
        val dateKey = TimeUtils.todayKey()
        val existing = appDailyUsageDao.getOne(dateKey, packageName)
        val updated = if (existing == null) {
            AppDailyUsageEntity(
                dateKey = dateKey,
                packageName = packageName,
                appName = appName,
                usageMillis = addMillis,
                launchCount = 1,
                isSocialOrDistracting = installedAppsProvider.isDistractingPackage(packageName),
                lastUpdatedAt = System.currentTimeMillis()
            )
        } else {
            existing.copy(
                usageMillis = existing.usageMillis + addMillis,
                lastUpdatedAt = System.currentTimeMillis()
            )
        }
        appDailyUsageDao.upsert(updated)
    }

    fun observeTodayCategoryRows(): Flow<List<CategoryTrackerRow>> {
        val todayKey = TimeUtils.todayKey()
        return combine(
            categoryUsageDao.observeByDate(todayKey),
            categoryLimitDao.observeAll()
        ) { usageList, limitList ->
            mergeCategoryRows(usageList, limitList)
        }
    }

    fun observeDashboardSummary(): Flow<DashboardSummary> {
        val todayKey = TimeUtils.todayKey()
        return combine(
            observeTodayCategoryRows(),
            appDailyUsageDao.observeByDate(todayKey),
            appLockRuleDao.observeAll(),
            focusModeDao.observeSessionsByDate(todayKey),
            preferences.preferencesFlow
        ) { categories, appUsages, lockRules, focusSessions, prefs ->
            val totalScreenTimeMs = appUsages.sumOf { it.usageMillis }
            val totalReels = categories.filter { it.category.contentKind == ContentKind.REELS }.sumOf { it.totalCount }
            val totalPosts = categories.filter { it.category.contentKind == ContentKind.POSTS }.sumOf { it.totalCount }
            val totalStories = categories.filter { it.category.contentKind == ContentKind.STORIES }.sumOf { it.totalCount }
            val totalVideos = categories.filter { it.category.contentKind == ContentKind.VIDEOS }.sumOf { it.totalCount }

            val usageMap = appUsages.associateBy { it.packageName }
            val minuteOfDay = TimeUtils.currentMinuteOfDay()

            val lockedNames = lockRules.filter { rule ->
                if (!rule.isEnabled) return@filter false
                val outsideSchedule = rule.scheduleEnabled &&
                    !TimeUtils.isMinuteInWindow(
                        minuteOfDay,
                        rule.allowedStartMinuteOfDay,
                        rule.allowedEndMinuteOfDay
                    )
                val usedMins = ((usageMap[rule.packageName]?.usageMillis ?: 0L) / 60_000L).toInt()
                val limitExceeded = rule.lockOnLimitReached && rule.dailyLimitMinutes > 0 && usedMins >= rule.dailyLimitMinutes
                outsideSchedule || limitExceeded
            }.map { it.appName }

            val wastedMs = appUsages.filter { it.isSocialOrDistracting }.sumOf { it.usageMillis }
            val usedMinutes = (totalScreenTimeMs / 60_000L).toInt()
            val remainingMins = (prefs.dailyScreenGoalMinutes - usedMinutes).coerceAtLeast(0)
            val focusMinutesToday = (focusSessions.sumOf { it.completedSeconds } / 60L).toInt()

            DashboardSummary(
                totalScreenTimeMillis = totalScreenTimeMs,
                totalReelsWatched = totalReels,
                totalPostsScrolled = totalPosts,
                totalStoriesViewed = totalStories,
                totalVideosWatched = totalVideos,
                dailyGoalMinutes = prefs.dailyScreenGoalMinutes,
                remainingAllowedMinutes = remainingMins,
                lockedAppsCount = lockedNames.size,
                lockedAppNames = lockedNames,
                timeWastedMillis = wastedMs,
                focusMinutesToday = focusMinutesToday,
                dailyFocusGoalMinutes = prefs.dailyFocusGoalMinutes
            )
        }
    }

    fun observeReportSnapshot(period: ReportPeriod): Flow<ReportSnapshot> {
        val today = LocalDate.now()
        val targetKeys = when (period) {
            ReportPeriod.TODAY -> listOf(TimeUtils.todayKey(today))
            ReportPeriod.YESTERDAY -> listOf(TimeUtils.yesterdayKey(today))
            ReportPeriod.LAST_7_DAYS -> TimeUtils.lastNDaysKeys(7, today)
            ReportPeriod.LAST_30_DAYS, ReportPeriod.MONTHLY -> TimeUtils.lastNDaysKeys(30, today)
        }
        val yesterdayKey = TimeUtils.yesterdayKey(today)
        val allQueryKeys = (targetKeys + yesterdayKey + TimeUtils.todayKey(today)).distinct()

        return combine(
            appDailyUsageDao.observeByDates(allQueryKeys),
            categoryUsageDao.observeByDates(allQueryKeys),
            categoryLimitDao.observeAll()
        ) { allApps, allCats, limits ->
            val targetSet = targetKeys.toSet()
            val periodApps = allApps.filter { it.dateKey in targetSet }
            val periodCats = allCats.filter { it.dateKey in targetSet }

            val totalMs = periodApps.sumOf { it.usageMillis }
            val wastedMs = periodApps.filter { it.isSocialOrDistracting }.sumOf { it.usageMillis }

            val groupedApps = periodApps.groupBy { it.packageName }.map { (pkg, entries) ->
                ReportAppRow(
                    packageName = pkg,
                    appName = entries.firstOrNull()?.appName ?: pkg,
                    totalMillis = entries.sumOf { it.usageMillis },
                    isDistracting = entries.any { it.isSocialOrDistracting }
                )
            }.sortedByDescending { it.totalMillis }

            val topApp = groupedApps.firstOrNull()

            // Aggregate categories across the period
            val catUsageAggregated = periodCats.groupBy { it.categoryName }.map { (catName, entries) ->
                CategoryUsageEntity(
                    dateKey = period.name,
                    categoryName = catName,
                    detectedCount = entries.sumOf { it.detectedCount },
                    estimatedCount = entries.sumOf { it.estimatedCount },
                    usageSeconds = entries.sumOf { it.usageSeconds },
                    sessionsCount = entries.sumOf { it.sessionsCount }
                )
            }
            val mergedCategories = mergeCategoryRows(catUsageAggregated, limits)
                .sortedByDescending { it.totalCount }

            val trendKeys = if (period == ReportPeriod.TODAY || period == ReportPeriod.YESTERDAY) {
                TimeUtils.lastNDaysKeys(7, today)
            } else {
                targetKeys
            }
            val dailyTrend = trendKeys.map { key ->
                val dayApps = allApps.filter { it.dateKey == key }
                val dayCats = allCats.filter { it.dateKey == key }
                DailyChartPoint(
                    dateKey = key,
                    shortLabel = TimeUtils.shortLabelForDateKey(key),
                    totalMillis = dayApps.sumOf { it.usageMillis },
                    distractingMillis = dayApps.filter { it.isSocialOrDistracting }.sumOf { it.usageMillis },
                    totalItems = dayCats.sumOf { it.detectedCount + it.estimatedCount }
                )
            }

            // Honest daily improvement percentage: positive = less distracting screen time today vs yesterday
            val todayDistracting = allApps
                .filter { it.dateKey == TimeUtils.todayKey(today) && it.isSocialOrDistracting }
                .sumOf { it.usageMillis }
            val yesterdayDistracting = allApps
                .filter { it.dateKey == yesterdayKey && it.isSocialOrDistracting }
                .sumOf { it.usageMillis }

            val improvementPct = if (yesterdayDistracting > 60_000L) {
                (((yesterdayDistracting - todayDistracting).toFloat() / yesterdayDistracting.toFloat()) * 100f)
            } else {
                null
            }

            ReportSnapshot(
                period = period,
                totalScreenTimeMillis = totalMs,
                timeWastedMillis = wastedMs,
                mostUsedAppName = topApp?.appName,
                mostUsedAppMillis = topApp?.totalMillis ?: 0L,
                improvementPercentage = improvementPct,
                appBreakdown = groupedApps.take(15),
                categoryBreakdown = mergedCategories,
                dailyTrend = dailyTrend
            )
        }
    }

    suspend fun getInstalledAppsWithTodayUsage(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val todayKey = TimeUtils.todayKey()
        val systemUsage = if (PermissionHelper.hasUsageStatsPermission(context)) {
            usageStatsHelper.queryDailyAppUsageMillis(LocalDate.now())
        } else {
            emptyMap()
        }
        val roomUsage = appDailyUsageDao.observeByDate(todayKey).first()
            .associate { it.packageName to it.usageMillis }
        val mergedUsage = HashMap<String, Long>(roomUsage)
        for ((pkg, ms) in systemUsage) {
            mergedUsage[pkg] = maxOf(ms, mergedUsage[pkg] ?: 0L)
        }
        installedAppsProvider.getLaunchableApps(mergedUsage)
    }

    suspend fun updateCategoryLimit(
        category: ContentCategory,
        dailyLimit: Int,
        isEnabled: Boolean,
        blockOnLimit: Boolean
    ) {
        categoryLimitDao.upsert(
            CategoryLimitEntity(
                categoryName = category.name,
                dailyLimit = dailyLimit.coerceIn(1, 500),
                isEnabled = isEnabled,
                blockOnLimit = blockOnLimit
            )
        )
    }

    suspend fun saveAppLockRule(rule: AppLockRuleEntity) {
        appLockRuleDao.upsert(rule.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteAppLockRule(packageName: String) {
        appLockRuleDao.deleteByPackage(packageName)
    }

    suspend fun saveFocusMode(mode: FocusModeConfigEntity) {
        focusModeDao.upsertMode(mode)
    }

    suspend fun deleteFocusMode(modeId: String) {
        focusModeDao.deleteMode(modeId)
    }

    suspend fun startFocusSession(mode: FocusModeConfigEntity) {
        val blocked = mode.blockedPackagesCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
        preferences.startFocusSession(
            modeId = mode.id,
            modeName = mode.name,
            durationMinutes = mode.durationMinutes,
            blockedPackages = blocked
        )
    }

    suspend fun stopFocusSession(wasEmergencyUnlocked: Boolean) {
        val active = preferences.getSnapshot().activeFocus
        if (active.startedAtMillis > 0L) {
            val now = System.currentTimeMillis()
            val elapsedSec = ((now - active.startedAtMillis) / 1_000L).coerceAtLeast(0L)
            focusModeDao.insertSession(
                FocusSessionRecordEntity(
                    dateKey = TimeUtils.todayKey(),
                    modeName = active.modeName.ifBlank { "Focus Session" },
                    startedAt = active.startedAtMillis,
                    endedAt = now,
                    targetDurationMinutes = active.targetDurationMinutes,
                    completedSeconds = elapsedSec,
                    wasEmergencyUnlocked = wasEmergencyUnlocked
                )
            )
        }
        preferences.stopFocusSession()
    }

    suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)

    private fun mergeCategoryRows(
        usageList: List<CategoryUsageEntity>,
        limitList: List<CategoryLimitEntity>
    ): List<CategoryTrackerRow> {
        val usageMap = usageList.associateBy { it.categoryName }
        val limitMap = limitList.associateBy { it.categoryName }

        return ContentCategory.entries.map { category ->
            val u = usageMap[category.name]
            val l = limitMap[category.name]
            CategoryTrackerRow(
                category = category,
                detectedCount = u?.detectedCount ?: 0,
                estimatedCount = u?.estimatedCount ?: 0,
                usageSeconds = u?.usageSeconds ?: 0L,
                sessionsCount = u?.sessionsCount ?: 0,
                dailyLimit = l?.dailyLimit ?: category.defaultDailyLimit,
                isLimitEnabled = l?.isEnabled ?: (category != ContentCategory.OTHER_APPS),
                blockOnLimit = l?.blockOnLimit ?: true
            )
        }
    }
}
