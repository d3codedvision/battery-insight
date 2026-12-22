package app.batteryinsight.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.batteryinsight.data.CompletionState
import app.batteryinsight.data.Session
import app.batteryinsight.data.SessionType
import app.batteryinsight.repository.BatteryRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TypeFilter { ALL, CHARGING, DISCHARGING }
enum class DateRangeFilter(val days: Int?) { ALL(null), LAST_7_DAYS(7), LAST_30_DAYS(30) }
enum class QualityFilter { ALL, COMPLETE, INCOMPLETE }

data class HistoryFilterState(
    val type: TypeFilter = TypeFilter.ALL,
    val dateRange: DateRangeFilter = DateRangeFilter.ALL,
    val onlyWithEstimate: Boolean = false,
    val quality: QualityFilter = QualityFilter.ALL,
)

class HistoryViewModel(private val repository: BatteryRepository) : ViewModel() {
    private val filterState = MutableStateFlow(HistoryFilterState())
    val filters: StateFlow<HistoryFilterState> = filterState

    /** Session ids mid-delete, with the job that will finalize the delete unless [undoDelete] cancels it. */
    private val pendingDeletions = MutableStateFlow<Map<Long, Job>>(emptyMap())

    val sessions: StateFlow<List<Session>> = combine(repository.allSessions(), filterState, pendingDeletions) { all, filter, pending ->
        applyFilters(all, filter, System.currentTimeMillis()).filterNot { it.id in pending }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setTypeFilter(type: TypeFilter) {
        filterState.value = filterState.value.copy(type = type)
    }

    fun setDateRangeFilter(range: DateRangeFilter) {
        filterState.value = filterState.value.copy(dateRange = range)
    }

    fun setOnlyWithEstimate(onlyWithEstimate: Boolean) {
        filterState.value = filterState.value.copy(onlyWithEstimate = onlyWithEstimate)
    }

    fun setQualityFilter(quality: QualityFilter) {
        filterState.value = filterState.value.copy(quality = quality)
    }

    /** Hides the session immediately; the actual delete fires after [UNDO_WINDOW_MILLIS] unless undone. */
    fun delete(id: Long) {
        val job = viewModelScope.launch {
            delay(UNDO_WINDOW_MILLIS)
            repository.deleteSession(id)
            pendingDeletions.value -= id
        }
        pendingDeletions.value += (id to job)
    }

    fun undoDelete(id: Long) {
        pendingDeletions.value[id]?.cancel()
        pendingDeletions.value -= id
    }

    companion object {
        const val UNDO_WINDOW_MILLIS = 5_000L

        fun applyFilters(sessions: List<Session>, filter: HistoryFilterState, nowMillis: Long): List<Session> =
            sessions.filter { session ->
                val typeMatches = when (filter.type) {
                    TypeFilter.ALL -> true
                    TypeFilter.CHARGING -> session.type == SessionType.CHARGING
                    TypeFilter.DISCHARGING -> session.type == SessionType.DISCHARGING
                }
                val dateMatches = filter.dateRange.days?.let { days ->
                    nowMillis - session.startTimeMillis <= days * 24L * 60 * 60 * 1000
                } ?: true
                val estimateMatches = !filter.onlyWithEstimate || session.estimatedCapacityMah != null
                val qualityMatches = when (filter.quality) {
                    QualityFilter.ALL -> true
                    QualityFilter.COMPLETE -> session.completionState == CompletionState.COMPLETED
                    QualityFilter.INCOMPLETE -> session.completionState != CompletionState.COMPLETED
                }
                typeMatches && dateMatches && estimateMatches && qualityMatches
            }
    }
}
