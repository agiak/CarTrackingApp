package com.agcoding.cartrackingapp.presentation.editrefill

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.agcoding.cartrackingapp.presentation.components.EntryGone
import com.agcoding.cartrackingapp.presentation.components.FormScreen
import com.agcoding.cartrackingapp.presentation.components.SavedKind
import com.agcoding.cartrackingapp.presentation.components.SkeletonBlock
import com.agcoding.cartrackingapp.presentation.components.SuccessOverlay
import com.agcoding.cartrackingapp.presentation.components.rememberDiscard
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.entry.EntryKind
import com.agcoding.cartrackingapp.presentation.entry.ExpenseFormState
import com.agcoding.cartrackingapp.presentation.entry.RefillActions
import com.agcoding.cartrackingapp.presentation.entry.RefillFields
import com.agcoding.cartrackingapp.presentation.entry.missingFields
import com.agcoding.cartrackingapp.presentation.refill.AddRefillUiState

/** Correcting a refill, on the same form it was written on. */
@Composable
fun EditRefillScreen(
    onNavigateBack: () -> Unit,
    viewModel: EditRefillViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dirty by viewModel.isDirty.collectAsStateWithLifecycle()
    var saved by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val close = rememberDiscard(dirty && !saved, onNavigateBack)

    EditRefillContent(
        state = state,
        dirty = dirty,
        onClose = close,
        onSave = {
            focus.clearFocus()
            viewModel.saveRefill(onSuccess = { saved = true })
        },
        actions = RefillActions(
            onAmount = viewModel::updateAmountPaid,
            onLiters = viewModel::updateLitersAdded,
            onTrip = viewModel::updateTripDistance,
            onDate = viewModel::updateDate,
            onStation = viewModel::updateLocationName,
            onNotes = viewModel::updateNotes,
            onLocate = viewModel::refreshLocation,
        ),
    )

    SuccessOverlay(
        visible = saved,
        message = stringResource(R.string.changes_saved),
        kind = SavedKind.REFILL,
        onFinished = onNavigateBack,
    )
}

@Composable
fun EditRefillContent(
    state: EditRefillUiState,
    dirty: Boolean,
    actions: RefillActions,
    onClose: () -> Unit,
    onSave: () -> Unit,
) {
    val form = state.asForm()
    val missing = missingFields(EntryKind.REFILL, form, ExpenseFormState())
    FormScreen(
        title = stringResource(R.string.edit_refill_heading),
        subtitle = state.carName.ifBlank { null },
        onClose = onClose,
        hint = when {
            state.isLoading || state.missing -> null
            missing.isNotEmpty() -> stringResource(R.string.entry_missing, missing.joinToString(", "))
            state.fieldErrors.isNotEmpty() -> stringResource(R.string.entry_fix)
            !dirty -> stringResource(R.string.edit_nothing)
            else -> null
        },
        saveLabel = stringResource(R.string.entry_save),
        canSave = dirty && missing.isEmpty() && state.fieldErrors.isEmpty(),
        saving = state.isSaving,
        onSave = onSave,
    ) {
        when {
            state.isLoading -> repeat(3) { SkeletonBlock(Modifier.fillMaxWidth().height(64.dp)) }
            state.missing -> EntryGone(onClose)
            else -> RefillFields(form, actions)
        }
    }
}

private fun EditRefillUiState.asForm() = AddRefillUiState(
    amountPaid = amountPaid,
    litersAdded = litersAdded,
    tripDistance = tripDistance,
    previousOdometer = previousOdometer,
    averageConsumption = averageConsumption,
    selectedDateMillis = selectedDateMillis,
    locationName = locationName,
    isLoadingLocationName = isLoadingLocationName,
    notes = notes,
    fieldErrors = fieldErrors,
    errorMessage = errorMessage,
)
