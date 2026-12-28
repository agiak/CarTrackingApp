package com.agcoding.cartrackingapp.presentation.editexpense

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.ExpenseCategories
import com.agcoding.cartrackingapp.presentation.components.DateChoice
import com.agcoding.cartrackingapp.presentation.components.EntryGone
import com.agcoding.cartrackingapp.presentation.components.FailedKind
import com.agcoding.cartrackingapp.presentation.components.FailureNotice
import com.agcoding.cartrackingapp.presentation.components.FormScreen
import com.agcoding.cartrackingapp.presentation.components.InfoLine
import com.agcoding.cartrackingapp.presentation.components.SavedKind
import com.agcoding.cartrackingapp.presentation.components.SkeletonBlock
import com.agcoding.cartrackingapp.presentation.components.SuccessOverlay
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.rememberDiscard
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.entry.NoteField
import com.agcoding.cartrackingapp.presentation.entry.NumberField
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.util.parseLocalizedDouble

/**
 * Correcting an expense, on the same form it was written on.
 *
 * The category is shown but not offered: changing it would move the expense
 * between totals, and its reminder with it.
 */
@Composable
fun EditExpenseScreen(
    onNavigateBack: () -> Unit,
    viewModel: EditExpenseViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val amount by viewModel.amount.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val date by viewModel.selectedDate.collectAsStateWithLifecycle()
    val saving by viewModel.isSaving.collectAsStateWithLifecycle()
    val dirty by viewModel.isDirty.collectAsStateWithLifecycle()
    var saved by rememberSaveable { mutableStateOf(false) }
    var failed by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val close = rememberDiscard(dirty && !saved, onNavigateBack)

    EditExpenseContent(
        state = state,
        amount = amount,
        date = date,
        notes = notes,
        dirty = dirty,
        saving = saving,
        failed = failed,
        onAmount = viewModel::updateAmount,
        onDate = viewModel::updateDate,
        onNotes = viewModel::updateNotes,
        onClose = close,
        onSave = {
            focus.clearFocus()
            failed = false
            viewModel.updateExpense(onSuccess = { saved = true }, onError = { failed = true })
        },
    )

    SuccessOverlay(
        visible = saved,
        message = stringResource(R.string.changes_saved),
        kind = SavedKind.EXPENSE,
        onFinished = onNavigateBack,
    )
}

@Composable
fun EditExpenseContent(
    state: EditExpenseUiState,
    amount: String,
    date: Long,
    notes: String,
    dirty: Boolean,
    saving: Boolean,
    failed: Boolean,
    onAmount: (String) -> Unit,
    onDate: (Long) -> Unit,
    onNotes: (String) -> Unit,
    onClose: () -> Unit,
    onSave: () -> Unit,
) {
    val loaded = state as? EditExpenseUiState.Success
    val valid = (amount.parseLocalizedDouble() ?: 0.0) > 0
    FormScreen(
        title = stringResource(R.string.edit_expense_heading),
        subtitle = loaded?.carName?.ifBlank { null },
        onClose = onClose,
        hint = when {
            loaded == null -> null
            !valid -> stringResource(R.string.entry_missing, stringResource(R.string.entry_missing_amount))
            !dirty -> stringResource(R.string.edit_nothing)
            else -> null
        },
        saveLabel = stringResource(R.string.entry_save),
        canSave = loaded != null && dirty && valid,
        saving = saving,
        onSave = onSave,
    ) {
        when (state) {
            EditExpenseUiState.Loading -> repeat(3) { SkeletonBlock(Modifier.fillMaxWidth().height(64.dp)) }
            EditExpenseUiState.Missing -> EntryGone(onClose)
            is EditExpenseUiState.Success -> {
                NumberField(
                    amount, onAmount, stringResource(R.string.entry_amount), "€",
                    Modifier.fillMaxWidth(), last = true,
                )
                Column {
                    InfoLine(
                        ExpenseCategories.groupOf(state.category).icon,
                        stringResource(R.string.entry_what),
                        state.category,
                    )
                    Text(
                        stringResource(R.string.edit_category_fixed),
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalAppColorScheme.current.contentSecondary,
                    )
                }
                DateChoice(date, onDate)
                NoteField(notes, onNotes)
                if (failed) FailureNotice(FailedKind.EXPENSE, stringResource(R.string.edit_failed))
            }
        }
    }
}
