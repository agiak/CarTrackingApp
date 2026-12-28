package com.agcoding.cartrackingapp.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.data.preferences.SelectedCarPreferences
import com.agcoding.cartrackingapp.data.preferences.selectedCar
import com.agcoding.cartrackingapp.domain.model.deadlines
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import com.agcoding.cartrackingapp.domain.usecase.transaction.GetAllTransactionsUseCase
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionWithData
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * @property writeCarId the car a new entry goes to. Null while there is no car,
 *   and then there is nothing to navigate between either.
 * @property alerts what is overdue or close to it, over all the cars.
 */
data class NavState(val writeCarId: Long? = null, val alerts: Int = 0)

@HiltViewModel
class NavigationViewModel @Inject constructor(
    carRepository: CarRepository,
    getAllTransactions: GetAllTransactionsUseCase,
    selectedCar: SelectedCarPreferences,
) : ViewModel() {

    val state: StateFlow<NavState> =
        combine(carRepository.getAllCars(), selectedCar.carId, getAllTransactions()) { cars, id, entries ->
            val expenses = entries.filterIsInstance<TransactionWithData.ExpenseTransaction>().map { it.expense }
            NavState(
                writeCarId = cars.selectedCar(id)?.id,
                alerts = cars.sumOf { car -> car.deadlines(expenses).count { it.level.needsAttention } },
            )
        }
            .catch { emit(NavState()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NavState())
}
