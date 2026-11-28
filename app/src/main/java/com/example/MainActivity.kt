package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SlowMotionVideo
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.AppLockerScreen
import com.example.ui.screens.DeviceHealthScreen
import com.example.ui.screens.FocusModeScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.OnboardingPermissionsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TrackerScreen
import com.example.ui.theme.ScrollControlTheme
import com.example.ui.viewmodel.MainViewModel

object AppRoutes {
    const val HOME = "home"
    const val TRACKER = "tracker"
    const val APP_LOCKER = "app_locker"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"
    const val FOCUS_MODE = "focus_mode"
    const val PERMISSIONS = "permissions"
    const val DEVICE_HEALTH = "device_health"
}

private enum class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(AppRoutes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    TRACKER(AppRoutes.TRACKER, "Tracker", Icons.Rounded.SlowMotionVideo, Icons.Outlined.SlowMotionVideo),
    APP_LOCKER(AppRoutes.APP_LOCKER, "App Locker", Icons.Rounded.Lock, Icons.Outlined.Lock),
    REPORTS(AppRoutes.REPORTS, "Reports", Icons.Rounded.Assessment, Icons.Outlined.Assessment),
    SETTINGS(AppRoutes.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshPermissions()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            ScrollControlTheme(themeMode = prefs.themeMode) {
                ScrollControlRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun ScrollControlRoot(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val permissionStatus by viewModel.permissionStatus.collectAsStateWithLifecycle()
    val summary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
    val categoryRows by viewModel.categoryRows.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val isLoadingApps by viewModel.isLoadingApps.collectAsStateWithLifecycle()
    val appLockRules by viewModel.appLockRules.collectAsStateWithLifecycle()
    val focusModes by viewModel.focusModes.collectAsStateWithLifecycle()
    val recentFocusSessions by viewModel.recentFocusSessions.collectAsStateWithLifecycle()
    val selectedReportPeriod by viewModel.selectedReportPeriod.collectAsStateWithLifecycle()
    val reportSnapshot by viewModel.reportSnapshot.collectAsStateWithLifecycle()
    val isSettingsUnlocked by viewModel.isSettingsUnlocked.collectAsStateWithLifecycle()
    val todayDeviceStats by viewModel.todayDeviceStats.collectAsStateWithLifecycle()
    val todayTimeline by viewModel.todayTimeline.collectAsStateWithLifecycle()
    val todayAppTelemetry by viewModel.todayAppTelemetry.collectAsStateWithLifecycle()
    val batteryLiveState by viewModel.batteryLiveState.collectAsStateWithLifecycle()

    val showTopLevelChrome = currentRoute in TopLevelDestination.entries.map { it.route }

    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showTopLevelChrome && !useNavRail) {
                    NavigationBar {
                        TopLevelDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelChrome && useNavRail) {
                    NavigationRail {
                        TopLevelDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = AppRoutes.HOME
                    ) {
                        composable(AppRoutes.HOME) {
                            HomeDashboardScreen(
                                summary = summary,
                                categories = categoryRows,
                                permissionStatus = permissionStatus,
                                activeFocus = prefs.activeFocus,
                                onRefreshClick = { viewModel.refreshAll() },
                                onOpenPermissions = { navController.navigate(AppRoutes.PERMISSIONS) },
                                onOpenFocusMode = { navController.navigate(AppRoutes.FOCUS_MODE) },
                                onOpenTracker = { navigateToTopLevel(AppRoutes.TRACKER) },
                                onOpenAppLocker = { navigateToTopLevel(AppRoutes.APP_LOCKER) },
                                onOpenDeviceHealth = { navController.navigate(AppRoutes.DEVICE_HEALTH) },
                                onUpdateReelsShortsTarget = viewModel::setDailyReelsShortsTarget
                            )
                        }
                        composable(AppRoutes.TRACKER) {
                            TrackerScreen(
                                categories = categoryRows,
                                accessibilityEnabled = permissionStatus.accessibilityGranted,
                                onOpenPermissions = { navController.navigate(AppRoutes.PERMISSIONS) },
                                onUpdateCategoryLimit = viewModel::updateCategoryLimit
                            )
                        }
                        composable(AppRoutes.APP_LOCKER) {
                            AppLockerScreen(
                                installedApps = installedApps,
                                lockRules = appLockRules,
                                isLoadingApps = isLoadingApps,
                                hasProtectionPin = prefs.hasProtectionPin,
                                isUnlocked = isSettingsUnlocked,
                                onUnlockWithPin = viewModel::unlockWithPin,
                                onSaveRule = viewModel::saveAppLockRule,
                                onDeleteRule = viewModel::removeAppLockRule
                            )
                        }
                        composable(AppRoutes.REPORTS) {
                            ReportsScreen(
                                selectedPeriod = selectedReportPeriod,
                                snapshot = reportSnapshot,
                                onSelectPeriod = viewModel::selectReportPeriod
                            )
                        }
                        composable(AppRoutes.SETTINGS) {
                            SettingsScreen(
                                preferences = prefs,
                                permissionStatus = permissionStatus,
                                isUnlocked = isSettingsUnlocked,
                                onSetThemeMode = viewModel::setThemeMode,
                                onSetDailyScreenGoal = viewModel::setDailyScreenGoal,
                                onSetDailyFocusGoal = viewModel::setDailyFocusGoal,
                                onSetDailyStepGoal = viewModel::setDailyStepGoal,
                                onSetReelsShortsTarget = viewModel::setDailyReelsShortsTarget,
                                onSetFloatingCounterEnabled = viewModel::setFloatingCounterEnabled,
                                onSetMonitoringEnabled = viewModel::setMonitoringEnabled,
                                onSetProtectionPin = viewModel::setProtectionPin,
                                onClearProtectionPin = viewModel::clearProtectionPin,
                                onUnlockWithPin = viewModel::unlockWithPin,
                                onOpenPermissions = { navController.navigate(AppRoutes.PERMISSIONS) },
                                onOpenDeviceHealth = { navController.navigate(AppRoutes.DEVICE_HEALTH) }
                            )
                        }
                        composable(AppRoutes.DEVICE_HEALTH) {
                            DeviceHealthScreen(
                                deviceStats = todayDeviceStats,
                                dailyStepGoal = prefs.dailyStepGoal,
                                batteryLive = batteryLiveState,
                                appTelemetry = todayAppTelemetry,
                                timelineEvents = todayTimeline,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(AppRoutes.FOCUS_MODE) {
                            FocusModeScreen(
                                focusModes = focusModes,
                                activeFocus = prefs.activeFocus,
                                recentSessions = recentFocusSessions,
                                installedApps = installedApps,
                                dailyFocusGoalMinutes = prefs.dailyFocusGoalMinutes,
                                focusMinutesToday = summary.focusMinutesToday,
                                onBack = { navController.popBackStack() },
                                onStartFocus = viewModel::startFocusSession,
                                onEmergencyUnlock = { viewModel.stopFocusSession(wasEmergencyUnlocked = true) },
                                onSaveFocusMode = viewModel::saveFocusMode,
                                onCreateCustomFocus = viewModel::createCustomFocusMode,
                                onDeleteCustomFocus = viewModel::deleteCustomFocusMode
                            )
                        }
                        composable(AppRoutes.PERMISSIONS) {
                            OnboardingPermissionsScreen(
                                status = permissionStatus,
                                onRefresh = { viewModel.refreshPermissions() },
                                onComplete = {
                                    viewModel.setOnboardingCompleted(true)
                                    navController.popBackStack()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
