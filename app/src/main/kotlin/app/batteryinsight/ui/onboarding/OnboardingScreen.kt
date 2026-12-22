package app.batteryinsight.ui.onboarding

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.batteryinsight.R
import app.batteryinsight.ui.components.DesignCard
import app.batteryinsight.ui.components.LabeledField
import app.batteryinsight.ui.components.LabeledSwitch

private const val STEP_COUNT = 4

/**
 * First-run walkthrough (spec 6.1). [onRequestNotificationPermission] is only invoked if the user
 * keeps the charge alarm on, so the system prompt is requested at the point of need, not unconditionally.
 */
@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    onRequestNotificationPermission: () -> Unit,
    onFinished: () -> Unit,
) {
    var step by remember { mutableIntStateOf(0) }
    var capacityText by remember { mutableStateOf("") }
    val manufacturerSpec = stringResource(R.string.health_manufacturer_spec)
    var sourceText by remember { mutableStateOf(manufacturerSpec) }
    var alarmEnabled by remember { mutableStateOf(true) }

    fun finishNow() {
        capacityText.toDoubleOrNull()?.let { viewModel.saveDesignCapacity(it, sourceText) }
        viewModel.setAlarmEnabled(alarmEnabled)
        if (alarmEnabled) onRequestNotificationPermission()
        viewModel.finish()
        onFinished()
    }

    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Scrolls so the keyboard or a large font never hides the fields.
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                when (step) {
                    0 -> WelcomeStep()
                    1 -> DeviceCapacityStep(
                        capacityText = capacityText,
                        onCapacityChange = { capacityText = it },
                        sourceText = sourceText,
                        onSourceChange = { sourceText = it },
                    )
                    2 -> ChargeAlertStep(alarmEnabled = alarmEnabled, onAlarmToggle = { alarmEnabled = it })
                    else -> DoneStep()
                }
            }
        }

        Text(
            stringResource(R.string.onboarding_step_indicator, step + 1, STEP_COUNT),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val button = Modifier.weight(1f).heightIn(min = 48.dp)
            if (step < STEP_COUNT - 1) {
                OutlinedButton(onClick = { finishNow() }, colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = button) { Text(stringResource(R.string.onboarding_skip)) }
                Button(onClick = { step++ }, modifier = button) { Text(stringResource(R.string.onboarding_next)) }
            } else {
                Button(onClick = { finishNow() }, modifier = button) { Text(stringResource(R.string.onboarding_get_started)) }
            }
        }
    }
}

@Composable
private fun StepHeader(icon: Int, title: Int) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.padding(16.dp).size(24.dp))
    }
    Text(stringResource(title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
}

@Composable
private fun StepText(text: Int) {
    Text(stringResource(text), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun WelcomeStep() {
    StepHeader(R.drawable.ic_bolt, R.string.onboarding_welcome_title)
    StepText(R.string.onboarding_welcome_body)
}

@Composable
private fun DeviceCapacityStep(
    capacityText: String,
    onCapacityChange: (String) -> Unit,
    sourceText: String,
    onSourceChange: (String) -> Unit,
) {
    StepHeader(R.drawable.ic_smartphone, R.string.onboarding_device_title)
    Text(
        stringResource(R.string.onboarding_device_detected, Build.MANUFACTURER, Build.MODEL),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
    StepText(R.string.onboarding_device_body)
    DesignCard {
        LabeledField(stringResource(R.string.onboarding_capacity_label), capacityText, onCapacityChange, number = true)
        LabeledField(stringResource(R.string.health_label_source), sourceText, onSourceChange)
    }
}

@Composable
private fun ChargeAlertStep(alarmEnabled: Boolean, onAlarmToggle: (Boolean) -> Unit) {
    StepHeader(R.drawable.ic_notifications, R.string.onboarding_charge_alert_title)
    StepText(R.string.onboarding_charge_alert_body)
    DesignCard {
        LabeledSwitch(stringResource(R.string.onboarding_enable_charge_alert), alarmEnabled, onAlarmToggle)
    }
}

@Composable
private fun DoneStep() {
    StepHeader(R.drawable.ic_check_circle, R.string.onboarding_done_title)
    StepText(R.string.onboarding_done_body)
}
