package app.batteryinsight.ui.use

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.batteryinsight.R
import app.batteryinsight.data.Session
import app.batteryinsight.estimate.RuntimeEstimator
import app.batteryinsight.ui.components.BatteryHeroCard
import app.batteryinsight.ui.components.DesignCard
import app.batteryinsight.ui.components.ValueOrDash
import app.batteryinsight.ui.format.formatMinutes

@Composable
fun UseScreen(viewModel: UseViewModel) {
    val state by viewModel.uiState.collectAsState()
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item {
            val reading = state.reading
            BatteryHeroCard(reading, plugged = reading != null && !state.isDischarging) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                CurrentRow(reading?.currentMilliAmps, state.isDischarging)
            }
        }
        if (state.isDischarging) {
            item { RemainingTimeCard(state) }
        } else if (state.reading != null) {
            item { LastDischargeCard(state.lastDischargeSession) }
        }
    }
}

@Composable
private fun CurrentRow(milliAmps: Double?, discharging: Boolean) {
    val value = milliAmps?.let { stringResource(R.string.common_ma, it) }
    if (value == null && !discharging) {
        Text(
            stringResource(R.string.unavailable_on_device),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.metric_current), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ValueOrDash(value, MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun RemainingTimeCard(state: UseUiState) {
    DesignCard(large = true) {
        Text(stringResource(R.string.use_remaining_time_title), style = MaterialTheme.typography.titleMedium)
        if (!state.hasAnyEstimate) {
            Text(
                stringResource(R.string.collecting_data) +
                    stringResource(R.string.use_remaining_time_requirement, RuntimeEstimator.MIN_SPAN_MILLIS / 60_000),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            RemainingTimeRow(stringResource(R.string.use_remaining_mixed), state.minutesRemainingMixed)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            RemainingTimeRow(stringResource(R.string.use_remaining_screen_on), state.minutesRemainingScreenOn)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            RemainingTimeRow(stringResource(R.string.use_remaining_screen_off), state.minutesRemainingScreenOff)
        }
    }
}

@Composable
private fun RemainingTimeRow(label: String, minutes: Long?) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(
            minutes?.let { formatMinutes(it) } ?: stringResource(R.string.use_not_enough_data),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LastDischargeCard(session: Session?) {
    DesignCard(large = true) {
        Text(stringResource(R.string.last_session_label), style = MaterialTheme.typography.titleMedium)
        if (session == null) {
            Text(
                stringResource(R.string.collecting_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                stringResource(R.string.common_level_range, session.startLevel, session.endLevel?.toString() ?: "?"),
                style = MaterialTheme.typography.headlineSmall,
            )
            ValueOrDash(session.chargeRemovedMah?.let { stringResource(R.string.common_mah, it) }, MaterialTheme.typography.bodyLarge)
        }
    }
}
