package app.batteryinsight.ui.history

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import app.batteryinsight.ui.components.AccessibleFilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import app.batteryinsight.R
import app.batteryinsight.ui.components.DesignCard
import app.batteryinsight.ui.theme.LocalStatusColors
import app.batteryinsight.data.CompletionState
import app.batteryinsight.data.Session
import app.batteryinsight.data.SessionType
import app.batteryinsight.export.SessionExporter
import app.batteryinsight.ui.components.LabeledSwitch
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(viewModel: HistoryViewModel, onOpenSession: (Long) -> Unit) {
    val sessions by viewModel.sessions.collectAsState()
    val filters by viewModel.filters.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deletedMessage = stringResource(R.string.history_snackbar_deleted)
    val undoLabel = stringResource(R.string.history_snackbar_undo)

    fun deleteWithUndo(id: Long) {
        viewModel.delete(id)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = deletedMessage,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete(id)
        }
    }

    // The outer Scaffold already handles the system bars.
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { FilterRows(filters, viewModel) }
            item {
                DesignCard {
                    LabeledSwitch(stringResource(R.string.history_filter_only_with_estimate), filters.onlyWithEstimate, viewModel::setOnlyWithEstimate)
                }
            }
            item {
                ExportRow(
                    onExportCsv = { shareExport(context, SessionExporter.toCsv(sessions), "sessions.csv", "text/csv") },
                    onExportJson = { shareExport(context, SessionExporter.toJson(sessions), "sessions.json", "application/json") },
                )
            }
            if (sessions.isEmpty()) {
                item {
                    DesignCard(large = true) {
                        Text(
                            stringResource(R.string.history_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                items(sessions, key = { it.id }) { session ->
                    SessionCard(session, onClick = { onOpenSession(session.id) }, onDelete = { deleteWithUndo(session.id) })
                }
            }
        }
    }
}

@Composable
private fun ChipGroup(content: @Composable () -> Unit) {
    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
private fun <T> Chip(value: T, current: T, label: Int, onSelect: (T) -> Unit) {
    AccessibleFilterChip(selected = value == current, onClick = { onSelect(value) }, label = { Text(stringResource(label)) })
}

@Composable
private fun FilterRows(filters: HistoryFilterState, viewModel: HistoryViewModel) {
    Column {
        ChipGroup {
            Chip(TypeFilter.ALL, filters.type, R.string.history_filter_all, viewModel::setTypeFilter)
            Chip(TypeFilter.CHARGING, filters.type, R.string.charge_status_charging, viewModel::setTypeFilter)
            Chip(TypeFilter.DISCHARGING, filters.type, R.string.charge_status_discharging, viewModel::setTypeFilter)
        }
        ChipGroup {
            Chip(DateRangeFilter.ALL, filters.dateRange, R.string.history_filter_all_time, viewModel::setDateRangeFilter)
            Chip(DateRangeFilter.LAST_7_DAYS, filters.dateRange, R.string.history_filter_7_days, viewModel::setDateRangeFilter)
            Chip(DateRangeFilter.LAST_30_DAYS, filters.dateRange, R.string.history_filter_30_days, viewModel::setDateRangeFilter)
        }
        ChipGroup {
            Chip(QualityFilter.ALL, filters.quality, R.string.history_filter_quality_any, viewModel::setQualityFilter)
            Chip(QualityFilter.COMPLETE, filters.quality, R.string.history_filter_quality_complete, viewModel::setQualityFilter)
            Chip(QualityFilter.INCOMPLETE, filters.quality, R.string.history_filter_quality_incomplete, viewModel::setQualityFilter)
        }
    }
}

@Composable
private fun ExportRow(onExportCsv: () -> Unit, onExportJson: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onExportCsv, colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text(stringResource(R.string.history_export_csv)) }
        OutlinedButton(onClick = onExportJson, colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text(stringResource(R.string.history_export_json)) }
    }
}

@Composable
private fun SessionCard(session: Session, onClick: () -> Unit, onDelete: () -> Unit) {
    val colors = LocalStatusColors.current
    val charging = session.type == SessionType.CHARGING
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = if (charging) colors.chargeContainer else colors.dischargeContainer,
                contentColor = if (charging) colors.charge else colors.discharge,
            ) {
                Icon(
                    painterResource(if (charging) R.drawable.ic_bolt else R.drawable.ic_south),
                    contentDescription = null,
                    modifier = Modifier.padding(10.dp).size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(if (charging) R.string.charge_status_charging else R.string.charge_status_discharging),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(stringResource(R.string.common_level_range, session.startLevel, session.endLevel?.toString() ?: "?"), style = MaterialTheme.typography.bodyMedium)
                if (session.completionState != CompletionState.COMPLETED) {
                    Text(
                        stringResource(R.string.history_session_incomplete),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.history_delete_session_cd))
            }
        }
    }
}

/** Writes [content] to a cache file and launches the system share sheet, per spec 6.5. */
private fun shareExport(context: Context, content: String, fileName: String, mimeType: String) {
    val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val file = File(exportsDir, fileName)
    file.writeText(content)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.history_export_chooser_title)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    })
}
