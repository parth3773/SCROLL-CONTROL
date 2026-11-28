package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ActiveFocusState
import com.example.domain.model.BrainMoodEvaluator
import com.example.domain.model.CategoryTrackerRow
import com.example.domain.model.DashboardSummary
import com.example.domain.model.PermissionStatus
import com.example.system.TimeUtils
import com.example.ui.components.BrainBuddyCard
import com.example.ui.components.BrainTargetDialog
import com.example.ui.components.CategoryBreakdownDonutChart
import com.example.ui.components.DailyGoalProgressRing
import com.example.ui.components.PermissionHealthBanner
import com.example.ui.theme.CatInstagramPosts
import com.example.ui.theme.CatInstagramReels
import com.example.ui.theme.CatInstagramStories
import com.example.ui.theme.CatYouTubeVideos
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusDanger
import kotlinx.coroutines.delay

@Composable
fun HomeDashboardScreen(
    summary: DashboardSummary,
    categories: List<CategoryTrackerRow>,
    permissionStatus: PermissionStatus,
    activeFocus: ActiveFocusState,
    onRefreshClick: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenFocusMode: () -> Unit,
    onOpenTracker: () -> Unit,
    onOpenAppLocker: () -> Unit,
    onOpenDeviceHealth: () -> Unit,
    onUpdateReelsShortsTarget: (Int) -> Unit
) {
    var showBrainTargetDialog by remember { mutableStateOf(false) }
    val brainSnapshot = remember(summary) {
        BrainMoodEvaluator.evaluate(
            instagramReels = summary.instagramReelsToday,
            youtubeShorts = summary.youtubeShortsToday,
            facebookReels = summary.facebookReelsToday,
            spotlightCount = summary.spotlightToday,
            targetCount = summary.dailyReelsShortsTarget
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.app_logo_scroll_control),
                            contentDescription = "Scroll Control Logo",
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column {
                            Text(
                                text = "Scroll Control",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "100% Free • On-Device Wellbeing",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldPrimary
                            )
                        }
                    }
                    FilledTonalIconButton(
                        onClick = onRefreshClick,
                        modifier = Modifier.testTag("home_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Sync Usage Stats"
                        )
                    }
                }
            }

            item {
                PermissionHealthBanner(
                    status = permissionStatus,
                    onSetupClick = onOpenPermissions
                )
            }

            // BrainPal-style Cartoon Brain Buddy & Reels/Shorts 0/100 Target Card
            item {
                BrainBuddyCard(
                    snapshot = brainSnapshot,
                    onEditTargetClick = { showBrainTargetDialog = true }
                )
            }

            // Hero Daily Goal & Screen Time Card
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        DailyGoalProgressRing(
                            progress = summary.goalProgressFraction,
                            centerTitle = TimeUtils.formatDurationMillis(summary.totalScreenTimeMillis),
                            centerSubtitle = "of ${summary.dailyGoalMinutes}m goal"
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Today's Overview",
                                style = MaterialTheme.typography.titleLarge
                            )
                            HeroMetricRow(
                                label = "Remaining allowance",
                                value = "${summary.remainingAllowedMinutes}m",
                                valueColor = EmeraldPrimary
                            )
                            HeroMetricRow(
                                label = "Distracting time",
                                value = TimeUtils.formatDurationMillis(summary.timeWastedMillis),
                                valueColor = StatusDanger
                            )
                            HeroMetricRow(
                                label = "Apps locked now",
                                value = "${summary.lockedAppsCount}",
                                valueColor = CyanAccent
                            )
                            HeroMetricRow(
                                label = "Wellbeing score",
                                value = "${summary.wellbeingScore}/100",
                                valueColor = EmeraldPrimary
                            )
                        }
                    }
                }
            }

            // Device & Health Pulse Card (Steps, Unlocks, Data, Notifications, Charging, Calls)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDeviceHealth() }
                        .testTag("home_device_health_card")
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
                            Text(
                                text = "Device & Health Pulse",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Full Timeline",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldPrimary
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Open Device & Health Insights",
                                    tint = EmeraldPrimary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MiniPulseStat(
                                icon = Icons.Rounded.DirectionsWalk,
                                label = "Steps",
                                value = "${summary.stepsToday}",
                                accent = EmeraldPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            MiniPulseStat(
                                icon = Icons.Rounded.LockOpen,
                                label = "Unlocks",
                                value = "${summary.unlockCountToday}x",
                                accent = CyanAccent,
                                modifier = Modifier.weight(1f)
                            )
                            MiniPulseStat(
                                icon = Icons.Rounded.DataUsage,
                                label = "Data",
                                value = TimeUtils.formatBytes(summary.totalDataBytesToday),
                                accent = CatYouTubeVideos,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MiniPulseStat(
                                icon = Icons.Rounded.BatteryChargingFull,
                                label = "Charges",
                                value = "${summary.chargingCountToday}x",
                                accent = EmeraldPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            MiniPulseStat(
                                icon = Icons.Rounded.Notifications,
                                label = "Alerts",
                                value = "${summary.notificationsToday}",
                                accent = Color(0xFFF59E0B),
                                modifier = Modifier.weight(1f)
                            )
                            MiniPulseStat(
                                icon = Icons.Rounded.DynamicFeed,
                                label = "Touches",
                                value = "${summary.touchCountToday}",
                                accent = CatInstagramPosts,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 4-Stat Content Grid (Reels, Posts, Stories, Videos)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricTile(
                            title = "Reels & Shorts",
                            value = summary.totalReelsWatched.toString(),
                            icon = Icons.Rounded.SlowMotionVideo,
                            accent = CatInstagramReels,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenTracker
                        )
                        MetricTile(
                            title = "Posts Scrolled",
                            value = summary.totalPostsScrolled.toString(),
                            icon = Icons.Rounded.DynamicFeed,
                            accent = CatInstagramPosts,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenTracker
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricTile(
                            title = "Stories Viewed",
                            value = summary.totalStoriesViewed.toString(),
                            icon = Icons.Rounded.Visibility,
                            accent = CatInstagramStories,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenTracker
                        )
                        MetricTile(
                            title = "Videos Watched",
                            value = summary.totalVideosWatched.toString(),
                            icon = Icons.Rounded.PlayCircle,
                            accent = CatYouTubeVideos,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenTracker
                        )
                    }
                }
            }

            // Focus Mode Sanctuary Banner Card
            item {
                FocusBannerCard(
                    activeFocus = activeFocus,
                    focusMinutesToday = summary.focusMinutesToday,
                    focusGoalMinutes = summary.dailyFocusGoalMinutes,
                    onClick = onOpenFocusMode
                )
            }

            // Currently Locked Apps Strip
            if (summary.lockedAppNames.isNotEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAppLocker() }
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = StatusDanger,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Currently Locked Apps (${summary.lockedAppsCount})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(summary.lockedAppNames) { name ->
                                    Surface(
                                        color = StatusDanger.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = name,
                                            color = StatusDanger,
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Colorful Category Donut Chart Card
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenTracker() }
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Scroll Breakdown",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "View All",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldPrimary
                            )
                        }
                        CategoryBreakdownDonutChart(categories = categories)
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showBrainTargetDialog) {
        BrainTargetDialog(
            currentTarget = summary.dailyReelsShortsTarget,
            onDismiss = { showBrainTargetDialog = false },
            onSave = { newTarget ->
                onUpdateReelsShortsTarget(newTarget)
                showBrainTargetDialog = false
            }
        )
    }
}

@Composable
private fun HeroMetricRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier.clickable { onClick() }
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
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FocusBannerCard(
    activeFocus: ActiveFocusState,
    focusMinutesToday: Int,
    focusGoalMinutes: Int,
    onClick: () -> Unit
) {
    val remainingMs = remember(activeFocus) {
        mutableLongStateOf((activeFocus.endsAtMillis - System.currentTimeMillis()).coerceAtLeast(0L))
    }
    LaunchedEffect(activeFocus) {
        if (activeFocus.isActive) {
            while (true) {
                remainingMs.longValue =
                    (activeFocus.endsAtMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                delay(1000L)
            }
        }
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("home_focus_banner")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_focus_sanctuary_1795882108959),
                contentDescription = "Smart Focus Mode banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(24.dp))
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xD9070B14),
                                Color(0x99070B14)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        Icon(
                            imageVector = if (activeFocus.isActive) Icons.Rounded.Timelapse else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = EmeraldPrimary
                        )
                        Text(
                            text = if (activeFocus.isActive) activeFocus.modeName else "Smart Focus Mode",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }
                    Surface(
                        color = EmeraldPrimary.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (activeFocus.isActive) {
                                TimeUtils.formatCountdownMillis(remainingMs.longValue)
                            } else {
                                "$focusMinutesToday / ${focusGoalMinutes}m"
                            },
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Text(
                    text = if (activeFocus.isActive) {
                        "Distracting apps are paused. Stay in flow until the timer completes."
                    } else {
                        "Launch Study, Work, Sleep, or Custom Focus sessions with automatic schedules."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFCBD5E1)
                )

                val focusProg = (focusMinutesToday.toFloat() / focusGoalMinutes.coerceAtLeast(1).toFloat())
                    .coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { focusProg },
                    color = EmeraldPrimary,
                    trackColor = Color.White.copy(alpha = 0.18f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )

                Button(
                    onClick = onClick,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color(0xFF021A12))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (activeFocus.isActive) "Manage Session" else "Start Focus Session",
                        color = Color(0xFF021A12),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniPulseStat(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(14.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
