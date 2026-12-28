package com.agcoding.cartrackingapp.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.toLocalDate
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.presentation.theme.CarTrackingAppTheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Date
import java.util.Locale

/**
 * A reusable date picker field that displays a styled outlined text field
 * and opens a date picker dialog when clicked.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StyledDatePickerField(
    value: Long?,
    onDateSelected: (Long?) -> Unit,
    label: @Composable (() -> Unit),
    modifier: Modifier = Modifier,
    placeholder: @Composable (() -> Unit)? = null,
    dateFormatter: SimpleDateFormat = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) },
    enabled: Boolean = true,
    clearable: Boolean = false,
    warning: String? = null,
) {
    val error = LocalAppColorScheme.current.statusError
    var showDatePicker by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                enabled = enabled,
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                showDatePicker = true
            }
    ) {
        AppTextField(
            value = value?.let { dateFormatter.format(Date(it)) } ?: "",
            onValueChange = {},
            label = label,
            placeholder = placeholder,
            readOnly = true,
            singleLine = true,
            enabled = false, // Disabled to prevent internal click handling
            trailingIcon = {
                if (clearable && value != null) {
                    IconButton(onClick = { onDateSelected(null) }) {
                        Icon(AppIcons.X, stringResource(R.string.date_clear), Modifier.size(20.dp))
                    }
                } else {
                    Icon(AppIcons.CalendarBlank, stringResource(R.string.date_add))
                }
            },
            supportingText = warning?.let { { Text(it) } },
            isError = warning != null,
            modifier = Modifier.fillMaxWidth(),
            // Disabled only so the field stops swallowing the tap that opens
            // the dialog — it is available, so it must not look greyed out.
            colors = appTextFieldColors(disabledLooksEnabled = true).let { colors ->
                if (warning == null) colors else colors.copy(
                    disabledIndicatorColor = error,
                    disabledLabelColor = error,
                    disabledSupportingTextColor = error,
                )
            }
        )
    }

    // Date Picker Dialog
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            // The calendar thinks in UTC days, the app in the user's own.
            initialSelectedDateMillis = (value?.toLocalDate() ?: LocalDate.now())
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    onDateSelected(
                        datePickerState.selectedDateMillis?.let {
                            Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                                .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        }
                    )
                    showDatePicker = false
                }) {
                    Text(stringResource(R.string.ok_label))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

// ============================================
// Preview Composables
// ============================================

@Preview(name = "Date Picker Field - Empty", showBackground = true, widthDp = 350)
@Composable
private fun PreviewStyledDatePickerFieldEmpty() {
    CarTrackingAppTheme(darkTheme = false) {
        StyledDatePickerField(
            value = null,
            onDateSelected = {},
            label = { Text("Select Date") },
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(name = "Date Picker Field - With Date", showBackground = true, widthDp = 350)
@Composable
private fun PreviewStyledDatePickerFieldWithDate() {
    CarTrackingAppTheme(darkTheme = false) {
        StyledDatePickerField(
            value = System.currentTimeMillis(),
            onDateSelected = {},
            label = { Text("Date") },
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(name = "Date Picker Field - Dark Mode", showBackground = true, widthDp = 350)
@Composable
private fun PreviewStyledDatePickerFieldDark() {
    CarTrackingAppTheme(darkTheme = true) {
        StyledDatePickerField(
            value = System.currentTimeMillis() - 30 * 24 * 60 * 60 * 1000L,
            onDateSelected = {},
            label = { Text("Reminder Date") },
            modifier = Modifier.padding(16.dp)
        )
    }
}

