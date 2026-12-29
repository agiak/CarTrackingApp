package com.agcoding.cartrackingapp.presentation.editreminder

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.Banner
import com.agcoding.cartrackingapp.presentation.components.BannerTone
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.FormScreen
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.StyledDatePickerField
import com.agcoding.cartrackingapp.presentation.components.SuccessOverlay
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.rememberDiscard
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.entry.NumberField
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.util.formatNumber

/** When to say it again: a day, some kilometres, or whichever comes first. */
@Composable
fun EditReminderScreen(
    expenseId: Long,
    onNavigateBack: () -> Unit,
    viewModel: EditReminderViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(expenseId) { viewModel.load(expenseId) }

    Box {
        EditReminderContent(
            state = state,
            onDate = viewModel::setDate,
            onKm = viewModel::setKm,
            onSave = viewModel::save,
            onBack = onNavigateBack,
        )
        SuccessOverlay(
            visible = state.saved,
            message = stringResource(
                if (state.isEmpty) R.string.reminder_removed else R.string.reminder_saved
            ),
            onFinished = onNavigateBack,
        )
    }
}

@Composable
fun EditReminderContent(
    state: EditReminderState,
    onDate: (Long?) -> Unit = {},
    onKm: (String) -> Unit = {},
    onSave: () -> Unit = {},
    onBack: () -> Unit = {},
) {
    if (state.missing) {
        Page(title = stringResource(R.string.reminder_title), onBack = onBack) {
            item {
                EmptyMessage(
                    icon = AppIcons.BellSlash,
                    title = stringResource(R.string.reminder_missing),
                    body = stringResource(R.string.reminder_missing_body),
                )
            }
        }
        return
    }
    val leave = rememberDiscard(state.dirty && !state.saved, onBack)
    FormScreen(
        title = stringResource(R.string.reminder_title),
        subtitle = state.subject,
        onClose = leave,
        saveLabel = stringResource(R.string.save_label),
        canSave = state.canSave,
        saving = state.saving,
        onSave = onSave,
        hint = if (state.isEmpty && state.dirty) stringResource(R.string.reminder_empty_hint) else null,
    ) {
        if (state.failed) {
            Banner(stringResource(R.string.entry_failed), AppIcons.WarningCircle, tone = BannerTone.ERROR)
        }
        StyledDatePickerField(
            value = state.date,
            onDateSelected = onDate,
            label = { Text(stringResource(R.string.reminder_on_day)) },
            clearable = true,
            warning = if (state.isPast) stringResource(R.string.reminder_past) else null,
            modifier = Modifier.fillMaxWidth(),
        )
        NumberField(
            value = state.km,
            onChange = onKm,
            label = stringResource(R.string.reminder_in_km),
            unit = "km",
            last = true,
            whole = true,
            help = state.target?.let { stringResource(R.string.reminder_at_km, it.toDouble().formatNumber(0)) }
                ?: stringResource(R.string.reminder_now_km, state.odometer.toDouble().formatNumber(0)),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
