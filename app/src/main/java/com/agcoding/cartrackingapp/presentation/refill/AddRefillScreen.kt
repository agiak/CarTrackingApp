package com.agcoding.cartrackingapp.presentation.refill

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.AmountInputCard
import com.agcoding.cartrackingapp.presentation.components.AppTextField
import com.agcoding.cartrackingapp.presentation.components.FailedKind
import com.agcoding.cartrackingapp.presentation.components.FailureNotice
import com.agcoding.cartrackingapp.presentation.components.Kpi
import com.agcoding.cartrackingapp.presentation.components.KpiGrid
import com.agcoding.cartrackingapp.presentation.components.PrimaryButton
import com.agcoding.cartrackingapp.presentation.components.SavedKind
import com.agcoding.cartrackingapp.presentation.components.SectionLabel
import com.agcoding.cartrackingapp.presentation.components.StyledTopAppBar
import com.agcoding.cartrackingapp.presentation.components.SuccessOverlay
import com.agcoding.cartrackingapp.presentation.components.ThousandsSeparatorTransformation
import com.agcoding.cartrackingapp.presentation.refill.components.VoiceEntrySection
import com.agcoding.cartrackingapp.presentation.theme.CarTrackingAppTheme
import com.agcoding.cartrackingapp.util.formatNumber
import com.agcoding.cartrackingapp.util.parseLocalizedDouble
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Adding a refill: a screen, not a bottom sheet.
 *
 * It was a sheet, and the form outgrew it. Seven fields, a voice panel, a
 * calculated-figures block that appears as you type and a save button do not
 * fit above the keyboard, so the sheet was a full-height one with its own
 * scrolling column inside — two things that both want to react to a vertical
 * drag. The result was a sheet that shifted up and down by a few dozen pixels
 * while it settled and never quite stopped, which is what the stutter was.
 *
 * Add-expense, the form this one is a twin of, has always been a screen. This
 * is now the same shape: a top bar with Back, one scrolling column, and the
 * confirmation still arriving in a bottom sheet (see [SuccessOverlay]) because
 * that is how every other confirmation in the app arrives.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRefillScreen(
    carId: Long,
    onNavigateBack: () -> Unit,
    onRefillSaved: () -> Unit = {},
    viewModel: AddRefillViewModel = hiltViewModel()
) {
    // Once per car. setCarId fills in the odometer and starts a location fix,
    // both of which write state, so calling it from the composable body would
    // make every write start the work again.
    LaunchedEffect(carId) {
        viewModel.setCarId(carId)
    }

    val uiState by viewModel.uiState.collectAsState()
    val showDatePicker by viewModel.showDatePicker.collectAsState()
    val voiceState by viewModel.voiceState.collectAsState()
    val scrollState = rememberScrollState()

    // Set once the refill is stored; drives the confirmation sheet below, which
    // navigates back when its animation settles.
    var showSuccess by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            StyledTopAppBar(
                title = { Text(stringResource(R.string.add_fuel_refill_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            // Voice Entry Section
            VoiceEntrySection(
                voiceState = voiceState,
                onStartVoiceEntry = viewModel::startVoiceEntry,
                onStopVoiceRecording = viewModel::stopVoiceRecording,
                onConfirmParsedData = viewModel::confirmVoiceParsedData,
                onCancelVoiceEntry = viewModel::cancelVoiceEntry,
                onRetryVoiceEntry = viewModel::startVoiceEntry,
                isVoiceAvailable = viewModel.isVoiceAvailable
            )

            Spacer(modifier = Modifier.height(16.dp))

            // What it cost is the figure this form is for, and the one most
            // often typed while holding a receipt at the pump.
            AmountInputCard(
                value = uiState.amountPaid,
                onValueChange = viewModel::updateAmountPaid,
                label = stringResource(R.string.amount_paid_eur),
                suffix = "€",
                placeholder = stringResource(R.string.amount_paid_hint),
                isError = uiState.fieldErrors.containsKey("cost"),
                errorText = uiState.fieldErrors["cost"],
                visualTransformation = ThousandsSeparatorTransformation(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Liters added
            AppTextField(
                value = uiState.litersAdded,
                onValueChange = viewModel::updateLitersAdded,
                label = { Text(stringResource(R.string.liters_added)) },
                placeholder = { Text(stringResource(R.string.liters_added_hint)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                visualTransformation = ThousandsSeparatorTransformation(),
                singleLine = true,
                isError = uiState.fieldErrors.containsKey("liters"),
                supportingText = uiState.fieldErrors["liters"]?.let { error ->
                    { Text(error) }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Trip distance
            AppTextField(
                value = uiState.tripDistance,
                onValueChange = viewModel::updateTripDistance,
                label = { Text(stringResource(R.string.trip_distance_km)) },
                placeholder = { Text(stringResource(R.string.trip_distance_hint)) },
                supportingText = uiState.fieldErrors["distance"]?.let { error ->
                    { Text(error) }
                } ?: { Text(stringResource(R.string.trip_distance_supporting)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                visualTransformation = ThousandsSeparatorTransformation(),
                singleLine = true,
                isError = uiState.fieldErrors.containsKey("distance"),
                modifier = Modifier.fillMaxWidth()
            )

            // Calculated odometer display (shown when trip distance is entered)
            val tripDistanceValue = uiState.tripDistance.parseLocalizedDouble()
            if (tripDistanceValue != null && tripDistanceValue > 0) {
                Spacer(modifier = Modifier.height(8.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                ) {
                    // Calculated odometer value
                    val calculatedOdometer = uiState.previousOdometer + tripDistanceValue
                    Text(
                        text = stringResource(
                            R.string.calculated_odometer,
                            calculatedOdometer.toInt().formatNumber()
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Informational text
                    Text(
                        text = stringResource(R.string.check_actual_odometer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Date field. Built once rather than on every recomposition: this
            // form recomposes on each keystroke, and parsing a pattern and
            // loading the locale's symbols each time is work for a string that
            // only changes when the date does.
            val datePattern = stringResource(R.string.date_format_dd_mmm_yyyy)
            val dateFormat = remember(datePattern) {
                SimpleDateFormat(datePattern, Locale.getDefault())
            }
            val dateText = remember(dateFormat, uiState.selectedDateMillis) {
                dateFormat.format(Date(uiState.selectedDateMillis))
            }

            AppTextField(
                value = dateText,
                onValueChange = { },
                label = { Text(stringResource(R.string.date)) },
                readOnly = true,
                trailingIcon = {
                    IconButton(onClick = { viewModel.showDatePicker() }) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = stringResource(R.string.select_date)
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Notes (optional)
            AppTextField(
                value = uiState.notes,
                onValueChange = viewModel::updateNotes,
                label = { Text(stringResource(R.string.expense_notes_optional)) },
                placeholder = { Text(stringResource(R.string.expense_notes_hint)) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Location name — reverse-geocoded from the captured GPS position and
            // editable by the user. Shown while capturing or once a position exists.
            if (uiState.location != null || uiState.isLoadingLocation) {
                AppTextField(
                    value = uiState.locationName,
                    onValueChange = viewModel::updateLocationName,
                    label = { Text(stringResource(R.string.refill_location_name_label)) },
                    placeholder = { Text(stringResource(R.string.refill_location_name_hint)) },
                    singleLine = true,
                    enabled = !uiState.isLoadingLocation && !uiState.isLoadingLocationName,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = stringResource(R.string.location),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = if (uiState.isLoadingLocation || uiState.isLoadingLocationName) {
                        {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    } else null,
                    supportingText = if (uiState.isLoadingLocation || uiState.isLoadingLocationName) {
                        { Text(stringResource(R.string.location_detecting)) }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Calculated values preview
            val amount = uiState.amountPaid.parseLocalizedDouble()
            val liters = uiState.litersAdded.parseLocalizedDouble()
            val distance = uiState.tripDistance.parseLocalizedDouble()

            if (amount != null && liters != null && liters > 0) {
                val pricePerLiter = amount / liters
                val consumption = if (distance != null && distance > 0) {
                    (liters / distance) * 100.0
                } else null

                // These are not inputs, so they stop looking like a filled
                // field and become figures: the same KPI grid the statistics
                // screens use, which is where the user will meet them again.
                Column(modifier = Modifier.fillMaxWidth()) {
                    SectionLabel(stringResource(R.string.calculated))
                    Spacer(modifier = Modifier.height(8.dp))
                    KpiGrid(
                        items = buildList {
                            add(
                                Kpi(
                                    label = stringResource(R.string.price_per_liter_label),
                                    value = pricePerLiter.formatNumber(3),
                                    unit = "€/L",
                                )
                            )
                            if (consumption != null) {
                                add(
                                    Kpi(
                                        label = stringResource(R.string.consumption_label),
                                        value = consumption.formatNumber(2),
                                        unit = "L/100",
                                    )
                                )
                            }
                        },
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Why the save did not go through, with the matching animation.
            // Beside the form rather than over it: the user has to be able to
            // reach the field that caused it.
            val errorMessage = uiState.errorMessage
            if (errorMessage != null) {
                FailureNotice(kind = FailedKind.REFILL, message = errorMessage)
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Save button
            PrimaryButton(
                label = stringResource(R.string.save_refill),
                onClick = { viewModel.saveRefill(onSuccess = { showSuccess = true }) },
                enabled = uiState.amountPaid.isNotBlank() &&
                        uiState.litersAdded.isNotBlank() &&
                        uiState.tripDistance.isNotBlank(),
                isBusy = uiState.isSaving,
            )
        }

        // The confirmation still arrives in a bottom sheet, as everywhere else
        // in the app, and takes us back once it has played.
        SuccessOverlay(
            visible = showSuccess,
            message = stringResource(R.string.refill_saved),
            kind = SavedKind.REFILL,
            onFinished = {
                showSuccess = false
                onRefillSaved()
                onNavigateBack()
            }
        )
    }

    // Date Picker Dialog
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = uiState.selectedDateMillis
        )

        DatePickerDialog(
            onDismissRequest = { viewModel.hideDatePicker() },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            viewModel.updateDate(millis)
                        }
                    }
                ) {
                    Text(stringResource(R.string.ok_label))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.hideDatePicker() }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AddRefillScreenPreview() {
    CarTrackingAppTheme {
        AddRefillScreen(carId = 1L, onNavigateBack = {})
    }
}
