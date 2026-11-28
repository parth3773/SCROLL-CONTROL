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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLockRuleEntity
import com.example.domain.model.InstalledAppInfo
import com.example.system.TimeUtils
import com.example.ui.components.AppDrawableIcon
import com.example.ui.components.PinEntryDialog
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusDanger
import kotlin.math.roundToInt

private enum class AppFilterTab(val label: String) {
    ALL("All Apps"),
    SOCIAL("Social"),
    CONFIGURED("Configured"),
    LOCKED("Locked")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppLockerScreen(
    installedApps: List<InstalledAppInfo>,
    lockRules: List<AppLockRuleEntity>,
    isLoadingApps: Boolean,
    hasProtectionPin: Boolean,
    isUnlocked: Boolean,
    onUnlockWithPin: (String, (Boolean) -> Unit) -> Unit,
    onSaveRule: (AppLockRuleEntity) -> Unit,
    onDeleteRule: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(AppFilterTab.ALL) }
    var configuringApp by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var showPinPromptForApp by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var pinError by remember { mutableStateOf<String?>(null) }

    val rulesMap = remember(lockRules) { lockRules.associateBy { it.packageName } }
    val minuteOfDay = TimeUtils.currentMinuteOfDay()

    val filteredApps = remember(installedApps, rulesMap, searchQuery, selectedTab, minuteOfDay) {
        installedApps.filter { app ->
            val matchesQuery = searchQuery.isBlank() ||
                app.appName.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            if (!matchesQuery) return@filter false

            val rule = rulesMap[app.packageName]
            val usedMins = (app.todayUsageMillis / 60_000L).toInt()
            val isCurrentlyLocked = rule != null && rule.isEnabled && (
                (rule.lockOnLimitReached && rule.dailyLimitMinutes > 0 && usedMins >= rule.dailyLimitMinutes) ||
                    (rule.scheduleEnabled && !TimeUtils.isMinuteInWindow(
                        minuteOfDay,
                        rule.allowedStartMinuteOfDay,
                        rule.allowedEndMinuteOfDay
                    ))
                )

            when (selectedTab) {
                AppFilterTab.ALL -> true
                AppFilterTab.SOCIAL -> app.isSocialOrDistracting
                AppFilterTab.CONFIGURED -> rule != null && rule.isEnabled
                AppFilterTab.LOCKED -> isCurrentlyLocked
            }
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
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "App Locker",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = "Set daily limits, hard locks, and allowed schedules for any installed app.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search installed apps...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_locker_search")
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AppFilterTab.entries) { tab ->
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }

            if (isLoadingApps && installedApps.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (filteredApps.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No matching apps found",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Try clearing your search or switching filter tabs.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredApps, key = { it.packageName }) { app ->
                    val rule = rulesMap[app.packageName]
                    AppLockerRowCard(
                        app = app,
                        rule = rule,
                        minuteOfDay = minuteOfDay,
                        onClick = {
                            if (hasProtectionPin && !isUnlocked && rule != null && rule.isEnabled) {
                                pinError = null
                                showPinPromptForApp = app
                            } else {
                                configuringApp = app
                            }
                        }
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    showPinPromptForApp?.let { pendingApp ->
        PinEntryDialog(
            title = "Protected Limits",
            subtitle = "Enter your protection PIN to edit limits for ${pendingApp.appName}.",
            confirmLabel = "Unlock",
            errorMessage = pinError,
            onDismiss = { showPinPromptForApp = null },
            onConfirm = { pin ->
                onUnlockWithPin(pin) { success ->
                    if (success) {
                        showPinPromptForApp = null
                        configuringApp = pendingApp
                    } else {
                        pinError = "Incorrect PIN. Try again."
                    }
                }
            }
        )
    }

    configuringApp?.let { appInfo ->
        val existingRule = rulesMap[appInfo.packageName]
        AppLockConfigSheet(
            app = appInfo,
            existingRule = existingRule,
            onDismiss = { configuringApp = null },
            onSave = { rule ->
                onSaveRule(rule)
                configuringApp = null
            },
            onDelete = {
                onDeleteRule(appInfo.packageName)
                configuringApp = null
            }
        )
    }
}

@Composable
private fun AppLockerRowCard(
    app: InstalledAppInfo,
    rule: AppLockRuleEntity?,
    minuteOfDay: Int,
    onClick: () -> Unit
) {
    val usedMinutes = (app.todayUsageMillis / 60_000L).toInt()
    val isLockedNow = rule != null && rule.isEnabled && (
        (rule.lockOnLimitReached && rule.dailyLimitMinutes > 0 && usedMinutes >= rule.dailyLimitMinutes) ||
            (rule.scheduleEnabled && !TimeUtils.isMinuteInWindow(
                minuteOfDay,
                rule.allowedStartMinuteOfDay,
                rule.allowedEndMinuteOfDay
            ))
        )

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("app_lock_item_${app.packageName}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppDrawableIcon(
                drawable = app.icon,
                contentDescription = app.appName,
                size = 46.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Used today: ${TimeUtils.formatDurationMillis(app.todayUsageMillis)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (rule != null && rule.isEnabled) {
                    val scheduleText = if (rule.scheduleEnabled) {
                        " • ${TimeUtils.formatMinuteOfDay(rule.allowedStartMinuteOfDay)}–${
                            TimeUtils.formatMinuteOfDay(rule.allowedEndMinuteOfDay)
                        }"
                    } else ""
                    Text(
                        text = "Limit: ${rule.dailyLimitMinutes}m/day$scheduleText",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isLockedNow) StatusDanger else EmeraldPrimary
                    )
                }
            }
            Surface(
                color = when {
                    isLockedNow -> StatusDanger.copy(alpha = 0.16f)
                    rule != null && rule.isEnabled -> EmeraldPrimary.copy(alpha = 0.16f)
                    else -> MaterialTheme.colorScheme.surfaceVariant
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isLockedNow) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Locked",
                            tint = StatusDanger,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = when {
                            isLockedNow -> "Locked"
                            rule != null && rule.isEnabled -> "${rule.dailyLimitMinutes}m"
                            else -> "Set Limit"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            isLockedNow -> StatusDanger
                            rule != null && rule.isEnabled -> EmeraldPrimary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppLockConfigSheet(
    app: InstalledAppInfo,
    existingRule: AppLockRuleEntity?,
    onDismiss: () -> Unit,
    onSave: (AppLockRuleEntity) -> Unit,
    onDelete: () -> Unit
) {
    var intendedMinutes by remember(existingRule) {
        mutableIntStateOf(existingRule?.intendedMinutesPerDay ?: 30)
    }
    var dailyLimitMinutes by remember(existingRule) {
        mutableIntStateOf(existingRule?.dailyLimitMinutes ?: 30)
    }
    var lockOnLimit by remember(existingRule) {
        mutableStateOf(existingRule?.lockOnLimitReached ?: true)
    }
    var scheduleEnabled by remember(existingRule) {
        mutableStateOf(existingRule?.scheduleEnabled ?: false)
    }
    var startHour by remember(existingRule) {
        mutableIntStateOf((existingRule?.allowedStartMinuteOfDay ?: (18 * 60)) / 60)
    }
    var endHour by remember(existingRule) {
        mutableIntStateOf((existingRule?.allowedEndMinuteOfDay ?: (21 * 60)) / 60)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppDrawableIcon(drawable = app.icon, contentDescription = app.appName, size = 48.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(app.appName, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Used today: ${TimeUtils.formatDurationMillis(app.todayUsageMillis)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (existingRule != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove Rule",
                            tint = StatusDanger
                        )
                    }
                }
            }

            // Question 1: Intended minutes per day
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "1. How many minutes per day do you want to use ${app.appName}?",
                    style = MaterialTheme.typography.labelLarge
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(listOf(15, 30, 45, 60, 90)) { mins ->
                        FilterChip(
                            selected = intendedMinutes == mins,
                            onClick = {
                                intendedMinutes = mins
                                dailyLimitMinutes = mins
                            },
                            label = { Text("${mins}m") }
                        )
                    }
                }
            }

            // Question 2: Daily usage limit
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "2. Daily usage limit",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = "$dailyLimitMinutes min/day",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldPrimary
                    )
                }
                Slider(
                    value = dailyLimitMinutes.toFloat(),
                    onValueChange = { dailyLimitMinutes = it.roundToInt().coerceIn(5, 240) },
                    valueRange = 5f..240f
                )
            }

            // Question 3: Completely lock after limit?
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "3. Completely lock after reaching limit?",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = "Blocks access immediately until midnight reset",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = lockOnLimit, onCheckedChange = { lockOnLimit = it })
            }

            // Question 4: Allowed during selected time periods?
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "4. Allow only during selected time period?",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "Outside this window, ${app.appName} stays locked",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = scheduleEnabled, onCheckedChange = { scheduleEnabled = it })
                }

                if (scheduleEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { startHour = (startHour + 1) % 24 },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Start: ${String.format("%02d:00", startHour)}")
                        }
                        OutlinedButton(
                            onClick = { endHour = (endHour + 1) % 24 },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("End: ${String.format("%02d:00", endHour)}")
                        }
                    }
                    Text(
                        text = "Tap Start / End to adjust allowed hours (${String.format("%02d:00", startHour)} – ${String.format("%02d:00", endHour)}).",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanAccent
                    )
                }
            }

            Button(
                onClick = {
                    onSave(
                        AppLockRuleEntity(
                            packageName = app.packageName,
                            appName = app.appName,
                            intendedMinutesPerDay = intendedMinutes,
                            dailyLimitMinutes = dailyLimitMinutes,
                            lockOnLimitReached = lockOnLimit,
                            scheduleEnabled = scheduleEnabled,
                            allowedStartMinuteOfDay = startHour * 60,
                            allowedEndMinuteOfDay = endHour * 60,
                            isEnabled = true
                        )
                    )
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_app_lock_rule_button")
            ) {
                Text("Save App Lock Rule")
            }
        }
    }
}
