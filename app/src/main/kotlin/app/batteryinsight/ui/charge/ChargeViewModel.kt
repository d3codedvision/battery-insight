package app.batteryinsight.ui.charge

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.batteryinsight.data.PluggedType
import app.batteryinsight.data.ScreenState
import app.batteryinsight.data.Session
import app.batteryinsight.data.SessionType
import app.batteryinsight.estimate.RuntimeEstimator
import app.batteryinsight.repository.BatteryRepository
import app.batteryinsight.settings.SettingsRepository
import app.batteryinsight.settings.TemperatureUnit
import app.batteryinsight.telemetry.BatteryReading
import app.batteryinsight.telemetry.batteryReadingFlow
import app.batteryinsight.ui.tips.shouldShowTip
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChargeUiState(
    val reading: BatteryReading? = null,
    val targetPercent: Int = SettingsRepository.DEFAULT_TARGET_PERCENT,
    val alarmEnabled: Boolean = true,
    val lastChargingSession: Session? = null,
    val minutesToTarget: Long? = null,
    val minutesToFull: Long? = null,
    val lastSessionScreenOnMinutes: Long? = null,
    val lastSessionScreenOffMinutes: Long? = null,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val showNoisyCurrentTip: Boolean = false,
) {
    val isPlugged: Boolean get() = reading?.pluggedType?.let { it != PluggedType.NONE } ?: false
}

class ChargeViewModel(
    context: Context,
    private val repository: BatteryRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val activeSessionSamples = repository.activeSession().flatMapLatest { session ->
        if (session == null) flowOf(emptyList()) else repository.samplesForSession(session.id)
    }

    private val lastChargingSession = repository.mostRecentCompleted(SessionType.CHARGING)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val lastSessionSamples = lastChargingSession.flatMapLatest { session ->
        if (session == null) flowOf(emptyList()) else repository.samplesForSession(session.id)
    }

    val uiState: StateFlow<ChargeUiState> = combine(
        batteryReadingFlow(context.applicationContext),
        settingsRepository.settings,
        lastChargingSession,
        activeSessionSamples,
        lastSessionSamples,
    ) { reading, settings, lastSession, samples, lastSamples ->
        val rate = RuntimeEstimator.overallRate(samples)
        val currentLevel = reading.levelPercent
        ChargeUiState(
            reading = reading,
            targetPercent = settings.targetPercent,
            alarmEnabled = settings.chargeAlarmEnabled,
            lastChargingSession = lastSession,
            minutesToTarget = rate?.let { RuntimeEstimator.minutesToChargeTarget(currentLevel, settings.targetPercent, it) },
            minutesToFull = rate?.let { RuntimeEstimator.minutesToChargeTarget(currentLevel, 100, it) },
            lastSessionScreenOnMinutes = lastSession?.let { RuntimeEstimator.screenTimeMillis(lastSamples, ScreenState.ON) / 60_000 },
            lastSessionScreenOffMinutes = lastSession?.let { RuntimeEstimator.screenTimeMillis(lastSamples, ScreenState.OFF) / 60_000 },
            temperatureUnit = settings.temperatureUnit,
            showNoisyCurrentTip = settings.shouldShowTip(TIP_NOISY_CURRENT),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChargeUiState())

    fun setTargetPercent(percent: Int) {
        viewModelScope.launch { settingsRepository.setTargetPercent(percent) }
    }

    fun setAlarmEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAlarmEnabled(enabled) }
    }

    fun dismissNoisyCurrentTip() {
        viewModelScope.launch { settingsRepository.dismissTip(TIP_NOISY_CURRENT) }
    }

    companion object {
        const val TIP_NOISY_CURRENT = "noisy_current_reading"
    }
}
