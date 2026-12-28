package com.agcoding.cartrackingapp.presentation.statistics.trend

import androidx.annotation.StringRes
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.DateFilter
import com.agcoding.cartrackingapp.presentation.statistics.Totals
import com.agcoding.cartrackingapp.presentation.statistics.byMonth
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionWithData
import java.time.YearMonth

/** What a trend screen can follow, one figure per month. */
enum class TrendMetric(
    @StringRes val titleRes: Int,
    @StringRes val chartRes: Int,
    val value: (Totals) -> Double?,
) {
    CONSUMPTION(R.string.stats_consumption, R.string.trend_consumption, { it.consumption }),
    DISTANCE(R.string.stats_distance, R.string.trend_distance, { it.distance }),
    COST(R.string.stats_cost, R.string.trend_cost, { it.cost }),
    REFILLS(R.string.stats_refills, R.string.trend_refills, { it.refills.toDouble() }),
}

/** [value] is null when the month has nothing to measure, not when it is zero. */
data class TrendPoint(val month: YearMonth, val value: Double?)

/**
 * One point per month from the first entry to the last.
 *
 * Months without entries stay in, so the gaps between bars mean time. Months
 * the filter leaves out do not: picking two summers draws two summers side by
 * side, not the winter between them.
 */
fun List<TransactionWithData>.trend(metric: TrendMetric, period: DateFilter): List<TrendPoint> {
    val months = byMonth().associateBy { it.month }
    val first = months.keys.minOrNull() ?: return emptyList()
    val last = months.keys.max()
    val empty = if (metric == TrendMetric.CONSUMPTION) null else 0.0
    return generateSequence(first) { it.plusMonths(1) }
        .takeWhile { it <= last }
        .filter { period.matchesYearMonth(it.year, it.monthValue) }
        .map { month -> TrendPoint(month, months[month]?.totals?.let(metric.value) ?: empty) }
        .toList()
}
