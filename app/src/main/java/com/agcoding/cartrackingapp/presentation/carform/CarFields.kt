package com.agcoding.cartrackingapp.presentation.carform

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.toLocalDate
import com.agcoding.cartrackingapp.presentation.components.AppTextField
import com.agcoding.cartrackingapp.presentation.components.StyledDatePickerField
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.entry.NumberField
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppNumbers
import com.agcoding.cartrackingapp.util.formatNumber
import java.time.LocalDate

typealias Edit = ((CarDraft) -> CarDraft) -> Unit

@Composable
fun BasicFields(state: CarFormState, edit: Edit) {
    val draft = state.draft
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WordsField(
            value = draft.name,
            onChange = { text -> edit { it.copy(name = text) } },
            label = stringResource(R.string.car_form_name),
            help = stringResource(R.string.car_form_name_help),
            capitalization = KeyboardCapitalization.Words,
        )
        WordsField(
            value = draft.plate,
            onChange = { text -> edit { it.copy(plate = text) } },
            label = stringResource(R.string.car_form_plate),
            help = stringResource(R.string.car_form_plate_help),
            error = state.samePlate?.let { stringResource(R.string.car_form_plate_taken, it.name) },
            capitalization = KeyboardCapitalization.Characters,
        )
        NumberField(
            value = draft.odometer,
            onChange = { text -> edit { it.copy(odometer = text) } },
            label = stringResource(R.string.car_form_odometer),
            unit = "km",
            whole = true,
            last = state.original == null,
            error = when {
                draft.tooFar -> stringResource(R.string.car_form_odometer_max)
                state.lessKm -> stringResource(
                    R.string.car_form_odometer_less, state.original!!.currentOdometer.formatNumber(0),
                )
                else -> null
            },
            help = stringResource(R.string.car_form_odometer_help).takeIf { state.original == null },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun DueFields(draft: CarDraft, edit: Edit, today: LocalDate = LocalDate.now()) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DueDate(draft.insurance, R.string.car_form_insurance, today) { day -> edit { it.copy(insurance = day) } }
        DueDate(draft.kteo, R.string.car_form_kteo, today) { day -> edit { it.copy(kteo = day) } }
        DueDate(draft.emissions, R.string.car_form_emissions, today) { day -> edit { it.copy(emissions = day) } }
        NumberField(
            value = draft.roadTax,
            onChange = { text -> edit { it.copy(roadTax = text) } },
            label = stringResource(R.string.car_form_tax),
            unit = "€",
            last = true,
            modifier = Modifier.fillMaxWidth(),
        )
        DueDate(draft.roadTaxUntil, R.string.car_form_tax_until, today) { day -> edit { it.copy(roadTaxUntil = day) } }
    }
}

@Composable
fun ServiceFields(draft: CarDraft, edit: Edit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PastDate(draft.lastService, R.string.car_form_last_service) { day -> edit { it.copy(lastService = day) } }
        PastDate(draft.lastTyreChange, R.string.car_form_last_tyres) { day -> edit { it.copy(lastTyreChange = day) } }
    }
}

@Composable
fun TyreFields(draft: CarDraft, edit: Edit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WordsField(
            value = draft.tyreBrand,
            onChange = { text -> edit { it.copy(tyreBrand = text) } },
            label = stringResource(R.string.car_form_tyre_brand),
            capitalization = KeyboardCapitalization.Words,
        )
        WordsField(
            value = draft.tyreSize,
            onChange = { text -> edit { it.copy(tyreSize = text) } },
            label = stringResource(R.string.car_form_tyre_size),
            capitalization = KeyboardCapitalization.Characters,
            last = true,
        )
        PastDate(draft.tyresSince, R.string.car_form_tyre_since) { day -> edit { it.copy(tyresSince = day) } }
    }
}

@Composable
private fun WordsField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    capitalization: KeyboardCapitalization,
    help: String? = null,
    error: String? = null,
    last: Boolean = false,
) = AppTextField(
    value = value,
    onValueChange = onChange,
    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    supportingText = (error ?: help)?.let { { Text(it) } },
    isError = error != null,
    singleLine = true,
    keyboardOptions = KeyboardOptions(
        capitalization = capitalization,
        imeAction = if (last) ImeAction.Done else ImeAction.Next,
    ),
    modifier = Modifier.fillMaxWidth(),
)

/** A date in the past is taken as it is, and says what it will mean. */
@Composable
private fun DueDate(value: Long?, @StringRes label: Int, today: LocalDate, onPick: (Long?) -> Unit) = StyledDatePickerField(
    value = value,
    onDateSelected = onPick,
    clearable = true,
    label = { Text(stringResource(label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
    warning = stringResource(R.string.car_form_past).takeIf { value?.toLocalDate()?.isBefore(today) == true },
)

@Composable
private fun PastDate(value: Long?, @StringRes label: Int, onPick: (Long?) -> Unit) = StyledDatePickerField(
    value = value,
    onDateSelected = onPick,
    clearable = true,
    label = { Text(stringResource(label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
)

/** Which of the two numbers on the dashboard is meant. */
@Composable
fun Dashboard(modifier: Modifier = Modifier) {
    val scheme = LocalAppColorScheme.current
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LocalAppDimens.current.radius.card))
            .background(DashboardGlass)
            .padding(8.dp)
            .clearAndSetSemantics {},
    ) {
        DashLine("ODO", "145.678", stringResource(R.string.dash_auto), scheme.selected, scheme.onSelected)
        DashLine("TRIP", "494,0", stringResource(R.string.dash_trip), Color.Transparent, DashboardInk)
    }
}

// An instrument panel is dark in any theme.
private val DashboardGlass = Color(0xFF0B1211)
private val DashboardInk = Color(0xFF9DB0AB)

@Composable
private fun DashLine(name: String, figure: String, hint: String, container: Color, ink: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LocalAppDimens.current.radius.tile))
            .background(container)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(name, style = MaterialTheme.typography.labelLarge, color = ink, modifier = Modifier.width(48.dp))
        Text(figure, style = AppNumbers.value, color = ink, maxLines = 1)
        Text(
            hint,
            style = MaterialTheme.typography.labelMedium,
            color = ink,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f).padding(start = 12.dp),
        )
    }
}
