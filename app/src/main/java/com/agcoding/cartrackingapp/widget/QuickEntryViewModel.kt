package com.agcoding.cartrackingapp.widget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn

/** Which car an entry from the home screen goes to. The entry itself is the app's own form. */
@HiltViewModel
class QuickEntryViewModel @Inject constructor(
    carRepository: CarRepository,
) : ViewModel() {

    /** Null while loading, which is not the same as having none. */
    val cars: StateFlow<List<Car>?> = carRepository.getAllCars()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val picked = MutableStateFlow(-1L)

    /** The one asked for, else the one that opens first, else whichever there is. */
    val car: StateFlow<Car?> = combine(cars, picked) { cars, id ->
        cars?.firstOrNull { it.id == id } ?: cars?.firstOrNull { it.isDefault } ?: cars?.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun pick(carId: Long) {
        picked.value = carId
    }
}
