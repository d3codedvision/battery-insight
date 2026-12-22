package app.batteryinsight.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "battery_insight_settings")

enum class ThemeMode { LIGHT, DARK, AMOLED, SYSTEM }
enum class TemperatureUnit { CELSIUS, FAHRENHEIT }

data class UserSettings(
    val chargeAlarmEnabled: Boolean,
    val targetPercent: Int,
    val designCapacityMah: Double?,
    val designCapacitySource: String?,
    val onboardingCompleted: Boolean,
    val themeMode: ThemeMode,
    val temperatureUnit: TemperatureUnit,
    val overlayEnabled: Boolean,
    val overlayShowLevel: Boolean,
    val overlayShowCurrent: Boolean,
    val overlayShowVoltage: Boolean,
    val overlayShowTemperature: Boolean,
    val tipsEnabled: Boolean,
    val dismissedTipIds: Set<String>,
)

class SettingsRepository(private val context: Context) {
    companion object {
        val ALARM_ENABLED = booleanPreferencesKey("charge_alarm_enabled")
        val TARGET_PERCENT = intPreferencesKey("target_percent")
        val DESIGN_CAPACITY_MAH = doublePreferencesKey("design_capacity_mah")
        val DESIGN_CAPACITY_SOURCE = stringPreferencesKey("design_capacity_source")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TEMPERATURE_UNIT = stringPreferencesKey("temperature_unit")
        val OVERLAY_ENABLED = booleanPreferencesKey("overlay_enabled")
        val OVERLAY_SHOW_LEVEL = booleanPreferencesKey("overlay_show_level")
        val OVERLAY_SHOW_CURRENT = booleanPreferencesKey("overlay_show_current")
        val OVERLAY_SHOW_VOLTAGE = booleanPreferencesKey("overlay_show_voltage")
        val OVERLAY_SHOW_TEMPERATURE = booleanPreferencesKey("overlay_show_temperature")
        val TIPS_ENABLED = booleanPreferencesKey("tips_enabled")
        val DISMISSED_TIP_IDS = stringSetPreferencesKey("dismissed_tip_ids")
        const val DEFAULT_TARGET_PERCENT = 80
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            chargeAlarmEnabled = prefs[ALARM_ENABLED] ?: true,
            targetPercent = prefs[TARGET_PERCENT] ?: DEFAULT_TARGET_PERCENT,
            designCapacityMah = prefs[DESIGN_CAPACITY_MAH],
            designCapacitySource = prefs[DESIGN_CAPACITY_SOURCE],
            onboardingCompleted = prefs[ONBOARDING_COMPLETED] ?: false,
            themeMode = prefs[THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            temperatureUnit = prefs[TEMPERATURE_UNIT]?.let { runCatching { TemperatureUnit.valueOf(it) }.getOrNull() }
                ?: TemperatureUnit.CELSIUS,
            overlayEnabled = prefs[OVERLAY_ENABLED] ?: false,
            overlayShowLevel = prefs[OVERLAY_SHOW_LEVEL] ?: true,
            overlayShowCurrent = prefs[OVERLAY_SHOW_CURRENT] ?: true,
            overlayShowVoltage = prefs[OVERLAY_SHOW_VOLTAGE] ?: false,
            overlayShowTemperature = prefs[OVERLAY_SHOW_TEMPERATURE] ?: false,
            tipsEnabled = prefs[TIPS_ENABLED] ?: true,
            dismissedTipIds = prefs[DISMISSED_TIP_IDS] ?: emptySet(),
        )
    }

    suspend fun setAlarmEnabled(enabled: Boolean) {
        context.dataStore.edit { it[ALARM_ENABLED] = enabled }
    }

    suspend fun setTargetPercent(percent: Int) {
        context.dataStore.edit { it[TARGET_PERCENT] = percent.coerceIn(50, 100) }
    }

    suspend fun setDesignCapacity(mah: Double, source: String) {
        context.dataStore.edit {
            it[DESIGN_CAPACITY_MAH] = mah
            it[DESIGN_CAPACITY_SOURCE] = source
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[THEME_MODE] = mode.name }
    }

    suspend fun setTemperatureUnit(unit: TemperatureUnit) {
        context.dataStore.edit { it[TEMPERATURE_UNIT] = unit.name }
    }

    suspend fun setOverlayEnabled(enabled: Boolean) {
        context.dataStore.edit { it[OVERLAY_ENABLED] = enabled }
    }

    suspend fun setOverlayShowLevel(show: Boolean) {
        context.dataStore.edit { it[OVERLAY_SHOW_LEVEL] = show }
    }

    suspend fun setOverlayShowCurrent(show: Boolean) {
        context.dataStore.edit { it[OVERLAY_SHOW_CURRENT] = show }
    }

    suspend fun setOverlayShowVoltage(show: Boolean) {
        context.dataStore.edit { it[OVERLAY_SHOW_VOLTAGE] = show }
    }

    suspend fun setOverlayShowTemperature(show: Boolean) {
        context.dataStore.edit { it[OVERLAY_SHOW_TEMPERATURE] = show }
    }

    suspend fun setTipsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[TIPS_ENABLED] = enabled }
    }

    suspend fun dismissTip(id: String) {
        context.dataStore.edit { it[DISMISSED_TIP_IDS] = (it[DISMISSED_TIP_IDS] ?: emptySet()) + id }
    }

    suspend fun restoreDismissedTips() {
        context.dataStore.edit { it[DISMISSED_TIP_IDS] = emptySet() }
    }
}
