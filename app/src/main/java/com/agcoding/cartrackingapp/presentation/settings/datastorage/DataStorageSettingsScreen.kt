package com.agcoding.cartrackingapp.presentation.settings.datastorage

import androidx.compose.runtime.DisposableEffect
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.AppBottomSheet
import com.agcoding.cartrackingapp.presentation.components.AppConfirmDialog
import com.agcoding.cartrackingapp.presentation.components.Banner
import com.agcoding.cartrackingapp.presentation.components.BannerTone
import com.agcoding.cartrackingapp.presentation.components.CostSegment
import com.agcoding.cartrackingapp.presentation.components.LinkRow
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.PrimaryButton
import com.agcoding.cartrackingapp.presentation.components.SectionCard
import com.agcoding.cartrackingapp.presentation.components.SectionLabel
import com.agcoding.cartrackingapp.presentation.components.SheetHeader
import com.agcoding.cartrackingapp.presentation.components.StackedCostBar
import com.agcoding.cartrackingapp.presentation.components.SwitchRow
import com.agcoding.cartrackingapp.presentation.components.TonalButton
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.detail
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.settings.ImportSummary
import com.agcoding.cartrackingapp.presentation.settings.SettingsUiState
import com.agcoding.cartrackingapp.presentation.settings.SettingsViewModel
import com.agcoding.cartrackingapp.presentation.settings.StorageInfo
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.shared.ui.brand.RoadProgress
import com.agcoding.cartrackingapp.shared.ui.brand.RoadProgressLoop
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.shared.ui.tokens.AppNumbers
import com.agcoding.cartrackingapp.util.FileSizeFormatter
import kotlinx.coroutines.launch

private const val XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

/** What the last tap is doing or did. Drawn at the top, one at a time. */
sealed interface DataJob {
    /** [progress] is null while there is no honest number to give. */
    data class Working(val title: Int, val progress: Float? = null) : DataJob
    data class Saved(val title: Int, val path: String) : DataJob
    data class Brought(val summary: ImportSummary?) : DataJob
    data object Cleared : DataJob
    data class Failed(val title: Int, val reason: String) : DataJob
}

data class DataState(
    val storage: StorageInfo = StorageInfo(),
    val signedIn: Boolean = false,
    val autoBackup: Boolean = true,
    val forecast: Boolean = true,
    val cars: Int = 0,
    val entries: Int = 0,
    val job: DataJob? = null,
)

data class DataActions(
    val onBack: () -> Unit = {},
    val onExcel: () -> Unit = {},
    val onBackup: () -> Unit = {},
    val onAutoBackup: (Boolean) -> Unit = {},
    val onPickBackup: () -> Unit = {},
    val onSpreadsheet: () -> Unit = {},
    val onForecast: (Boolean) -> Unit = {},
    val onTrash: () -> Unit = {},
    val onClear: () -> Unit = {},
    val onShare: (String) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onDismissJob: () -> Unit = {},
)

private fun SettingsUiState.job(progress: Float?): DataJob? = when {
    isExportingExcel -> DataJob.Working(R.string.data_making_excel)
    isExporting -> DataJob.Working(R.string.data_making_backup)
    isGeneratingSampleFile -> DataJob.Working(R.string.data_making_template)
    isSpreadsheetImporting -> DataJob.Working(R.string.data_bringing, progress)
    isImporting -> DataJob.Working(R.string.data_bringing)
    exportExcelError != null -> DataJob.Failed(R.string.data_failed_excel, exportExcelError)
    exportError != null -> DataJob.Failed(R.string.data_failed_backup, exportError)
    sampleFileError != null -> DataJob.Failed(R.string.data_failed_template, sampleFileError)
    importError != null -> DataJob.Failed(R.string.data_failed_import, importError)
    spreadsheetImportError != null -> DataJob.Failed(R.string.data_failed_import, spreadsheetImportError)
    exportExcelSuccess != null -> DataJob.Saved(R.string.data_ready_excel, exportExcelSuccess)
    exportSuccess != null -> DataJob.Saved(R.string.data_ready_backup, exportSuccess)
    sampleFileSuccess != null -> DataJob.Saved(R.string.data_ready_template, sampleFileSuccess)
    importSuccess != null || spreadsheetImportSuccess != null ->
        if (importSummary != null) DataJob.Brought(importSummary) else DataJob.Cleared
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataStorageSettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToTrash: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val progress by viewModel.importProgress.collectAsStateWithLifecycle()
    val counts by viewModel.counts.collectAsStateWithLifecycle()
    val pending by viewModel.pendingBackup.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var spreadsheet by rememberSaveable { mutableStateOf(false) }
    var clearing by rememberSaveable { mutableStateOf(false) }
    // What "try again" repeats. An import has to be picked again: the file it
    // failed on is the first thing to doubt.
    var retry by remember { mutableStateOf<(() -> Unit)?>(null) }

    LaunchedEffect(Unit) { viewModel.refreshStorageSize() }
    DisposableEffect(Unit) { onDispose { viewModel.resetExportImportState() } }

    // Any file: phones disagree on what type a spreadsheet is, so the name and
    // not the picker decides which way it goes in.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::chooseFile)
    }
    val pick = { picker.launch(arrayOf("*/*")) }
    fun start(action: () -> Unit) {
        viewModel.resetExportImportState()
        retry = action
        action()
    }

    val (cars, entries) = counts
    DataContent(
        state = DataState(
            storage = uiState.storageInfo,
            signedIn = uiState.isSignedIn,
            autoBackup = uiState.appSettings.autoBackupToDownloads,
            forecast = uiState.appSettings.forecastingEnabled,
            cars = cars,
            entries = entries,
            job = uiState.job(progress?.fraction),
        ),
        actions = DataActions(
            onBack = onNavigateBack,
            onExcel = { start(viewModel::exportToExcel) },
            onBackup = { start(viewModel::exportData) },
            onAutoBackup = viewModel::updateAutoBackupToDownloads,
            onPickBackup = { start(pick) },
            onSpreadsheet = { spreadsheet = true },
            onForecast = viewModel::updateForecastingEnabled,
            onTrash = onNavigateToTrash,
            onClear = { clearing = true },
            onShare = { path ->
                viewModel.sharableUri(path)?.let { uri ->
                    val send = Intent(Intent.ACTION_SEND)
                        .setType(if (path.endsWith(".json")) "application/json" else XLSX)
                        .putExtra(Intent.EXTRA_STREAM, uri)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    context.startActivity(Intent.createChooser(send, null))
                }
            },
            onRetry = { retry?.let { start(it) } },
            onDismissJob = viewModel::resetExportImportState,
        ),
    )

    if (spreadsheet) {
        AppBottomSheet(onDismissRequest = { spreadsheet = false }) {
            SpreadsheetSteps(
                onClose = { spreadsheet = false },
                onChoose = {
                    spreadsheet = false
                    start(pick)
                },
                onTemplate = {
                    spreadsheet = false
                    start(viewModel::generateSampleSpreadsheet)
                },
            )
        }
    }
    pending?.let { backup ->
        ReplaceDialog(backup.name, cars, entries, viewModel::replaceWithBackup, viewModel::dropBackup)
    }
    if (clearing) {
        ClearDialog(
            cars = cars,
            entries = entries,
            onConfirm = {
                clearing = false
                viewModel.resetExportImportState()
                viewModel.clearAllData()
            },
            onDismiss = { clearing = false },
        )
    }
}

@Composable
fun DataContent(state: DataState, actions: DataActions = DataActions()) {
    val scheme = LocalAppColorScheme.current
    val busy = state.job is DataJob.Working
    // One thing at a time: a second file on top of the first only confuses both.
    fun unlessBusy(action: () -> Unit): () -> Unit = { if (!busy) action() }

    Page(title = stringResource(R.string.data_title), onBack = actions.onBack, spacing = 0) {
        state.job?.let { job ->
            item(key = "job") { JobCard(job, actions, Modifier.padding(bottom = 12.dp).animateItem()) }
        }
        item { StorageSummary(state.storage) }

        section(R.string.data_out)
        item {
            LinkRow(
                AppIcons.FileXls, stringResource(R.string.data_excel), unlessBusy(actions.onExcel),
                detail = stringResource(R.string.data_excel_detail), horizontalPadding = 0,
            )
        }
        item {
            LinkRow(
                AppIcons.BracketsCurly, stringResource(R.string.data_backup), unlessBusy(actions.onBackup),
                detail = stringResource(R.string.data_backup_detail), horizontalPadding = 0,
            )
        }
        item {
            SwitchRow(
                icon = AppIcons.ClockCounterClockwise,
                title = stringResource(R.string.data_auto),
                detail = stringResource(
                    when {
                        !state.signedIn -> R.string.data_auto_locked
                        state.autoBackup -> R.string.data_auto_on
                        else -> R.string.data_auto_off
                    }
                ),
                // Without an account it is the only copy, and stays on.
                checked = state.autoBackup || !state.signedIn,
                onChange = actions.onAutoBackup,
                enabled = state.signedIn,
            )
        }

        section(R.string.data_in)
        item {
            LinkRow(
                AppIcons.UploadSimple, stringResource(R.string.data_from_backup), unlessBusy(actions.onPickBackup),
                detail = stringResource(R.string.data_from_backup_detail), horizontalPadding = 0,
            )
        }
        item {
            LinkRow(
                AppIcons.FileCsv, stringResource(R.string.data_from_sheet), unlessBusy(actions.onSpreadsheet),
                detail = stringResource(R.string.data_from_sheet_detail), horizontalPadding = 0,
            )
        }

        section(R.string.data_rest)
        item {
            SwitchRow(
                icon = AppIcons.ChartLine,
                title = stringResource(R.string.data_forecast),
                detail = stringResource(R.string.data_forecast_detail),
                checked = state.forecast,
                onChange = actions.onForecast,
            )
        }
        item {
            LinkRow(
                AppIcons.Trash, stringResource(R.string.trash_title), actions.onTrash,
                detail = stringResource(R.string.data_trash_detail), horizontalPadding = 0,
            )
        }
        item {
            LinkRow(
                AppIcons.Broom,
                stringResource(R.string.data_clear),
                { if (!state.signedIn && !busy) actions.onClear() },
                detail = stringResource(
                    if (state.signedIn) R.string.data_clear_locked else R.string.data_clear_detail
                ),
                horizontalPadding = 0,
                trailing = if (state.signedIn) {
                    {
                        Text(
                            stringResource(R.string.data_locked),
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.contentSecondary,
                        )
                    }
                } else null,
            )
        }
    }
}

private fun LazyListScope.section(title: Int) = item {
    SectionLabel(stringResource(title), Modifier.padding(top = 24.dp, bottom = 4.dp))
}

@Composable
private fun JobCard(job: DataJob, actions: DataActions, modifier: Modifier = Modifier) {
    val scheme = LocalAppColorScheme.current
    when (job) {
        is DataJob.Working -> InsetCard(modifier) {
            Row {
                Text(
                    stringResource(job.title),
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.contentPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (job.progress != null) {
                    Text("${(job.progress * 100).toInt()}%", style = AppNumbers.compact, color = scheme.contentPrimary)
                }
            }
            Spacer(Modifier.height(8.dp))
            when {
                job.progress != null -> RoadProgress(job.progress)
                LocalInspectionMode.current -> RoadProgress(.6f)
                else -> RoadProgressLoop()
            }
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.data_keep_open),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.contentSecondary,
            )
        }
        is DataJob.Saved -> Banner(
            title = stringResource(job.title),
            body = stringResource(R.string.data_saved_in, job.path.substringAfterLast('/')),
            icon = AppIcons.CheckCircle,
            actionLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) stringResource(R.string.data_share) else null,
            onClick = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                { actions.onShare(job.path) }
            } else null,
            onDismiss = actions.onDismissJob,
            modifier = modifier,
        )
        is DataJob.Brought -> Banner(
            title = stringResource(R.string.data_brought),
            body = job.summary?.sentence(),
            icon = AppIcons.CheckCircle,
            onDismiss = actions.onDismissJob,
            modifier = modifier,
        )
        DataJob.Cleared -> Banner(
            title = stringResource(R.string.data_cleared),
            icon = AppIcons.CheckCircle,
            onDismiss = actions.onDismissJob,
            modifier = modifier,
        )
        is DataJob.Failed -> Banner(
            title = stringResource(job.title),
            body = job.reason,
            icon = AppIcons.WarningCircle,
            tone = BannerTone.ERROR,
            actionLabel = stringResource(R.string.data_retry),
            onClick = actions.onRetry,
            onDismiss = actions.onDismissJob,
            modifier = modifier,
        )
    }
}

/** "3 αυτοκίνητα, 182 κινήσεις": only what actually came. */
@Composable
fun ImportSummary.sentence(): String {
    val entries = refills + expenses
    return listOfNotNull(
        cars.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.data_count_cars, it, it) },
        entries.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.data_count_entries, it, it) },
        trips.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.data_count_trips, it, it) },
        reminders.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.data_count_reminders, it, it) },
    ).joinToString(", ").ifEmpty { stringResource(R.string.data_brought_nothing) }
}

@Composable
private fun StorageSummary(storage: StorageInfo) {
    val scheme = LocalAppColorScheme.current
    val parts = listOf(
        Triple(R.string.data_space_yours, storage.dataSize, scheme.actionPrimary),
        Triple(R.string.data_space_cache, storage.cacheSize, scheme.contentDisabled),
    )
    InsetCard {
        Row {
            Text(
                stringResource(R.string.data_space),
                style = MaterialTheme.typography.titleMedium,
                color = scheme.contentPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(FileSizeFormatter.format(storage.totalSize), style = AppNumbers.compact, color = scheme.contentPrimary)
        }
        Spacer(Modifier.height(12.dp))
        StackedCostBar(parts.map { (label, size, color) -> CostSegment(size.toDouble(), color, stringResource(label)) })
        Spacer(Modifier.height(8.dp))
        parts.forEach { (label, size, color) ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.contentPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(FileSizeFormatter.format(size), style = AppNumbers.compact, color = scheme.contentPrimary)
            }
        }
    }
}

@Composable
private fun InsetCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    SectionCard(modifier) { Column(Modifier.padding(horizontal = 20.dp)) { content() } }

@Composable
fun SpreadsheetSteps(onClose: () -> Unit = {}, onChoose: () -> Unit = {}, onTemplate: () -> Unit = {}) {
    val scheme = LocalAppColorScheme.current
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp),
    ) {
        SheetHeader(
            title = stringResource(R.string.data_from_sheet),
            subtitle = stringResource(R.string.data_sheet_adds),
            onClose = onClose,
        )
        listOf(R.string.data_sheet_1, R.string.data_sheet_2, R.string.data_sheet_3).forEachIndexed { i, step ->
            Text("${i + 1}. ${stringResource(step)}", style = MaterialTheme.typography.bodyLarge, color = scheme.contentPrimary)
        }
        Spacer(Modifier.height(4.dp))
        PrimaryButton(stringResource(R.string.data_choose_file), onChoose, icon = AppIcons.UploadSimple)
        TonalButton(stringResource(R.string.data_get_template), onTemplate, icon = AppIcons.DownloadSimple)
    }
}

@Composable
private fun holding(cars: Int, entries: Int) = listOf(
    pluralStringResource(R.plurals.data_count_cars, cars, cars),
    pluralStringResource(R.plurals.data_count_entries, entries, entries),
).joinToString(", ")

@Composable
fun ReplaceDialog(name: String, cars: Int, entries: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AppConfirmDialog(
        title = stringResource(R.string.data_replace_title),
        message = if (cars == 0) stringResource(R.string.data_replace_empty, name)
        else stringResource(R.string.data_replace_body, name, holding(cars, entries)),
        confirmLabel = stringResource(R.string.data_replace_action),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        icon = AppIcons.UploadSimple,
        destructive = cars > 0,
    )
}

@Composable
fun ClearDialog(cars: Int, entries: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AppConfirmDialog(
        title = stringResource(R.string.data_clear_title),
        message = stringResource(R.string.data_clear_body, holding(cars, entries)),
        confirmLabel = stringResource(R.string.data_clear),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        icon = AppIcons.Trash,
        destructive = true,
    )
}
