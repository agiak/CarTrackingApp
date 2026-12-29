@file:OptIn(ExperimentalMaterial3Api::class)

package com.agcoding.cartrackingapp.presentation.entry

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.VoiceRefillData
import com.agcoding.cartrackingapp.domain.model.toLocalDate
import com.agcoding.cartrackingapp.presentation.components.AppBottomSheet
import com.agcoding.cartrackingapp.presentation.components.DiscardContent
import com.agcoding.cartrackingapp.presentation.components.SavedKind
import com.agcoding.cartrackingapp.presentation.components.SuccessOverlay
import com.agcoding.cartrackingapp.presentation.expense.AddExpenseViewModel
import com.agcoding.cartrackingapp.presentation.expense.CategoryPickerSheet
import com.agcoding.cartrackingapp.presentation.papers.asDay
import com.agcoding.cartrackingapp.presentation.refill.AddRefillUiState
import com.agcoding.cartrackingapp.presentation.refill.AddRefillViewModel
import com.agcoding.cartrackingapp.presentation.refill.VoiceRefillState
import com.agcoding.cartrackingapp.presentation.statistics.filter.carName
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.util.PermissionUtil
import com.agcoding.cartrackingapp.util.formatNumber
import com.agcoding.cartrackingapp.util.parseLocalizedDouble
import com.agcoding.cartrackingapp.util.parseLocalizedInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class EntryKind(@StringRes val labelRes: Int, val icon: ImageVector) {
    REFILL(R.string.entry_kind_refill, AppIcons.GasPump),
    EXPENSE(R.string.entry_kind_expense, AppIcons.Wallet),
}

/** What was heard, kept on screen until the form is saved. */
data class Heard(val data: VoiceRefillData, val unsure: Boolean)

/**
 * Writing down a refill or an expense, over the screen you were on.
 *
 * The sheet can be dragged away until something is typed. From then on every
 * way out asks first, and the drag is left to the form alone, so the two never
 * pull at the same finger.
 */
@Composable
fun EntrySheet(
    carId: Long,
    kind: EntryKind,
    onClose: () -> Unit,
    listenAtOnce: Boolean = false,
    carField: (@Composable () -> Unit)? = null,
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

    var pickingCategory by rememberSaveable { mutableStateOf(false) }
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

    // From the widget's microphone. Not in the first frame: the recogniser would
    // be listening, and its silence timer running, before the form is there.
    LaunchedEffect(listenAtOnce) {
        if (!listenAtOnce || !refillModel.isVoiceAvailable) return@LaunchedEffect
        delay(450)
        if (refillModel.voiceState.value is VoiceRefillState.Idle) startVoice()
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
    var asking by rememberSaveable { mutableStateOf(false) }
    // Set when it is time to go, whatever has been typed.
    var leaving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val guarded by rememberUpdatedState(dirty && !leaving)
    val sheet = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        // A tap outside ends here and nowhere else when the answer is no.
        confirmValueChange = remember {
            { target ->
                val stay = target == SheetValue.Hidden && guarded
                if (stay) asking = true
                !stay
            }
        },
    )
    val leave: () -> Unit = {
        leaving = true
        asking = false
        focus.clearFocus()
        scope.launch { sheet.hide() }.invokeOnCompletion { onClose() }
    }
    // Saved: the form goes, the animation stays and closes the rest.
    LaunchedEffect(saved != null) { if (saved != null) sheet.hide() }

    AppBottomSheet(
        onDismissRequest = { if (guarded) asking = true else if (saved == null) onClose() },
        sheetState = sheet,
        canDrag = !dirty,
    ) {
        EntryForm(
            kind = kind,
            carName = if (carField == null) refill.carName else "",
            carField = carField,
            onClose = { if (guarded) asking = true else leave() },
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
    }

    if (asking) {
        AppBottomSheet(onDismissRequest = { asking = false }) {
            DiscardContent(onKeep = { asking = false }, onDiscard = leave)
        }
    }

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
