@file:OptIn(ExperimentalMaterial3Api::class)

package com.agcoding.cartrackingapp.presentation.papers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.CarPaper
import com.agcoding.cartrackingapp.domain.model.toLocalDate
import com.agcoding.cartrackingapp.presentation.components.AppBottomSheet
import com.agcoding.cartrackingapp.presentation.components.AppFilterChip
import com.agcoding.cartrackingapp.presentation.components.AppTextButton
import com.agcoding.cartrackingapp.presentation.components.PrimaryButton
import com.agcoding.cartrackingapp.presentation.components.SheetHeader
import com.agcoding.cartrackingapp.presentation.components.StyledDatePickerField
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import java.time.LocalDate
import java.time.ZoneId

/** Writes the next expiry of a paper, in a tap for the usual spans. */
@Composable
fun RenewSheet(
    paper: CarPaper,
    current: LocalDate?,
    onDismiss: () -> Unit,
    onSave: (Long?) -> Unit,
    today: LocalDate = LocalDate.now(),
) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        RenewForm(paper, current, onDismiss, onSave, today)
    }
}

@Composable
fun RenewForm(
    paper: CarPaper,
    current: LocalDate?,
    onDismiss: () -> Unit,
    onSave: (Long?) -> Unit,
    today: LocalDate = LocalDate.now(),
) {
    val scheme = LocalAppColorScheme.current
    // Renewed early, a paper runs on from where the old one ends.
    val from = current?.takeIf { it.isAfter(today) } ?: today
    val spans = listOf(
        R.string.renew_6_months to from.plusMonths(6),
        R.string.renew_1_year to from.plusYears(1),
        R.string.renew_2_years to from.plusYears(2),
    )
    var picked by remember(paper) { mutableStateOf<Long?>(null) }
    val pickedDay = picked?.toLocalDate()
    val passed = pickedDay != null && pickedDay.isBefore(today)

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        SheetHeader(
            title = stringResource(if (current == null) paper.whenRes else paper.renewRes),
            subtitle = current?.let {
                stringResource(
                    if (it.isBefore(today)) R.string.deadline_expired_on else R.string.deadline_expires_on,
                    it.asDay(),
                )
            },
            onClose = onDismiss,
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            spans.forEach { (label, date) ->
                AppFilterChip(
                    label = stringResource(label),
                    selected = pickedDay == date,
                    onClick = { picked = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() },
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        StyledDatePickerField(
            value = picked,
            onDateSelected = { picked = it },
            label = { Text(stringResource(R.string.renew_new_date)) },
            placeholder = { Text(stringResource(R.string.renew_date_hint)) },
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(if (passed) R.string.renew_past_error else R.string.renew_as_on_paper),
            style = MaterialTheme.typography.bodySmall,
            color = if (passed) scheme.statusError else scheme.contentSecondary,
            modifier = Modifier.padding(start = 4.dp),
        )
        Spacer(Modifier.height(24.dp))
        PrimaryButton(
            label = stringResource(R.string.save_label),
            onClick = { onSave(picked) },
            enabled = picked != null && !passed,
            modifier = Modifier.fillMaxWidth(),
        )
        if (current != null) {
            AppTextButton(
                label = stringResource(R.string.renew_clear),
                onClick = { onSave(null) },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

private val CarPaper.renewRes: Int
    get() = when (this) {
        CarPaper.INSURANCE -> R.string.renew_insurance
        CarPaper.KTEO -> R.string.renew_kteo
        CarPaper.EMISSIONS -> R.string.renew_emissions
        CarPaper.ROAD_TAX -> R.string.renew_road_tax
    }

private val CarPaper.whenRes: Int
    get() = when (this) {
        CarPaper.INSURANCE -> R.string.renew_when_insurance
        CarPaper.KTEO -> R.string.renew_when_kteo
        CarPaper.EMISSIONS -> R.string.renew_when_emissions
        CarPaper.ROAD_TAX -> R.string.renew_when_road_tax
    }
