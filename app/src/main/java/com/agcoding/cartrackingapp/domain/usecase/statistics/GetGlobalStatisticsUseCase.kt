package com.agcoding.cartrackingapp.domain.usecase.statistics

import com.agcoding.cartrackingapp.domain.model.CarStatistics
import com.agcoding.cartrackingapp.domain.model.DateFilter
import com.agcoding.cartrackingapp.domain.model.ExpenseCategories
import com.agcoding.cartrackingapp.domain.model.GlobalStatistics
import com.agcoding.cartrackingapp.domain.model.MonthlyTrend
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import com.agcoding.cartrackingapp.domain.repository.RefillRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

class GetGlobalStatisticsUseCase @Inject constructor(
    private val carRepository: CarRepository,
    private val refillRepository: RefillRepository,
    private val expenseRepository: com.agcoding.cartrackingapp.domain.repository.ExpenseRepository,
    private val tripRepository: com.agcoding.cartrackingapp.domain.repository.TripRepository
) {
    /**
     * @param carIds the cars to count, or empty for all of them. Empty rather
     *   than null because "no cars selected" is not a state the filter can be
     *   left in — the sheet refuses to apply it — so an empty set can only
     *   mean "not filtered".
     * @param dateFilter which years and months to count; the app's one date
     *   filter, the same value the Transactions screen and Car details pass
     *   around. An inactive filter matches everything.
     */
    operator fun invoke(
        carIds: Set<Long> = emptySet(),
        dateFilter: DateFilter = DateFilter(),
    ): Flow<GlobalStatistics> {
        return combine(
            carRepository.getAllCars(),
            refillRepository.getAllRefills(),
            expenseRepository.getAllExpenses(),
            tripRepository.getAllTrips()
        ) { allCars, allRefills, allExpenses, everyTrip ->
            val filteringCars = carIds.isNotEmpty()
            val cars = if (filteringCars) allCars.filter { it.id in carIds } else allCars
            // Unfiltered means "do not touch the rows", not "keep the rows
            // whose car still exists". A refill left behind by a deleted car
            // counted towards the totals before this filter existed, and
            // adding a filter should not quietly change what the screen says
            // when nothing is filtered.
            fun countsCar(carId: Long) = !filteringCars || carId in carIds
            val refills = allRefills.filter { countsCar(it.carId) && dateFilter.matches(it.timestamp) }
            val expenses = allExpenses.filter { countsCar(it.carId) && dateFilter.matches(it.timestamp) }
            // A trip is dated by when it was made, not by the refills hanging
            // off it: a trip that started inside the window belongs to it even
            // if its last fill-up happened after.
            val allTrips = everyTrip.filter { countsCar(it.carId) && dateFilter.matches(it.createdAt) }

            val refillsCost = refills.sumOf { it.amountPaid }
            val expensesCost = expenses.sumOf { it.amount }
            val totalCost = refillsCost + expensesCost

            val totalDistance = refills.sumOf { it.tripDistance }
            val totalLiters = refills.sumOf { it.litersAdded }
            val averageConsumption = if (totalDistance > 0) {
                (totalLiters / totalDistance) * 100.0
            } else 0.0
            val averagePricePerLiter = if (totalLiters > 0) {
                refillsCost / totalLiters
            } else 0.0

            // Calculate trip statistics
            val totalTrips = allTrips.size
            val tripRefillCount = allTrips.sumOf { it.refills.size }
            val tripDistance = allTrips.sumOf { trip ->
                trip.refills.sumOf { it.tripDistance }
            }
            val tripLiters = allTrips.sumOf { trip ->
                trip.refills.sumOf { it.litersAdded }
            }
            val tripAverageConsumption = if (tripDistance > 0) {
                (tripLiters / tripDistance) * 100.0
            } else 0.0

            // Expense breakdown by category. The split is derived from the
            // stored category name on every read rather than persisted, so it
            // applies to expenses that were saved long before this code.
            val (serviceExpenses, otherExpenses) = expenses.partition {
                ExpenseCategories.isServiceCategory(it.category)
            }
            val serviceExpensesCost = serviceExpenses.sumOf { it.amount }
            val otherExpensesCost = otherExpenses.sumOf { it.amount }
            val costPerKm = if (totalDistance > 0) totalCost / totalDistance else 0.0

            // Calculate monthly trends
            val monthlyTrends = calculateMonthlyTrends(refills, expenses)

            // Calculate per-car statistics
            val perCarStatistics = cars.map { car ->
                val carRefills = refills.filter { it.carId == car.id }
                val carExpenses = expenses.filter { it.carId == car.id }
                val (carServiceExpenses, carOtherExpenses) = carExpenses.partition {
                    ExpenseCategories.isServiceCategory(it.category)
                }
                val carTotalCost = carRefills.sumOf { it.amountPaid } + carExpenses.sumOf { it.amount }
                val carTotalDistance = carRefills.sumOf { it.tripDistance }

                val carLiters = carRefills.sumOf { it.litersAdded }

                CarStatistics(
                    car = car,
                    // Derived here rather than read off the car. Car.averageConsumption
                    // is a lifetime figure kept on the row, so with a period
                    // selected it would be the one number on the screen that
                    // ignored the filter.
                    averageConsumption = if (carTotalDistance > 0) {
                        (carLiters / carTotalDistance) * 100.0
                    } else 0.0,
                    totalCost = carTotalCost,
                    totalDistance = carTotalDistance,
                    totalRefills = carRefills.size,
                    averagePricePerLiter = if (carRefills.sumOf { it.litersAdded } > 0) {
                        carRefills.sumOf { it.amountPaid } / carRefills.sumOf { it.litersAdded }
                    } else 0.0,
                    totalLiters = carRefills.sumOf { it.litersAdded },
                    recentRefills = carRefills.sortedByDescending { it.timestamp }.take(5),
                    recentExpenses = carExpenses.sortedByDescending { it.timestamp }.take(5),
                    totalExpensesCost = carExpenses.sumOf { it.amount },
                    serviceExpensesCost = carServiceExpenses.sumOf { it.amount },
                    otherExpensesCost = carOtherExpenses.sumOf { it.amount },
                    serviceExpenseCount = carServiceExpenses.size,
                    otherExpenseCount = carOtherExpenses.size,
                    costPerKilometer = if (carTotalDistance > 0) carTotalCost / carTotalDistance else 0.0
                )
            }.sortedBy { it.car.name }

            // Both come from the filtered per-car figures rather than the
            // lifetime totals on the car rows, so that "most efficient" means
            // most efficient over the period on screen. A car with no distance
            // in the window has no consumption to compare, so it is not in the
            // running rather than being ranked as a perfect 0 l/100km.
            val mostEfficientCar = perCarStatistics
                .filter { it.totalDistance > 0 }
                .minByOrNull { it.averageConsumption }
                ?.car
            val mostExpensiveCar = perCarStatistics.maxByOrNull { it.totalCost }?.car

            GlobalStatistics(
                totalCars = cars.size,
                totalRefills = refills.size,
                totalCost = totalCost,
                totalDistance = totalDistance,
                totalLiters = totalLiters,
                averageConsumption = averageConsumption,
                averagePricePerLiter = averagePricePerLiter,
                mostEfficientCar = mostEfficientCar,
                mostExpensiveCar = mostExpensiveCar,
                monthlyTrends = monthlyTrends,
                perCarStatistics = perCarStatistics,
                totalServiceExpenses = serviceExpensesCost,
                totalOtherExpenses = otherExpensesCost,
                totalExpensesCost = expensesCost,
                serviceExpenseCount = serviceExpenses.size,
                otherExpenseCount = otherExpenses.size,
                totalExpenseCount = expenses.size,
                costPerKilometer = costPerKm,
                totalTrips = totalTrips,
                tripDistance = tripDistance,
                tripAverageConsumption = tripAverageConsumption,
                tripRefillCount = tripRefillCount
            )
        }
    }

    private fun calculateMonthlyTrends(
        refills: List<com.agcoding.cartrackingapp.domain.model.FuelRefill>,
        expenses: List<com.agcoding.cartrackingapp.domain.model.Expense>
    ): List<MonthlyTrend> {
        val calendar = Calendar.getInstance()
        val monthFormat = SimpleDateFormat("MMM", Locale.getDefault())

        // Group refills by month
        val refillsByMonth = refills.groupBy { refill ->
            calendar.timeInMillis = refill.timestamp
            calendar.get(Calendar.YEAR) to calendar.get(Calendar.MONTH)
        }

        // Group expenses by month
        val expensesByMonth = expenses.groupBy { expense ->
            calendar.timeInMillis = expense.timestamp
            calendar.get(Calendar.YEAR) to calendar.get(Calendar.MONTH)
        }

        // Get all unique months from both refills and expenses
        val allMonths = (refillsByMonth.keys + expensesByMonth.keys).distinct()

        return allMonths.map { yearMonth ->
            val (year, month) = yearMonth
            calendar.set(year, month, 1)
            val monthName = monthFormat.format(calendar.time)

            val monthRefills = refillsByMonth[yearMonth] ?: emptyList()
            val monthExpenses = expensesByMonth[yearMonth] ?: emptyList()

            val refillCost = monthRefills.sumOf { it.amountPaid }
            val totalLiters = monthRefills.sumOf { it.litersAdded }
            val totalDistance = monthRefills.sumOf { it.tripDistance }
            val averageConsumption = if (totalDistance > 0) {
                (totalLiters / totalDistance) * 100.0
            } else 0.0

            val expenseCost = monthExpenses.sumOf { it.amount }

            MonthlyTrend(
                month = month,
                year = year,
                monthName = monthName,
                totalCost = refillCost,
                totalLiters = totalLiters,
                totalDistance = totalDistance,
                averageConsumption = averageConsumption,
                refillCount = monthRefills.size,
                expenseCount = monthExpenses.size,
                expenseCost = expenseCost,
                totalCombinedCost = refillCost + expenseCost
            )
        }
            .sortedByDescending { it.year * 100 + it.month }
    }
}
