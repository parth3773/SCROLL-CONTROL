package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppDailyUsageEntity
import com.example.data.local.DailyDeviceStatsEntity
import com.example.data.local.PhoneTimelineEventEntity
import com.example.domain.model.BatteryLiveState
import com.example.system.TimeUtils
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusWarning

@Composable
fun DeviceHealthScreen(
    deviceStats: DailyDeviceStatsEntity,
    dailyStepGoal: Int,
    batteryLive: BatteryLiveState,
    appTelemetry: List<AppDailyUsageEntity>,
    timelineEvents: List<PhoneTimelineEventEntity>,
    onBack: () -> Unit
) {
    val stepProgress = (deviceStats.stepsCount.toFloat() / dailyStepGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
    val distanceKm = deviceStats.stepsCount * 0.00075f
    val calories = (deviceStats.stepsCount * 0.04f).toInt()

    val topDataApps = appTelemetry
        .filter { it.mobileBytes + it.wifiBytes > 0L }
        .sortedByDescending { it.mobileBytes + it.wifiBytes }
        .take(8)

    val topBatteryApps = appTelemetry
        .filter { it.batteryDrainPercent > 0f || it.usageMillis >= 60_000L }
        .sortedWith(compareByDescending<AppDailyUsageEntity> { it.batteryDrainPercent }.thenByDescending { it.usageMillis })
        .take(8)

    val topOpenedApps = appTelemetry
        .filter { it.launchCount > 0 || it.notificationsCount > 0 }
        .sortedByDescending { it.launchCount }
        .take(8)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text("Device & Health Insights", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Offline-first daily record • ${deviceStats.dateKey}",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldPrimary
                        )
                    }
                }
            }

            // Health & Step Counter Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.DirectionsWalk, contentDescription = null, tint = EmeraldPrimary)
                                Text("Step Counter & Health", style = MaterialTheme.typography.titleLarge)
                            }
                            Text(
                                text = "${deviceStats.stepsCount} / $dailyStepGoal",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldPrimary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { stepProgress },
                            color = EmeraldPrimary,
                            trackColor = EmeraldPrimary.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = String.format("Distance: %.2f km", distanceKm),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Est. $calories kcal burned",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Phone Activity Counters Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DeviceCounterTile(
                            title = "Lock Opened",
                            value = "${deviceStats.unlockCount}x",
                            subtitle = "On ${deviceStats.screenOnCount}x • Off ${deviceStats.screenOffCount}x",
                            icon = Icons.Rounded.LockOpen,
                            accent = CyanAccent,
                            modifier = Modifier.weight(1f)
                        )
                        DeviceCounterTile(
                            title = "Screen Taps & Scrolls",
                            value = "${deviceStats.touchCount}",
                            subtitle = "On ${TimeUtils.formatDurationMillis(deviceStats.screenOnSeconds * 1000L)}",
                            icon = Icons.Rounded.TouchApp,
                            accent = IndigoAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DeviceCounterTile(
                            title = "Notifications",
                            value = "${deviceStats.notificationsCount}",
                            subtitle = "Incoming alerts today",
                            icon = Icons.Rounded.Notifications,
                            accent = StatusWarning,
                            modifier = Modifier.weight(1f)
                        )
                        DeviceCounterTile(
                            title = "Incoming Calls",
                            value = "${deviceStats.incomingCallsCount}",
                            subtitle = "Calls received today",
                            icon = Icons.Rounded.Call,
                            accent = EmeraldPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Battery & Charging Summary
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = EmeraldPrimary)
                                Text("Battery & Charging", style = MaterialTheme.typography.titleLarge)
                            }
                            if (batteryLive.levelPercent > 0) {
                                Surface(
                                    color = EmeraldPrimary.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "${batteryLive.levelPercent}% ${if (batteryLive.isCharging) "⚡" else ""}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = EmeraldPrimary,
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Charging cycles today: ${deviceStats.chargingCount}x",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Charged: ${TimeUtils.formatDurationMillis(deviceStats.chargingSeconds * 1000L)}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldPrimary
                            )
                        }
                        if (topBatteryApps.isNotEmpty()) {
                            Text(
                                text = "App Runtime & Measured Foreground Battery Drain:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            topBatteryApps.forEach { app ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${TimeUtils.formatDurationMillis(app.usageMillis)} • -${app.batteryDrainPercent.toInt()}%",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (app.batteryDrainPercent >= 5f) StatusDanger else CyanAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Network Data Usage (Mobile & Wi-Fi)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.DataUsage, contentDescription = null, tint = CyanAccent)
                            Text("Data Usage (Mobile & Wi-Fi)", style = MaterialTheme.typography.titleLarge)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Mobile: ${TimeUtils.formatBytes(deviceStats.mobileDataBytes)}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelLarge,
                                color = StatusWarning
                            )
                            Text(
                                text = "Wi-Fi: ${TimeUtils.formatBytes(deviceStats.wifiDataBytes)}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelLarge,
                                color = CyanAccent
                            )
                        }
                        if (topDataApps.isEmpty()) {
                            Text(
                                text = "Grant Usage Access to view per-app Mobile & Wi-Fi data usage.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            topDataApps.forEach { app ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = TimeUtils.formatBytes(app.mobileBytes + app.wifiBytes),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CyanAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // App Opens & Notification Count per App
            if (topOpenedApps.isNotEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = IndigoAccent)
                                Text("App Opens & Alerts", style = MaterialTheme.typography.titleLarge)
                            }
                            topOpenedApps.forEach { app ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${app.launchCount} opens • ${app.notificationsCount} alerts",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = IndigoAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Exact Time-to-Time Phone On/Off, Unlock & Charging Timeline
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Phone On/Off & Event Timeline", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Screen Off total: ${TimeUtils.formatDurationMillis(deviceStats.screenOffSeconds * 1000L)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (timelineEvents.isEmpty()) {
                            Text(
                                text = "Screen On/Off windows, phone unlocks, charging sessions, and calls will appear here automatically.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(timelineEvents.take(30), key = { it.id }) { event ->
                val dotColor = when (event.eventType) {
                    "SCREEN_OFF_PERIOD" -> IndigoAccent
                    "SCREEN_ON_PERIOD" -> CyanAccent
                    "CHARGING_START", "CHARGING_END" -> EmeraldPrimary
                    "CALL" -> StatusWarning
                    else -> MaterialTheme.colorScheme.primary
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(event.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = event.detail,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun DeviceCounterTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
                Text(
                    text = value,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
