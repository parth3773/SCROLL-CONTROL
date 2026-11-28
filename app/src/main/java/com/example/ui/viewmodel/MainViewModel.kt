package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ScrollControlApp
import com.example.data.local.AppDailyUsageEntity
import com.example.data.local.AppLockRuleEntity
import com.example.data.local.DailyDeviceStatsEntity
import com.example.data.local.FocusModeConfigEntity
import com.example.data.local.FocusSessionRecordEntity
import com.example.data.local.PhoneTimelineEventEntity
import com.example.data.local.UserPreferences
import com.example.domain.model.BatteryLiveState
import com.example.domain.model.CategoryTrackerRow
import com.example.domain.model.ContentCategory
import com.example.domain.model.DashboardSummary
import com.example.domain.model.FocusPresetType
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.PermissionStatus
import com.example.domain.model.ReportPeriod
import com.example.domain.model.ReportSnapshot
import com.example.domain.model.ThemeMode
import com.example.service.MonitoringForegroundService
import com.example.system.PermissionHelper
import com.example.system.TimeUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ScrollControlApp
    private val repository = app.repository

    private val _permissionStatus = MutableStateFlow(PermissionHelper.getPermissionStatus(app))
    val permissionStatus: StateFlow<PermissionStatus> = _permissionStatus.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(false)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    private val _selectedReportPeriod = MutableStateFlow(ReportPeriod.TODAY)
    val selectedReportPeriod: StateFlow<ReportPeriod> = _selectedReportPeriod.asStateFlow()

    private val _isSettingsUnlocked = MutableStateFlow(false)
    val isSettingsUnlocked: StateFlow<Boolean> = _isSettingsUnlocked.asStateFlow()

    val userPreferences: StateFlow<UserPreferences> = repository.userPreferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val dashboardSummary: StateFlow<DashboardSummary> = repository.observeDashboardSummary()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummary())

    val categoryRows: StateFlow<List<CategoryTrackerRow>> = repository.observeTodayCategoryRows()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayDeviceStats: StateFlow<DailyDeviceStatsEntity> = repository.observeTodayDeviceStats()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            DailyDeviceStatsEntity(dateKey = TimeUtils.todayKey())
        )

    val todayTimeline: StateFlow<List<PhoneTimelineEventEntity>> = repository.observeTodayTimeline()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayAppTelemetry: StateFlow<List<AppDailyUsageEntity>> = repository.observeTodayAppTelemetry()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val batteryLiveState: StateFlow<BatteryLiveState> = MonitoringForegroundService.batteryLiveState

    val appLockRules: StateFlow<List<AppLockRuleEntity>> = repository.appLockRulesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val focusModes: StateFlow<List<FocusModeConfigEntity>> = repository.focusModesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentFocusSessions: StateFlow<List<FocusSessionRecordEntity>> = repository.recentFocusSessionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val reportSnapshot: StateFlow<ReportSnapshot> = _selectedReportPeriod
        .flatMapLatest { period -> repository.observeReportSnapshot(period) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReportSnapshot())

    init {
        refreshAll()
    }

    fun refreshAll() {
        _permissionStatus.value = PermissionHelper.getPermissionStatus(app)
        viewModelScope.launch {
            repository.syncSystemUsageStats(daysBack = 7)
            refreshInstalledApps()
            val prefs = repository.preferences.getSnapshot()
            if (prefs.monitoringServiceEnabled && _permissionStatus.value.notificationsGranted) {
                runCatching { MonitoringForegroundService.start(app) }
            }
        }
    }

    fun refreshPermissions() {
        _permissionStatus.value = PermissionHelper.getPermissionStatus(app)
        viewModelScope.launch {
            if (_permissionStatus.value.usageAccessGranted) {
                repository.syncSystemUsageStats(daysBack = 7)
                refreshInstalledApps()
            }
            val prefs = repository.preferences.getSnapshot()
            if (prefs.monitoringServiceEnabled && _permissionStatus.value.notificationsGranted) {
                runCatching { MonitoringForegroundService.start(app) }
            }
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            _installedApps.value = repository.getInstalledAppsWithTodayUsage()
            _isLoadingApps.value = false
        }
    }

    fun selectReportPeriod(period: ReportPeriod) {
        _selectedReportPeriod.value = period
    }

    fun updateCategoryLimit(
        category: ContentCategory,
        dailyLimit: Int,
        isEnabled: Boolean,
        blockOnLimit: Boolean
    ) {
        viewModelScope.launch {
            repository.updateCategoryLimit(category, dailyLimit, isEnabled, blockOnLimit)
        }
    }

    fun saveAppLockRule(rule: AppLockRuleEntity) {
        viewModelScope.launch {
            repository.saveAppLockRule(rule)
        }
    }

    fun removeAppLockRule(packageName: String) {
        viewModelScope.launch {
            repository.deleteAppLockRule(packageName)
        }
    }

    fun startFocusSession(mode: FocusModeConfigEntity) {
        viewModelScope.launch {
            repository.startFocusSession(mode)
            runCatching { MonitoringForegroundService.start(app) }
        }
    }

    fun stopFocusSession(wasEmergencyUnlocked: Boolean) {
        viewModelScope.launch {
            repository.stopFocusSession(wasEmergencyUnlocked)
        }
    }

    fun saveFocusMode(mode: FocusModeConfigEntity) {
        viewModelScope.launch {
            repository.saveFocusMode(mode)
        }
    }

    fun createCustomFocusMode(
        name: String,
        durationMinutes: Int,
        blockedPackages: Set<String>
    ) {
        val cleanName = name.trim().ifBlank { "Custom Focus" }
        val mode = FocusModeConfigEntity(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            presetType = FocusPresetType.CUSTOM.name,
            durationMinutes = durationMinutes.coerceIn(5, 480),
            blockedPackagesCsv = blockedPackages.joinToString(",")
        )
        viewModelScope.launch {
            repository.saveFocusMode(mode)
        }
    }

    fun deleteCustomFocusMode(modeId: String) {
        viewModelScope.launch {
            repository.deleteFocusMode(modeId)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun setDailyScreenGoal(minutes: Int) {
        viewModelScope.launch {
            repository.preferences.setDailyScreenGoalMinutes(minutes)
        }
    }

    fun setDailyFocusGoal(minutes: Int) {
        viewModelScope.launch {
            repository.preferences.setDailyFocusGoalMinutes(minutes)
        }
    }

    fun setDailyStepGoal(steps: Int) {
        viewModelScope.launch {
            repository.preferences.setDailyStepGoal(steps)
        }
    }

    fun setDailyReelsShortsTarget(target: Int) {
        viewModelScope.launch {
            repository.preferences.setDailyReelsShortsTarget(target)
            com.example.widget.ScrollBrainWidgetProvider.requestUpdate(app)
        }
    }

    fun setFloatingCounterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setFloatingCounterEnabled(enabled)
        }
    }

    fun setMonitoringEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setMonitoringServiceEnabled(enabled)
            if (enabled) {
                runCatching { MonitoringForegroundService.start(app) }
            } else {
                runCatching { MonitoringForegroundService.stop(app) }
            }
        }
    }

    fun setOnboardingCompleted(completed: Boolean) {
        viewModelScope.launch {
            repository.preferences.setOnboardingCompleted(completed)
        }
    }

    fun setProtectionPin(pin: String) {
        viewModelScope.launch {
            repository.preferences.setProtectionPin(pin)
            _isSettingsUnlocked.value = true
        }
    }

    fun clearProtectionPin() {
        viewModelScope.launch {
            repository.preferences.clearProtectionPin()
            _isSettingsUnlocked.value = true
        }
    }

    fun setStrictProtection(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setStrictProtectionEnabled(enabled)
        }
    }

    fun unlockWithPin(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val valid = repository.preferences.verifyPin(pin)
            if (valid) {
                _isSettingsUnlocked.value = true
            }
            onResult(valid)
        }
    }
}
