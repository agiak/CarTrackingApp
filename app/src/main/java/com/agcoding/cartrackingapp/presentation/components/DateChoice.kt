@file:OptIn(ExperimentalMaterial3Api::class)

package com.agcoding.cartrackingapp.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.toLocalDate
import com.agcoding.cartrackingapp.presentation.papers.asDay
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * When it happened: today, or another day.
 *
 * Nearly every entry is written at the pump, so today is already chosen. A
 * picked day takes the place of "another day" and its ✕ goes back to today.
 */
@Composable
fun DateChoice(
    millis: Long,
    onChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val day = millis.toLocalDate()
    val isToday = day == today

    Column(modifier) {
        Text(
            stringResource(R.string.entry_when),
            style = MaterialTheme.typography.bodySmall,
            color = LocalAppColorScheme.current.contentSecondary,
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppFilterChip(
                label = stringResource(R.string.entry_today),
                selected = isToday,
                onClick = { onChange(System.currentTimeMillis()) },
            )
            if (isToday) {
                AppFilterChip(
                    label = stringResource(R.string.entry_other_day),
                    selected = false,
                    onClick = { picking = true },
                )
            } else {
                ActiveDateChip(
                    label = day.asDay(),
                    onClick = { picking = true },
                    onClear = { onChange(System.currentTimeMillis()) },
                )
            }
        }
    }

    if (picking) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = day.toPickerMillis(),
            yearRange = 2000..today.year,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = !utcTimeMillis.pickerDay().isAfter(today)
                override fun isSelectableYear(year: Int) = year <= today.year
            },
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(
                    enabled = state.selectedDateMillis != null,
                    onClick = {
                        state.selectedDateMillis?.let { onChange(it.pickerDay().asTimestamp(today)) }
                        picking = false
                    },
                ) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { picking = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) { DatePicker(state) }
    }
}

// Material's picker speaks midnight UTC. Read as local time that is the day
// before for anyone west of Greenwich, so both directions go through the date.
private fun LocalDate.toPickerMillis() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
private fun Long.pickerDay(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

/** The present moment for today, noon for any other day. */
private fun LocalDate.asTimestamp(today: LocalDate): Long =
    if (this == today) {
        System.currentTimeMillis()
    } else {
        atTime(LocalTime.NOON).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
