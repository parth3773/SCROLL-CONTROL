package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import android.widget.Toast
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhonelinkLock
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.UserPreferences
import com.example.domain.model.BlockReason
import com.example.domain.model.ContentCategory
import com.example.domain.model.PermissionStatus
import com.example.domain.model.ThemeMode
import com.example.service.LockScreenActivity
import com.example.system.PermissionHelper
import com.example.ui.components.PinEntryDialog
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.widget.ScrollBrainWidgetProvider
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    permissionStatus: PermissionStatus,
    isUnlocked: Boolean,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDailyScreenGoal: (Int) -> Unit,
    onSetDailyFocusGoal: (Int) -> Unit,
    onSetDailyStepGoal: (Int) -> Unit,
    onSetReelsShortsTarget: (Int) -> Unit,
    onSetFloatingCounterEnabled: (Boolean) -> Unit,
    onSetMonitoringEnabled: (Boolean) -> Unit,
    onSetProtectionPin: (String) -> Unit,
    onClearProtectionPin: () -> Unit,
    onUnlockWithPin: (String, (Boolean) -> Unit) -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenDeviceHealth: () -> Unit
) {
    val context = LocalContext.current
    var showCreatePinDialog by remember { mutableStateOf(false) }
    var showUnlockDialog by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }

    val settingsProtected = preferences.hasProtectionPin && !isUnlocked

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineLarge
                )
            }

            // Free & Local Privacy Banner
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = EmeraldPrimary.copy(alpha = 0.14f)
                    ),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = EmeraldPrimary
                        )
                        Column {
                            Text(
                                text = "100% Free • Zero Ads • Offline First",
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldPrimary
                            )
                            Text(
                                text = "All tracking, app lock rules, and reports stay privately on your phone. Nothing is ever uploaded.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Theme Selection
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(icon = Icons.Rounded.Palette, title = "Appearance")
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(ThemeMode.entries) { mode ->
                                FilterChip(
                                    selected = preferences.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("theme_${mode.name}")
                                )
                            }
                        }
                    }
                }
            }

            // Daily Goals
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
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
                            Text("Daily Screen Time Goal", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${preferences.dailyScreenGoalMinutes} min",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = EmeraldPrimary
                            )
                        }
                        Slider(
                            value = preferences.dailyScreenGoalMinutes.toFloat(),
                            onValueChange = {
                                if (!settingsProtected) onSetDailyScreenGoal(it.roundToInt())
                            },
                            enabled = !settingsProtected,
                            valueRange = 30f..480f
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Daily Focus Target", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${preferences.dailyFocusGoalMinutes} min",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = EmeraldPrimary
                            )
                        }
                        Slider(
                            value = preferences.dailyFocusGoalMinutes.toFloat(),
                            onValueChange = {
                                if (!settingsProtected) onSetDailyFocusGoal(it.roundToInt())
                            },
                            enabled = !settingsProtected,
                            valueRange = 15f..240f
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Daily Step Goal", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${preferences.dailyStepGoal} steps",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = EmeraldPrimary
                            )
                        }
                        Slider(
                            value = preferences.dailyStepGoal.toFloat(),
                            onValueChange = {
                                if (!settingsProtected) onSetDailyStepGoal(it.roundToInt())
                            },
                            enabled = !settingsProtected,
                            valueRange = 2000f..20000f
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Reels & Shorts Brain Target", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${preferences.dailyReelsShortsTarget} items",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = EmeraldPrimary
                            )
                        }
                        Slider(
                            value = preferences.dailyReelsShortsTarget.toFloat(),
                            onValueChange = {
                                if (!settingsProtected) onSetReelsShortsTarget(it.roundToInt())
                            },
                            enabled = !settingsProtected,
                            valueRange = 10f..300f
                        )
                    }
                }
            }

            // Protection & PIN Guard
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(icon = Icons.Rounded.Lock, title = "Protected Settings & Guard")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Live Floating Side Counter", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = "Show live Reels/Shorts/Posts counter on screen edge",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.floatingCounterEnabled,
                                onCheckedChange = {
                                    if (!settingsProtected) onSetFloatingCounterEnabled(it)
                                },
                                enabled = !settingsProtected
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Background Protection Service", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = "Tracks steps, battery cycles, unlocks, and UsageStats",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.monitoringServiceEnabled,
                                onCheckedChange = {
                                    if (!settingsProtected) onSetMonitoringEnabled(it)
                                },
                                enabled = !settingsProtected
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("PIN Lock for Limits", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = if (preferences.hasProtectionPin) {
                                        if (isUnlocked) "PIN active (currently unlocked)" else "PIN active (locked)"
                                    } else {
                                        "Prevent impulsive limit changes"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (preferences.hasProtectionPin) {
                                if (isUnlocked) {
                                    TextButton(onClick = onClearProtectionPin) {
                                        Text("Remove PIN")
                                    }
                                } else {
                                    TextButton(onClick = {
                                        pinError = null
                                        showUnlockDialog = true
                                    }) {
                                        Text("Unlock")
                                    }
                                }
                            } else {
                                TextButton(
                                    onClick = { showCreatePinDialog = true },
                                    modifier = Modifier.testTag("set_pin_button")
                                ) {
                                    Text("Set PIN")
                                }
                            }
                        }
                    }
                }
            }

            // Permissions & Battery Optimization
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPermissions() }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = EmeraldPrimary)
                                Column {
                                    Text("Permissions Onboarding", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${permissionStatus.grantedCount}/${permissionStatus.totalCount} granted",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenDeviceHealth() }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.DirectionsWalk, contentDescription = null, tint = EmeraldPrimary)
                                Column {
                                    Text("Device & Health Insights", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Steps, battery cycles, data usage & screen On/Off log",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    PermissionHelper.openBatteryOptimizationDialog(context)
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = EmeraldPrimary)
                                Column {
                                    Text("Battery Optimization Exemption", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = if (permissionStatus.batteryOptimizationIgnored) {
                                            "Unrestricted background execution enabled"
                                        } else {
                                            "Recommended on Xiaomi, Samsung, Oppo & Vivo"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val pinned = ScrollBrainWidgetProvider.requestPinWidget(context)
                                    if (!pinned) {
                                        Toast.makeText(
                                            context,
                                            "Long-press Home Screen → Widgets → Scroll Control to add Brain Buddy.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                                .padding(12.dp)
                                .testTag("settings_pin_widget_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, contentDescription = null, tint = EmeraldPrimary)
                                Column {
                                    Text("Add Brain Buddy Home Widget", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Pin live Reels/Shorts 0/${preferences.dailyReelsShortsTarget} cartoon brain widget",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val previewIntent = LockScreenActivity.createIntent(
                                        context,
                                        BlockReason.CategoryLimitReached(
                                            category = ContentCategory.INSTAGRAM_REELS,
                                            currentCount = 20,
                                            limit = 20,
                                            hasEstimated = false
                                        )
                                    )
                                    runCatching { context.startActivity(previewIntent) }
                                }
                                .padding(12.dp)
                                .testTag("preview_lock_screen_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PhonelinkLock, contentDescription = null, tint = EmeraldPrimary)
                                Column {
                                    Text("Preview Lock Screen", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Test the full-screen limit lock overlay right now",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                        }
                    }
                }
            }

            // Transparent Android Restrictions Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SectionHeader(icon = Icons.Rounded.PrivacyTip, title = "How Blocking & Detection Work")
                        Text(
                            text = "• Content detection reads visible Accessibility labels locally to distinguish Reels, Shorts, Stories, and Posts. If an app hides labels, scroll-distance estimates are clearly marked '~Est.'.\n" +
                                "• Standard Android apps cannot prevent manual uninstallation or Force Stop in System Settings without Enterprise Device Owner privileges.\n" +
                                "• All usage logs stay in local Room SQLite storage and never leave your device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showCreatePinDialog) {
        PinEntryDialog(
            title = "Set Protection PIN",
            subtitle = "Protect your App Locker limits and daily goals from accidental changes.",
            confirmLabel = "Save PIN",
            onDismiss = { showCreatePinDialog = false },
            onConfirm = { pin ->
                onSetProtectionPin(pin)
                showCreatePinDialog = false
            }
        )
    }

    if (showUnlockDialog) {
        PinEntryDialog(
            title = "Unlock Protected Settings",
            subtitle = "Enter your current PIN to edit goals or remove PIN protection.",
            confirmLabel = "Unlock",
            errorMessage = pinError,
            onDismiss = { showUnlockDialog = false },
            onConfirm = { pin ->
                onUnlockWithPin(pin) { ok ->
                    if (ok) {
                        showUnlockDialog = false
                    } else {
                        pinError = "Incorrect PIN."
                    }
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = EmeraldPrimary)
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}
