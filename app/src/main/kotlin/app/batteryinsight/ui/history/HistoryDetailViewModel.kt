package app.batteryinsight.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.batteryinsight.data.BatterySample
import app.batteryinsight.data.Session
import app.batteryinsight.repository.BatteryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryDetailUiState(val session: Session? = null, val samples: List<BatterySample> = emptyList())

class HistoryDetailViewModel(private val repository: BatteryRepository, sessionId: Long) : ViewModel() {
    val uiState: StateFlow<HistoryDetailUiState> = combine(
        repository.session(sessionId),
        repository.samplesForSession(sessionId),
    ) { session, samples -> HistoryDetailUiState(session, samples) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryDetailUiState())

    fun delete(onDeleted: () -> Unit) {
        val id = uiState.value.session?.id ?: return
        viewModelScope.launch {
            repository.deleteSession(id)
            onDeleted()
        }
    }
}
