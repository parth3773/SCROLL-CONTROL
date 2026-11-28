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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.example.domain.model.CategoryTrackerRow
import com.example.domain.model.ContentCategory
import com.example.system.TimeUtils
import com.example.ui.components.CategoryBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusWarning
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun TrackerScreen(
    categories: List<CategoryTrackerRow>,
    accessibilityEnabled: Boolean,
    onOpenPermissions: () -> Unit,
    onUpdateCategoryLimit: (ContentCategory, Int, Boolean, Boolean) -> Unit
) {
    val platforms = remember {
        listOf("All", "Instagram", "YouTube", "Facebook", "Threads", "X / Twitter", "Reddit", "Snapchat")
    }
    var selectedPlatform by remember { mutableStateOf("All") }
    var editingCategory by remember { mutableStateOf<CategoryTrackerRow?>(null) }
    var resetCountdownMs by remember { mutableLongStateOf(TimeUtils.millisUntilMidnight()) }

    LaunchedEffect(Unit) {
        while (true) {
            resetCountdownMs = TimeUtils.millisUntilMidnight()
            delay(1000L)
        }
    }

    val filtered = remember(categories, selectedPlatform) {
        if (selectedPlatform == "All") categories
        else categories.filter { it.category.platformName == selectedPlatform }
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Scroll Tracker",
                            style = MaterialTheme.typography.headlineLarge
                        )
                        Text(
                            text = "Live category counts & daily limits",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Reset ${TimeUtils.formatCountdownMillis(resetCountdownMs)}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            if (!accessibilityEnabled) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = StatusWarning.copy(alpha = 0.14f)
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenPermissions() }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = StatusWarning)
                            Text(
                                text = "Enable Accessibility Service to detect Reels, Shorts, Stories & Posts in real time.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(platforms) { platform ->
                        FilterChip(
                            selected = selectedPlatform == platform,
                            onClick = { selectedPlatform = platform },
                            label = { Text(platform) },
                            modifier = Modifier.testTag("tracker_filter_$platform")
                        )
                    }
                }
            }

            items(filtered, key = { it.category.name }) { row ->
                CategoryTrackerCard(
                    row = row,
                    onEditClick = { editingCategory = row }
                )
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    editingCategory?.let { target ->
        CategoryLimitEditDialog(
            row = target,
            onDismiss = { editingCategory = null },
            onSave = { limit, enabled, block ->
                onUpdateCategoryLimit(target.category, limit, enabled, block)
                editingCategory = null
            }
        )
    }
}

@Composable
private fun CategoryTrackerCard(
    row: CategoryTrackerRow,
    onEditClick: () -> Unit
) {
    val cat = row.category
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEditClick() }
            .testTag("category_card_${cat.name}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(cat.color)
                    )
                    Column {
                        Text(
                            text = cat.displayName,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${TimeUtils.formatDurationMillis(row.usageSeconds * 1000L)} • ${row.sessionsCount} sessions",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (row.hasEstimatedData) {
                                CategoryBadge(
                                    label = "~Est. ${row.estimatedCount}",
                                    color = StatusWarning
                                )
                            } else if (row.detectedCount > 0) {
                                CategoryBadge(
                                    label = "Detected",
                                    color = cat.color
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (row.isLimitReached) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Limit Reached",
                            tint = StatusDanger,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = if (row.isLimitEnabled) {
                            "${row.totalCount}/${row.dailyLimit}"
                        } else {
                            "${row.totalCount}"
                        },
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (row.isLimitReached) StatusDanger else cat.color
                    )
                    IconButton(onClick = onEditClick) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit ${cat.displayName} Limit",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (row.isLimitEnabled) {
                LinearProgressIndicator(
                    progress = { row.progressFraction },
                    color = if (row.isLimitReached) StatusDanger else cat.color,
                    trackColor = cat.color.copy(alpha = 0.16f),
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
                        text = if (row.isLimitReached) {
                            "Daily limit reached"
                        } else {
                            "${row.remainingCount} ${cat.unitLabel} remaining"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (row.isLimitReached) StatusDanger else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (row.blockOnLimit) "Auto-block ON" else "Warning only",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryLimitEditDialog(
    row: CategoryTrackerRow,
    onDismiss: () -> Unit,
    onSave: (Int, Boolean, Boolean) -> Unit
) {
    var limit by remember(row) { mutableIntStateOf(row.dailyLimit) }
    var enabled by remember(row) { mutableStateOf(row.isLimitEnabled) }
    var blockOnLimit by remember(row) { mutableStateOf(row.blockOnLimit) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(row.category.color)
                )
                Text(row.category.displayName)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Daily Limit", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }

                if (enabled) {
                    Text(
                        text = "Daily Limit: $limit ${row.category.unitLabel}",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = row.category.color
                    )
                    Slider(
                        value = limit.toFloat(),
                        onValueChange = { limit = it.roundToInt().coerceIn(1, 200) },
                        valueRange = 5f..150f,
                        modifier = Modifier.testTag("category_limit_slider")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Lock on Limit Reached", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "Show full-screen block until midnight reset",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = blockOnLimit, onCheckedChange = { blockOnLimit = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(limit, enabled, blockOnLimit) },
                modifier = Modifier.testTag("save_category_limit_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
