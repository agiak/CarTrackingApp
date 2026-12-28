package com.agcoding.cartrackingapp.presentation.carform

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.data.preferences.SelectedCarPreferences
import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import com.agcoding.cartrackingapp.domain.usecase.car.AddCarUseCase
import com.agcoding.cartrackingapp.domain.usecase.car.UpdateCarUseCase
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.shared.domain.result.Result
import com.agcoding.cartrackingapp.widget.QuickAddWidgetReceiver
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.math.floor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CarFormState(
    val draft: CarDraft = CarDraft(),
    /** As it was when the form opened. Null for a new car. */
    val original: Car? = null,
    val start: CarDraft = CarDraft(),
    val cars: List<Car> = emptyList(),
    val loading: Boolean = false,
    /** It was deleted before the form opened. */
    val gone: Boolean = false,
    val saving: Boolean = false,
    val failed: Boolean = false,
    val saved: Boolean = false,
) {
    val dirty: Boolean get() = draft != start

    /** Another car that already has this plate. */
    val samePlate: Car? get() = cars.firstOrNull { it.id != original?.id && samePlate(it.licensePlate, draft.plate) }

    val valid: Boolean get() = !draft.missing && !draft.tooFar && samePlate == null

    /** Fewer than the trips add up to. Allowed: the first reading may have been wrong. */
    val lessKm: Boolean
        get() {
            val km = draft.km ?: return false
            return original != null && km < floor(original.currentOdometer)
        }
}

/** Adds a car, or with a "carId" in the route changes one. */
@HiltViewModel
class CarFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val carRepository: CarRepository,
    private val addCar: AddCarUseCase,
    private val updateCar: UpdateCarUseCase,
    private val selectedCar: SelectedCarPreferences,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val carId: Long? = savedStateHandle["carId"]

    private val _state = MutableStateFlow(CarFormState(loading = carId != null))
    val state: StateFlow<CarFormState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val cars = carRepository.getAllCars().first()
            if (carId == null) {
                _state.update { it.copy(cars = cars) }
                return@launch
            }
            val car = carRepository.getCarById(carId).first()
            val draft = car?.asDraft() ?: CarDraft()
            _state.update {
                it.copy(
                    cars = cars, original = car, draft = draft, start = draft, loading = false, gone = car == null,
                )
            }
        }
    }

    fun edit(change: (CarDraft) -> CarDraft) = _state.update { it.copy(draft = change(it.draft).tidy(), failed = false) }

    fun save() {
        val now = _state.value
        if (!now.valid || now.saving) return
        _state.update { it.copy(saving = true, failed = false) }
        viewModelScope.launch {
            val car = now.draft.into(now.original ?: Car(name = "", licensePlate = "", currentOdometer = 0.0, initialOdometer = 0.0))
            val result = if (now.original != null) updateCar(car) else addCar(car)
            if (result is Result.Success<*>) {
                // The one just added is the one they want to see.
                (result.data as? Long)?.let { selectedCar.select(it) }
                QuickAddWidgetReceiver.updateWidgets(context)
            }
            _state.update { it.copy(saving = false, saved = result is Result.Success<*>, failed = result is Result.Error) }
        }
    }
}
