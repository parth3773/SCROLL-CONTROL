package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.os.BatteryManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.ScrollControlApp
import com.example.domain.model.BlockReason
import com.example.domain.model.ContentCategory
import com.example.system.ClassificationResult
import com.example.system.ContentClassifier
import com.example.system.CountQuality
import com.example.system.LockEvaluator
import com.example.system.ScrollItemDeduplicator
import com.example.system.TimeUtils
import com.example.system.UiNodeSignals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class ScrollControlAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val classifier = ContentClassifier()
    private val deduplicator = ScrollItemDeduplicator()
    private var floatingOverlay: FloatingCounterOverlay? = null

    @Volatile
    private var lastInspectionAtMs = 0L

    @Volatile
    private var lastTouchRecordedAtMs = 0L

    @Volatile
    private var pendingTouchDelta = 0

    @Volatile
    private var currentForegroundPkg: String = ""

    @Volatile
    private var currentSessionStartMs: Long = 0L

    @Volatile
    private var sessionStartBatteryPct: Int = -1

    @Volatile
    private var currentCategory: ContentCategory? = null

    @Volatile
    private var lastLockLaunchMs = 0L

    @Volatile
    private var lastBlockedPkg = ""

    private val ignoredPackages = setOf(
        "com.android.systemui",
        "com.google.android.inputmethod.latin",
        "com.samsung.android.honeyboard",
        "com.android.launcher",
        "com.google.android.apps.nexuslauncher"
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        currentSessionStartMs = System.currentTimeMillis()
        sessionStartBatteryPct = readBatteryPercent()
        floatingOverlay = FloatingCounterOverlay(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val pkg = event.packageName?.toString() ?: return
        val now = System.currentTimeMillis()

        // Count real taps & scroll gestures across device
        if (event.eventType == AccessibilityEvent.TYPE_VIEW_CLICKED ||
            event.eventType == AccessibilityEvent.TYPE_VIEW_LONG_CLICKED ||
            event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED
        ) {
            if (now - lastTouchRecordedAtMs >= 160L) {
                lastTouchRecordedAtMs = now
                pendingTouchDelta++
                if (pendingTouchDelta >= 5) {
                    val flush = pendingTouchDelta
                    pendingTouchDelta = 0
                    val app = applicationContext as? ScrollControlApp
                    if (app != null) {
                        serviceScope.launch { app.repository.recordTouchInteractions(flush) }
                    }
                }
            }
        }

        if (pkg == packageName || pkg in ignoredPackages) {
            if (pkg == packageName || pkg.contains("launcher", ignoreCase = true)) {
                floatingOverlay?.hide()
            }
            return
        }

        val isWindowSwitch = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        val isScroll = event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED

        if (pkg != currentForegroundPkg) {
            flushElapsedSession(now, incrementNewLaunch = true, nextPkg = pkg)
            currentForegroundPkg = pkg
            currentSessionStartMs = now
            sessionStartBatteryPct = readBatteryPercent()
            currentCategory = null
        }

        if (!isWindowSwitch && !isScroll && (now - lastInspectionAtMs) < 420L) {
            return
        }
        lastInspectionAtMs = now

        val root = runCatching { rootInActiveWindow }.getOrNull()
        val signals = collectSignals(pkg, event, root)
        val classification = classifier.classify(signals)

        serviceScope.launch {
            handleClassificationAndBlocking(pkg, classification, isWindowSwitch, now)
        }
    }

    private suspend fun handleClassificationAndBlocking(
        pkg: String,
        classification: ClassificationResult,
        isWindowSwitch: Boolean,
        now: Long
    ) {
        val app = applicationContext as? ScrollControlApp ?: return
        val repo = app.repository
        val db = app.database
        val dateKey = TimeUtils.todayKey()
        val prefs = repo.preferences.getSnapshot()

        val detectedCat = classification.category
        var categoryCountAfterUpdate = 0
        var categorySeconds = 0L

        if (detectedCat != null) {
            val isNewCategorySession = isWindowSwitch || (detectedCat != currentCategory)
            currentCategory = detectedCat

            val quality = deduplicator.evaluateItem(classification, now)
            val addDetected = if (quality == CountQuality.DETECTED) 1 else 0
            val addEstimated = if (quality == CountQuality.ESTIMATED) 1 else 0
            val addSessions = if (isNewCategorySession) 1 else 0

            if (addDetected > 0 || addEstimated > 0 || addSessions > 0) {
                repo.recordCategoryActivity(
                    category = detectedCat,
                    addDetected = addDetected,
                    addEstimated = addEstimated,
                    addSeconds = 0L,
                    addSessions = addSessions
                )
            }

            val updatedRow = db.categoryUsageDao().getOne(dateKey, detectedCat.name)
            categoryCountAfterUpdate = (updatedRow?.detectedCount ?: 0) + (updatedRow?.estimatedCount ?: 0)
            categorySeconds = updatedRow?.usageSeconds ?: 0L
        } else if (isWindowSwitch) {
            currentCategory = null
            floatingOverlay?.hide()
        }

        val appRule = db.appLockRuleDao().getOne(pkg)
        val catLimit = detectedCat?.let { db.categoryLimitDao().getOne(it.name) }
        val appUsageMs = db.appDailyUsageDao().getOne(dateKey, pkg)?.usageMillis ?: 0L
        val scheduledModes = db.focusModeDao().getModesOnce()
        val appLabel = appRule?.appName ?: repo.installedAppsProvider.getAppName(pkg)

        val blockReason = LockEvaluator.evaluateBlock(
            packageName = pkg,
            appName = appLabel,
            detectedCategory = detectedCat,
            categoryTotalCount = categoryCountAfterUpdate,
            categoryLimit = catLimit,
            appLockRule = appRule,
            appTodayUsageMillis = appUsageMs,
            activeFocus = prefs.activeFocus,
            scheduledFocusModes = scheduledModes,
            nowMillis = now
        )

        if (blockReason != null) {
            floatingOverlay?.hide()
            triggerLockScreen(pkg, blockReason, now)
        } else if (detectedCat != null && prefs.floatingCounterEnabled) {
            floatingOverlay?.showOrUpdate(
                category = detectedCat,
                count = categoryCountAfterUpdate,
                limit = catLimit?.dailyLimit ?: detectedCat.defaultDailyLimit,
                isLimitEnabled = catLimit?.isEnabled ?: false,
                elapsedSeconds = categorySeconds + ((now - currentSessionStartMs) / 1000L).coerceAtLeast(0L)
            )
        }
    }

    private fun triggerLockScreen(pkg: String, reason: BlockReason, now: Long) {
        if (pkg == lastBlockedPkg && (now - lastLockLaunchMs) < 1500L) {
            return
        }
        lastBlockedPkg = pkg
        lastLockLaunchMs = now

        val intent = LockScreenActivity.createIntent(this, reason)
        runCatching { startActivity(intent) }.onFailure {
            performGlobalAction(GLOBAL_ACTION_HOME)
        }
    }

    private fun flushElapsedSession(
        now: Long,
        incrementNewLaunch: Boolean,
        nextPkg: String? = null
    ) {
        val pkg = currentForegroundPkg
        val start = currentSessionStartMs
        val cat = currentCategory
        val startBat = sessionStartBatteryPct
        val endBat = readBatteryPercent()
        val drainPct = if (startBat >= 0 && endBat >= 0 && startBat > endBat) {
            (startBat - endBat).toFloat()
        } else 0f

        val app = applicationContext as? ScrollControlApp ?: return

        if (pkg.isNotBlank() && start > 0L && now > start) {
            val elapsedMs = (now - start).coerceAtMost(30 * 60_000L)
            if (elapsedMs >= 1000L || drainPct > 0f) {
                serviceScope.launch {
                    val label = app.repository.installedAppsProvider.getAppName(pkg)
                    app.repository.recordAppForegroundSession(
                        packageName = pkg,
                        appName = label,
                        addMillis = elapsedMs,
                        batteryDrainDeltaPercent = drainPct,
                        incrementLaunch = false
                    )
                    if (cat != null && elapsedMs >= 1000L) {
                        app.repository.recordCategoryActivity(
                            category = cat,
                            addDetected = 0,
                            addEstimated = 0,
                            addSeconds = elapsedMs / 1000L,
                            addSessions = 0
                        )
                    }
                }
            }
        }

        if (incrementNewLaunch && !nextPkg.isNullOrBlank()) {
            serviceScope.launch {
                val label = app.repository.installedAppsProvider.getAppName(nextPkg)
                app.repository.recordAppForegroundSession(
                    packageName = nextPkg,
                    appName = label,
                    addMillis = 0L,
                    batteryDrainDeltaPercent = 0f,
                    incrementLaunch = true
                )
            }
        }
    }

    private fun readBatteryPercent(): Int {
        return runCatching {
            val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        }.getOrDefault(-1)
    }

    private fun collectSignals(
        pkg: String,
        event: AccessibilityEvent,
        root: AccessibilityNodeInfo?
    ): UiNodeSignals {
        val viewIds = ArrayList<String>(24)
        val texts = ArrayList<String>(24)
        val descs = ArrayList<String>(24)

        event.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let { descs.add(it) }
        for (item in event.text) {
            item?.toString()?.takeIf { it.isNotBlank() }?.let { texts.add(it) }
        }

        if (root != null) {
            val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
            queue.add(root to 0)
            var visited = 0
            while (queue.isNotEmpty() && visited < 55) {
                val (node, depth) = queue.removeFirst()
                visited++
                node.viewIdResourceName?.let { viewIds.add(it) }
                node.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let { descs.add(it) }
                node.text?.toString()?.takeIf { it.isNotBlank() }?.let { texts.add(it) }

                if (depth < 8) {
                    val count = node.childCount.coerceAtMost(12)
                    for (i in 0 until count) {
                        node.getChild(i)?.let { queue.add(it to depth + 1) }
                    }
                }
            }
        }

        return UiNodeSignals(
            packageName = pkg,
            className = event.className?.toString().orEmpty(),
            viewIds = viewIds,
            visibleTexts = texts,
            contentDescriptions = descs,
            scrollFromIndex = event.fromIndex,
            scrollToIndex = event.toIndex,
            scrollDeltaY = event.scrollDeltaY
        )
    }

    override fun onInterrupt() {
        floatingOverlay?.hide()
        flushElapsedSession(System.currentTimeMillis(), incrementNewLaunch = false)
    }

    override fun onDestroy() {
        floatingOverlay?.hide()
        if (pendingTouchDelta > 0) {
            val flush = pendingTouchDelta
            pendingTouchDelta = 0
            (applicationContext as? ScrollControlApp)?.let { app ->
                serviceScope.launch { app.repository.recordTouchInteractions(flush) }
            }
        }
        flushElapsedSession(System.currentTimeMillis(), incrementNewLaunch = false)
        serviceScope.cancel()
        super.onDestroy()
    }
}
