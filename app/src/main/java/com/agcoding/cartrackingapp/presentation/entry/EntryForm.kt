package com.agcoding.cartrackingapp.presentation.entry

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.ExpenseCategories
import com.agcoding.cartrackingapp.domain.model.RefillCheck
import com.agcoding.cartrackingapp.domain.model.checkRefill
import com.agcoding.cartrackingapp.presentation.components.AppFilterChip
import com.agcoding.cartrackingapp.presentation.components.AppTextField
import com.agcoding.cartrackingapp.presentation.components.Banner
import com.agcoding.cartrackingapp.presentation.components.BannerTone
import com.agcoding.cartrackingapp.presentation.components.DateChoice
import com.agcoding.cartrackingapp.presentation.components.FailedKind
import com.agcoding.cartrackingapp.presentation.components.FailureNotice
import com.agcoding.cartrackingapp.presentation.components.PrimaryButton
import com.agcoding.cartrackingapp.presentation.components.SegmentedControl
import com.agcoding.cartrackingapp.presentation.components.SheetHeader
import com.agcoding.cartrackingapp.presentation.components.StyledDatePickerField
import com.agcoding.cartrackingapp.presentation.refill.AddRefillUiState
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.presentation.components.ThousandsSeparatorTransformation
import com.agcoding.cartrackingapp.util.formatForDecimalInput
import com.agcoding.cartrackingapp.util.formatNumber
import com.agcoding.cartrackingapp.util.parseLocalizedDouble

data class RefillActions(
    val onAmount: (String) -> Unit = {},
    val onLiters: (String) -> Unit = {},
    val onTrip: (String) -> Unit = {},
    val onDate: (Long) -> Unit = {},
    val onStation: (String) -> Unit = {},
    val onNotes: (String) -> Unit = {},
)

data class ExpenseFormState(
    val amount: String = "",
    val amountError: String? = null,
    val category: String = "",
    val choices: List<String> = emptyList(),
    val date: Long = System.currentTimeMillis(),
    val notes: String = "",
    val remindDate: Long? = null,
    val remindKm: String = "",
    val error: String? = null,
)

data class ExpenseActions(
    val onAmount: (String) -> Unit = {},
    val onCategory: (String) -> Unit = {},
    val onOtherCategory: () -> Unit = {},
    val onDate: (Long) -> Unit = {},
    val onNotes: (String) -> Unit = {},
    val onRemindKm: (String) -> Unit = {},
    val onRemindDate: (Long?) -> Unit = {},
)

/** The form itself, with no ViewModel in sight. */
@Composable
fun EntryForm(
    kind: EntryKind,
    carName: String,
    canSwitch: Boolean,
    onKind: (EntryKind) -> Unit,
    onClose: () -> Unit,
    refill: AddRefillUiState,
    refillActions: RefillActions,
    heard: Heard?,
    expense: ExpenseFormState,
    expenseActions: ExpenseActions,
    saving: Boolean,
    onVoice: (() -> Unit)?,
    onSave: () -> Unit,
) {
    val scheme = LocalAppColorScheme.current
    val missing = missingFields(kind, refill, expense)
    val broken = when (kind) {
        EntryKind.REFILL -> refill.fieldErrors.isNotEmpty()
        EntryKind.EXPENSE -> expense.amountError != null
    }

    Box(Modifier.fillMaxSize().background(scheme.backgroundPrimary), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxSize().imePadding()) {
            SheetHeader(
                title = stringResource(
                    when {
                        canSwitch -> R.string.entry_title
                        kind == EntryKind.REFILL -> R.string.add_fuel_refill_title
                        else -> R.string.add_expense_title
                    }
                ),
                subtitle = carName.ifBlank { null },
                onClose = onClose,
                modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 12.dp),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                if (canSwitch) {
                    SegmentedControl(
                        options = listOf(
                            stringResource(R.string.entry_kind_refill),
                            stringResource(R.string.entry_kind_expense),
                        ),
                        selectedIndex = kind.ordinal,
                        onSelect = { onKind(EntryKind.entries[it]) },
                    )
                }
                when (kind) {
                    EntryKind.REFILL -> RefillFields(refill, refillActions, heard)
                    EntryKind.EXPENSE -> ExpenseFields(expense, expenseActions)
                }
            }
            // Always in reach, and never silent about why it will not press.
            Column(Modifier.padding(horizontal = 20.dp).padding(top = 8.dp, bottom = 16.dp)) {
                val hint = when {
                    broken -> stringResource(R.string.entry_fix)
                    missing.isNotEmpty() -> stringResource(R.string.entry_missing, missing.joinToString(", "))
                    else -> null
                }
                if (hint != null) {
                    Text(
                        hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.contentSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(
                        label = stringResource(R.string.entry_save),
                        onClick = onSave,
                        enabled = missing.isEmpty() && !broken,
                        isBusy = saving,
                        modifier = Modifier.weight(1f),
                    )
                    if (kind == EntryKind.REFILL && onVoice != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(scheme.selected)
                                .clickable(onClick = onVoice),
                        ) {
                            Icon(
                                AppIcons.Microphone,
                                stringResource(R.string.voice_open),
                                tint = scheme.onSelected,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun missingFields(kind: EntryKind, refill: AddRefillUiState, expense: ExpenseFormState): List<String> =
    when (kind) {
        EntryKind.REFILL -> listOfNotNull(
            stringResource(R.string.entry_missing_amount).takeIf { refill.amountPaid.isBlank() },
            stringResource(R.string.entry_missing_liters).takeIf { refill.litersAdded.isBlank() },
            stringResource(R.string.entry_missing_trip).takeIf { refill.tripDistance.isBlank() },
        )
        EntryKind.EXPENSE -> listOfNotNull(
            stringResource(R.string.entry_missing_amount).takeIf { expense.amount.isBlank() },
            stringResource(R.string.entry_missing_category).takeIf { expense.category.isBlank() },
        )
    }

@Composable
private fun NumberField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    unit: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    help: String? = null,
    last: Boolean = false,
    whole: Boolean = false,
) {
    AppTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, maxLines = 1) },
        suffix = { Text(unit) },
        supportingText = (error ?: help)?.let { { Text(it) } },
        isError = error != null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (whole) KeyboardType.Number else KeyboardType.Decimal,
            imeAction = if (last) ImeAction.Done else ImeAction.Next,
        ),
        visualTransformation = ThousandsSeparatorTransformation(),
        modifier = modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RefillFields(state: AddRefillUiState, actions: RefillActions, heard: Heard?) {
    val liters = state.litersAdded.parseLocalizedDouble()
    val amount = state.amountPaid.parseLocalizedDouble()
    val trip = state.tripDistance.parseLocalizedDouble()?.takeIf { it > 0 && "distance" !in state.fieldErrors }

    if (heard != null) HeardBanner(heard)

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        NumberField(
            state.amountPaid, actions.onAmount, stringResource(R.string.entry_amount), "€",
            Modifier.weight(1f), state.fieldErrors["cost"],
        )
        NumberField(
            state.litersAdded, actions.onLiters, stringResource(R.string.entry_liters), "L",
            Modifier.weight(1f), state.fieldErrors["liters"],
        )
    }
    NumberField(
        state.tripDistance, actions.onTrip, stringResource(R.string.entry_trip), "km",
        Modifier.fillMaxWidth(), state.fieldErrors["distance"],
        // The odometer is worked out, never asked for.
        help = if (trip != null && state.previousOdometer > 0) {
            stringResource(R.string.entry_odometer, (state.previousOdometer + trip).formatNumber(0))
        } else {
            stringResource(R.string.entry_trip_help)
        },
        last = true,
    )

    when (val check = checkRefill(liters, trip, state.averageConsumption, state.previousTrip)) {
        is RefillCheck.TripNotReset -> Banner(
            title = stringResource(R.string.entry_reset_title, check.consumption.formatNumber(1)),
            body = stringResource(R.string.entry_reset_body, check.previousTrip.formatNumber(0)),
            icon = AppIcons.ArrowsClockwise,
            tone = BannerTone.WARNING,
            actionLabel = stringResource(R.string.entry_reset_action, check.previousTrip.formatNumber(0)),
            onClick = { actions.onTrip(((trip ?: 0.0) - check.previousTrip).formatForDecimalInput()) },
        )
        is RefillCheck.OddConsumption -> Banner(
            title = stringResource(R.string.entry_odd_title, check.consumption.formatNumber(1)),
            body = check.average?.let { stringResource(R.string.entry_odd_body, it.formatNumber(1)) }
                ?: stringResource(R.string.entry_odd_body_first),
            icon = AppIcons.Warning,
            tone = BannerTone.WARNING,
        )
        null -> if (amount != null && liters != null && liters > 0) {
            Figures(
                buildList {
                    add(stringResource(R.string.entry_price) to "${(amount / liters).formatNumber(3)} €")
                    if (trip != null) {
                        add(
                            stringResource(R.string.entry_consumption) to
                                "${(liters / trip * 100).formatNumber(1)} L/100"
                        )
                    }
                }
            )
        }
    }

    DateChoice(state.selectedDateMillis, actions.onDate)

    var station by rememberSaveable { mutableStateOf(false) }
    var note by rememberSaveable { mutableStateOf(false) }
    val locating = state.isLoadingLocation || state.isLoadingLocationName
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!station) {
            AppFilterChip(
                label = when {
                    locating -> stringResource(R.string.entry_station_locating)
                    else -> state.locationName.ifBlank { stringResource(R.string.entry_station) }
                },
                selected = false,
                enabled = !locating,
                onClick = { station = true },
            )
        }
        if (!note && state.notes.isBlank()) {
            AppFilterChip(stringResource(R.string.entry_note), false, { note = true })
        }
    }
    if (station) {
        AppTextField(
            value = state.locationName,
            onValueChange = actions.onStation,
            label = { Text(stringResource(R.string.entry_station)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (note || state.notes.isNotBlank()) NoteField(state.notes, actions.onNotes)

    if (state.errorMessage != null) FailureNotice(kind = FailedKind.REFILL, message = state.errorMessage)
}

@Composable
private fun NoteField(value: String, onChange: (String) -> Unit) {
    AppTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(R.string.entry_note)) },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun HeardBanner(heard: Heard) {
    val parts = listOfNotNull(
        heard.data.liters?.takeIf { it > 0 }?.let { "${it.formatNumber(1)} L" },
        heard.data.cost?.takeIf { it > 0 }?.let { "${it.formatNumber(2)} €" },
        heard.data.distance?.takeIf { it > 0 }?.let { "${it.formatNumber(0)} km" },
    )
    Banner(
        title = stringResource(R.string.voice_heard, parts.joinToString(", ")),
        body = when {
            heard.unsure -> stringResource(R.string.voice_heard_unsure)
            parts.size == 3 -> stringResource(R.string.voice_heard_all)
            else -> null
        },
        icon = AppIcons.Microphone,
        tone = BannerTone.QUIET,
    )
}

@Composable
private fun Figures(rows: List<Pair<String, String>>) {
    val scheme = LocalAppColorScheme.current
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LocalAppDimens.current.radius.card))
            .background(scheme.backgroundCard)
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        rows.forEach { (label, value) ->
            Row {
                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = scheme.contentPrimary)
                Text(value, style = MaterialTheme.typography.titleSmall, color = scheme.contentPrimary)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpenseFields(state: ExpenseFormState, actions: ExpenseActions) {
    val scheme = LocalAppColorScheme.current
    NumberField(
        state.amount, actions.onAmount, stringResource(R.string.entry_amount), "€",
        Modifier.fillMaxWidth(), state.amountError, last = true,
    )

    Column {
        Text(
            stringResource(R.string.entry_what),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.contentSecondary,
        )
        Spacer(Modifier.height(6.dp))
        // One picked from the full list joins the others, so it can be seen.
        val chips = if (state.category.isBlank() || state.category in state.choices) {
            state.choices
        } else {
            listOf(state.category) + state.choices
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            chips.forEach { AppFilterChip(it, it == state.category, { actions.onCategory(it) }) }
            AppFilterChip(stringResource(R.string.entry_other_category), false, actions.onOtherCategory)
        }
    }

    DateChoice(state.date, actions.onDate)

    var note by rememberSaveable { mutableStateOf(false) }
    var remind by rememberSaveable { mutableStateOf(false) }
    val service = ExpenseCategories.isServiceCategory(state.category)
    val showReminder = remind || service || state.remindDate != null || state.remindKm.isNotBlank()

    if (showReminder) {
        Column {
            Text(
                stringResource(R.string.entry_remind),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.contentSecondary,
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField(
                    state.remindKm, actions.onRemindKm, stringResource(R.string.entry_remind_km), "km",
                    Modifier.weight(1f), last = true, whole = true,
                )
                StyledDatePickerField(
                    value = state.remindDate,
                    onDateSelected = actions.onRemindDate,
                    label = { Text(stringResource(R.string.entry_remind_date), maxLines = 1) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!showReminder) AppFilterChip(stringResource(R.string.entry_remind_chip), false, { remind = true })
        if (!note && state.notes.isBlank()) {
            AppFilterChip(stringResource(R.string.entry_note), false, { note = true })
        }
    }
    if (note || state.notes.isNotBlank()) NoteField(state.notes, actions.onNotes)

    if (state.error != null) FailureNotice(kind = FailedKind.EXPENSE, message = state.error)
}
