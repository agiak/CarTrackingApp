@file:OptIn(ExperimentalMaterial3Api::class)

package com.agcoding.cartrackingapp.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.presentation.components.AppBottomSheet
import com.agcoding.cartrackingapp.presentation.components.AppTextButton
import com.agcoding.cartrackingapp.presentation.components.CarChoiceRow
import com.agcoding.cartrackingapp.presentation.components.SheetHeader
import com.agcoding.cartrackingapp.presentation.components.TonalButton
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.presentation.papers.sentence
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons

@Composable
fun CarSheet(
    cars: List<CarOption>,
    current: Car,
    onPick: (Car) -> Unit,
    onAdd: () -> Unit,
    onDetails: (Car) -> Unit,
    onDismiss: () -> Unit,
) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        CarSheetContent(cars, current, onPick, onAdd, onDetails, onDismiss)
    }
}

@Composable
fun CarSheetContent(
    cars: List<CarOption>,
    current: Car,
    onPick: (Car) -> Unit,
    onAdd: () -> Unit,
    onDetails: (Car) -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        SheetHeader(title = stringResource(R.string.cars_sheet_title), onClose = onDismiss)
        Spacer(Modifier.height(12.dp))
        // Only the cars scroll: with many of them, adding one was out of sight.
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .selectableGroup(),
        ) {
            cars.forEach { option ->
                CarChoiceRow(
                    car = option.car,
                    selected = option.car.id == current.id,
                    note = option.next?.sentence(),
                    modifier = Modifier.selectable(
                        selected = option.car.id == current.id,
                        role = Role.RadioButton,
                        onClick = { onPick(option.car) },
                    ),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        TonalButton(
            label = stringResource(R.string.cars_sheet_add),
            onClick = onAdd,
            icon = AppIcons.Plus,
            modifier = Modifier.fillMaxWidth(),
        )
        AppTextButton(
            label = stringResource(R.string.cars_sheet_details, current.name),
            onClick = { onDetails(current) },
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}
