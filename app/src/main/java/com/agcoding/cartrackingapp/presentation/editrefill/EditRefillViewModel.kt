package com.agcoding.cartrackingapp.presentation.editrefill

import android.content.Context
import androidx.compose.ui.unit.coerceAtLeast
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.data.local.LocationProvider
import com.agcoding.cartrackingapp.domain.model.Location
import com.agcoding.cartrackingapp.domain.usecase.refill.GetRefillDetailsUseCase
import com.agcoding.cartrackingapp.domain.usecase.refill.UpdateRefillUseCase
import com.agcoding.cartrackingapp.domain.validation.RefillValidator
import com.agcoding.cartrackingapp.shared.domain.result.Result
import com.agcoding.cartrackingapp.util.GeocodingUtil
import com.agcoding.cartrackingapp.util.formatForDecimalInput
import com.agcoding.cartrackingapp.util.parseLocalizedDouble
import com.agcoding.cartrackingapp.util.sanitizeDecimalInput
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditRefillUiState(
    val amountPaid: String = "",
    val litersAdded: String = "",
    val tripDistance: String = "",
    val notes: String = "",
    val selectedDateMillis: Long = System.currentTimeMillis(),
    val location: Location? = null,
    val locationName: String = "",
    val isLoadingLocationName: Boolean = false,
    val carId: Long = 0L,
    /** Named in the header, so the form says which car it is editing. */
    val carName: String = "",
    /** The odometer at the refill before this one: what the new reading is worked out from. */
    val previousOdometer: Double = 0.0,
    val averageConsumption: Double? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val missing: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class EditRefillViewModel @Inject constructor(
    private val getRefillDetailsUseCase: GetRefillDetailsUseCase,
    private val updateRefillUseCase: UpdateRefillUseCase,
    private val locationProvider: LocationProvider,
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val refillId: Long = savedStateHandle.get<Long>("refillId") ?: 0L

    private val _uiState = MutableStateFlow(EditRefillUiState())
    val uiState: StateFlow<EditRefillUiState> = _uiState.asStateFlow()

    /** The form as it was loaded. Typing a change and typing it back leaves Save quiet again. */
    private val _original = MutableStateFlow<EditRefillUiState?>(null)

    private val _isDirty = MutableStateFlow(false)
    val isDirty: StateFlow<Boolean> = _isDirty.asStateFlow()

    private fun markDirty() {
        val original = _original.value ?: return
        val now = _uiState.value
        _isDirty.value = original.amountPaid != now.amountPaid ||
            original.litersAdded != now.litersAdded ||
            original.tripDistance != now.tripDistance ||
            original.notes != now.notes ||
            original.locationName != now.locationName ||
            original.selectedDateMillis != now.selectedDateMillis ||
            original.location != now.location
    }

    init {
        loadRefillData()
    }

    private fun loadRefillData() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            try {
                val details = getRefillDetailsUseCase(refillId).firstOrNull()
                if (details != null) {
                    val refill = details.refill
                    val loaded = EditRefillUiState(
                        amountPaid = refill.amountPaid.formatForDecimalInput(),
                        litersAdded = refill.litersAdded.formatForDecimalInput(),
                        tripDistance = refill.tripDistance.formatForDecimalInput(),
                        notes = refill.notes ?: "",
                        selectedDateMillis = refill.timestamp,
                        location = refill.location,
                        locationName = refill.locationName ?: "",
                        carId = refill.carId,
                        carName = details.car?.name.orEmpty(),
                        previousOdometer = (refill.odometerReading - refill.tripDistance).coerceAtLeast(0.0),
                        averageConsumption = details.car?.averageConsumption?.takeIf { it > 0 },
                        isLoading = false
                    )
                    _uiState.value = loaded
                    _original.value = loaded
                    _isDirty.value = false

                    // For older refills that have coordinates but no stored name,
                    // reverse-geocode once to prefill an editable name.
                    if (refill.locationName.isNullOrBlank() && refill.location != null) {
                        geocodeCurrentLocation()
                    }
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        missing = true
                    )
                }
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    missing = true
                )
            }
        }
    }

    fun updateAmountPaid(value: String) {
        _uiState.update {
            it.copy(amountPaid = sanitizeDecimalInput(value), fieldErrors = it.fieldErrors - "cost", errorMessage = null)
        }
        markDirty()
    }

    fun updateLitersAdded(value: String) {
        _uiState.update {
            it.copy(litersAdded = sanitizeDecimalInput(value), fieldErrors = it.fieldErrors - "liters", errorMessage = null)
        }
        markDirty()
    }

    fun updateTripDistance(value: String) {
        _uiState.update {
            it.copy(tripDistance = sanitizeDecimalInput(value), fieldErrors = it.fieldErrors - "distance", errorMessage = null)
        }
        markDirty()
    }

    fun updateNotes(value: String) {
        _uiState.value = _uiState.value.copy(notes = value)
        markDirty()
    }

    fun updateDate(dateMillis: Long) {
        _uiState.value = _uiState.value.copy(selectedDateMillis = dateMillis)
        markDirty()
    }

    fun updateLocationName(value: String) {
        _uiState.value = _uiState.value.copy(locationName = value)
        markDirty()
    }

    fun refreshLocation() {
        if (locationProvider.hasLocationPermission()) {
            viewModelScope.launch {
                _uiState.value = _uiState.value.copy(isLoadingLocationName = true)
                val location = locationProvider.getCurrentLocation()
                _uiState.value = _uiState.value.copy(location = location)
                // Re-fetching GPS refreshes the suggested name too.
                if (location != null) {
                    val name = GeocodingUtil.getAddressFromLocation(
                        context, location.latitude, location.longitude
                    )
                    _uiState.value = _uiState.value.copy(locationName = name ?: _uiState.value.locationName)
                }
                _uiState.value = _uiState.value.copy(isLoadingLocationName = false)
                markDirty()
            }
        }
    }

    private fun geocodeCurrentLocation() {
        val location = _uiState.value.location ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingLocationName = true)
            val name = GeocodingUtil.getAddressFromLocation(
                context, location.latitude, location.longitude
            )
            // Only fill if the user hasn't typed something in the meantime.
            if (_uiState.value.locationName.isBlank() && name != null) {
                _uiState.value = _uiState.value.copy(locationName = name)
            }
            _uiState.value = _uiState.value.copy(isLoadingLocationName = false)
        }
    }

    fun saveRefill(onSuccess: () -> Unit) {
        val state = _uiState.value

        val check = RefillValidator.validateRefill(context, state.litersAdded, state.amountPaid, state.tripDistance)
        val amount = state.amountPaid.parseLocalizedDouble()
        val liters = state.litersAdded.parseLocalizedDouble()
        val distance = state.tripDistance.parseLocalizedDouble()
        if (!check.isValid || amount == null || liters == null || distance == null) {
            _uiState.value = state.copy(fieldErrors = check.errors)
            return
        }

        viewModelScope.launch {
            _uiState.value = state.copy(isSaving = true, errorMessage = null)

            when (val result = updateRefillUseCase(
                refillId = refillId,
                carId = state.carId,
                amountPaid = amount,
                litersAdded = liters,
                tripDistance = distance,
                // Never typed: the last reading plus the trip.
                odometerReading = state.previousOdometer + distance,
                timestamp = state.selectedDateMillis,
                location = state.location,
                locationName = state.locationName.takeIf { it.isNotBlank() },
                notes = state.notes.takeIf { it.isNotBlank() },
            )) {
                is Result.Success -> {
                    val saved = state.copy(isSaving = false)
                    _uiState.value = saved
                    // What was just saved is the new baseline, so Save goes
                    // quiet again instead of offering to save it twice.
                    _original.value = saved
                    _isDirty.value = false
                    onSuccess()
                }
                is Result.Error -> _uiState.value = state.copy(
                    isSaving = false,
                    errorMessage = context.getString(R.string.edit_failed),
                )
            }
        }
    }
}

