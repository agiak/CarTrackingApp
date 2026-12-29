package com.agcoding.cartrackingapp.presentation.statistics

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.coerceAtLeast
import com.agcoding.cartrackingapp.domain.model.CostGroup
import com.agcoding.cartrackingapp.domain.model.toLocalDate
import com.agcoding.cartrackingapp.presentation.components.group
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionWithData
import java.time.YearMonth
import java.time.temporal.ChronoUnit

data class GroupTotal(val group: CostGroup, val amount: Double, val count: Int)

/** What a pile of entries adds up to. */
data class Totals(
    val cost: Double,
    val count: Int,
    /** All four groups, always in the same order. */
    val groups: List<GroupTotal>,
    val distance: Double,
    val liters: Double,
    val refills: Int,
    /** Null when no refill has a distance. Zero would read as "burns nothing". */
    val consumption: Double?,
    val costPerKm: Double?,
    val pricePerLiter: Double?,
    val servicePerYear: Double,
) {
    fun of(group: CostGroup): GroupTotal = groups.first { it.group == group }
}

fun List<TransactionWithData>.totals(): Totals {
    val byGroup = groupBy { it.group }
    val refills = filterIsInstance<TransactionWithData.RefillTransaction>().map { it.refill }
    // Litres without a distance would drag the average up, so they sit it out.
    val measured = refills.filter { it.tripDistance > 0 && it.litersAdded > 0 }
    val km = refills.sumOf { it.tripDistance }
    val liters = refills.sumOf { it.litersAdded }
    val cost = sumOf { it.transaction.amount }
    val service = byGroup[CostGroup.SERVICE].orEmpty().sumOf { it.transaction.amount }
    val days = if (isEmpty()) 0 else ChronoUnit.DAYS.between(
        minOf { it.transaction.timestamp }.toLocalDate(),
        maxOf { it.transaction.timestamp }.toLocalDate(),
    )
    return Totals(
        cost = cost,
        count = size,
        groups = CostGroup.entries.map { group ->
            val entries = byGroup[group].orEmpty()
            GroupTotal(group, entries.sumOf { it.transaction.amount }, entries.size)
        },
        distance = km,
        liters = liters,
        refills = refills.size,
        consumption = measured.takeIf { it.isNotEmpty() }
            ?.let { list -> list.sumOf { it.litersAdded } / list.sumOf { it.tripDistance } * 100 },
        costPerKm = if (km > 0) cost / km else null,
        pricePerLiter = if (liters > 0) refills.sumOf { it.amountPaid } / liters else null,
        // Under a year there is nothing to average over: one service in March
        // does not make twelve a year.
        servicePerYear = service / (days / 365.0).coerceAtLeast(1.0),
    )
}

data class MonthTotals(val month: YearMonth, val entries: List<TransactionWithData>) {
    val totals: Totals by lazy { entries.totals() }
}

/** The months that have entries, newest first. */
fun List<TransactionWithData>.byMonth(): List<MonthTotals> =
    groupBy { YearMonth.from(it.transaction.timestamp.toLocalDate()) }
        .map { (month, entries) -> MonthTotals(month, entries) }
        .sortedByDescending { it.month }

/**
 * Whole-number shares that add up to 100.
 *
 * Rounded one by one they come to 99 or 101, and someone always adds them up.
 */
fun shares(amounts: List<Double>): List<Int> {
    val total = amounts.sum()
    if (total <= 0) return amounts.map { 0 }
    val exact = amounts.map { it / total * 100 }
    val floors = exact.map { it.toInt() }.toMutableList()
    exact.indices.sortedByDescending { exact[it] - floors[it] }
        .take(100 - floors.sum())
        .forEach { floors[it]++ }
    return floors
}
