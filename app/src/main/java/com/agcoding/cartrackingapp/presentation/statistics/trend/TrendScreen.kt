package com.agcoding.cartrackingapp.presentation.statistics.trend

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.AppTextButton
import com.agcoding.cartrackingapp.presentation.components.FactRow
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.SectionCard
import com.agcoding.cartrackingapp.presentation.components.TransactionRow
import com.agcoding.cartrackingapp.presentation.home.ListSkeleton
import com.agcoding.cartrackingapp.presentation.statistics.SplitCard
import com.agcoding.cartrackingapp.presentation.statistics.StatsError
import com.agcoding.cartrackingapp.presentation.statistics.filter.FilterActions
import com.agcoding.cartrackingapp.presentation.statistics.filter.FilterSheetHost
import com.agcoding.cartrackingapp.presentation.statistics.filter.NothingInFilter
import com.agcoding.cartrackingapp.presentation.statistics.filter.PageFilter
import com.agcoding.cartrackingapp.presentation.statistics.filter.StatsScopeViewModel
import com.agcoding.cartrackingapp.presentation.statistics.filter.StatsState
import com.agcoding.cartrackingapp.presentation.statistics.filter.filterActions
import com.agcoding.cartrackingapp.presentation.statistics.filter.rememberFilterSheets
import com.agcoding.cartrackingapp.presentation.statistics.totals
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionWithData
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.util.formatNumber

/** One figure followed through the months. Four screens' worth, one layout. */
@Composable
fun TrendScreen(
    metric: TrendMetric,
    onBack: () -> Unit,
    onEntry: (TransactionWithData) -> Unit,
    viewModel: StatsScopeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TrendContent(
        metric = metric,
        state = state,
        filters = remember(viewModel) { viewModel.filterActions() },
        onBack = onBack,
        onEntry = onEntry,
        onRetry = viewModel::retry,
    )
}

@Composable
private fun TrendMetric.format(value: Double): String = when (this) {
    TrendMetric.CONSUMPTION -> "${value.formatNumber(1)} L/100"
    TrendMetric.DISTANCE -> stringResource(R.string.kilometers_format, value.formatNumber(0))
    TrendMetric.COST -> stringResource(R.string.currency_eur_format, value.formatNumber(2))
    TrendMetric.REFILLS -> pluralStringResource(R.plurals.refills_count, value.toInt(), value.toInt())
}

@Composable
fun TrendContent(
    metric: TrendMetric,
    state: StatsState,
    filters: FilterActions = FilterActions(),
    onBack: () -> Unit = {},
    onEntry: (TransactionWithData) -> Unit = {},
    onRetry: () -> Unit = {},
    startWithTable: Boolean = false,
) {
    val scope = (state as? StatsState.Ready)?.scope
    val sheets = rememberFilterSheets()
    val points = remember(scope, metric) { scope?.entries?.trend(metric, scope.filter.period).orEmpty() }
    // The latest month that has something to say, until another is tapped.
    var selected by remember(points) { mutableIntStateOf(points.indexOfLast { (it.value ?: 0.0) > 0 }) }
    var table by rememberSaveable { mutableStateOf(startWithTable) }

    Page(
        title = stringResource(metric.titleRes),
        onBack = onBack,
        pinned = scope?.let { { PageFilter(it, filters, sheets) } },
    ) {
        when {
            state is StatsState.Loading -> item { ListSkeleton() }
            scope == null -> item { StatsError(onRetry) }
            scope.entries.isEmpty() -> item { NothingInFilter(scope, filters.onReset) }
            selected < 0 -> item {
                EmptyMessage(
                    icon = AppIcons.ChartLine,
                    title = stringResource(R.string.trend_none_title),
                    body = stringResource(R.string.trend_none_body),
                )
            }
            else -> {
                item(key = "chart") {
                    ChartCard(metric, points, selected, { selected = it }, table) { table = !table }
                }
                item(key = "facts") { Facts(metric, points, scope.entries) }
                if (metric == TrendMetric.COST) {
                    item(key = "split") {
                        SplitCard(remember(scope) { scope.entries.totals() }, stringResource(R.string.stats_where))
                    }
                }
                val source = if (metric == TrendMetric.COST) scope.entries else
                    scope.entries.filter { it is TransactionWithData.RefillTransaction }
                item(key = "entries") {
                    Text(
                        stringResource(R.string.trend_entries),
                        style = MaterialTheme.typography.labelLarge,
                        color = LocalAppColorScheme.current.contentSecondary,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
                items(source, key = { "${it.transaction.type}-${it.transaction.id}" }) { entry ->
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
private fun ChartCard(
    metric: TrendMetric,
    points: List<TrendPoint>,
    selected: Int,
    onSelect: (Int) -> Unit,
    table: Boolean,
    onToggle: () -> Unit,
) {
    val scheme = LocalAppColorScheme.current
    val names = points.associateWith { it.month.label() }
    val values = points.associateWith { p -> p.value?.let { metric.format(it) } ?: "–" }
    SectionCard(title = stringResource(metric.chartRes)) {
        if (table) {
            points.asReversed().forEach { FactRow(names.getValue(it), values.getValue(it)) }
        } else {
            Column(Modifier.padding(horizontal = 20.dp)) {
                val point = points[selected]
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        names.getValue(point),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.contentSecondary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        values.getValue(point),
                        style = MaterialTheme.typography.titleLarge,
                        color = scheme.contentPrimary,
                    )
                }
                Spacer(Modifier.height(12.dp))
                val describe = { p: TrendPoint -> "${names[p]}: ${values[p]}" }
                if (metric == TrendMetric.CONSUMPTION) {
                    MonthLine(points, selected, onSelect, describe)
                } else {
                    MonthBars(points, selected, onSelect, describe)
                }
            }
        }
        AppTextButton(
            stringResource(if (table) R.string.trend_chart else R.string.trend_table),
            onToggle,
            Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun Facts(metric: TrendMetric, points: List<TrendPoint>, entries: List<TransactionWithData>) {
    // Months with nothing in them are no record low, just months without a car.
    val known = points.filter { (it.value ?: 0.0) > 0 }
    val low = known.minBy { it.value!! }
    val high = known.maxBy { it.value!! }
    val rate = metric == TrendMetric.CONSUMPTION
    val totals = remember(entries) { entries.totals() }
    SectionCard {
        if (rate) {
            // Over all the kilometres, not an average of averages.
            FactRow(stringResource(R.string.trend_average), metric.format(totals.consumption ?: 0.0))
        } else {
            FactRow(stringResource(R.string.trend_total), metric.format(known.sumOf { it.value!! }))
            val mean = known.sumOf { it.value!! } / known.size
            FactRow(
                stringResource(R.string.trend_average),
                if (metric == TrendMetric.REFILLS) mean.formatNumber(1) else metric.format(mean),
            )
        }
        if (known.size > 1) {
            FactRow(
                stringResource(if (rate) R.string.trend_best else R.string.trend_least),
                metric.format(low.value!!),
                note = low.month.label(),
            )
            FactRow(
                stringResource(if (rate) R.string.trend_worst else R.string.trend_most),
                metric.format(high.value!!),
                note = high.month.label(),
            )
        }
        val refills = entries.filterIsInstance<TransactionWithData.RefillTransaction>().map { it.refill }
        if (metric == TrendMetric.REFILLS && refills.isNotEmpty()) {
            FactRow(
                stringResource(R.string.trend_liters_per_refill),
                stringResource(R.string.liters_format, (totals.liters / refills.size).formatNumber(1)),
            )
        }
        if (metric == TrendMetric.DISTANCE && refills.isNotEmpty()) {
            FactRow(
                stringResource(R.string.trend_longest),
                stringResource(R.string.kilometers_format, refills.maxOf { it.tripDistance }.formatNumber(0)),
            )
        }
    }
}
