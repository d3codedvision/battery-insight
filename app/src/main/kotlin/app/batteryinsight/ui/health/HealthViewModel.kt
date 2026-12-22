package app.batteryinsight.ui.health

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.batteryinsight.data.Session
import app.batteryinsight.estimate.CapacityEstimator
import app.batteryinsight.estimate.HealthAggregate
import app.batteryinsight.estimate.HealthConfidence
import app.batteryinsight.repository.BatteryRepository
import app.batteryinsight.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HealthUiState(
    val aggregate: HealthAggregate = HealthAggregate(null, null, 0, HealthConfidence.INSUFFICIENT_DATA),
    val trendSessions: List<Session> = emptyList(),
    val designCapacityMah: Double? = null,
    val designCapacitySource: String? = null,
)

class HealthViewModel(
    private val repository: BatteryRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val selectedPointIndex = MutableStateFlow<Int?>(null)
    val selectedIndex: StateFlow<Int?> = selectedPointIndex

    val uiState: StateFlow<HealthUiState> = combine(
        repository.qualifyingCapacityEstimates(),
        repository.capacityTrendSessions(),
        settingsRepository.settings,
    ) { estimates, trendSessions, settings ->
        HealthUiState(
            aggregate = CapacityEstimator.aggregate(estimates, settings.designCapacityMah),
            trendSessions = trendSessions,
            designCapacityMah = settings.designCapacityMah,
            designCapacitySource = settings.designCapacitySource,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HealthUiState())

    fun selectPoint(index: Int?) {
        selectedPointIndex.value = index
    }

    fun setDesignCapacity(mah: Double, source: String) {
        viewModelScope.launch { settingsRepository.setDesignCapacity(mah, source) }
    }
}
