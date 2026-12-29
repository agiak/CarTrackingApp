package com.agcoding.cartrackingapp.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.data.preferences.DueNoticePreferences
import com.agcoding.cartrackingapp.data.preferences.OnboardingPreferences
import com.agcoding.cartrackingapp.data.preferences.SelectedCarPreferences
import com.agcoding.cartrackingapp.data.preferences.noticeKey
import com.agcoding.cartrackingapp.data.preferences.selectedCar
import com.agcoding.cartrackingapp.domain.model.deadlines
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import com.agcoding.cartrackingapp.domain.usecase.transaction.GetAllTransactionsUseCase
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionWithData
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * @property writeCarId the car a new entry goes to. Null while there is no car,
 *   and then there is nothing to navigate between either, unless
 *   [lookingAround]: they skipped the first car to see the app without one.
 * @property alerts what is overdue or close to it, for the car on the home screen.
 */
data class NavState(val writeCarId: Long? = null, val alerts: Int = 0, val lookingAround: Boolean = false)

@HiltViewModel
class NavigationViewModel @Inject constructor(
    carRepository: CarRepository,
    getAllTransactions: GetAllTransactionsUseCase,
    selectedCar: SelectedCarPreferences,
    onboarding: OnboardingPreferences,
    dueNotice: DueNoticePreferences,
) : ViewModel() {

    val state: StateFlow<NavState> =
        combine(
            carRepository.getAllCars(), selectedCar.carId, getAllTransactions(), onboarding.isFirstCarSkipped,
            dueNotice.cleared,
        ) { cars, id, entries, skipped, cleared ->
            val expenses = entries.filterIsInstance<TransactionWithData.ExpenseTransaction>().map { it.expense }
            val car = cars.selectedCar(id)
            NavState(
                writeCarId = car?.id,
                alerts = car?.deadlines(expenses)
                    ?.count { it.level.needsAttention && it.noticeKey(car.id) !in cleared } ?: 0,
                lookingAround = cars.isEmpty() && skipped,
            )
        }
            .catch { emit(NavState()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NavState())
}
