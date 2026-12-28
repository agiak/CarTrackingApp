package com.agcoding.cartrackingapp.presentation.onboarding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.data.export.ImportProgress
import com.agcoding.cartrackingapp.data.export.ImportStep
import com.agcoding.cartrackingapp.presentation.components.AppTextButton
import com.agcoding.cartrackingapp.presentation.components.Banner
import com.agcoding.cartrackingapp.presentation.components.BannerTone
import com.agcoding.cartrackingapp.presentation.components.FactRow
import com.agcoding.cartrackingapp.presentation.components.LinkRow
import com.agcoding.cartrackingapp.presentation.components.PrimaryButton
import com.agcoding.cartrackingapp.presentation.components.SectionCard
import com.agcoding.cartrackingapp.presentation.components.TonalButton
import com.agcoding.cartrackingapp.presentation.components.TransferProgress
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.detail
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.settings.ImportSummary
import com.agcoding.cartrackingapp.presentation.settings.SettingsViewModel
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.shared.ui.brand.RoadProgress
import com.agcoding.cartrackingapp.shared.ui.brand.RoadProgressLoop
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.util.formatNumber
import kotlinx.coroutines.launch

/** Where the last question stands. */
sealed interface ImportPhase {
    data object Ask : ImportPhase
    data class Bringing(val progress: ImportProgress? = null) : ImportPhase
    data class Done(val summary: ImportSummary) : ImportPhase
    data class Failed(val reason: String) : ImportPhase
}

/** What the template download came to, shown under its button. */
data class TemplateState(val busy: Boolean = false, val saved: Boolean = false, val error: String? = null)

/**
 * "Do you already keep these somewhere?" The last question, because it is the
 * only one that sends the person off to find a file.
 */
@Composable
fun OnboardingImportPromptScreen(onFinished: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val progress by viewModel.importProgress.collectAsStateWithLifecycle()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.resetExportImportState()
            viewModel.importFromFile(uri)
        }
    }
    val error = uiState.importError ?: uiState.spreadsheetImportError
    ImportStepScreen(
        phase = when {
            uiState.isImporting || uiState.isSpreadsheetImporting -> ImportPhase.Bringing(progress)
            error != null -> ImportPhase.Failed(error)
            uiState.importSuccess != null || uiState.spreadsheetImportSuccess != null ->
                ImportPhase.Done(uiState.importSummary ?: ImportSummary())
            else -> ImportPhase.Ask
        },
        template = TemplateState(
            uiState.isGeneratingSampleFile, uiState.sampleFileSuccess != null, uiState.sampleFileError,
        ),
        // Any file: phones disagree on what type a spreadsheet is, and the
        // name decides how it is read.
        onChoose = { picker.launch(arrayOf("*/*")) },
        onExcelTemplate = viewModel::generateSampleSpreadsheet,
        onJsonTemplate = viewModel::generateSampleJson,
        onFinished = onFinished,
    )
}

@Composable
fun ImportStepScreen(
    phase: ImportPhase,
    template: TemplateState = TemplateState(),
    onChoose: () -> Unit = {},
    onExcelTemplate: () -> Unit = {},
    onJsonTemplate: () -> Unit = {},
    onFinished: () -> Unit = {},
) {
    val scheme = LocalAppColorScheme.current
    OnboardingStep(
        step = SetupStep.DATA,
        title = stringResource(
            when (phase) {
                ImportPhase.Ask -> R.string.start_data_title
                is ImportPhase.Bringing -> R.string.data_bringing
                is ImportPhase.Done -> R.string.data_brought
                is ImportPhase.Failed -> R.string.start_data_failed
            }
        ),
        body = when (phase) {
            ImportPhase.Ask -> stringResource(R.string.start_data_body)
            is ImportPhase.Bringing -> stringResource(R.string.data_keep_open)
            else -> null
        },
        bottom = {
            when (phase) {
                ImportPhase.Ask -> StartFresh(onFinished)
                is ImportPhase.Bringing -> Unit
                is ImportPhase.Done -> PrimaryButton(stringResource(R.string.start_data_see), onFinished)
                is ImportPhase.Failed -> {
                    PrimaryButton(stringResource(R.string.start_data_other_file), onChoose, icon = AppIcons.UploadSimple)
                    StartFresh(onFinished)
                }
            }
        },
    ) {
        when (phase) {
            ImportPhase.Ask -> {
                LinkRow(
                    AppIcons.BracketsCurly, stringResource(R.string.start_data_backup), onChoose,
                    detail = stringResource(R.string.start_data_backup_detail), horizontalPadding = 0,
                )
                LinkRow(
                    AppIcons.FileXls, stringResource(R.string.start_data_sheet), onChoose,
                    detail = stringResource(R.string.start_data_sheet_detail), horizontalPadding = 0,
                )
                Spacer(Modifier.height(20.dp))
                TemplateCard(template, onExcelTemplate, onJsonTemplate)
            }
            is ImportPhase.Bringing -> SectionCard {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    phase.progress?.let {
                        Text(
                            stringResource(it.step.labelRes()),
                            style = MaterialTheme.typography.titleMedium, color = scheme.contentPrimary,
                        )
                        Spacer(Modifier.height(8.dp))
                        TransferProgress(it.fraction)
                    } ?: if (LocalInspectionMode.current) RoadProgress(.5f) else RoadProgressLoop()
                }
            }
            is ImportPhase.Done -> {
                RoadProgress(1f)
                Spacer(Modifier.height(20.dp))
                SectionCard {
                    listOf(
                        R.string.cloud_summary_cars to phase.summary.cars,
                        R.string.cloud_summary_refills to phase.summary.refills,
                        R.string.cloud_summary_expenses to phase.summary.expenses,
                        R.string.cloud_summary_trips to phase.summary.trips,
                        R.string.start_data_reminders to phase.summary.reminders,
                    ).forEach { (label, count) ->
                        if (count > 0) FactRow(stringResource(label), count.toDouble().formatNumber(0))
                    }
                }
            }
            is ImportPhase.Failed ->
                Banner(phase.reason, AppIcons.WarningCircle, tone = BannerTone.ERROR)
        }
    }
}

@Composable
private fun StartFresh(onClick: () -> Unit) =
    AppTextButton(stringResource(R.string.start_data_fresh), onClick, Modifier.fillMaxWidth())

@Composable
private fun TemplateCard(template: TemplateState, onExcel: () -> Unit, onJson: () -> Unit) {
    val scheme = LocalAppColorScheme.current
    SectionCard {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(
                stringResource(R.string.start_template_title),
                style = MaterialTheme.typography.titleMedium, color = scheme.contentPrimary,
            )
            Text(
                template.error ?: stringResource(
                    if (template.saved) R.string.start_template_saved else R.string.start_template_body
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = if (template.error != null) scheme.statusError else scheme.contentSecondary,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TonalButton(
                    stringResource(R.string.data_excel), onExcel, Modifier.weight(1f),
                    enabled = !template.busy, icon = AppIcons.DownloadSimple,
                )
                TonalButton(
                    stringResource(R.string.start_template_json), onJson, Modifier.weight(1f),
                    enabled = !template.busy, icon = AppIcons.DownloadSimple,
                )
            }
        }
    }
}

private fun ImportStep.labelRes(): Int = when (this) {
    ImportStep.READING -> R.string.start_reading
    ImportStep.CARS -> R.string.start_writing_cars
    ImportStep.REFILLS -> R.string.start_writing_refills
    ImportStep.EXPENSES -> R.string.start_writing_expenses
    ImportStep.TRIPS -> R.string.start_writing_trips
    ImportStep.FINISHED -> R.string.start_finishing
}
