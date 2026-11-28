package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.repository.WellbeingRepository
import com.example.system.InstalledAppsProvider
import com.example.system.NetworkUsageHelper
import com.example.system.UsageStatsHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ScrollControlApp : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var database: AppDatabase
        private set
    lateinit var preferencesManager: PreferencesManager
        private set
    lateinit var repository: WellbeingRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        preferencesManager = PreferencesManager(this)
        repository = WellbeingRepository(
            context = this,
            database = database,
            preferences = preferencesManager,
            usageStatsHelper = UsageStatsHelper(this),
            networkUsageHelper = NetworkUsageHelper(this),
            installedAppsProvider = InstalledAppsProvider(this)
        )
        createNotificationChannels()
        applicationScope.launch {
            repository.ensureDefaultsSeeded()
            repository.syncSystemUsageStats(daysBack = 7)
        }
    }

    private fun createNotificationChannels() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val monitoringChannel = NotificationChannel(
            CHANNEL_MONITORING,
            getString(R.string.notification_channel_monitoring),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps focus timers, step tracking, and daily app limit enforcement active locally."
            setShowBadge(false)
        }
        val alertsChannel = NotificationChannel(
            CHANNEL_ALERTS,
            getString(R.string.notification_channel_alerts),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when a daily limit or focus session completes."
        }
        nm.createNotificationChannel(monitoringChannel)
        nm.createNotificationChannel(alertsChannel)
    }

    companion object {
        const val CHANNEL_MONITORING = "wellbeing_monitoring"
        const val CHANNEL_ALERTS = "wellbeing_alerts"
    }
}
