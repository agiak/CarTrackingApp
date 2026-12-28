package com.agcoding.cartrackingapp.presentation.home

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.data.preferences.PermissionBannerPreferences
import com.agcoding.cartrackingapp.data.preferences.SelectedCarPreferences
import com.agcoding.cartrackingapp.data.preferences.selectedCar
import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.domain.model.CarPaper
import com.agcoding.cartrackingapp.domain.model.Deadline
import com.agcoding.cartrackingapp.domain.model.ExpiryLevel
import com.agcoding.cartrackingapp.domain.model.deadlines
import com.agcoding.cartrackingapp.domain.model.toLocalDate
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import com.agcoding.cartrackingapp.domain.usecase.car.AddCarUseCase
import com.agcoding.cartrackingapp.domain.usecase.car.SetPaperDateUseCase
import com.agcoding.cartrackingapp.domain.usecase.transaction.GetAllTransactionsUseCase
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionWithData
import com.agcoding.cartrackingapp.shared.domain.result.Result
import com.agcoding.cartrackingapp.util.parseLocalizedDouble
import com.agcoding.cartrackingapp.widget.QuickAddWidgetReceiver
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class MonthCost(val month: YearMonth, val cost: Double)

/** Another car in the switcher, with the first thing it needs. */
data class CarOption(val car: Car, val next: Deadline?)

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data object NoCars : HomeUiState
    data object Error : HomeUiState
    data class Ready(
        val car: Car,
        val cars: List<CarOption>,
        /** Twelve months ending with this one. */
        val months: List<MonthCost>,
        val entryCount: Int,
        val refillCount: Int,
        val consumption: Double?,
        val fuelPerKm: Double?,
        val deadlines: List<Deadline>,
        val latest: List<TransactionWithData>,
    ) : HomeUiState {
        val thisMonth: MonthCost get() = months.last()
        val previousMonth: MonthCost get() = months[months.lastIndex - 1]
        val attention: List<Deadline> get() = deadlines.filter { it.level.needsAttention }
        val hasAnyDate: Boolean get() = deadlines.any { it.level != ExpiryLevel.NONE }
    }
}

/** Builds the page for one car. Pure, so the arithmetic can be tested. */
fun homeState(
    cars: List<Car>,
    selectedId: Long?,
    transactions: List<TransactionWithData>,
    today: LocalDate = LocalDate.now(),
): HomeUiState {
    val car = cars.selectedCar(selectedId) ?: return HomeUiState.NoCars
    val expenses = transactions.filterIsInstance<TransactionWithData.ExpenseTransaction>().map { it.expense }
    val mine = transactions
        .filter { it.transaction.carId == car.id }
        .sortedByDescending { it.transaction.timestamp }
    val refills = mine.filterIsInstance<TransactionWithData.RefillTransaction>()
        .map { it.refill }
        .filter { it.tripDistance > 0 }
    val km = refills.sumOf { it.tripDistance }

    val byMonth = mine.groupBy { YearMonth.from(it.transaction.timestamp.toLocalDate()) }
    val current = YearMonth.from(today)
    return HomeUiState.Ready(
        car = car,
        cars = cars.map { other ->
            CarOption(other, other.deadlines(expenses, today).firstOrNull { it.level <= ExpiryLevel.SOON })
        },
        months = (11 downTo 0).map { back ->
            val month = current.minusMonths(back.toLong())
            MonthCost(month, byMonth[month].orEmpty().sumOf { it.transaction.amount })
        },
        entryCount = byMonth[current].orEmpty().size,
        refillCount = refills.size,
        consumption = if (km > 0) refills.sumOf { it.litersAdded } / km * 100 else null,
        fuelPerKm = if (km > 0) refills.sumOf { it.amountPaid } / km else null,
        deadlines = car.deadlines(expenses, today),
        latest = mine.take(5),
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val carRepository: CarRepository,
    private val getAllTransactions: GetAllTransactionsUseCase,
    private val selectedCar: SelectedCarPreferences,
    private val addCarUseCase: AddCarUseCase,
    private val setPaperDate: SetPaperDateUseCase,
    private val permissionBannerPreferences: PermissionBannerPreferences,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val attempt = MutableStateFlow(0)

    val uiState: StateFlow<HomeUiState> = attempt
        .flatMapLatest {
            combine(carRepository.getAllCars(), selectedCar.carId, getAllTransactions()) { cars, id, entries ->
                homeState(cars, id, entries)
            }.catch { emit(HomeUiState.Error) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Loading)

    private val permissionsGranted = MutableStateFlow(allPermissionsGranted())

    val showPermissionBanner: StateFlow<Boolean> =
        combine(permissionsGranted, permissionBannerPreferences.isBannerDismissed) { granted, dismissed ->
            !granted && !dismissed
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _addCarFailed = MutableStateFlow(false)
    val addCarFailed: StateFlow<Boolean> = _addCarFailed.asStateFlow()

    fun retry() {
        attempt.value++
    }

    fun selectCar(carId: Long) {
        viewModelScope.launch { selectedCar.select(carId) }
    }

    fun refreshPermissions() {
        permissionsGranted.value = allPermissionsGranted()
    }

    fun dismissPermissionBanner() {
        viewModelScope.launch { permissionBannerPreferences.dismissBanner() }
    }

    fun renew(car: Car, paper: CarPaper, date: Long?, onDone: () -> Unit) {
        viewModelScope.launch {
            setPaperDate(car.id, paper, date)
            onDone()
        }
    }

    fun addCar(name: String, plate: String, odometer: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _addCarFailed.value = false
            when (val result = addCarUseCase(name, plate, odometer.parseLocalizedDouble() ?: 0.0)) {
                is Result.Success -> {
                    QuickAddWidgetReceiver.updateWidgets(context)
                    // The one just added is the one they want to see.
                    selectedCar.select(result.data)
                    onSuccess()
                }
                is Result.Error -> _addCarFailed.value = true
            }
        }
    }

    fun clearAddCarError() {
        _addCarFailed.value = false
    }

    private fun allPermissionsGranted(): Boolean = buildList {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        add(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
    }.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
}
