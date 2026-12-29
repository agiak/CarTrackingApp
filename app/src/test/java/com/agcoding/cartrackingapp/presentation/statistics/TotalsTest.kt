package com.agcoding.cartrackingapp.presentation.statistics

import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.domain.model.CostGroup
import com.agcoding.cartrackingapp.domain.model.DateFilter
import com.agcoding.cartrackingapp.domain.model.Expense
import com.agcoding.cartrackingapp.domain.model.FuelRefill
import com.agcoding.cartrackingapp.presentation.statistics.filter.StatsFilter
import com.agcoding.cartrackingapp.presentation.statistics.filter.StatsScope
import com.agcoding.cartrackingapp.presentation.statistics.filter.cleaned
import com.agcoding.cartrackingapp.presentation.transactions.model.Transaction
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionType
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionWithData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class TotalsTest {

    private fun day(date: String) =
        LocalDate.parse(date).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun refill(date: String, euros: Double, liters: Double, km: Double, car: Long = 1): TransactionWithData {
        val refill = FuelRefill(
            id = 1, carId = car, amountPaid = euros, litersAdded = liters, tripDistance = km,
            odometerReading = 0.0, fuelConsumption = 0.0, pricePerLiter = 0.0, timestamp = day(date),
        )
        return TransactionWithData.RefillTransaction(
            Transaction(1, car, "", TransactionType.REFILL, euros, day(date)), refill, "",
        )
    }

    private fun expense(date: String, category: String, euros: Double, car: Long = 1): TransactionWithData =
        TransactionWithData.ExpenseTransaction(
            Transaction(1, car, "", TransactionType.EXPENSE, euros, day(date)),
            Expense(id = 1, carId = car, category = category, amount = euros, timestamp = day(date)),
            "",
        )

    private fun car(id: Long) = Car(
        id = id, name = "Car $id", licensePlate = "", currentOdometer = 0.0, initialOdometer = 0.0,
    )

    @Test
    fun `adds up by group`() {
        val totals = listOf(
            refill("2026-12-01", 60.0, 35.0, 500.0),
            expense("2026-12-02", "Αλλαγή λαδιών", 95.0),
            expense("2026-12-03", "Ασφάλεια", 200.0),
            expense("2026-12-04", "Πλύσιμο", 12.0),
        ).totals()

        assertEquals(367.0, totals.cost, 0.001)
        assertEquals(listOf(60.0, 95.0, 200.0, 12.0), totals.groups.map { it.amount })
        assertEquals(1, totals.of(CostGroup.PAPERS).count)
        assertEquals(0.734, totals.costPerKm!!, 0.001)
    }

    @Test
    fun `a refill without a distance does not skew the consumption`() {
        val totals = listOf(
            refill("2026-11-01", 60.0, 35.0, 500.0),
            refill("2026-12-01", 60.0, 40.0, 0.0),
        ).totals()

        assertEquals(7.0, totals.consumption!!, 0.001)
        assertEquals(75.0, totals.liters, 0.001)
    }

    @Test
    fun `nothing measured means no figure, not zero`() {
        assertNull(listOf(expense("2026-12-02", "Πλύσιμο", 12.0)).totals().consumption)
        assertNull(emptyList<TransactionWithData>().totals().costPerKm)
    }

    @Test
    fun `service per year does not extrapolate a short period`() {
        assertEquals(95.0, listOf(expense("2026-12-02", "Αλλαγή λαδιών", 95.0)).totals().servicePerYear, 0.001)
    }

    @Test
    fun `shares always add up to a hundred`() {
        assertEquals(100, shares(listOf(1.0, 1.0, 1.0)).sum())
        assertEquals(listOf(34, 33, 33), shares(listOf(1.0, 1.0, 1.0)))
        assertEquals(listOf(0, 0), shares(listOf(0.0, 0.0)))
    }

    @Test
    fun `months come newest first`() {
        val months = listOf(
            refill("2025-12-01", 1.0, 1.0, 1.0),
            refill("2026-02-01", 1.0, 1.0, 1.0),
            refill("2026-02-09", 1.0, 1.0, 1.0),
        ).byMonth()
        assertEquals(listOf(YearMonth.of(2026, 2), YearMonth.of(2025, 12)), months.map { it.month })
        assertEquals(2, months.first().entries.size)
    }

    @Test
    fun `scope counts only the chosen cars and period`() {
        val scope = StatsScope(
            filter = StatsFilter(setOf(1), DateFilter.of(2026)),
            cars = listOf(car(1), car(2)),
            everything = listOf(
                refill("2026-05-01", 10.0, 1.0, 1.0, car = 1),
                refill("2025-05-01", 20.0, 1.0, 1.0, car = 1),
                refill("2026-05-01", 40.0, 1.0, 1.0, car = 2),
            ),
        )
        assertEquals(10.0, scope.entries.totals().cost, 0.001)
        assertEquals(2, scope.ofCars.size)
        assertEquals(listOf(2026, 2025), scope.years)
    }

    @Test
    fun `a deleted car or all of them is no choice`() {
        val cars = listOf(car(1), car(2))
        assertEquals(emptySet<Long>(), StatsFilter(setOf(9)).cleaned(cars).carIds)
        assertEquals(emptySet<Long>(), StatsFilter(setOf(1, 2)).cleaned(cars).carIds)
        assertEquals(setOf(2L), StatsFilter(setOf(2, 9)).cleaned(cars).carIds)
    }

    @Test
    fun `what a screen was opened for is not a filter to reset`() {
        val opened = StatsFilter.Opened(setOf(1), DateFilter.of(2026))
        val filter = StatsFilter(setOf(1), DateFilter.of(2026), opened)
        assertEquals(false, filter.isActive)
        assertEquals(true, filter.copy(period = DateFilter.None).isActive)
        assertEquals(true, StatsFilter(setOf(1)).isActive)
    }
}
