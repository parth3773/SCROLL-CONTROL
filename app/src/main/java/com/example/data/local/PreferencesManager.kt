package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "scroll_control_prefs")

data class ActiveFocusState(
    val isActive: Boolean = false,
    val modeId: String = "",
    val modeName: String = "",
    val startedAtMillis: Long = 0L,
    val endsAtMillis: Long = 0L,
    val blockedPackages: Set<String> = emptySet(),
    val targetDurationMinutes: Int = 0
)

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dailyScreenGoalMinutes: Int = 180,
    val dailyFocusGoalMinutes: Int = 60,
    val dailyStepGoal: Int = 8000,
    val dailyReelsShortsTarget: Int = 100,
    val floatingCounterEnabled: Boolean = true,
    val monitoringServiceEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val hasProtectionPin: Boolean = false,
    val strictProtectionEnabled: Boolean = false,
    val activeFocus: ActiveFocusState = ActiveFocusState()
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DAILY_SCREEN_GOAL_MIN = intPreferencesKey("daily_screen_goal_min")
        val DAILY_FOCUS_GOAL_MIN = intPreferencesKey("daily_focus_goal_min")
        val DAILY_STEP_GOAL = intPreferencesKey("daily_step_goal")
        val DAILY_REELS_SHORTS_TARGET = intPreferencesKey("daily_reels_shorts_target")
        val FLOATING_COUNTER_ENABLED = booleanPreferencesKey("floating_counter_enabled")
        val MONITORING_ENABLED = booleanPreferencesKey("monitoring_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val STRICT_PROTECTION = booleanPreferencesKey("strict_protection")

        val STEP_SENSOR_LAST_VALUE = longPreferencesKey("step_sensor_last_value")
        val STEP_SENSOR_DATE = stringPreferencesKey("step_sensor_date")

        val FOCUS_ACTIVE = booleanPreferencesKey("focus_active")
        val FOCUS_MODE_ID = stringPreferencesKey("focus_mode_id")
        val FOCUS_MODE_NAME = stringPreferencesKey("focus_mode_name")
        val FOCUS_STARTED_AT = longPreferencesKey("focus_started_at")
        val FOCUS_ENDS_AT = longPreferencesKey("focus_ends_at")
        val FOCUS_BLOCKED_CSV = stringPreferencesKey("focus_blocked_csv")
        val FOCUS_TARGET_MINUTES = intPreferencesKey("focus_target_minutes")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.DARK
        val endsAt = prefs[Keys.FOCUS_ENDS_AT] ?: 0L
        val focusFlag = prefs[Keys.FOCUS_ACTIVE] ?: false
        val isFocusStillValid = focusFlag && endsAt > System.currentTimeMillis()
        val blockedCsv = prefs[Keys.FOCUS_BLOCKED_CSV].orEmpty()
        val blockedSet = blockedCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

        UserPreferences(
            themeMode = themeMode,
            dailyScreenGoalMinutes = prefs[Keys.DAILY_SCREEN_GOAL_MIN] ?: 180,
            dailyFocusGoalMinutes = prefs[Keys.DAILY_FOCUS_GOAL_MIN] ?: 60,
            dailyStepGoal = prefs[Keys.DAILY_STEP_GOAL] ?: 8000,
            dailyReelsShortsTarget = prefs[Keys.DAILY_REELS_SHORTS_TARGET] ?: 100,
            floatingCounterEnabled = prefs[Keys.FLOATING_COUNTER_ENABLED] ?: true,
            monitoringServiceEnabled = prefs[Keys.MONITORING_ENABLED] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            hasProtectionPin = !prefs[Keys.PIN_HASH].isNullOrEmpty(),
            strictProtectionEnabled = prefs[Keys.STRICT_PROTECTION] ?: false,
            activeFocus = ActiveFocusState(
                isActive = isFocusStillValid,
                modeId = prefs[Keys.FOCUS_MODE_ID].orEmpty(),
                modeName = prefs[Keys.FOCUS_MODE_NAME].orEmpty(),
                startedAtMillis = prefs[Keys.FOCUS_STARTED_AT] ?: 0L,
                endsAtMillis = endsAt,
                blockedPackages = blockedSet,
                targetDurationMinutes = prefs[Keys.FOCUS_TARGET_MINUTES] ?: 0
            )
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDailyScreenGoalMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DAILY_SCREEN_GOAL_MIN] = minutes.coerceIn(15, 720) }
    }

    suspend fun setDailyFocusGoalMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DAILY_FOCUS_GOAL_MIN] = minutes.coerceIn(10, 480) }
    }

    suspend fun setDailyStepGoal(steps: Int) {
        context.dataStore.edit { it[Keys.DAILY_STEP_GOAL] = steps.coerceIn(1000, 30000) }
    }

    suspend fun setDailyReelsShortsTarget(target: Int) {
        context.dataStore.edit { it[Keys.DAILY_REELS_SHORTS_TARGET] = target.coerceIn(10, 500) }
    }

    suspend fun setFloatingCounterEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FLOATING_COUNTER_ENABLED] = enabled }
    }

    suspend fun setMonitoringServiceEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MONITORING_ENABLED] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setStrictProtectionEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.STRICT_PROTECTION] = enabled }
    }

    /**
     * Computes incremental step delta from Android's hardware TYPE_STEP_COUNTER
     * (which resets to 0 on reboot and increments monotonically while booted).
     */
    suspend fun computeStepDeltaAndSave(todayKey: String, sensorTotalSteps: Long): Int {
        var delta = 0
        context.dataStore.edit { prefs ->
            val prevDate = prefs[Keys.STEP_SENSOR_DATE]
            val prevVal = prefs[Keys.STEP_SENSOR_LAST_VALUE] ?: -1L
            if (prevVal < 0L || prevDate != todayKey || sensorTotalSteps < prevVal) {
                // First reading today or reboot occurred: baseline at current sensor value
                delta = 0
            } else {
                delta = (sensorTotalSteps - prevVal).toInt().coerceIn(0, 10_000)
            }
            prefs[Keys.STEP_SENSOR_LAST_VALUE] = sensorTotalSteps
            prefs[Keys.STEP_SENSOR_DATE] = todayKey
        }
        return delta
    }

    suspend fun setProtectionPin(pin: String) {
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val salt = Base64.getEncoder().encodeToString(saltBytes)
        val hash = sha256(pin, salt)
        context.dataStore.edit {
            it[Keys.PIN_SALT] = salt
            it[Keys.PIN_HASH] = hash
        }
    }

    suspend fun clearProtectionPin() {
        context.dataStore.edit {
            it.remove(Keys.PIN_SALT)
            it.remove(Keys.PIN_HASH)
            it[Keys.STRICT_PROTECTION] = false
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.dataStore.data.first()
        val salt = prefs[Keys.PIN_SALT] ?: return false
        val expected = prefs[Keys.PIN_HASH] ?: return false
        return sha256(pin, salt) == expected
    }

    suspend fun startFocusSession(
        modeId: String,
        modeName: String,
        durationMinutes: Int,
        blockedPackages: Set<String>
    ) {
        val now = System.currentTimeMillis()
        val endsAt = now + durationMinutes * 60_000L
        context.dataStore.edit {
            it[Keys.FOCUS_ACTIVE] = true
            it[Keys.FOCUS_MODE_ID] = modeId
            it[Keys.FOCUS_MODE_NAME] = modeName
            it[Keys.FOCUS_STARTED_AT] = now
            it[Keys.FOCUS_ENDS_AT] = endsAt
            it[Keys.FOCUS_BLOCKED_CSV] = blockedPackages.joinToString(",")
            it[Keys.FOCUS_TARGET_MINUTES] = durationMinutes
        }
    }

    suspend fun stopFocusSession() {
        context.dataStore.edit {
            it[Keys.FOCUS_ACTIVE] = false
            it[Keys.FOCUS_ENDS_AT] = 0L
        }
    }

    private fun sha256(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(bytes)
    }
}
