package com.agcoding.cartrackingapp.presentation.editreminder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.domain.model.toLocalDate
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import com.agcoding.cartrackingapp.domain.repository.ExpenseRepository
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.util.parseLocalizedInt
import com.agcoding.cartrackingapp.util.sanitizeIntInput
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

data class EditReminderState(
    val loading: Boolean = true,
    /** The entry was deleted while its notification was still on the phone. */
    val missing: Boolean = false,
    /** What it is about, and for which car. */
    val subject: String? = null,
    val odometer: Int = 0,
    val date: Long? = null,
    /** Kilometres from now, as typed. */
    val km: String = "",
    val dirty: Boolean = false,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val failed: Boolean = false,
) {
    val target: Int? get() = km.parseLocalizedInt()?.takeIf { it > 0 }?.let { odometer + it }
    val isEmpty: Boolean get() = date == null && target == null
    val isPast: Boolean get() = date?.toLocalDate()?.isBefore(LocalDate.now()) == true
    val canSave: Boolean get() = !loading && dirty && !saving && !saved
}

@HiltViewModel
class EditReminderViewModel @Inject constructor(
    private val expenseRepository: ExpenseRepository,
    private val carRepository: CarRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(EditReminderState())
    val state: StateFlow<EditReminderState> = _state.asStateFlow()

    private var expenseId = 0L

    fun load(id: Long) {
        // Once: a rotation comes back here and must not undo what was typed.
        if (expenseId == id) return
        expenseId = id
        viewModelScope.launch {
            val expense = expenseRepository.getExpenseById(id).first()
            if (expense == null) {
                _state.value = EditReminderState(loading = false, missing = true)
                return@launch
            }
            val car = carRepository.getCarById(expense.carId).first()
            val odometer = car?.currentOdometer?.toInt() ?: 0
            _state.value = EditReminderState(
                loading = false,
                subject = listOfNotNull(expense.category, car?.name).joinToString(" · "),
                odometer = odometer,
                date = expense.reminderDate,
                // Already past the target leaves the field empty: a new one is
                // what they came to write.
                km = expense.reminderMileage?.minus(odometer)?.takeIf { it > 0 }?.toString().orEmpty(),
            )
        }
    }

    fun setDate(date: Long?) = _state.update { it.copy(date = date, dirty = true, failed = false) }

    fun setKm(value: String) =
        _state.update { it.copy(km = sanitizeIntInput(value), dirty = true, failed = false) }

    fun save() {
        val now = _state.value
        if (!now.canSave) return
        _state.update { it.copy(saving = true, failed = false) }
        viewModelScope.launch {
            try {
                val expense = checkNotNull(expenseRepository.getExpenseById(expenseId).first())
                expenseRepository.updateExpense(
                    expense.copy(
                        reminderDate = now.date,
                        reminderMileage = now.target,
                        // Setting it again is asking for it again, also after
                        // it was said once, stopped or marked as done.
                        reminderEnabled = true,
                        preExpiryNotificationSent = false,
                        reminderDismissed = false,
                    )
                )
                _state.update { it.copy(saving = false, saved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Reminder not saved")
                _state.update { it.copy(saving = false, failed = true) }
            }
        }
    }
}
