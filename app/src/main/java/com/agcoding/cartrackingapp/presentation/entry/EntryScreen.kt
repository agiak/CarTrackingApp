@file:OptIn(ExperimentalMaterial3Api::class)

package com.agcoding.cartrackingapp.presentation.entry

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.ExpenseCategories
import com.agcoding.cartrackingapp.domain.model.toLocalDate
import com.agcoding.cartrackingapp.domain.model.VoiceRefillData
import com.agcoding.cartrackingapp.presentation.components.AppBottomSheet
import com.agcoding.cartrackingapp.presentation.components.AppTextButton
import com.agcoding.cartrackingapp.presentation.components.PrimaryButton
import com.agcoding.cartrackingapp.presentation.components.SavedKind
import com.agcoding.cartrackingapp.presentation.components.SheetHeader
import com.agcoding.cartrackingapp.presentation.components.SuccessOverlay
import com.agcoding.cartrackingapp.presentation.expense.AddExpenseViewModel
import com.agcoding.cartrackingapp.presentation.expense.CategoryPickerSheet
import com.agcoding.cartrackingapp.presentation.papers.asDay
import com.agcoding.cartrackingapp.presentation.refill.AddRefillUiState
import com.agcoding.cartrackingapp.presentation.refill.AddRefillViewModel
import com.agcoding.cartrackingapp.presentation.refill.VoiceRefillState
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.util.PermissionUtil
import com.agcoding.cartrackingapp.util.formatNumber
import com.agcoding.cartrackingapp.util.parseLocalizedDouble
import com.agcoding.cartrackingapp.util.parseLocalizedInt

enum class EntryKind { REFILL, EXPENSE }

/** What was heard, kept on screen until the form is saved. */
data class Heard(val data: VoiceRefillData, val unsure: Boolean)

/**
 * Writing something down: a refill or an expense, in one place.
 *
 * Opened from "Γράψε" it asks which; opened for one of them it does not. What
 * both share — the amount, the day, the note — moves along when you switch, so
 * picking the wrong one first costs nothing.
 *
 * It looks like a sheet but is a screen. As a sheet, the form and the sheet both
 * wanted every vertical drag, and it stuttered while it settled.
 */
@Composable
fun EntryScreen(
    carId: Long,
    initialKind: EntryKind,
    canSwitch: Boolean,
    onClose: () -> Unit,
    refillModel: AddRefillViewModel = hiltViewModel(),
    expenseModel: AddExpenseViewModel = hiltViewModel(),
) {
    LaunchedEffect(carId) {
        refillModel.setCarId(carId)
        expenseModel.setCarId(carId)
    }

    val refill by refillModel.uiState.collectAsStateWithLifecycle()
    val voice by refillModel.voiceState.collectAsStateWithLifecycle()

    val category by expenseModel.category.collectAsStateWithLifecycle()
    val quickPicks by expenseModel.quickPickCategories.collectAsStateWithLifecycle()
    val others by expenseModel.otherCategories.collectAsStateWithLifecycle()
    val amount by expenseModel.amount.collectAsStateWithLifecycle()
    val amountError by expenseModel.amountError.collectAsStateWithLifecycle()
    val notes by expenseModel.notes.collectAsStateWithLifecycle()
    val date by expenseModel.selectedDate.collectAsStateWithLifecycle()
    val saving by expenseModel.isSaving.collectAsStateWithLifecycle()
    val remindDate by expenseModel.reminderDate.collectAsStateWithLifecycle()
    val remindKm by expenseModel.reminderMileage.collectAsStateWithLifecycle()

    var kind by rememberSaveable { mutableStateOf(initialKind) }
    var pickingCategory by rememberSaveable { mutableStateOf(false) }
    var discarding by rememberSaveable { mutableStateOf(false) }
    var micBlocked by rememberSaveable { mutableStateOf(false) }
    var heard by remember { mutableStateOf<Heard?>(null) }
    var expenseFailed by remember { mutableStateOf<String?>(null) }
    // The line under the "saved" animation. Non-null means it is playing.
    var saved by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val askForMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) refillModel.startVoiceEntry() else micBlocked = true
    }
    val startVoice = {
        focus.clearFocus()
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) refillModel.startVoiceEntry() else askForMic.launch(Manifest.permission.RECORD_AUDIO)
    }

    // What was understood goes straight into the fields, where it can be read
    // and corrected, instead of into a dialog that asks for a yes first.
    LaunchedEffect(voice) {
        val parsed = voice as? VoiceRefillState.Parsed ?: return@LaunchedEffect
        heard = Heard(parsed.data, parsed.lowConfidence)
        refillModel.confirmVoiceParsedData()
    }

    val dirty = saved == null && when (kind) {
        EntryKind.REFILL -> listOf(refill.amountPaid, refill.litersAdded, refill.tripDistance, refill.notes)
        EntryKind.EXPENSE -> listOf(amount, category, notes, remindKm)
    }.any { it.isNotBlank() }
    val close = { if (dirty) discarding = true else onClose() }
    BackHandler(enabled = dirty) { discarding = true }

    EntryForm(
        kind = kind,
        carName = refill.carName,
        canSwitch = canSwitch,
        onKind = { next ->
            if (next != kind) {
                if (next == EntryKind.EXPENSE) {
                    expenseModel.updateAmount(refill.amountPaid)
                    expenseModel.updateDate(refill.selectedDateMillis)
                    expenseModel.updateNotes(refill.notes)
                } else {
                    refillModel.updateAmountPaid(amount)
                    refillModel.updateDate(date)
                    refillModel.updateNotes(notes)
                }
                kind = next
            }
        },
        onClose = close,
        refill = refill,
        refillActions = RefillActions(
            onAmount = refillModel::updateAmountPaid,
            onLiters = refillModel::updateLitersAdded,
            onTrip = refillModel::updateTripDistance,
            onDate = refillModel::updateDate,
            onStation = refillModel::updateLocationName,
            onNotes = refillModel::updateNotes,
        ),
        heard = heard,
        expense = ExpenseFormState(
            amount = amount,
            amountError = amountError,
            category = category,
            choices = quickPicks.ifEmpty { others.take(11) },
            date = date,
            notes = notes,
            remindDate = remindDate,
            remindKm = remindKm,
            error = expenseFailed,
        ),
        expenseActions = ExpenseActions(
            onAmount = expenseModel::updateAmount,
            onCategory = expenseModel::selectCategory,
            onOtherCategory = { pickingCategory = true },
            onDate = expenseModel::updateDate,
            onNotes = expenseModel::updateNotes,
            onRemindKm = {
                expenseModel.toggleServiceReminder(true)
                expenseModel.updateReminderMileage(it)
            },
            onRemindDate = {
                expenseModel.toggleServiceReminder(true)
                expenseModel.updateReminderDate(it)
            },
        ),
        saving = saving || refill.isSaving,
        onVoice = if (refillModel.isVoiceAvailable) startVoice else null,
        onSave = {
            focus.clearFocus()
            when (kind) {
                EntryKind.REFILL -> {
                    // Read now: saving clears the form.
                    val line = context.savedLine(refill)
                    refillModel.saveRefill(onSuccess = { saved = line })
                }
                EntryKind.EXPENSE -> {
                    expenseFailed = null
                    val km = remindKm.parseLocalizedInt()?.takeIf { it > 0 }
                    val day = remindDate?.toLocalDate()?.asDay()
                    val line = when {
                        day != null -> context.getString(R.string.entry_saved_remind, day)
                        km != null -> context.getString(R.string.entry_saved_remind_km, km.formatNumber())
                        else -> ""
                    }
                    expenseModel.saveExpense(onSuccess = { saved = line }, onError = { expenseFailed = it })
                }
            }
        },
    )

    if (pickingCategory) {
        CategoryPickerSheet(
            categories = (quickPicks + others).distinct(),
            selectedCategory = category,
            onSelect = {
                expenseModel.selectCategory(it)
                pickingCategory = false
            },
            onDismiss = { pickingCategory = false },
        )
    }

    if (micBlocked || voice !is VoiceRefillState.Idle && voice !is VoiceRefillState.Parsed) {
        VoiceSheet(
            state = voice,
            blocked = micBlocked,
            onStop = refillModel::stopVoiceRecording,
            onRetry = refillModel::startVoiceEntry,
            onOpenSettings = {
                micBlocked = false
                PermissionUtil.openAppSettings(context)
            },
            onCancel = {
                micBlocked = false
                refillModel.cancelVoiceEntry()
            },
        )
    }

    if (discarding) {
        AppBottomSheet(onDismissRequest = { discarding = false }) {
            DiscardContent(onKeep = { discarding = false }, onDiscard = onClose)
        }
    }

    SuccessOverlay(
        visible = saved != null,
        message = stringResource(if (kind == EntryKind.REFILL) R.string.refill_saved else R.string.expense_saved),
        supportingText = saved?.ifBlank { null },
        kind = if (kind == EntryKind.REFILL) SavedKind.REFILL else SavedKind.EXPENSE,
        onFinished = onClose,
    )
}

/** "6,8 L/100, κοντά στον μέσο όρο σου" */
private fun Context.savedLine(refill: AddRefillUiState): String {
    val liters = refill.litersAdded.parseLocalizedDouble() ?: return ""
    val trip = refill.tripDistance.parseLocalizedDouble()?.takeIf { it > 0 } ?: return ""
    val consumption = liters / trip * 100
    val average = refill.averageConsumption
    val text = when {
        average == null -> R.string.entry_saved_plain
        consumption < average * 0.95 -> R.string.entry_saved_lower
        consumption > average * 1.05 -> R.string.entry_saved_higher
        else -> R.string.entry_saved_usual
    }
    return getString(text, consumption.formatNumber(1))
}

@Composable
fun DiscardContent(onKeep: () -> Unit, onDiscard: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
    ) {
        SheetHeader(title = stringResource(R.string.entry_discard_title))
        Text(
            stringResource(R.string.entry_discard_body),
            style = MaterialTheme.typography.bodyLarge,
            color = LocalAppColorScheme.current.contentSecondary,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(20.dp))
        PrimaryButton(stringResource(R.string.entry_discard_keep), onKeep)
        AppTextButton(stringResource(R.string.entry_discard_yes), onDiscard)
    }
}
