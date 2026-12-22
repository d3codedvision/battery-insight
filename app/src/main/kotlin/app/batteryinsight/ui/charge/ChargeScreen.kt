package app.batteryinsight.ui.charge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.graphics.Color
import app.batteryinsight.ui.components.BatteryHeroCard
import app.batteryinsight.ui.components.DesignCard
import app.batteryinsight.ui.components.ValueOrDash
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Slider
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.batteryinsight.R
import kotlin.math.roundToInt
import app.batteryinsight.ui.format.formatMinutes
import app.batteryinsight.ui.format.formatTemperature
import app.batteryinsight.ui.components.LabeledSwitch
import app.batteryinsight.ui.tips.TipCard

@Composable
fun ChargeScreen(viewModel: ChargeViewModel) {
    val state by viewModel.uiState.collectAsState()
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(if (state.isPlugged) 16.dp else 24.dp),
    ) {
        item { BatteryHeroCard(state.reading, state.isPlugged) }
        if (state.isPlugged) {
            item {
                ChargeTargetCard(
                    targetPercent = state.targetPercent,
                    alarmEnabled = state.alarmEnabled,
                    onTargetChange = viewModel::setTargetPercent,
                    onAlarmToggle = viewModel::setAlarmEnabled,
                )
            }
            item { TimeToTargetCard(state) }
            item { TelemetryCard(state) }
            if (state.showNoisyCurrentTip) {
                item {
                    TipCard(
                        text = stringResource(R.string.charge_tip_noisy_current),
                        onDismiss = viewModel::dismissNoisyCurrentTip,
                    )
                }
            }
        } else if (state.reading != null) {
            item { LastSessionCard(state) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChargeTargetCard(
    targetPercent: Int,
    alarmEnabled: Boolean,
    onTargetChange: (Int) -> Unit,
    onAlarmToggle: (Boolean) -> Unit,
) {
    val sliderDescription = stringResource(R.string.cd_charge_target, targetPercent)
    val sliderState = rememberSliderState(targetPercent.toFloat(), 49, 50f..100f)
    LaunchedEffect(targetPercent) { sliderState.value = targetPercent.toFloat() }
    DesignCard {
        Text(
            stringResource(R.string.charge_target_value, stringResource(R.string.charge_target_title), targetPercent),
            style = MaterialTheme.typography.titleMedium,
        )
        Slider(
            state = sliderState,
            onValueChange = { sliderState.value = it; onTargetChange(it.roundToInt()) },
            // Thin track and round handle, as designed.
            thumb = { Box(Modifier.size(16.dp).background(MaterialTheme.colorScheme.primary, CircleShape)) },
            track = { state ->
                SliderDefaults.Track(
                    sliderState = state,
                    modifier = Modifier.height(8.dp),
                    colors = SliderDefaults.colors(
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
                    drawStopIndicator = null,
                    thumbTrackGapSize = 0.dp,
                )
            },
            modifier = Modifier.semantics { contentDescription = sliderDescription },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        LabeledSwitch(stringResource(R.string.charge_alarm_toggle), alarmEnabled, onAlarmToggle)
    }
}

@Composable
private fun TimeToTargetCard(state: ChargeUiState) {
    val unknown = stringResource(R.string.common_dash)
    DesignCard {
        Text(stringResource(R.string.charge_time_to_target, state.targetPercent, state.minutesToTarget?.let { formatMinutes(it) } ?: unknown))
        Text(stringResource(R.string.charge_time_to_full, state.minutesToFull?.let { formatMinutes(it) } ?: unknown))
    }
}

@Composable
private fun TelemetryCard(state: ChargeUiState) {
    val reading = state.reading
    DesignCard {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Metric(R.string.metric_current, reading?.currentMilliAmps?.let { stringResource(R.string.common_ma, it) })
            Metric(R.string.metric_temperature, formatTemperature(reading?.temperatureCelsius, state.temperatureUnit))
            Metric(R.string.metric_voltage, reading?.voltageMilliVolts?.let { stringResource(R.string.common_mv, it) })
        }
    }
}

@Composable
private fun RowScope.Metric(label: Int, value: String?) {
    Column(
        modifier = Modifier.weight(1f).semantics(mergeDescendants = true) { },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ValueOrDash(value, MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun LastSessionCard(state: ChargeUiState) {
    val session = state.lastChargingSession
    DesignCard(large = true) {
        Text(stringResource(R.string.last_session_label), style = MaterialTheme.typography.titleMedium)
        if (session == null) {
            Text(stringResource(R.string.collecting_data))
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.common_level_range, session.startLevel, session.endLevel?.toString() ?: "?"),
                    style = MaterialTheme.typography.headlineSmall,
                )
                ValueOrDash(session.chargeAddedMah?.let { stringResource(R.string.common_mah, it) }, MaterialTheme.typography.bodyLarge)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            val unknown = stringResource(R.string.common_dash)
            val on = state.lastSessionScreenOnMinutes
            val off = state.lastSessionScreenOffMinutes
            val measured = on != null && off != null && on + off > 0
            Text(
                stringResource(
                    R.string.common_screen_on_off,
                    if (measured) formatMinutes(on!!) else unknown,
                    if (measured) formatMinutes(off!!) else unknown,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
