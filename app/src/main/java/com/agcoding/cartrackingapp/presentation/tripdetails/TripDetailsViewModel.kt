package com.agcoding.cartrackingapp.presentation.tripdetails

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.domain.model.FuelRefill
import com.agcoding.cartrackingapp.domain.model.TripStatistics
import com.agcoding.cartrackingapp.domain.repository.RefillRepository
import com.agcoding.cartrackingapp.domain.usecase.trip.AddRefillsToTripUseCase
import com.agcoding.cartrackingapp.domain.usecase.trip.DeleteTripUseCase
import com.agcoding.cartrackingapp.domain.usecase.trip.GetTripDetailsUseCase
import com.agcoding.cartrackingapp.domain.usecase.trip.RemoveRefillsFromTripUseCase
import com.agcoding.cartrackingapp.domain.usecase.trip.RestoreTripUseCase
import com.agcoding.cartrackingapp.shared.domain.result.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber

sealed interface TripDetailsState {
    data object Loading : TripDetailsState
    data object Missing : TripDetailsState
    data object Failed : TripDetailsState
    data class Ready(
        val trip: TripStatistics,
        /** Refills of the same car that are in no trip, latest first. */
        val free: List<FuelRefill> = emptyList(),
    ) : TripDetailsState
}

sealed interface TripEvent {
    data class TakenOut(val refillId: Long) : TripEvent
    data object Deleted : TripEvent
    data object Failed : TripEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TripDetailsViewModel @Inject constructor(
    getTripDetails: GetTripDetailsUseCase,
    refillRepository: RefillRepository,
    private val deleteTrip: DeleteTripUseCase,
    private val restoreTrip: RestoreTripUseCase,
    private val addRefills: AddRefillsToTripUseCase,
    private val removeRefills: RemoveRefillsFromTripUseCase,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val tripId: Long = savedStateHandle["tripId"] ?: 0L
    private val attempt = MutableStateFlow(0)

    val state: StateFlow<TripDetailsState> = attempt.flatMapLatest {
        getTripDetails(tripId).flatMapLatest { trip ->
            if (trip == null) {
                flowOf<TripDetailsState>(TripDetailsState.Missing)
            } else {
                refillRepository.getRefillsByCarId(trip.trip.carId).map { all ->
                    TripDetailsState.Ready(
                        trip,
                        all.filter { it.tripId == null }.sortedByDescending { it.timestamp },
                    )
                }
            }
        }.catch { e ->
            Timber.e(e, "Trip not loaded")
            emit(TripDetailsState.Failed)
        }
    }
        // Deleted from here, the page keeps showing it under the sheet that
        // offers it back.
        .scan<TripDetailsState, TripDetailsState>(TripDetailsState.Loading) { before, now ->
            if (now is TripDetailsState.Missing && before is TripDetailsState.Ready) before else now
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TripDetailsState.Loading)

    private val _events = Channel<TripEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun retry() {
        attempt.value++
    }

    fun delete() = act({ deleteTrip(tripId) }, TripEvent.Deleted)

    /** The refills were never touched, only the trip. */
    fun restore() = act({ restoreTrip(tripId) })

    fun add(refills: Set<Long>) = act({ addRefills(tripId, refills.toList()) })

    fun takeOut(refillId: Long) =
        act({ removeRefills(listOf(refillId)) }, TripEvent.TakenOut(refillId))

    private fun act(what: suspend () -> Result<Unit>, then: TripEvent? = null) {
        viewModelScope.launch {
            when (what()) {
                is Result.Success -> then?.let { _events.send(it) }
                is Result.Error -> _events.send(TripEvent.Failed)
            }
        }
    }
}
