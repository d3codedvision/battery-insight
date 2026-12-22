package app.batteryinsight.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.batteryinsight.repository.BatteryRepository
import app.batteryinsight.settings.SettingsRepository
import app.batteryinsight.settings.TemperatureUnit
import app.batteryinsight.settings.ThemeMode
import app.batteryinsight.settings.UserSettings
import app.batteryinsight.overlay.OverlayService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val context: Context,
    private val repository: BatteryRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    val settings: StateFlow<UserSettings?> =
        settingsRepository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val appVersion: String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull() ?: "unknown"

    val lastCollectionTimeMillis: StateFlow<Long?> = repository.latestSample()
        .map { it?.timestampMillis }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _storageUsageBytes = MutableStateFlow<Long?>(null)
    val storageUsageBytes: StateFlow<Long?> = _storageUsageBytes

    init {
        refreshStorageUsage()
    }

    private fun refreshStorageUsage() {
        _storageUsageBytes.value = context.getDatabasePath("battery-insight.db").length()
    }

    fun setDesignCapacity(mah: Double, source: String) {
        viewModelScope.launch { settingsRepository.setDesignCapacity(mah, source) }
    }

    fun setAlarmEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAlarmEnabled(enabled) }
    }

    fun setTargetPercent(percent: Int) {
        viewModelScope.launch { settingsRepository.setTargetPercent(percent) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setTemperatureUnit(unit: TemperatureUnit) {
        viewModelScope.launch { settingsRepository.setTemperatureUnit(unit) }
    }

    fun deleteAllData() {
        viewModelScope.launch {
            repository.deleteAllData()
            refreshStorageUsage()
        }
    }

    fun replayTutorial() {
        viewModelScope.launch { settingsRepository.setOnboardingCompleted(false) }
    }

    /** Caller must already have confirmed [android.provider.Settings.canDrawOverlays] before enabling. */
    fun setOverlayEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setOverlayEnabled(enabled) }
        if (enabled) OverlayService.start(context) else OverlayService.stop(context)
    }

    fun setOverlayShowLevel(show: Boolean) {
        viewModelScope.launch { settingsRepository.setOverlayShowLevel(show) }
    }

    fun setOverlayShowCurrent(show: Boolean) {
        viewModelScope.launch { settingsRepository.setOverlayShowCurrent(show) }
    }

    fun setOverlayShowVoltage(show: Boolean) {
        viewModelScope.launch { settingsRepository.setOverlayShowVoltage(show) }
    }

    fun setOverlayShowTemperature(show: Boolean) {
        viewModelScope.launch { settingsRepository.setOverlayShowTemperature(show) }
    }

    fun setTipsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setTipsEnabled(enabled) }
    }

    fun restoreDismissedTips() {
        viewModelScope.launch { settingsRepository.restoreDismissedTips() }
    }
}
