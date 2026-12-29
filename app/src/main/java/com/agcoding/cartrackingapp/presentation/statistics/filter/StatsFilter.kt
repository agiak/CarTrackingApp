package com.agcoding.cartrackingapp.presentation.statistics.filter

import androidx.compose.foundation.layout.size
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.domain.model.DateFilter
import com.agcoding.cartrackingapp.domain.model.Trip
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import com.agcoding.cartrackingapp.domain.repository.TripRepository
import com.agcoding.cartrackingapp.domain.usecase.transaction.GetAllTransactionsUseCase
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionWithData
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** Which cars and when. No car in [carIds] means all of them. */
data class StatsFilter(
    val carIds: Set<Long> = emptySet(),
    val period: DateFilter = DateFilter.None,
    /** What the screen was opened for. Going back to it is what a reset means. */
    val opened: Opened = Opened(),
) {
    data class Opened(val carIds: Set<Long> = emptySet(), val period: DateFilter = DateFilter.None)

    /** Something here was changed by hand, and can be put back. */
    val isActive: Boolean get() = carIds != opened.carIds || period != opened.period
}

/**
 * The one filter behind the entries and every statistics screen.
 *
 * Whatever you pick on one of them is what the others count too, so a total
 * never changes just because you opened its chart. It lasts as long as the app
 * is open and starts clean the next time.
 */
@Singleton
class StatsFilterStore @Inject constructor() {
    private val _filter = MutableStateFlow(StatsFilter())
    val filter: StateFlow<StatsFilter> = _filter.asStateFlow()

    fun update(change: (StatsFilter) -> StatsFilter) = _filter.update(change)
}

/** Everything written down, and the part of it the filter lets through. */
data class StatsScope(
    val filter: StatsFilter,
    val cars: List<Car>,
    val everything: List<TransactionWithData>,
    val allTrips: List<Trip> = emptyList(),
) {
    /** The cars counted: the chosen ones, or all. */
    val countedCars: List<Car> =
        if (filter.carIds.isEmpty()) cars else cars.filter { it.id in filter.carIds }

    /** Of these cars, at any time. For comparing with what lies outside the period. */
    val ofCars: List<TransactionWithData> =
        if (filter.carIds.isEmpty()) everything else everything.filter { it.transaction.carId in filter.carIds }

    val entries: List<TransactionWithData> = ofCars.filter { filter.period.matches(it.transaction.timestamp) }

    val trips: List<Trip> = allTrips.filter {
        (filter.carIds.isEmpty() || it.carId in filter.carIds) && filter.period.matches(it.createdAt)
    }

    val years: List<Int> = DateFilter.availableYears(everything.map { it.transaction.timestamp })
}

/** A car that is gone, or every car ticked one by one, is the same as no choice. */
fun StatsFilter.cleaned(cars: List<Car>): StatsFilter {
    val ids = cars.mapTo(mutableSetOf()) { it.id }
    fun Set<Long>.orAll() = intersect(ids).let { if (it.size == ids.size) emptySet() else it }
    return copy(carIds = carIds.orAll(), opened = opened.copy(carIds = opened.carIds.orAll()))
}

sealed interface StatsState {
    data object Loading : StatsState
    data object Error : StatsState
    data class Ready(val scope: StatsScope) : StatsState
}

/** The name to put on a page that counts a single car. */
fun StatsState.carName(): String? =
    (this as? StatsState.Ready)?.scope?.filter?.carIds?.singleOrNull()
        ?.let { id -> scope.cars.firstOrNull { it.id == id }?.name }

/**
 * Feeds a screen that counts entries.
 *
 * Opened for some cars (a "carId" in the route, or several with commas) it
 * starts on them and keeps the choice to itself: looking at one car's chart
 * should not quietly narrow the statistics tab behind it. The period stays
 * shared, unless it was opened for a "month" of its own.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatsScopeViewModel @Inject constructor(
    private val store: StatsFilterStore,
    private val getAllTransactions: GetAllTransactionsUseCase,
    private val carRepository: CarRepository,
    private val tripRepository: TripRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val openedCars: Set<Long>? = savedStateHandle.get<Any>("carId")?.toString()
        ?.split(",")?.mapNotNull { it.toLongOrNull() }?.toSet()?.takeIf { it.isNotEmpty() }

    // "2026-12". The month's own page has an Int by that name, which is not it.
    private val openedPeriod: DateFilter? = (savedStateHandle.get<Any>("month") as? String)
        ?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
        ?.let { DateFilter(setOf(it.year), setOf(it.monthValue)) }

    private val ownCars = MutableStateFlow(openedCars)
    private val ownPeriod = MutableStateFlow(openedPeriod)

    private val filter: Flow<StatsFilter> = combine(store.filter, ownCars, ownPeriod) { shared, cars, period ->
        StatsFilter(
            carIds = cars ?: shared.carIds,
            period = period ?: shared.period,
            opened = StatsFilter.Opened(openedCars.orEmpty(), openedPeriod ?: DateFilter.None),
        )
    }

    private val attempt = MutableStateFlow(0)

    val state: StateFlow<StatsState> = attempt.flatMapLatest {
        combine<StatsFilter, List<Car>, List<TransactionWithData>, List<Trip>, StatsState>(
            filter,
            carRepository.getAllCars(),
            getAllTransactions(),
            tripRepository.getAllTrips(),
        ) { filter, cars, entries, trips ->
            StatsState.Ready(StatsScope(filter.cleaned(cars), cars, entries, trips))
        }.catch { emit(StatsState.Error) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsState.Loading)

    fun setCars(ids: Set<Long>) {
        if (ownCars.value != null) ownCars.value = ids else store.update { it.copy(carIds = ids) }
    }

    fun setPeriod(period: DateFilter) {
        if (ownPeriod.value != null) ownPeriod.value = period.normalized
        else store.update { it.copy(period = period.normalized) }
    }

    fun reset() {
        ownCars.value = openedCars
        ownPeriod.value = openedPeriod
        // What is not this screen's own is the shared choice, and is cleared there.
        store.update {
            StatsFilter(
                carIds = if (openedCars == null) emptySet() else it.carIds,
                period = if (openedPeriod == null) DateFilter.None else it.period,
            )
        }
    }

    fun retry() {
        attempt.value++
    }
}
