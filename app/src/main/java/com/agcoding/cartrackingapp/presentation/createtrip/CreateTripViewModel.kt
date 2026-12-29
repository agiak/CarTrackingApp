package com.agcoding.cartrackingapp.presentation.createtrip

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.domain.model.FuelRefill
import com.agcoding.cartrackingapp.domain.repository.RefillRepository
import com.agcoding.cartrackingapp.domain.usecase.trip.CreateTripUseCase
import com.agcoding.cartrackingapp.shared.domain.result.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

data class CreateTripState(
    val loading: Boolean = true,
    /** The refills of this car that are not in a trip yet, latest first. */
    val refills: List<FuelRefill> = emptyList(),
    val name: String = "",
    val note: String = "",
    val picked: Set<Long> = emptySet(),
    val saving: Boolean = false,
    val saved: Boolean = false,
    val failed: Boolean = false,
) {
    val dirty: Boolean get() = name.isNotBlank() || note.isNotBlank() || picked.isNotEmpty()
    val canSave: Boolean get() = name.isNotBlank() && picked.isNotEmpty() && !saving && !saved
}

@HiltViewModel
class CreateTripViewModel @Inject constructor(
    private val createTrip: CreateTripUseCase,
    refillRepository: RefillRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val carId: Long = savedStateHandle["carId"] ?: 0L

    private val _state = MutableStateFlow(CreateTripState())
    val state: StateFlow<CreateTripState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            refillRepository.getRefillsByCarId(carId)
                .catch { e ->
                    Timber.e(e, "Refills for a new trip not loaded")
                    _state.update { it.copy(loading = false, failed = true) }
                }
                .collect { all ->
                    // Saving puts them in the trip. They stay on the page while it says so.
                    if (_state.value.saving || _state.value.saved) return@collect
                    val free = all.filter { it.tripId == null }.sortedByDescending { it.timestamp }
                    val ids = free.map { it.id }.toSet()
                    _state.update { it.copy(loading = false, refills = free, picked = it.picked intersect ids) }
                }
        }
    }

    fun setName(name: String) = _state.update { it.copy(name = name, failed = false) }

    fun setNote(note: String) = _state.update { it.copy(note = note, failed = false) }

    fun pick(id: Long) = _state.update {
        it.copy(picked = if (id in it.picked) it.picked - id else it.picked + id, failed = false)
    }

    fun save() {
        val now = _state.value
        if (!now.canSave) return
        _state.update { it.copy(saving = true, failed = false) }
        viewModelScope.launch {
            val result = createTrip(
                carId = carId,
                name = now.name.trim(),
                description = now.note.trim().ifBlank { null },
                refillIds = now.picked.toList(),
            )
            _state.update {
                it.copy(saving = false, saved = result is Result.Success, failed = result is Result.Error)
            }
        }
    }
}
