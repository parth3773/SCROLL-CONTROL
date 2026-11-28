package com.example.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.ScrollControlApp
import com.example.domain.model.BatteryLiveState
import com.example.system.PermissionHelper
import com.example.system.TimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MonitoringForegroundService : Service(), SensorEventListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var loopJob: Job? = null
    private var screenStateStartMs: Long = System.currentTimeMillis()
    private var chargingStartMs: Long = 0L
    private var isScreenCurrentlyOn: Boolean = true
    private var lastCallState: Int = TelephonyManager.CALL_STATE_IDLE

    private var sensorManager: SensorManager? = null
    private var telephonyManager: TelephonyManager? = null
    private var telephonyCallback: Any? = null

    @Suppress("DEPRECATION")
    private var legacyPhoneListener: PhoneStateListener? = null

    private val deviceEventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val app = applicationContext as? ScrollControlApp ?: return
            val now = System.currentTimeMillis()

            when (action) {
                Intent.ACTION_SCREEN_ON -> {
                    val prevStart = screenStateStartMs
                    isScreenCurrentlyOn = true
                    screenStateStartMs = now
                    scope.launch {
                        app.repository.recordScreenTransition(
                            turnedOn = true,
                            previousStateStartMs = prevStart,
                            nowMs = now
                        )
                    }
                }
                Intent.ACTION_SCREEN_OFF -> {
                    val prevStart = screenStateStartMs
                    isScreenCurrentlyOn = false
                    screenStateStartMs = now
                    scope.launch {
                        app.repository.recordScreenTransition(
                            turnedOn = false,
                            previousStateStartMs = prevStart,
                            nowMs = now
                        )
                    }
                }
                Intent.ACTION_USER_PRESENT -> {
                    scope.launch {
                        app.repository.recordPhoneUnlock(now)
                    }
                }
                Intent.ACTION_POWER_CONNECTED -> {
                    chargingStartMs = now
                    scope.launch {
                        app.repository.recordChargingConnected(now)
                    }
                }
                Intent.ACTION_POWER_DISCONNECTED -> {
                    val start = chargingStartMs
                    chargingStartMs = 0L
                    scope.launch {
                        app.repository.recordChargingDisconnected(start, now)
                    }
                }
                Intent.ACTION_BATTERY_CHANGED -> {
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
                    val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                    val pct = if (level >= 0) (level * 100 / scale) else 0
                    _batteryLiveState.value = BatteryLiveState(
                        levelPercent = pct,
                        isCharging = isCharging,
                        temperatureCelsius = tempTenths / 10f
                    )
                    if (isCharging && chargingStartMs == 0L) {
                        chargingStartMs = now
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        screenStateStartMs = System.currentTimeMillis()
        registerDeviceReceivers()
        registerStepSensor()
        registerPhoneCallTracker()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val initialNotification = buildStatusNotification("Local wellbeing guard active", null)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    initialNotification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, initialNotification)
            }
        }.onFailure {
            stopSelf()
            return START_NOT_STICKY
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

                        if (tickCount % 12 == 0) {
                            app.repository.syncSystemUsageStats(daysBack = 2)
                        }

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
                                    "Scroll Control active",
                                    "Tracking wellbeing, steps, battery & app limits locally"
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

    private fun registerDeviceReceivers() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        ContextCompat.registerReceiver(
            this,
            deviceEventReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    private fun registerStepSensor() {
        if (!PermissionHelper.hasActivityRecognitionPermission(this)) return
        val sm = getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return
        sensorManager = sm
        val stepCounter = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        if (stepCounter != null) {
            sm.registerListener(this, stepCounter, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_STEP_COUNTER) return
        val totalSinceBoot = event.values.firstOrNull()?.toLong() ?: return
        val app = applicationContext as? ScrollControlApp ?: return
        scope.launch {
            val delta = app.repository.preferences.computeStepDeltaAndSave(
                todayKey = TimeUtils.todayKey(),
                sensorTotalSteps = totalSinceBoot
            )
            if (delta > 0) {
                app.repository.recordStepsDelta(delta)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun registerPhoneCallTracker() {
        if (!PermissionHelper.hasPhoneStatePermission(this)) return
        val tm = getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager ?: return
        telephonyManager = tm

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val callback = CallStateCallbackApi31()
            telephonyCallback = callback
            runCatching { tm.registerTelephonyCallback(mainExecutor, callback) }
        } else {
            @Suppress("DEPRECATION")
            val listener = object : PhoneStateListener() {
                @Deprecated("Deprecated in Java")
                override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                    handleCallStateChanged(state)
                }
            }
            legacyPhoneListener = listener
            @Suppress("DEPRECATION")
            runCatching { tm.listen(listener, PhoneStateListener.LISTEN_CALL_STATE) }
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private inner class CallStateCallbackApi31 : TelephonyCallback(), TelephonyCallback.CallStateListener {
        override fun onCallStateChanged(state: Int) {
            handleCallStateChanged(state)
        }
    }

    private fun handleCallStateChanged(state: Int) {
        if (state == TelephonyManager.CALL_STATE_RINGING &&
            lastCallState != TelephonyManager.CALL_STATE_RINGING
        ) {
            val app = applicationContext as? ScrollControlApp
            if (app != null) {
                scope.launch {
                    app.repository.recordIncomingCall(System.currentTimeMillis())
                }
            }
        }
        lastCallState = state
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
        runCatching { unregisterReceiver(deviceEventReceiver) }
        runCatching { sensorManager?.unregisterListener(this) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val cb = telephonyCallback as? TelephonyCallback
            if (cb != null) {
                runCatching { telephonyManager?.unregisterTelephonyCallback(cb) }
            }
        } else {
            @Suppress("DEPRECATION")
            val listener = legacyPhoneListener
            if (listener != null) {
                @Suppress("DEPRECATION")
                runCatching { telephonyManager?.listen(listener, PhoneStateListener.LISTEN_NONE) }
            }
        }
        loopJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 4001
        private const val ALERT_NOTIFICATION_ID = 4002

        private val _batteryLiveState = MutableStateFlow(BatteryLiveState())
        val batteryLiveState: StateFlow<BatteryLiveState> = _batteryLiveState.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, MonitoringForegroundService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, MonitoringForegroundService::class.java))
        }
    }
}
