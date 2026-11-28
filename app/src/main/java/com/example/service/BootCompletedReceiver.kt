package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.ScrollControlApp
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val app = context.applicationContext as? ScrollControlApp ?: return
            val pendingResult = goAsync()
            app.applicationScope.launch {
                runCatching {
                    val prefs = app.repository.preferences.getSnapshot()
                    if (prefs.monitoringServiceEnabled || prefs.activeFocus.isActive) {
                        runCatching { MonitoringForegroundService.start(context) }
                    }
                }
                pendingResult.finish()
            }
        }
    }
}
