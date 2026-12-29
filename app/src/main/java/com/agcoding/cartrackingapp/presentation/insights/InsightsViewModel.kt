package com.agcoding.cartrackingapp.presentation.insights

import androidx.compose.foundation.layout.size
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.domain.model.Anomaly
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import com.agcoding.cartrackingapp.domain.repository.ExpenseRepository
import com.agcoding.cartrackingapp.domain.repository.RefillRepository
import com.agcoding.cartrackingapp.domain.usecase.insights.GetAllAnomaliesUseCase
import com.agcoding.cartrackingapp.domain.usecase.trip.AddRefillsToTripUseCase
import com.agcoding.cartrackingapp.presentation.papers.name
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber

sealed interface InsightsState {
    data object Loading : InsightsState
    data object Failed : InsightsState
    data class Ready(
        val all: List<Anomaly>,
        /** Whose each one is. Empty when there is a single car. */
        val carNames: Map<Long, String> = emptyMap(),
    ) : InsightsState
}

/** What stood out from the usual, worked out anew whenever an entry or a trip changes. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class InsightsViewModel @Inject constructor(
    private val findAnomalies: GetAllAnomaliesUseCase,
    refillRepository: RefillRepository,
    expenseRepository: ExpenseRepository,
    carRepository: CarRepository,
    private val addRefillsToTrip: AddRefillsToTripUseCase,
) : ViewModel() {

    private val attempt = MutableStateFlow(0)

    val state: StateFlow<InsightsState> = attempt.flatMapLatest {
        combine(
            refillRepository.getAllRefills(),
            expenseRepository.getAllExpenses(),
            carRepository.getAllCars(),
        ) { _, _, cars -> cars }
            .mapLatest { cars ->
                InsightsState.Ready(
                    all = findAnomalies(),
                    carNames = if (cars.size > 1) cars.associate { it.id to it.name } else emptyMap(),
                ) as InsightsState
            }
            .flowOn(Dispatchers.Default)
            .catch { e ->
                Timber.e(e, "Insights not worked out")
                emit(InsightsState.Failed)
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InsightsState.Loading)

    fun retry() {
        attempt.value++
    }

    /** The refill changes with it, so the suggestion leaves the list by itself. */
    fun addToTrip(refillId: Long, tripId: Long) {
        viewModelScope.launch { addRefillsToTrip(tripId, listOf(refillId)) }
    }
}
