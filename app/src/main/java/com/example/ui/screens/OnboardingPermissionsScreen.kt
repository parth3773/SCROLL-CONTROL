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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    ) {
        onRefresh()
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
                            Text("Permission Setup", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                text = "Transparent on-device permissions",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    TextButtonRefresh(onRefresh = onRefresh)
                }
            }

            item {
                PermissionCard(
                    title = "1. Usage Access (Required)",
                    reason = "Reads daily app screen time accurately for your Dashboard, App Locker timers, and 30-day Reports.",
                    icon = Icons.Rounded.QueryStats,
                    granted = status.usageAccessGranted,
                    actionLabel = "Grant Usage Access",
                    onClick = {
                        runCatching { context.startActivity(PermissionHelper.usageAccessSettingsIntent()) }
                    }
                )
            }

            item {
                PermissionCard(
                    title = "2. Accessibility Service (Required)",
                    reason = "Identifies active social feeds (Reels, Shorts, Stories, Posts) and shows the Lock Screen when a limit or Focus Mode triggers. Data never leaves your device.",
                    icon = Icons.Rounded.AccessibilityNew,
                    granted = status.accessibilityGranted,
                    actionLabel = "Enable Accessibility",
                    onClick = {
                        runCatching { context.startActivity(PermissionHelper.accessibilitySettingsIntent()) }
                    }
                )
            }

            item {
                PermissionCard(
                    title = "3. Notifications (Recommended)",
                    reason = "Shows your live Focus Mode timer and alerts you when limits or focus goals finish.",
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
                    title = "4. Display Over Other Apps (Optional)",
                    reason = "Improves instant lock screen presentation on devices with aggressive background restrictions.",
                    icon = Icons.Rounded.Layers,
                    granted = status.overlayGranted,
                    actionLabel = "Allow Overlay",
                    onClick = {
                        runCatching { context.startActivity(PermissionHelper.overlaySettingsIntent(context)) }
                    }
                )
            }

            item {
                PermissionCard(
                    title = "5. Battery Optimization (Recommended)",
                    reason = "Prevents manufacturers (Xiaomi, Oppo, Vivo, Samsung) from stopping Focus timers in the background.",
                    icon = Icons.Rounded.BatterySaver,
                    granted = status.batteryOptimizationIgnored,
                    actionLabel = "Disable Battery Limit",
                    onClick = {
                        runCatching { context.startActivity(PermissionHelper.batteryOptimizationSettingsIntent()) }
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
private fun TextButtonRefresh(onRefresh: () -> Unit) {
    OutlinedButton(onClick = onRefresh) {
        Text("Refresh")
    }
}

@Composable
private fun PermissionCard(
    title: String,
    reason: String,
    icon: ImageVector,
    granted: Boolean,
    actionLabel: String,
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
            }
        }
    }
}
