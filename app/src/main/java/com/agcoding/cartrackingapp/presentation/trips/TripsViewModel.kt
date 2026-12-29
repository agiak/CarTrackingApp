package com.agcoding.cartrackingapp.presentation.trips

import androidx.compose.foundation.layout.size
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.domain.model.TripStatistics
import com.agcoding.cartrackingapp.domain.model.statistics
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import com.agcoding.cartrackingapp.domain.repository.TripRepository
import com.agcoding.cartrackingapp.presentation.papers.name
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import timber.log.Timber

sealed interface TripsState {
    data object Loading : TripsState
    data object Failed : TripsState
    data class Ready(
        val trips: List<TripStatistics>,
        /** Which car made each one. Empty when the page is about a single car. */
        val carNames: Map<Long, String> = emptyMap(),
    ) : TripsState
}

/** The trips of the car in the route, or of all the cars when there is none. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TripsViewModel @Inject constructor(
    tripRepository: TripRepository,
    carRepository: CarRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val carId: Long? = savedStateHandle["carId"]

    private val attempt = MutableStateFlow(0)

    val state: StateFlow<TripsState> = attempt.flatMapLatest {
        combine(
            carId?.let(tripRepository::getTripsByCarId) ?: tripRepository.getAllTrips(),
            carRepository.getAllCars(),
        ) { trips, cars ->
            TripsState.Ready(
                trips = trips.map { it.statistics() },
                carNames = if (carId == null && cars.size > 1) cars.associate { it.id to it.name } else emptyMap(),
            ) as TripsState
        }.catch { e ->
            Timber.e(e, "Trips not loaded")
            emit(TripsState.Failed)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TripsState.Loading)

    fun retry() {
        attempt.value++
    }
}
