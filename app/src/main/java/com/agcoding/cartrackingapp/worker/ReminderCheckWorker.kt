package com.agcoding.cartrackingapp.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import com.agcoding.cartrackingapp.data.preferences.SentReminderPreferences
import com.agcoding.cartrackingapp.data.preferences.SettingsPreferences
import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.domain.model.Deadline
import com.agcoding.cartrackingapp.domain.model.deadlines
import com.agcoding.cartrackingapp.domain.model.isLastStep
import com.agcoding.cartrackingapp.domain.model.reminderStep
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import com.agcoding.cartrackingapp.domain.repository.ExpenseRepository
import com.agcoding.cartrackingapp.presentation.papers.sentence
import com.agcoding.cartrackingapp.util.NotificationHelper
import kotlinx.coroutines.flow.first
import timber.log.Timber

/**
 * Looks once a day for what is about to run out, papers and reminders alike,
 * and says so 30, 7 and 1 day before, on the day, and once after it.
 *
 * What is due is decided by [deadlines], the same as on the home screen.
 */
@HiltWorker
class ReminderCheckWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val expenseRepository: ExpenseRepository,
    private val carRepository: CarRepository,
    private val notificationHelper: NotificationHelper,
    private val settingsPreferences: SettingsPreferences,
    private val sentReminders: SentReminderPreferences,
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val WORK_NAME = "reminder_check_worker"
    }

    override suspend fun doWork(): Result = try {
        // Nothing is marked as sent while they are off, so turning them back
        // on picks up from where things stand then.
        val wanted = settingsPreferences.settingsFlow.first().notificationsEnabled
        if (wanted && notificationHelper.areNotificationsEnabled()) check()
        Result.success()
    } catch (e: Exception) {
        Timber.e(e, "Reminder check failed")
        Result.retry()
    }

    private suspend fun check() {
        val cars = carRepository.getAllCars().first()
        val expenses = expenseRepository.getAllExpenses().first()
        val before = sentReminders.sent()
        val current = mutableSetOf<String>()

        cars.forEach { car ->
            car.deadlines(expenses).forEach { deadline ->
                val step = deadline.reminderStep() ?: return@forEach
                val what = deadline.paper?.name ?: "expense${deadline.reminder?.id}"
                val key = "${car.id}:$what:$step"
                current += key
                if (key !in before) notify(car, deadline)
            }
        }
        sentReminders.keep(current)
    }

    private suspend fun notify(car: Car, deadline: Deadline) {
        val message = deadline.sentence(applicationContext.resources)
        val expense = deadline.reminder
        if (expense == null) {
            val paper = deadline.paper ?: return
            notificationHelper.showPaperNotification(car.id, paper.ordinal, car.name, message)
            return
        }
        // The flag travels with the account: another phone has said the last of it.
        if (expense.preExpiryNotificationSent) return
        notificationHelper.showPreExpiryNotification(expense.id, car.name, message)
        if (deadline.isLastStep) {
            expenseRepository.updateExpense(expense.copy(preExpiryNotificationSent = true))
        }
    }
}
