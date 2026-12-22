package app.batteryinsight.ui.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import app.batteryinsight.ui.components.AccessibleFilterChip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.batteryinsight.R
import app.batteryinsight.ui.components.CancelButton
import app.batteryinsight.ui.components.DesignCard
import app.batteryinsight.ui.components.LabeledField
import app.batteryinsight.ui.theme.LocalStatusColors
import app.batteryinsight.settings.TemperatureUnit
import app.batteryinsight.settings.ThemeMode
import app.batteryinsight.ui.components.LabeledSwitch
import java.text.DateFormat
import java.util.Date

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val settings by viewModel.settings.collectAsState()
    val storageUsageBytes by viewModel.storageUsageBytes.collectAsState()
    val lastCollectionTimeMillis by viewModel.lastCollectionTimeMillis.collectAsState()
    val context = LocalContext.current
    var capacityText by remember { mutableStateOf("") }
    val defaultSource = stringResource(R.string.settings_default_source)
    var sourceText by remember { mutableStateOf(defaultSource) }
    var confirmDelete by remember { mutableStateOf(false) }
    var explainingOverlayPermission by remember { mutableStateOf(false) }

    val overlayPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (AndroidSettings.canDrawOverlays(context)) viewModel.setOverlayEnabled(true)
    }

    val colors = LocalStatusColors.current
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Section(R.string.settings_monitoring_title) {
            Body(stringResource(R.string.settings_monitoring_desc))
            settings?.let { s ->
                Divider()
                LabeledSwitch(stringResource(R.string.settings_charge_alarm), s.chargeAlarmEnabled, viewModel::setAlarmEnabled)
            }
        }

        Section(R.string.settings_appearance_title) {
            settings?.let { s ->
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ThemeMode.LIGHT to R.string.settings_theme_light,
                        ThemeMode.DARK to R.string.settings_theme_dark,
                        ThemeMode.AMOLED to R.string.settings_theme_amoled,
                        ThemeMode.SYSTEM to R.string.settings_theme_system,
                    ).forEach { (mode, label) ->
                        AccessibleFilterChip(selected = s.themeMode == mode, onClick = { viewModel.setThemeMode(mode) }, label = { Text(stringResource(label)) })
                    }
                }
            }
        }

        Section(R.string.settings_units_title) {
            settings?.let { s ->
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        TemperatureUnit.CELSIUS to R.string.settings_unit_celsius,
                        TemperatureUnit.FAHRENHEIT to R.string.settings_unit_fahrenheit,
                    ).forEach { (unit, label) ->
                        AccessibleFilterChip(selected = s.temperatureUnit == unit, onClick = { viewModel.setTemperatureUnit(unit) }, label = { Text(stringResource(label)) })
                    }
                }
            }
        }

        Section(
            R.string.settings_overlay_title,
            trailing = settings?.let {
                stringResource(if (it.overlayEnabled) R.string.settings_overlay_status_active else R.string.settings_overlay_status_off)
            },
        ) {
            Body(stringResource(R.string.settings_overlay_desc))
            settings?.let { s ->
                Divider()
                LabeledSwitch(
                    label = stringResource(R.string.settings_overlay_enabled),
                    checked = s.overlayEnabled,
                    onCheckedChange = { enable ->
                        if (!enable) {
                            viewModel.setOverlayEnabled(false)
                        } else if (AndroidSettings.canDrawOverlays(context)) {
                            viewModel.setOverlayEnabled(true)
                        } else {
                            explainingOverlayPermission = true
                        }
                    },
                )
                if (s.overlayEnabled) {
                    Divider()
                    LabeledSwitch(stringResource(R.string.settings_overlay_level), s.overlayShowLevel, viewModel::setOverlayShowLevel)
                    Divider()
                    LabeledSwitch(stringResource(R.string.metric_current), s.overlayShowCurrent, viewModel::setOverlayShowCurrent)
                    Divider()
                    LabeledSwitch(stringResource(R.string.metric_voltage), s.overlayShowVoltage, viewModel::setOverlayShowVoltage)
                    Divider()
                    LabeledSwitch(stringResource(R.string.metric_temperature), s.overlayShowTemperature, viewModel::setOverlayShowTemperature)
                }
            }
        }

        Section(R.string.settings_tips_title) {
            settings?.let { s ->
                LabeledSwitch(stringResource(R.string.settings_tips_show), s.tipsEnabled, viewModel::setTipsEnabled)
                OutlinedButton(onClick = viewModel::restoreDismissedTips, enabled = s.dismissedTipIds.isNotEmpty(), colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = wideButton) {
                    Text(stringResource(R.string.settings_tips_restore))
                }
            }
        }

        Section(R.string.health_design_capacity_title) {
            settings?.designCapacityMah?.let { current ->
                Body(stringResource(R.string.settings_design_capacity_current, current, settings?.designCapacitySource ?: stringResource(R.string.common_unknown_value)))
            }
            LabeledField(stringResource(R.string.health_label_mah), capacityText, { capacityText = it }, number = true)
            LabeledField(stringResource(R.string.settings_source_label), sourceText, { sourceText = it })
            Button(onClick = { capacityText.toDoubleOrNull()?.let { viewModel.setDesignCapacity(it, sourceText) } }, modifier = wideButton) {
                Text(stringResource(R.string.settings_save_design_capacity))
            }
        }

        Section(R.string.settings_data_title) {
            Text(stringResource(R.string.settings_storage_used, formatBytes(storageUsageBytes)), style = MaterialTheme.typography.bodyMedium)
            Body(
                stringResource(
                    R.string.settings_last_collection,
                    lastCollectionTimeMillis?.let { DateFormat.getDateTimeInstance().format(Date(it)) }
                        ?: stringResource(R.string.settings_no_data_collected),
                ),
            )
            OutlinedButton(
                onClick = { confirmDelete = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.discharge),
                border = BorderStroke(1.dp, colors.discharge),
                modifier = wideButton,
            ) { Text(stringResource(R.string.settings_delete_all_data)) }
        }

        Section(R.string.settings_about_title, trailing = stringResource(R.string.settings_version, viewModel.appVersion)) {
            Body(stringResource(R.string.settings_about_body))
            OutlinedButton(onClick = viewModel::replayTutorial, colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = wideButton) { Text(stringResource(R.string.settings_replay_tutorial)) }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.settings_confirm_delete_title)) },
            text = { Text(stringResource(R.string.settings_confirm_delete_text)) },
            confirmButton = {
                Button(
                    onClick = { viewModel.deleteAllData(); confirmDelete = false },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.discharge, contentColor = colors.onDischarge),
                ) { Text(stringResource(R.string.common_delete)) }
            },
            dismissButton = {
                CancelButton { confirmDelete = false }
            },
        )
    }

    if (explainingOverlayPermission) {
        AlertDialog(
            onDismissRequest = { explainingOverlayPermission = false },
            title = { Text(stringResource(R.string.settings_overlay_permission_title)) },
            text = {
                Text(stringResource(R.string.settings_overlay_permission_text))
            },
            confirmButton = {
                Button(onClick = {
                    explainingOverlayPermission = false
                    overlayPermissionLauncher.launch(
                        Intent(AndroidSettings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")),
                    )
                }) { Text(stringResource(R.string.settings_open_settings)) }
            },
            dismissButton = {
                CancelButton { explainingOverlayPermission = false }
            },
        )
    }
}

private val wideButton = Modifier.fillMaxWidth().heightIn(min = 48.dp)

@Composable
private fun Section(title: Int, trailing: String? = null, content: @Composable ColumnScope.() -> Unit) {
    DesignCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            trailing?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        content()
    }
}

@Composable
private fun Body(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Divider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun formatBytes(bytes: Long?): String {
    if (bytes == null) return stringResource(R.string.common_unknown_value)
    val kb = bytes / 1024.0
    return if (kb < 1024) stringResource(R.string.settings_kb, kb) else stringResource(R.string.settings_mb, kb / 1024)
}
