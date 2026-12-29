package com.agcoding.cartrackingapp.presentation.statistics

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.AppFilterChip
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.FactRow
import com.agcoding.cartrackingapp.presentation.components.HeaderIconButton
import com.agcoding.cartrackingapp.presentation.components.Kpi
import com.agcoding.cartrackingapp.presentation.components.KpiGrid
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.ScrollingChips
import com.agcoding.cartrackingapp.presentation.components.SectionCard
import com.agcoding.cartrackingapp.presentation.components.TransactionRow
import com.agcoding.cartrackingapp.presentation.components.asEntryDay
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.consumption
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.home.ListSkeleton
import com.agcoding.cartrackingapp.presentation.statistics.filter.FilterActions
import com.agcoding.cartrackingapp.presentation.statistics.filter.FilterSheetHost
import com.agcoding.cartrackingapp.presentation.statistics.filter.NothingInFilter
import com.agcoding.cartrackingapp.presentation.statistics.filter.PageFilter
import com.agcoding.cartrackingapp.presentation.statistics.filter.StatsScopeViewModel
import com.agcoding.cartrackingapp.presentation.statistics.filter.StatsState
import com.agcoding.cartrackingapp.presentation.statistics.filter.filterActions
import com.agcoding.cartrackingapp.presentation.statistics.filter.rememberFilterSheets
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionWithData
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.util.formatNumber
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.roundToInt

enum class MonthOrder(val labelRes: Int, val key: (MonthTotals) -> Double) {
    TIME(R.string.months_by_time, { it.month.year * 12.0 + it.month.monthValue }),
    COST(R.string.months_by_cost, { it.totals.cost }),
    DISTANCE(R.string.months_by_km, { it.totals.distance }),
    ENTRIES(R.string.months_by_count, { it.totals.count.toDouble() }),
}

/** Every month there is, in the order you like. */
@Composable
fun MonthsScreen(
    onBack: () -> Unit,
    onMonth: (YearMonth) -> Unit,
    viewModel: StatsScopeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    MonthsContent(state, remember(viewModel) { viewModel.filterActions() }, onBack, onMonth, viewModel::retry)
}

@Composable
fun MonthsContent(
    state: StatsState,
    filters: FilterActions = FilterActions(),
    onBack: () -> Unit = {},
    onMonth: (YearMonth) -> Unit = {},
    onRetry: () -> Unit = {},
) {
    val scope = (state as? StatsState.Ready)?.scope
    val sheets = rememberFilterSheets()
    var order by rememberSaveable { mutableStateOf(MonthOrder.TIME) }
    var ascending by rememberSaveable { mutableStateOf(false) }
    val months = remember(scope, order, ascending) {
        val all = scope?.entries.orEmpty().byMonth()
        if (ascending) all.sortedBy(order.key) else all.sortedByDescending(order.key)
    }
    Page(
        title = stringResource(R.string.months_title),
        onBack = onBack,
        pinned = scope?.let { { PageFilter(it, filters, sheets) } },
    ) {
        when {
            state is StatsState.Loading -> item { ListSkeleton() }
            scope == null -> item { StatsError(onRetry) }
            scope.entries.isEmpty() -> item { NothingInFilter(scope, filters.onReset) }
            else -> {
                item { MonthFigures(remember(scope) { scope.entries.totals() }) }
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 8.dp),
                    ) {
                        ScrollingChips(Modifier.weight(1f)) {
                            MonthOrder.entries.forEach {
                                AppFilterChip(stringResource(it.labelRes), it == order, { order = it })
                            }
                        }
                        HeaderIconButton(
                            if (ascending) AppIcons.ArrowUp else AppIcons.ArrowDown,
                            stringResource(
                                if (ascending) R.string.sort_order_ascending else R.string.sort_order_descending
                            ),
                            { ascending = !ascending },
                        )
                    }
                }
                item {
                    SectionCard {
                        val most = months.maxOf { it.totals.cost }
                        months.forEach { MonthRow(it, most, onMonth) }
                    }
                }
            }
        }
    }
    if (scope != null) FilterSheetHost(scope, filters, sheets)
}

/** One month: what it came to, against the one before, and what it is made of. */
@Composable
fun MonthDetailsScreen(
    month: YearMonth,
    onBack: () -> Unit,
    onEntry: (TransactionWithData) -> Unit,
    viewModel: StatsScopeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    MonthDetailsContent(
        month, state, remember(viewModel) { viewModel.filterActions() }, onBack, onEntry, viewModel::retry,
    )
}

@Composable
fun MonthDetailsContent(
    month: YearMonth,
    state: StatsState,
    filters: FilterActions = FilterActions(),
    onBack: () -> Unit = {},
    onEntry: (TransactionWithData) -> Unit = {},
    onRetry: () -> Unit = {},
) {
    val scope = (state as? StatsState.Ready)?.scope
    val sheets = rememberFilterSheets()
    // The month is the period here, so the shared one is left out of it.
    val months = remember(scope) { scope?.ofCars.orEmpty().byMonth().associateBy { it.month } }
    val entries = months[month]?.entries.orEmpty().sortedByDescending { it.transaction.timestamp }
    val before = months[month.minusMonths(1)]?.totals

    Page(
        title = month.label(),
        onBack = onBack,
        pinned = scope?.takeIf { it.cars.size > 1 }?.let { { PageFilter(it, filters, sheets, showPeriod = false) } },
    ) {
        when {
            state is StatsState.Loading -> item { ListSkeleton() }
            scope == null -> item { StatsError(onRetry) }
            entries.isEmpty() -> item {
                EmptyMessage(icon = AppIcons.CalendarBlank, title = stringResource(R.string.month_none))
            }
            else -> {
                val totals = entries.totals()
                item {
                    SectionCard {
                        FactRowLarge(
                            stringResource(R.string.month_total),
                            stringResource(R.string.currency_eur_format, totals.cost.formatNumber(2)),
                        )
                        totals.costPerKm?.let {
                            Text(
                                stringResource(R.string.stats_per_km, it.formatNumber(2)),
                                style = MaterialTheme.typography.bodySmall,
                                color = LocalAppColorScheme.current.contentSecondary,
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                        }
                    }
                }
                item { SplitCard(totals, stringResource(R.string.stats_where)) }
                if (before != null && before.cost > 0) item { AgainstLastMonth(totals.cost, before.cost) }
                item { MonthFigures(totals) }
                item { Largest(entries) }
                items(entries, key = { "${it.transaction.type}-${it.transaction.id}" }) { entry ->
                    TransactionRow(
                        entry,
                        showCar = scope.countedCars.size > 1,
                        horizontalPadding = 0.dp,
                        modifier = Modifier.clickable { onEntry(entry) },
                    )
                }
            }
        }
    }
    if (scope != null) FilterSheetHost(scope, filters, sheets)
}

@Composable
private fun FactRowLarge(label: String, value: String) {
    val scheme = LocalAppColorScheme.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 20.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = scheme.contentPrimary, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.headlineSmall, color = scheme.contentPrimary)
    }
}

@Composable
private fun AgainstLastMonth(now: Double, before: Double) {
    val scheme = LocalAppColorScheme.current
    val change = ((now - before) / before * 100).roundToInt()
    val euros = stringResource(R.string.currency_eur_format, before.formatNumber(2))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
    ) {
        Icon(
            when {
                change > 0 -> AppIcons.TrendUp
                change < 0 -> AppIcons.TrendDown
                else -> AppIcons.Minus
            },
            null,
            tint = scheme.contentSecondary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            when {
                change > 0 -> stringResource(R.string.month_more, change, euros)
                change < 0 -> stringResource(R.string.month_less, abs(change), euros)
                else -> stringResource(R.string.month_same)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.contentSecondary,
        )
    }
}

@Composable
private fun MonthFigures(totals: Totals) = KpiGrid(
    listOf(
        Kpi(stringResource(R.string.stats_distance), totals.distance.formatNumber(0), "km", icon = AppIcons.RoadHorizon),
        Kpi(stringResource(R.string.stats_consumption), totals.consumption?.formatNumber(1) ?: "–", "L/100", icon = AppIcons.Drop),
        Kpi(stringResource(R.string.month_liters), totals.liters.formatNumber(1), "L", icon = AppIcons.GasPump),
        Kpi(stringResource(R.string.month_price), totals.pricePerLiter?.formatNumber(3) ?: "–", "€", icon = AppIcons.CurrencyEur),
    )
)

@Composable
private fun Largest(entries: List<TransactionWithData>) {
    val refill = entries.filterIsInstance<TransactionWithData.RefillTransaction>().maxByOrNull { it.refill.amountPaid }
    val expense = entries.filterIsInstance<TransactionWithData.ExpenseTransaction>().maxByOrNull { it.expense.amount }
    if (entries.size < 2) return
    SectionCard {
        if (refill != null) {
            FactRow(
                stringResource(R.string.month_biggest_refill),
                stringResource(R.string.currency_eur_format, refill.refill.amountPaid.formatNumber(2)),
                note = "${refill.refill.title()}, ${refill.refill.timestamp.asEntryDay()}",
            )
        }
        if (expense != null) {
            FactRow(
                stringResource(R.string.month_biggest_expense),
                stringResource(R.string.currency_eur_format, expense.expense.amount.formatNumber(2)),
                note = "${expense.expense.category}, ${expense.expense.timestamp.asEntryDay()}",
            )
        }
    }
}
