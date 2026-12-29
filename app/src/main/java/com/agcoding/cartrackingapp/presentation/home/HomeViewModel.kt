package com.agcoding.cartrackingapp.presentation.home

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.size
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.get
import com.agcoding.cartrackingapp.data.preferences.DueNoticePreferences
import com.agcoding.cartrackingapp.data.preferences.OnboardingPreferences
import com.agcoding.cartrackingapp.data.preferences.PermissionBannerPreferences
import com.agcoding.cartrackingapp.data.preferences.SelectedCarPreferences
import com.agcoding.cartrackingapp.data.preferences.noticeKey
import com.agcoding.cartrackingapp.data.preferences.selectedCar
import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.domain.model.CarPaper
import com.agcoding.cartrackingapp.domain.model.Deadline
import com.agcoding.cartrackingapp.domain.model.ExpiryLevel
import com.agcoding.cartrackingapp.domain.model.deadlines
import com.agcoding.cartrackingapp.domain.model.toLocalDate
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import com.agcoding.cartrackingapp.domain.usecase.car.SetPaperDateUseCase
import com.agcoding.cartrackingapp.domain.usecase.transaction.GetAllTransactionsUseCase
import com.agcoding.cartrackingapp.presentation.onboarding.AppPermissions
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionWithData
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MonthCost(val month: YearMonth, val cost: Double, val entries: Int = 0)

/** Another car in the switcher, with the first thing it needs. */
data class CarOption(val car: Car, val next: Deadline?)

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data object NoCars : HomeUiState

    /** Still no car, but they asked to look around first. */
    data object LookingAround : HomeUiState
    data object Error : HomeUiState
    data class Ready(
        val car: Car,
        val cars: List<CarOption>,
        /** Twelve months ending with this one. */
        val months: List<MonthCost>,
        val refillCount: Int,
        val consumption: Double?,
        val fuelPerKm: Double?,
        val deadlines: List<Deadline>,
        val latest: List<TransactionWithData>,
        /** What is due and has not been cleared from the top of the screen. */
        val notice: List<Deadline>,
    ) : HomeUiState {
        val hasAnyDate: Boolean get() = deadlines.any { it.level != ExpiryLevel.NONE }
    }
}

/** Builds the page for one car. Pure, so the arithmetic can be tested. */
fun homeState(
    cars: List<Car>,
    selectedId: Long?,
    transactions: List<TransactionWithData>,
    today: LocalDate = LocalDate.now(),
    cleared: Set<String> = emptySet(),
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
    val deadlines = car.deadlines(expenses, today)
    return HomeUiState.Ready(
        car = car,
        cars = cars.map { other ->
            CarOption(other, other.deadlines(expenses, today).firstOrNull { it.level <= ExpiryLevel.SOON })
        },
        months = (11 downTo 0).map { back ->
            val month = current.minusMonths(back.toLong())
            val entries = byMonth[month].orEmpty()
            MonthCost(month, entries.sumOf { it.transaction.amount }, entries.size)
        },
        refillCount = refills.size,
        consumption = if (km > 0) refills.sumOf { it.litersAdded } / km * 100 else null,
        fuelPerKm = if (km > 0) refills.sumOf { it.amountPaid } / km else null,
        deadlines = deadlines,
        latest = mine.take(5),
        notice = deadlines.filter { it.level.needsAttention && it.noticeKey(car.id) !in cleared },
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val carRepository: CarRepository,
    private val getAllTransactions: GetAllTransactionsUseCase,
    private val selectedCar: SelectedCarPreferences,
    private val setPaperDate: SetPaperDateUseCase,
    private val permissionBannerPreferences: PermissionBannerPreferences,
    private val onboarding: OnboardingPreferences,
    private val dueNotice: DueNoticePreferences,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val attempt = MutableStateFlow(0)

    val uiState: StateFlow<HomeUiState> = attempt
        .flatMapLatest {
            combine(
                carRepository.getAllCars(), selectedCar.carId, getAllTransactions(), onboarding.isFirstCarSkipped,
                dueNotice.cleared,
            ) { cars, id, entries, skipped, cleared ->
                val state = homeState(cars, id, entries, cleared = cleared)
                if (state == HomeUiState.NoCars && skipped) HomeUiState.LookingAround else state
            }.catch { emit(HomeUiState.Error) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Loading)

    private val permissionsGranted = MutableStateFlow(allPermissionsGranted())

    val showPermissionBanner: StateFlow<Boolean> =
        combine(permissionsGranted, permissionBannerPreferences.isBannerDismissed) { granted, dismissed ->
            !granted && !dismissed
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun retry() {
        attempt.value++
    }

    fun selectCar(carId: Long) {
        viewModelScope.launch { selectedCar.select(carId) }
    }

    fun skipFirstCar() {
        viewModelScope.launch { onboarding.skipFirstCar() }
    }

    fun clearNotice() {
        val ready = uiState.value as? HomeUiState.Ready ?: return
        val due = ready.deadlines.filter { it.level.needsAttention }
        viewModelScope.launch { dueNotice.clear(ready.car.id, due) }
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

    private fun allPermissionsGranted(): Boolean = AppPermissions.onThisPhone.all { item ->
        item.all.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
    }
}
