package com.agcoding.cartrackingapp.presentation.cardetails

import com.agcoding.cartrackingapp.domain.model.deadlines
import kotlinx.coroutines.flow.filterNot
import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.domain.model.CarPaper
import com.agcoding.cartrackingapp.domain.model.Deadline
import com.agcoding.cartrackingapp.domain.model.toLocalDate
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import com.agcoding.cartrackingapp.domain.repository.TripRepository
import com.agcoding.cartrackingapp.domain.usecase.attachment.GetCarAttachmentsUseCase
import com.agcoding.cartrackingapp.domain.usecase.car.DeleteCarUseCase
import com.agcoding.cartrackingapp.domain.usecase.car.SetPaperDateUseCase
import com.agcoding.cartrackingapp.domain.usecase.transaction.GetCarTransactionsUseCase
import com.agcoding.cartrackingapp.presentation.statistics.Totals
import com.agcoding.cartrackingapp.presentation.statistics.totals
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionWithData
import com.agcoding.cartrackingapp.shared.domain.result.Result
import com.agcoding.cartrackingapp.widget.QuickAddWidgetReceiver
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CarDetailsState {
    data object Loading : CarDetailsState
    data object Gone : CarDetailsState
    data class Ready(
        val car: Car,
        val deadlines: List<Deadline> = emptyList(),
        /** This year's entries, added up. */
        val year: Totals = emptyList<TransactionWithData>().totals(),
        /** The odometer is worked out from the trips up to here. Null before the first refill. */
        val lastRefill: LocalDate? = null,
        val files: Int = 0,
        val trips: Int = 0,
        val today: LocalDate = LocalDate.now(),
    ) : CarDetailsState
}

@HiltViewModel
class CarDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getCarTransactions: GetCarTransactionsUseCase,
    getCarAttachments: GetCarAttachmentsUseCase,
    tripRepository: TripRepository,
    private val carRepository: CarRepository,
    private val deleteCar: DeleteCarUseCase,
    private val setPaperDate: SetPaperDateUseCase,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    val carId: Long = savedStateHandle["carId"] ?: 0L

    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted.asStateFlow()

    val state: StateFlow<CarDetailsState> = combine(
        carRepository.getCarById(carId),
        getCarTransactions(carId),
        getCarAttachments(carId),
        tripRepository.getTripCountByCarId(carId),
    ) { car, entries, files, trips ->
        if (car == null) CarDetailsState.Gone else carDetails(car, entries, files.size, trips)
    }
        // Keep showing the car behind the "deleted, undo" sheet.
        .filterNot { it is CarDetailsState.Gone && _deleted.value }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CarDetailsState.Loading)

    fun renew(paper: CarPaper, date: Long?) {
        viewModelScope.launch {
            setPaperDate(carId, paper, date)
            QuickAddWidgetReceiver.updateWidgets(context)
        }
    }

    fun openFirst() {
        viewModelScope.launch { carRepository.setDefaultCar(carId) }
    }

    fun delete() {
        viewModelScope.launch {
            _deleted.value = true
            if (deleteCar(carId) is Result.Error) _deleted.value = false
            else QuickAddWidgetReceiver.updateWidgets(context)
        }
    }

    /** Only the car is marked as deleted, so clearing that brings its entries back with it. */
    fun restore() {
        viewModelScope.launch {
            carRepository.restoreCar(carId)
            _deleted.value = false
            QuickAddWidgetReceiver.updateWidgets(context)
        }
    }
}

fun carDetails(
    car: Car,
    entries: List<TransactionWithData>,
    files: Int,
    trips: Int,
    today: LocalDate = LocalDate.now(),
): CarDetailsState.Ready = CarDetailsState.Ready(
    car = car,
    deadlines = car.deadlines(entries.filterIsInstance<TransactionWithData.ExpenseTransaction>().map { it.expense }, today),
    year = entries.filter { it.transaction.timestamp.toLocalDate().year == today.year }.totals(),
    lastRefill = entries.filterIsInstance<TransactionWithData.RefillTransaction>()
        .maxOfOrNull { it.refill.timestamp }?.toLocalDate(),
    files = files,
    trips = trips,
    today = today,
)
