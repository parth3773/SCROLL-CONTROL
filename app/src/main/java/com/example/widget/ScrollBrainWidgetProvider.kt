package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.domain.model.BrainConditionSnapshot
import com.example.domain.model.BrainConditionState
import com.example.domain.model.BrainMoodEvaluator
import com.example.domain.model.ContentCategory
import com.example.system.TimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ScrollBrainWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        widgetScope.launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val pendingResult = goAsync()
            widgetScope.launch {
                try {
                    val mgr = AppWidgetManager.getInstance(context)
                    val ids = mgr.getAppWidgetIds(ComponentName(context, ScrollBrainWidgetProvider::class.java))
                    if (ids.isNotEmpty()) {
                        updateWidgets(context, mgr, ids)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_BRAIN_WIDGET"
        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun requestUpdate(context: Context) {
            widgetScope.launch {
                runCatching {
                    val mgr = AppWidgetManager.getInstance(context)
                    val ids = mgr.getAppWidgetIds(
                        ComponentName(context, ScrollBrainWidgetProvider::class.java)
                    )
                    if (ids.isNotEmpty()) {
                        updateWidgets(context, mgr, ids)
                    }
                }
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            return runCatching {
                val mgr = AppWidgetManager.getInstance(context)
                if (!mgr.isRequestPinAppWidgetSupported) {
                    false
                } else {
                    val provider = ComponentName(context, ScrollBrainWidgetProvider::class.java)
                    mgr.requestPinAppWidget(provider, null, null)
                }
            }.getOrDefault(false)
        }

        private suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            if (appWidgetIds.isEmpty()) return
            val todayKey = TimeUtils.todayKey()
            val db = AppDatabase.getInstance(context)
            val prefs = PreferencesManager(context).getSnapshot()
            val rows = db.categoryUsageDao().getByDateOnce(todayKey)
            val byName = rows.associateBy { it.categoryName }

            fun countFor(cat: ContentCategory): Int {
                val r = byName[cat.name] ?: return 0
                return r.detectedCount + r.estimatedCount
            }

            val igReels = countFor(ContentCategory.INSTAGRAM_REELS)
            val ytShorts = countFor(ContentCategory.YOUTUBE_SHORTS)
            val fbReels = countFor(ContentCategory.FACEBOOK_REELS)
            val spotlight = countFor(ContentCategory.SNAPCHAT_SPOTLIGHT)

            val snapshot = BrainMoodEvaluator.evaluate(
                instagramReels = igReels,
                youtubeShorts = ytShorts,
                facebookReels = fbReels,
                spotlightCount = spotlight,
                targetCount = prefs.dailyReelsShortsTarget
            )

            val views = buildRemoteViews(context, snapshot)
            for (appWidgetId in appWidgetIds) {
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun buildRemoteViews(
            context: Context,
            snapshot: BrainConditionSnapshot
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_scroll_brain)

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPendingIntent = PendingIntent.getActivity(
                context,
                100,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPendingIntent)

            val refreshIntent = Intent(context, ScrollBrainWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                101,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPendingIntent)

            views.setTextViewText(
                R.id.widget_counter_text,
                "${snapshot.watchedCount} / ${snapshot.targetCount}"
            )
            views.setTextViewText(
                R.id.widget_breakdown_text,
                "IG Reels: ${snapshot.instagramReels}  •  YT Shorts: ${snapshot.youtubeShorts}"
            )
            views.setTextViewText(R.id.widget_status_message, snapshot.statusMessage)
            views.setTextColor(R.id.widget_status_message, snapshot.state.accentHex)

            views.setTextViewText(R.id.widget_mood_badge, snapshot.state.badgeText)
            views.setTextColor(R.id.widget_mood_badge, snapshot.state.accentHex)

            val (brainDrawable, badgeBg, visibleProgressId) = when (snapshot.state) {
                BrainConditionState.THRIVING -> Triple(
                    R.drawable.ic_brain_thriving,
                    R.drawable.widget_badge_thriving,
                    R.id.widget_progress_thriving
                )
                BrainConditionState.HAPPY -> Triple(
                    R.drawable.ic_brain_happy,
                    R.drawable.widget_badge_happy,
                    R.id.widget_progress_happy
                )
                BrainConditionState.SAD -> Triple(
                    R.drawable.ic_brain_sad,
                    R.drawable.widget_badge_sad,
                    R.id.widget_progress_sad
                )
                BrainConditionState.OVERLOADED -> Triple(
                    R.drawable.ic_brain_overloaded,
                    R.drawable.widget_badge_overloaded,
                    R.id.widget_progress_overloaded
                )
            }

            views.setImageViewResource(R.id.widget_brain_image, brainDrawable)
            views.setInt(R.id.widget_mood_badge, "setBackgroundResource", badgeBg)

            val progressIds = listOf(
                R.id.widget_progress_thriving,
                R.id.widget_progress_happy,
                R.id.widget_progress_sad,
                R.id.widget_progress_overloaded
            )
            val progressValue = snapshot.progressPercent.coerceIn(0, 100)
            for (id in progressIds) {
                if (id == visibleProgressId) {
                    views.setViewVisibility(id, View.VISIBLE)
                    views.setProgressBar(id, 100, progressValue, false)
                } else {
                    views.setViewVisibility(id, View.GONE)
                }
            }

            return views
        }
    }
}
