@file:OptIn(ExperimentalMaterial3Api::class)

package com.agcoding.cartrackingapp.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons

/** Which car, as a field. With one car there is nothing to choose, so it only says which. */
@Composable
fun CarField(cars: List<Car>, selected: Car?, onSelect: (Car) -> Unit, modifier: Modifier = Modifier) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val canPick = cars.size > 1
    Box(modifier.fillMaxWidth()) {
        AppTextField(
            value = selected?.name.orEmpty(),
            onValueChange = {},
            readOnly = true,
            enabled = false,
            singleLine = true,
            label = { Text(stringResource(R.string.detail_car)) },
            trailingIcon = if (canPick) {
                { Icon(AppIcons.CaretDown, null, Modifier.size(20.dp)) }
            } else {
                null
            },
            colors = appTextFieldColors(disabledLooksEnabled = true),
            modifier = Modifier.fillMaxWidth(),
        )
        // The field itself never takes the tap: it would open a keyboard.
        if (canPick) {
            Box(
                Modifier
                    .matchParentSize()
                    .semantics { role = Role.DropdownList }
                    .clickable { picking = true }
            )
        }
    }
    if (picking) {
        AppBottomSheet(onDismissRequest = { picking = false }) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
            ) {
                SheetHeader(title = stringResource(R.string.cars_sheet_title), onClose = { picking = false })
                CarChoices(cars, selected) {
                    onSelect(it)
                    picking = false
                }
            }
        }
    }
}

/** The cars as cards, one of them wearing the colour. */
@Composable
fun CarChoices(cars: List<Car>, selected: Car?, onSelect: (Car) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.selectableGroup()) {
        cars.forEach { car ->
            CarChoiceRow(
                car = car,
                selected = car.id == selected?.id,
                modifier = Modifier.selectable(
                    selected = car.id == selected?.id,
                    role = Role.RadioButton,
                    onClick = { onSelect(car) },
                ),
            )
        }
    }
}
