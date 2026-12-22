package app.batteryinsight.ui.use

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.batteryinsight.data.PluggedType
import app.batteryinsight.data.ScreenState
import app.batteryinsight.data.Session
import app.batteryinsight.data.SessionType
import app.batteryinsight.estimate.RuntimeEstimator
import app.batteryinsight.repository.BatteryRepository
import app.batteryinsight.telemetry.BatteryReading
import app.batteryinsight.telemetry.batteryReadingFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

data class UseUiState(
    val reading: BatteryReading? = null,
    val lastDischargeSession: Session? = null,
    val minutesRemainingMixed: Long? = null,
    val minutesRemainingScreenOn: Long? = null,
    val minutesRemainingScreenOff: Long? = null,
) {
    val isDischarging: Boolean get() = reading?.pluggedType == PluggedType.NONE
    val hasAnyEstimate: Boolean get() = minutesRemainingMixed != null || minutesRemainingScreenOn != null || minutesRemainingScreenOff != null
}

class UseViewModel(context: Context, repository: BatteryRepository) : ViewModel() {

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val activeSessionSamples = repository.activeSession().flatMapLatest { session ->
        if (session == null) flowOf(emptyList()) else repository.samplesForSession(session.id)
    }

    val uiState: StateFlow<UseUiState> = combine(
        batteryReadingFlow(context.applicationContext),
        repository.mostRecentCompleted(SessionType.DISCHARGING),
        activeSessionSamples,
    ) { reading, lastSession, samples ->
        val currentLevel = reading.levelPercent
        val mixedRate = RuntimeEstimator.overallRate(samples)
        val onRate = RuntimeEstimator.rateForScreenState(samples, ScreenState.ON)
        val offRate = RuntimeEstimator.rateForScreenState(samples, ScreenState.OFF)
        UseUiState(
            reading = reading,
            lastDischargeSession = lastSession,
            minutesRemainingMixed = mixedRate?.let { RuntimeEstimator.minutesToEmpty(currentLevel, it) },
            minutesRemainingScreenOn = onRate?.let { RuntimeEstimator.minutesToEmpty(currentLevel, it) },
            minutesRemainingScreenOff = offRate?.let { RuntimeEstimator.minutesToEmpty(currentLevel, it) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UseUiState())
}
