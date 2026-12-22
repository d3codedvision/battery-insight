package app.batteryinsight.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.batteryinsight.R
import app.batteryinsight.ui.components.CancelButton
import app.batteryinsight.ui.components.DesignCard
import app.batteryinsight.ui.components.LineChart
import app.batteryinsight.data.CompletionState
import app.batteryinsight.data.Session
import app.batteryinsight.data.SessionType
import app.batteryinsight.ui.format.formatMinutes
import app.batteryinsight.ui.health.CapacityChartGeometry
import app.batteryinsight.ui.theme.LocalStatusColors
import java.text.DateFormat
import java.util.Date

@Composable
fun HistoryDetailScreen(viewModel: HistoryDetailViewModel, onDeleted: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    var confirmingDelete by remember { mutableStateOf(false) }
    val session = state.session
    val colors = LocalStatusColors.current

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (session == null) {
            DesignCard { Text(stringResource(R.string.history_detail_unavailable)) }
        } else {
            SummaryCard(session)
            SessionChartCard(session, state.samples.map { it.levelPercent.toDouble() })
            OutlinedButton(
                onClick = { confirmingDelete = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.discharge),
                border = BorderStroke(1.dp, colors.discharge),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.history_detail_delete_button)) }
        }
    }

    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text(stringResource(R.string.history_detail_confirm_title)) },
            text = { Text(stringResource(R.string.history_detail_confirm_text)) },
            confirmButton = {
                Button(
                    onClick = { confirmingDelete = false; viewModel.delete(onDeleted) },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.discharge, contentColor = colors.onDischarge),
                ) { Text(stringResource(R.string.common_delete)) }
            },
            dismissButton = { CancelButton { confirmingDelete = false } },
        )
    }
}

@Composable
private fun SummaryCard(session: Session) {
    val colors = LocalStatusColors.current
    val charging = session.type == SessionType.CHARGING
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    DesignCard(large = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                shape = CircleShape,
                color = if (charging) colors.chargeContainer else colors.dischargeContainer,
                contentColor = if (charging) colors.charge else colors.discharge,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(painterResource(if (charging) R.drawable.ic_bolt else R.drawable.ic_south), contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        stringResource(if (charging) R.string.history_detail_session_charging else R.string.history_detail_session_discharging),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
        // On its own line: a full date and time does not fit beside the pill.
        Text(DateFormat.getDateTimeInstance().format(Date(session.startTimeMillis)), style = MaterialTheme.typography.bodyMedium, color = secondary)
        Text(
            stringResource(R.string.common_level_range, session.startLevel, session.endLevel?.toString() ?: "?"),
            style = MaterialTheme.typography.headlineMedium,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            session.endTimeMillis?.let {
                Text(stringResource(R.string.history_detail_duration, formatMinutes((it - session.startTimeMillis) / 60_000)))
            }
            (session.chargeAddedMah ?: session.chargeRemovedMah)?.let {
                Text(stringResource(if (charging) R.string.history_detail_amount_gained else R.string.history_detail_amount_lost, it))
            }
            if (session.screenOnDurationMillis > 0 || session.screenOffDurationMillis > 0) {
                Text(
                    stringResource(
                        R.string.common_screen_on_off,
                        formatMinutes(session.screenOnDurationMillis / 60_000),
                        formatMinutes(session.screenOffDurationMillis / 60_000),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondary,
                )
            }
            session.estimatedCapacityMah?.let {
                Text(stringResource(R.string.health_estimated_capacity, it), style = MaterialTheme.typography.bodyMedium, color = secondary)
            }
            if (session.completionState != CompletionState.COMPLETED) {
                Text(
                    stringResource(R.string.history_detail_incomplete, session.completionState.name.lowercase()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondary,
                )
            }
        }
    }
}

/** Battery-level line chart over the session's samples; textual summary covers non-visual access. */
@Composable
private fun SessionChartCard(session: Session, levels: List<Double>) {
    val colors = LocalStatusColors.current
    DesignCard {
        Text(stringResource(R.string.history_detail_chart_title), style = MaterialTheme.typography.titleMedium)
        if (levels.size < 2) {
            Text(
                stringResource(R.string.history_detail_chart_insufficient),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@DesignCard
        }
        LineChart(
            normalized = CapacityChartGeometry.normalize(levels),
            color = if (session.type == SessionType.CHARGING) colors.charge else colors.discharge,
            description = stringResource(R.string.history_detail_chart_summary, levels.size, levels.first().toInt(), levels.last().toInt()),
        )
    }
}
