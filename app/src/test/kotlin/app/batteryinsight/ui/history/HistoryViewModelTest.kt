package app.batteryinsight.ui.history

import app.batteryinsight.data.CompletionState
import app.batteryinsight.data.Session
import app.batteryinsight.data.SessionType
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class HistoryViewModelTest {
    private val now = 1_000_000_000L
    private val dayMs = 24L * 60 * 60 * 1000

    private fun session(
        id: Long,
        type: SessionType,
        daysAgo: Int,
        hasEstimate: Boolean,
        completionState: CompletionState = CompletionState.COMPLETED,
    ) = Session(
        id = id,
        type = type,
        startTimeMillis = now - daysAgo * dayMs,
        endTimeMillis = now - daysAgo * dayMs + 1_000,
        startLevel = 50,
        endLevel = 60,
        chargeAddedMah = null,
        chargeRemovedMah = null,
        completionState = completionState,
        estimatedCapacityMah = if (hasEstimate) 3000.0 else null,
    )

    @Test fun defaultFilterKeepsEverything() {
        val sessions = listOf(
            session(1, SessionType.CHARGING, 1, true),
            session(2, SessionType.DISCHARGING, 40, false),
        )
        val result = HistoryViewModel.applyFilters(sessions, HistoryFilterState(), now)
        assertThat(result).hasSize(2)
    }

    @Test fun typeFilterKeepsOnlyMatchingType() {
        val sessions = listOf(
            session(1, SessionType.CHARGING, 1, true),
            session(2, SessionType.DISCHARGING, 1, true),
        )
        val result = HistoryViewModel.applyFilters(sessions, HistoryFilterState(type = TypeFilter.CHARGING), now)
        assertThat(result.map { it.id }).containsExactly(1L)
    }

    @Test fun dateRangeFilterExcludesOlderSessions() {
        val sessions = listOf(
            session(1, SessionType.CHARGING, 3, true),
            session(2, SessionType.CHARGING, 40, true),
        )
        val result = HistoryViewModel.applyFilters(sessions, HistoryFilterState(dateRange = DateRangeFilter.LAST_7_DAYS), now)
        assertThat(result.map { it.id }).containsExactly(1L)
    }

    @Test fun onlyWithEstimateExcludesSessionsWithoutOne() {
        val sessions = listOf(
            session(1, SessionType.CHARGING, 1, true),
            session(2, SessionType.CHARGING, 1, false),
        )
        val result = HistoryViewModel.applyFilters(sessions, HistoryFilterState(onlyWithEstimate = true), now)
        assertThat(result.map { it.id }).containsExactly(1L)
    }

    @Test fun qualityFilterKeepsOnlyCompleteSessions() {
        val sessions = listOf(
            session(1, SessionType.CHARGING, 1, true, CompletionState.COMPLETED),
            session(2, SessionType.CHARGING, 1, true, CompletionState.INTERRUPTED),
        )
        val result = HistoryViewModel.applyFilters(sessions, HistoryFilterState(quality = QualityFilter.COMPLETE), now)
        assertThat(result.map { it.id }).containsExactly(1L)
    }

    @Test fun qualityFilterKeepsOnlyIncompleteSessions() {
        val sessions = listOf(
            session(1, SessionType.CHARGING, 1, true, CompletionState.COMPLETED),
            session(2, SessionType.CHARGING, 1, true, CompletionState.ACTIVE),
        )
        val result = HistoryViewModel.applyFilters(sessions, HistoryFilterState(quality = QualityFilter.INCOMPLETE), now)
        assertThat(result.map { it.id }).containsExactly(2L)
    }
}
