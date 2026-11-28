package com.example.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.ScrollControlApp
import com.example.system.TimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MonitoringForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var loopJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val initialNotification = buildStatusNotification("Local wellbeing guard active", null)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotification)
        }

        if (loopJob == null) {
            loopJob = scope.launch {
                var tickCount = 0
                while (isActive) {
                    val app = applicationContext as? ScrollControlApp
                    if (app != null) {
                        val prefs = app.repository.preferences.getSnapshot()
                        if (!prefs.monitoringServiceEnabled && !prefs.activeFocus.isActive) {
                            stopSelf()
                            break
                        }

                        // Sync UsageStats every 60 seconds
                        if (tickCount % 12 == 0) {
                            app.repository.syncSystemUsageStats(daysBack = 2)
                        }

                        // Check if an active Focus Mode just completed naturally
                        val activeFocus = prefs.activeFocus
                        if (activeFocus.startedAtMillis > 0L && activeFocus.endsAtMillis > 0L) {
                            val remaining = activeFocus.endsAtMillis - System.currentTimeMillis()
                            if (remaining <= 0L && activeFocus.modeName.isNotBlank()) {
                                app.repository.stopFocusSession(wasEmergencyUnlocked = false)
                                postFocusCompletedNotification(activeFocus.modeName)
                            } else if (remaining > 0L) {
                                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                                nm.notify(
                                    NOTIFICATION_ID,
                                    buildStatusNotification(
                                        "${activeFocus.modeName} active",
                                        "Remaining: ${TimeUtils.formatCountdownMillis(remaining)}"
                                    )
                                )
                            }
                        } else if (tickCount % 12 == 0) {
                            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                            nm.notify(
                                NOTIFICATION_ID,
                                buildStatusNotification(
                                    "Scroll Control AI active",
                                    "Monitoring limits & schedules strictly on-device"
                                )
                            )
                        }
                    }
                    tickCount++
                    delay(5_000L)
                }
            }
        }
        return START_STICKY
    }

    private fun buildStatusNotification(title: String, subtitle: String?): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, ScrollControlApp.CHANNEL_MONITORING)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle(title)
            .setContentText(subtitle ?: "On-device digital wellbeing protection")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .build()
    }

    private fun postFocusCompletedNotification(modeName: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val openIntent = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, ScrollControlApp.CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle("$modeName Complete")
            .setContentText("Great focus! Your session has been saved to Reports.")
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        nm.notify(ALERT_NOTIFICATION_ID, notification)
    }

    override fun onDestroy() {
        loopJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 4001
        private const val ALERT_NOTIFICATION_ID = 4002

        fun start(context: Context) {
            val intent = Intent(context, MonitoringForegroundService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, MonitoringForegroundService::class.java))
        }
    }
}
