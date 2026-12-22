package app.batteryinsight.ui.health

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.batteryinsight.R
import app.batteryinsight.ui.components.CancelButton
import app.batteryinsight.ui.components.DesignCard
import app.batteryinsight.ui.components.LabeledField
import app.batteryinsight.ui.components.LineChart
import app.batteryinsight.data.Session
import app.batteryinsight.estimate.HealthConfidence
import app.batteryinsight.ui.theme.LocalStatusColors
import java.text.DateFormat
import java.util.Date

@Composable
fun HealthScreen(viewModel: HealthViewModel) {
    val state by viewModel.uiState.collectAsState()
    val selectedIndex by viewModel.selectedIndex.collectAsState()
    var editingCapacity by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        HealthSummaryCard(state.aggregate)
        CapacityTrendCard(
            sessions = state.trendSessions,
            selectedIndex = selectedIndex,
            onSelect = viewModel::selectPoint,
        )
        DesignCapacityCard(
            designCapacityMah = state.designCapacityMah,
            designCapacitySource = state.designCapacitySource,
            onEdit = { editingCapacity = true },
        )
        Text(
            stringResource(R.string.health_methodology),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }

    if (editingCapacity) {
        DesignCapacityDialog(
            initialMah = state.designCapacityMah,
            initialSource = state.designCapacitySource,
            onDismiss = { editingCapacity = false },
            onSave = { mah, source -> viewModel.setDesignCapacity(mah, source); editingCapacity = false },
        )
    }
}

@Composable
private fun HealthSummaryCard(aggregate: app.batteryinsight.estimate.HealthAggregate) {
    val colors = LocalStatusColors.current
    DesignCard(large = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                aggregate.healthPercent?.let { stringResource(R.string.health_percent_value, it) }
                    ?: stringResource(R.string.health_percent_dash),
                style = MaterialTheme.typography.displaySmall,
            )
            Surface(shape = CircleShape, color = colors.healthContainer, contentColor = colors.health) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        painterResource(
                            if (aggregate.confidence == HealthConfidence.INSUFFICIENT_DATA) {
                                R.drawable.ic_hourglass_empty
                            } else {
                                R.drawable.ic_monitoring
                            },
                        ),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(stringResource(confidenceLabelRes(aggregate.confidence)), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        val secondary = MaterialTheme.colorScheme.onSurfaceVariant
        Column {
            Text(
                pluralStringResource(R.plurals.health_based_on_sessions, aggregate.sampleCount, aggregate.sampleCount),
                style = MaterialTheme.typography.bodyMedium,
                color = secondary,
            )
            aggregate.medianCapacityMah?.let {
                Text(stringResource(R.string.health_estimated_capacity, it), style = MaterialTheme.typography.bodyMedium, color = secondary)
            }
        }
    }
}

/**
 * Line + point chart of estimated capacity per charging session. Points are tappable; the
 * selected one is also named in plain text below the chart (not color alone), and the whole
 * series has a text summary via [Modifier.semantics] for screen readers, per spec 7.2.
 */
@Composable
private fun CapacityTrendCard(sessions: List<Session>, selectedIndex: Int?, onSelect: (Int?) -> Unit) {
    DesignCard {
        Text(stringResource(R.string.health_capacity_trend_title), style = MaterialTheme.typography.titleMedium)
        if (sessions.size < 2) {
            Text(
                stringResource(R.string.health_capacity_trend_need_more),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@DesignCard
        }
        val values = sessions.map { it.estimatedCapacityMah!! }
        val summary = stringResource(
            R.string.health_capacity_trend_summary,
            sessions.size,
            values.min(),
            values.max(),
            values.last(),
        )
        LineChart(
            normalized = CapacityChartGeometry.normalize(values),
            color = LocalStatusColors.current.health,
            description = summary,
            showPoints = true,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
        )
        Text(
            stringResource(R.string.health_capacity_trend_tap_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        selectedIndex?.let { sessions.getOrNull(it) }?.let { session ->
            val date = DateFormat.getDateInstance().format(Date(session.startTimeMillis))
            Text(
                stringResource(R.string.health_capacity_trend_selected, date, session.estimatedCapacityMah!!),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun DesignCapacityCard(designCapacityMah: Double?, designCapacitySource: String?, onEdit: () -> Unit) {
    val health = LocalStatusColors.current.health
    DesignCard {
        Text(stringResource(R.string.health_design_capacity_title), style = MaterialTheme.typography.titleMedium)
        Text(
            designCapacityMah?.let {
                stringResource(R.string.health_design_capacity_value, it, designCapacitySource ?: stringResource(R.string.common_unknown_value))
            } ?: stringResource(R.string.health_design_capacity_unset),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
            onClick = onEdit,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = health),
            border = BorderStroke(1.dp, health),
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.health_edit_design_capacity)) }
    }
}

@Composable
private fun DesignCapacityDialog(
    initialMah: Double?,
    initialSource: String?,
    onDismiss: () -> Unit,
    onSave: (Double, String) -> Unit,
) {
    var mahText by remember { mutableStateOf(initialMah?.let { "%.0f".format(it) } ?: "") }
    val manufacturerSpec = stringResource(R.string.health_manufacturer_spec)
    var sourceText by remember { mutableStateOf(initialSource ?: manufacturerSpec) }
    val colors = LocalStatusColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.health_design_capacity_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LabeledField(stringResource(R.string.health_label_mah), mahText, { mahText = it }, number = true)
                LabeledField(stringResource(R.string.health_label_source), sourceText, { sourceText = it })
            }
        },
        confirmButton = {
            Button(
                onClick = { mahText.toDoubleOrNull()?.let { onSave(it, sourceText) } },
                colors = ButtonDefaults.buttonColors(containerColor = colors.health, contentColor = colors.onHealth),
            ) { Text(stringResource(R.string.common_save)) }
        },
        dismissButton = { CancelButton(colors.health, onDismiss) },
    )
}

private fun confidenceLabelRes(confidence: HealthConfidence) = when (confidence) {
    HealthConfidence.INSUFFICIENT_DATA -> R.string.health_confidence_insufficient
    HealthConfidence.EARLY_ESTIMATE -> R.string.health_confidence_early
    HealthConfidence.MORE_DATA_AVAILABLE -> R.string.health_confidence_more
}
