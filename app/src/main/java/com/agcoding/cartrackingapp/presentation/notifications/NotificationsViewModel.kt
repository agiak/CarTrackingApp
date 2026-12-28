package com.agcoding.cartrackingapp.presentation.notifications

import com.agcoding.cartrackingapp.domain.model.deadlines
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.data.preferences.SettingsPreferences
import com.agcoding.cartrackingapp.domain.model.CarPaper
import com.agcoding.cartrackingapp.domain.model.Deadline
import com.agcoding.cartrackingapp.domain.model.Expense
import com.agcoding.cartrackingapp.domain.model.ExpiryLevel
import com.agcoding.cartrackingapp.domain.model.NotificationHistoryItem
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import com.agcoding.cartrackingapp.domain.repository.ExpenseRepository
import com.agcoding.cartrackingapp.domain.repository.NotificationHistoryRepository
import com.agcoding.cartrackingapp.domain.usecase.car.SetPaperDateUseCase
import com.agcoding.cartrackingapp.presentation.papers.name
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What is coming for one car. The name is there only when there are several. */
data class CarAlerts(val carId: Long, val carName: String, val deadlines: List<Deadline>)

data class NotificationsUiState(
    val loading: Boolean = true,
    val remindersOn: Boolean = true,
    val upcoming: List<CarAlerts> = emptyList(),
    /** Reminders switched off one by one, kept here so they can be put back. */
    val stopped: List<Expense> = emptyList(),
    val received: List<NotificationHistoryItem> = emptyList(),
)

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    carRepository: CarRepository,
    private val expenseRepository: ExpenseRepository,
    history: NotificationHistoryRepository,
    private val settings: SettingsPreferences,
    private val setPaperDate: SetPaperDateUseCase,
) : ViewModel() {

    val uiState = combine(
        carRepository.getAllCars(),
        expenseRepository.getAllExpenses(),
        history.getRecentNotifications(RECENT_LIMIT),
        settings.settingsFlow,
    ) { cars, expenses, received, app ->
        NotificationsUiState(
            loading = false,
            remindersOn = app.notificationsEnabled,
            upcoming = cars
                .map { car ->
                    CarAlerts(car.id, car.name, car.deadlines(expenses).filter { it.level != ExpiryLevel.NONE })
                }
                .filter { it.deadlines.isNotEmpty() },
            stopped = expenses.filter {
                (it.reminderDate != null || it.reminderMileage != null) &&
                    !it.reminderEnabled && !it.reminderDismissed && cars.any { car -> car.id == it.carId }
            },
            received = received,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationsUiState())

    fun setReminders(on: Boolean) {
        viewModelScope.launch { settings.updateNotificationsEnabled(on) }
    }

    fun setEnabled(expense: Expense, on: Boolean) {
        viewModelScope.launch { expenseRepository.updateExpense(expense.copy(reminderEnabled = on)) }
    }

    fun dismiss(expense: Expense) {
        viewModelScope.launch { expenseRepository.updateExpense(expense.copy(reminderDismissed = true)) }
    }

    fun renew(carId: Long, paper: CarPaper, date: Long?) {
        viewModelScope.launch { setPaperDate(carId, paper, date) }
    }

    private companion object {
        /** Enough to answer "what was that?"; the rest is one tap away. */
        const val RECENT_LIMIT = 5
    }
}
