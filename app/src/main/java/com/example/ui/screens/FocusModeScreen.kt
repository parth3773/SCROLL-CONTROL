package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ActiveFocusState
import com.example.data.local.FocusModeConfigEntity
import com.example.data.local.FocusSessionRecordEntity
import com.example.domain.model.FocusPresetType
import com.example.domain.model.InstalledAppInfo
import com.example.system.TimeUtils
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusDanger
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun FocusModeScreen(
    focusModes: List<FocusModeConfigEntity>,
    activeFocus: ActiveFocusState,
    recentSessions: List<FocusSessionRecordEntity>,
    installedApps: List<InstalledAppInfo>,
    dailyFocusGoalMinutes: Int,
    focusMinutesToday: Int,
    onBack: () -> Unit,
    onStartFocus: (FocusModeConfigEntity) -> Unit,
    onEmergencyUnlock: () -> Unit,
    onSaveFocusMode: (FocusModeConfigEntity) -> Unit,
    onCreateCustomFocus: (String, Int, Set<String>) -> Unit,
    onDeleteCustomFocus: (String) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingScheduleMode by remember { mutableStateOf<FocusModeConfigEntity?>(null) }
    var showEmergencyDialog by remember { mutableStateOf(false) }
    var remainingMs by remember(activeFocus) {
        mutableLongStateOf((activeFocus.endsAtMillis - System.currentTimeMillis()).coerceAtLeast(0L))
    }

    LaunchedEffect(activeFocus) {
        if (activeFocus.isActive) {
            while (true) {
                remainingMs = (activeFocus.endsAtMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                delay(1000L)
            }
        }
    }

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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Column {
                            Text("Smart Focus Mode", style = MaterialTheme.typography.headlineMedium)
                            Text(
                                text = "Goal: $focusMinutesToday / $dailyFocusGoalMinutes min today",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldPrimary
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("create_custom_focus_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Custom")
                    }
                }
            }

            if (activeFocus.isActive) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = EmeraldPrimary.copy(alpha = 0.14f)
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "${activeFocus.modeName} Running",
                                style = MaterialTheme.typography.titleLarge,
                                color = EmeraldPrimary
                            )
                            Text(
                                text = TimeUtils.formatCountdownMillis(remainingMs),
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Blocking ${activeFocus.blockedPackages.size} distracting apps",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { showEmergencyDialog = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusDanger),
                                modifier = Modifier.testTag("focus_emergency_unlock_button")
                            ) {
                                Icon(Icons.Rounded.LockOpen, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Emergency Unlock")
                            }
                        }
                    }
                }
            }

            items(focusModes, key = { it.id }) { mode ->
                FocusModeCard(
                    mode = mode,
                    isActive = activeFocus.isActive && activeFocus.modeId == mode.id,
                    onStart = { onStartFocus(mode) },
                    onEditSchedule = { editingScheduleMode = mode },
                    onDelete = if (mode.presetType == FocusPresetType.CUSTOM.name) {
                        { onDeleteCustomFocus(mode.id) }
                    } else null
                )
            }

            if (recentSessions.isNotEmpty()) {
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
                            Text("Recent Focus Sessions", style = MaterialTheme.typography.titleLarge)
                            recentSessions.take(5).forEach { session ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = if (session.wasEmergencyUnlocked) StatusDanger else EmeraldPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(session.modeName, style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                text = if (session.wasEmergencyUnlocked) "${session.dateKey} • Ended early" else session.dateKey,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = TimeUtils.formatDurationMillis(session.completedSeconds * 1000L),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showEmergencyDialog) {
        EmergencyUnlockConfirmDialog(
            onDismiss = { showEmergencyDialog = false },
            onConfirm = {
                showEmergencyDialog = false
                onEmergencyUnlock()
            }
        )
    }

    if (showCreateDialog) {
        CreateCustomFocusDialog(
            installedApps = installedApps,
            onDismiss = { showCreateDialog = false },
            onCreate = { name, mins, pkgs ->
                onCreateCustomFocus(name, mins, pkgs)
                showCreateDialog = false
            }
        )
    }

    editingScheduleMode?.let { mode ->
        FocusScheduleDialog(
            mode = mode,
            onDismiss = { editingScheduleMode = null },
            onSave = { updated ->
                onSaveFocusMode(updated)
                editingScheduleMode = null
            }
        )
    }
}

@Composable
private fun FocusModeCard(
    mode: FocusModeConfigEntity,
    isActive: Boolean,
    onStart: () -> Unit,
    onEditSchedule: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val (icon, accent) = when (mode.presetType) {
        FocusPresetType.STUDY.name -> Icons.Rounded.School to CyanAccent
        FocusPresetType.WORK.name -> Icons.Rounded.Work to EmeraldPrimary
        FocusPresetType.SLEEP.name -> Icons.Rounded.Bedtime to IndigoAccent
        else -> Icons.Rounded.Tune to Color(0xFFF59E0B)
    }
    val blockedCount = mode.blockedPackagesCsv.split(",").count { it.isNotBlank() }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = accent)
                    }
                    Column {
                        Text(mode.name, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${mode.durationMinutes} min • Blocks $blockedCount apps",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (mode.scheduleEnabled) {
                            Text(
                                text = "Auto: ${TimeUtils.formatMinuteOfDay(mode.scheduleStartMinute)} – ${
                                    TimeUtils.formatMinuteOfDay(mode.scheduleEndMinute)
                                }",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent
                            )
                        }
                    }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Custom Mode", tint = StatusDanger)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onEditSchedule,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (mode.scheduleEnabled) "Schedule ON" else "Schedule")
                }
                Button(
                    onClick = onStart,
                    enabled = !isActive,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("start_focus_${mode.id}")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isActive) "Active" else "Start")
                }
            }
        }
    }
}

@Composable
private fun EmergencyUnlockConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(5) }
    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Emergency Unlock") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (secondsLeft > 0) {
                        "Pause for $secondsLeft seconds to confirm ending your active Focus Session early."
                    } else {
                        "Confirm ending your focus session early. This will be logged in Reports."
                    }
                )
                LinearProgressIndicator(
                    progress = { (5 - secondsLeft) / 5f },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = secondsLeft == 0,
                colors = ButtonDefaults.buttonColors(containerColor = StatusDanger)
            ) {
                Text("End Focus Session")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Stay Focused")
            }
        }
    )
}

@Composable
private fun CreateCustomFocusDialog(
    installedApps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onCreate: (String, Int, Set<String>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var duration by remember { mutableIntStateOf(45) }
    var selectedPackages by remember {
        mutableStateOf(
            installedApps.filter { it.isSocialOrDistracting }.map { it.packageName }.toSet()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom Focus Mode") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Mode Name (e.g. Deep Reading)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Duration: $duration minutes",
                    style = MaterialTheme.typography.labelLarge
                )
                Slider(
                    value = duration.toFloat(),
                    onValueChange = { duration = it.roundToInt().coerceIn(5, 240) },
                    valueRange = 10f..180f
                )
                Text("Select apps to block (${selectedPackages.size} selected):", style = MaterialTheme.typography.labelLarge)
                LazyColumn(modifier = Modifier.height(160.dp)) {
                    items(installedApps.take(25), key = { it.packageName }) { app ->
                        val checked = app.packageName in selectedPackages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedPackages = if (checked) {
                                        selectedPackages - app.packageName
                                    } else {
                                        selectedPackages + app.packageName
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selectedPackages = if (it) {
                                        selectedPackages + app.packageName
                                    } else {
                                        selectedPackages - app.packageName
                                    }
                                }
                            )
                            Text(app.appName, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, duration, selectedPackages) },
                enabled = selectedPackages.isNotEmpty()
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun FocusScheduleDialog(
    mode: FocusModeConfigEntity,
    onDismiss: () -> Unit,
    onSave: (FocusModeConfigEntity) -> Unit
) {
    var enabled by remember(mode) { mutableStateOf(mode.scheduleEnabled) }
    var duration by remember(mode) { mutableIntStateOf(mode.durationMinutes) }
    var startHour by remember(mode) { mutableIntStateOf(mode.scheduleStartMinute / 60) }
    var endHour by remember(mode) { mutableIntStateOf(mode.scheduleEndMinute / 60) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${mode.name} Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Session Duration: $duration min", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = duration.toFloat(),
                    onValueChange = { duration = it.roundToInt().coerceIn(5, 480) },
                    valueRange = 10f..240f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Automatic Daily Schedule", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                if (enabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { startHour = (startHour + 1) % 24 },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Start ${String.format("%02d:00", startHour)}")
                        }
                        OutlinedButton(
                            onClick = { endHour = (endHour + 1) % 24 },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("End ${String.format("%02d:00", endHour)}")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        mode.copy(
                            durationMinutes = duration,
                            scheduleEnabled = enabled,
                            scheduleStartMinute = startHour * 60,
                            scheduleEndMinute = endHour * 60
                        )
                    )
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
