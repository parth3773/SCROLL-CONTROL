package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.PermissionStatus
import com.example.system.PermissionHelper
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldPrimary

@Composable
fun OnboardingPermissionsScreen(
    status: PermissionStatus,
    onRefresh: () -> Unit,
    onComplete: () -> Unit
) {
    val context = LocalContext.current

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onRefresh() }

    val activityRecognitionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onRefresh() }

    val phoneStateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onRefresh() }

    val nextMissingLabel = when {
        !status.usageAccessGranted -> "Step 1: Grant Usage Access"
        !status.accessibilityGranted -> "Step 2: Enable Scroll Control Accessibility"
        !status.overlayGranted -> "Step 3: Allow Floating Side Counter"
        !status.batteryOptimizationIgnored -> "Step 4: Disable Battery Restriction"
        !status.notificationsGranted -> "Step 5: Allow Notifications"
        !status.activityRecognitionGranted -> "Step 6: Allow Step Counter"
        !status.notificationListenerGranted -> "Step 7: Allow Notification Counter"
        !status.phoneStateGranted -> "Step 8: Allow Incoming Call Counter"
        else -> "All 8 Permissions Enabled!"
    }

    val openNextMissing: () -> Unit = {
        when {
            !status.usageAccessGranted -> PermissionHelper.openUsageAccessSettings(context)
            !status.accessibilityGranted -> runCatching {
                context.startActivity(PermissionHelper.accessibilitySettingsIntent())
            }
            !status.overlayGranted -> runCatching {
                context.startActivity(PermissionHelper.overlaySettingsIntent(context))
            }
            !status.batteryOptimizationIgnored -> PermissionHelper.openBatteryOptimizationDialog(context)
            !status.notificationsGranted -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            !status.activityRecognitionGranted -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    activityRecognitionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                }
            }
            !status.notificationListenerGranted -> runCatching {
                context.startActivity(PermissionHelper.notificationListenerSettingsIntent())
            }
            !status.phoneStateGranted -> phoneStateLauncher.launch(Manifest.permission.READ_PHONE_STATE)
            else -> onComplete()
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onComplete) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Column {
                            Text("Fast Permission Setup", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                text = "${status.grantedCount} of ${status.totalCount} ready • 100% local",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldPrimary
                            )
                        }
                    }
                    OutlinedButton(onClick = onRefresh) {
                        Text("Refresh")
                    }
                }
            }

            // Quick 1-Tap Next Missing Permission Card
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = EmeraldPrimary.copy(alpha = 0.14f)
                    ),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { status.grantedCount.toFloat() / status.totalCount.toFloat() },
                            color = EmeraldPrimary,
                            trackColor = EmeraldPrimary.copy(alpha = 0.2f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Button(
                            onClick = openNextMissing,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("quick_setup_next_button")
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color(0xFF021A12))
                            Spacer(Modifier.width(6.dp))
                            Text(nextMissingLabel, color = Color(0xFF021A12))
                        }
                    }
                }
            }

            item {
                PermissionCard(
                    title = "1. Usage Access (Required)",
                    reason = "Opens directly to Scroll Control Usage Access so screen time, data usage, and App Locker limits work accurately.",
                    icon = Icons.Rounded.QueryStats,
                    granted = status.usageAccessGranted,
                    actionLabel = "Open Usage Access Now",
                    onClick = { PermissionHelper.openUsageAccessSettings(context) }
                )
            }

            item {
                PermissionCard(
                    title = "2. Accessibility Service (Required)",
                    reason = "In Accessibility → Installed/Downloaded Apps, select \"Scroll Control\" and turn it ON. Enables live Reels/Shorts counting and blocking.",
                    icon = Icons.Rounded.AccessibilityNew,
                    granted = status.accessibilityGranted,
                    actionLabel = "Open Accessibility → Scroll Control",
                    secondaryActionLabel = "Android 13+ Restricted? Allow in App Info",
                    onSecondaryClick = {
                        runCatching { context.startActivity(PermissionHelper.appDetailsSettingsIntent(context)) }
                    },
                    onClick = {
                        runCatching { context.startActivity(PermissionHelper.accessibilitySettingsIntent()) }
                    }
                )
            }

            item {
                PermissionCard(
                    title = "3. Floating Side Counter (Display Over Apps)",
                    reason = "Shows the live real-time counting pill on the edge of your screen while watching Reels, Shorts, Stories, or Posts.",
                    icon = Icons.Rounded.Layers,
                    granted = status.overlayGranted,
                    actionLabel = "Allow Floating Counter",
                    onClick = {
                        runCatching { context.startActivity(PermissionHelper.overlaySettingsIntent(context)) }
                    }
                )
            }

            item {
                PermissionCard(
                    title = "4. Battery Optimization Exemption (1-Tap)",
                    reason = "Opens the direct system popup for Scroll Control so background timers, screen On/Off logs, and steps never stop.",
                    icon = Icons.Rounded.BatterySaver,
                    granted = status.batteryOptimizationIgnored,
                    actionLabel = "Allow Unrestricted Battery",
                    onClick = { PermissionHelper.openBatteryOptimizationDialog(context) }
                )
            }

            item {
                PermissionCard(
                    title = "5. Notifications",
                    reason = "Keeps the foreground wellbeing guard active and notifies you when Focus sessions complete.",
                    icon = Icons.Rounded.NotificationsActive,
                    granted = status.notificationsGranted,
                    actionLabel = "Allow Notifications",
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !status.notificationsGranted) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            runCatching { context.startActivity(PermissionHelper.appNotificationSettingsIntent(context)) }
                        }
                    }
                )
            }

            item {
                PermissionCard(
                    title = "6. Step Counter (Physical Activity)",
                    reason = "Reads your device's low-power hardware step sensor to record daily steps, distance, and calories locally.",
                    icon = Icons.Rounded.DirectionsWalk,
                    granted = status.activityRecognitionGranted,
                    actionLabel = "Allow Step Counter",
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            activityRecognitionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                        }
                    }
                )
            }

            item {
                PermissionCard(
                    title = "7. Notification Counter",
                    reason = "Counts how many notifications each app sends per day without reading or saving message text.",
                    icon = Icons.Rounded.NotificationsPaused,
                    granted = status.notificationListenerGranted,
                    actionLabel = "Enable Notification Counter",
                    onClick = {
                        runCatching { context.startActivity(PermissionHelper.notificationListenerSettingsIntent()) }
                    }
                )
            }

            item {
                PermissionCard(
                    title = "8. Incoming Call Counter",
                    reason = "Counts incoming phone calls per day for your Device & Health activity log.",
                    icon = Icons.Rounded.Call,
                    granted = status.phoneStateGranted,
                    actionLabel = "Allow Call Counter",
                    onClick = {
                        phoneStateLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                    }
                )
            }

            item {
                Button(
                    onClick = onComplete,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_continue_button")
                ) {
                    Text(
                        text = if (status.corePermissionsReady) "Continue to Dashboard" else "Continue (Setup Later)"
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    reason: String,
    icon: ImageVector,
    granted: Boolean,
    actionLabel: String,
    secondaryActionLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background((if (granted) EmeraldPrimary else CyanAccent).copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (granted) EmeraldPrimary else CyanAccent
                        )
                    }
                    Text(title, style = MaterialTheme.typography.titleMedium)
                }
                if (granted) {
                    Surface(
                        color = EmeraldPrimary.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Granted",
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Enabled",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldPrimary
                            )
                        }
                    }
                }
            }

            Text(
                text = reason,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!granted) {
                OutlinedButton(
                    onClick = onClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(actionLabel)
                }
                if (secondaryActionLabel != null && onSecondaryClick != null) {
                    OutlinedButton(
                        onClick = onSecondaryClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(secondaryActionLabel, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
