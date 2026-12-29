package com.agcoding.cartrackingapp.presentation.statistics

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.CostGroup
import com.agcoding.cartrackingapp.presentation.components.BarRow
import com.agcoding.cartrackingapp.presentation.components.CostSegment
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.Kpi
import com.agcoding.cartrackingapp.presentation.components.KpiGrid
import com.agcoding.cartrackingapp.presentation.components.LinkRow
import com.agcoding.cartrackingapp.presentation.components.SectionCard
import com.agcoding.cartrackingapp.presentation.components.StackedCostBar
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.consumption
import com.agcoding.cartrackingapp.presentation.components.detail
import com.agcoding.cartrackingapp.presentation.components.group
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.labelRes
import com.agcoding.cartrackingapp.presentation.components.stage.StageAmount
import com.agcoding.cartrackingapp.presentation.components.stage.StageBackBar
import com.agcoding.cartrackingapp.presentation.components.stage.StageScreen
import com.agcoding.cartrackingapp.presentation.components.stage.StageSync
import com.agcoding.cartrackingapp.presentation.components.stage.StageTitle
import com.agcoding.cartrackingapp.presentation.components.stage.StageTopBar
import com.agcoding.cartrackingapp.presentation.components.stage.rememberStageSync
import com.agcoding.cartrackingapp.presentation.home.HeroSkeleton
import com.agcoding.cartrackingapp.presentation.home.ListSkeleton
import com.agcoding.cartrackingapp.presentation.home.open
import com.agcoding.cartrackingapp.presentation.navigation.StatusBarIcons
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.presentation.statistics.filter.FilterActions
import com.agcoding.cartrackingapp.presentation.statistics.filter.FilterSheetHost
import com.agcoding.cartrackingapp.presentation.statistics.filter.FilterSheets
import com.agcoding.cartrackingapp.presentation.statistics.filter.NothingInFilter
import com.agcoding.cartrackingapp.presentation.statistics.filter.StageFilter
import com.agcoding.cartrackingapp.presentation.statistics.filter.StatsFilter
import com.agcoding.cartrackingapp.presentation.statistics.filter.StatsScope
import com.agcoding.cartrackingapp.presentation.statistics.filter.StatsScopeViewModel
import com.agcoding.cartrackingapp.presentation.statistics.filter.StatsState
import com.agcoding.cartrackingapp.presentation.statistics.filter.carName
import com.agcoding.cartrackingapp.presentation.statistics.filter.filterActions
import com.agcoding.cartrackingapp.presentation.statistics.filter.rememberFilterSheets
import com.agcoding.cartrackingapp.presentation.statistics.filter.writeAction
import com.agcoding.cartrackingapp.presentation.statistics.trend.TrendMetric
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.presentation.transactions.model.TransactionWithData
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.shared.ui.tokens.chartMuted
import com.agcoding.cartrackingapp.util.appLocale
import com.agcoding.cartrackingapp.util.formatNumber
import com.agcoding.cartrackingapp.util.nominative
import java.time.YearMonth

/** Where the statistics can send you. */
data class StatisticsActions(
    val onSettings: () -> Unit = {},
    val onAccount: () -> Unit = {},
    val onWrite: () -> Unit = {},
    val onTrend: (TrendMetric) -> Unit = {},
    val onMonth: (YearMonth) -> Unit = {},
    val onMonths: () -> Unit = {},
    val onCar: (Long) -> Unit = {},
    val onCompareCars: () -> Unit = {},
    val onComparePeriods: () -> Unit = {},
    val onForecast: () -> Unit = {},
    val onInsights: () -> Unit = {},
    val onStations: () -> Unit = {},
    val onTopRefills: () -> Unit = {},
    val onTrips: () -> Unit = {},
    val onEntry: (TransactionWithData) -> Unit = {},
    /** Every entry of a category, under the filter that was counting. */
    val onAll: (StatsFilter, CostGroup?) -> Unit = { _, _ -> },
)

@Composable
fun StatisticsScreen(
    actions: StatisticsActions,
    /** Set when it was opened for one car and not as a tab. */
    onBack: (() -> Unit)? = null,
    viewModel: StatsScopeViewModel = hiltViewModel(),
    forecasts: FuelForecastViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val forecasting by forecasts.forecastingEnabled.collectAsStateWithLifecycle()
    StatisticsContent(
        state = state,
        actions = actions,
        filters = remember(viewModel) { viewModel.filterActions() },
        sync = rememberStageSync(actions.onAccount),
        // The forecast is worked out for all the cars together.
        forecasting = forecasting && onBack == null,
        onBack = onBack,
        onRetry = viewModel::retry,
    )
}

@Composable
fun StatisticsContent(
    state: StatsState,
    actions: StatisticsActions = StatisticsActions(),
    filters: FilterActions = FilterActions(),
    sheets: FilterSheets = rememberFilterSheets(),
    sync: StageSync? = null,
    forecasting: Boolean = true,
    onBack: (() -> Unit)? = null,
    onRetry: () -> Unit = {},
) {
    if (onBack != null) StatusBarIcons(over = LocalAppColorScheme.current.stage)
    val topBar = @Composable {
        if (onBack != null) StageBackBar(state.carName() ?: stringResource(R.string.stats_title), onBack)
        else StageTopBar(actions.onSettings, sync, writeAction(state, actions.onWrite)) { StageTitle(stringResource(R.string.stats_title)) }
    }
    val scope = when (state) {
        StatsState.Loading -> return StageScreen(topBar = topBar, hero = { HeroSkeleton() }) { margin ->
            item { ListSkeleton(Modifier.padding(horizontal = margin)) }
        }
        StatsState.Error -> return StageScreen(topBar = topBar) {
            item {
                EmptyMessage(
                    icon = AppIcons.WarningCircle,
                    title = stringResource(R.string.stats_error_title),
                    body = stringResource(R.string.home_error_body),
                    actionLabel = stringResource(R.string.home_retry),
                    onAction = onRetry,
                )
            }
        }
        is StatsState.Ready -> state.scope
    }
    val totals = remember(scope) { scope.entries.totals() }
    val months = remember(scope) { scope.entries.byMonth() }

    StageScreen(
        topBar = topBar,
        hero = {
            StageAmount(
                label = stringResource(R.string.stats_cost),
                amount = totals.cost,
                chip = totals.costPerKm?.let { stringResource(R.string.stats_per_km, it.formatNumber(2)) },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            )
        },
        filters = { if (scope.everything.isNotEmpty()) StageFilter(scope, filters, sheets, oneCar = onBack != null && state.carName() != null) },
    ) { margin ->
        fun section(key: String, content: @Composable () -> Unit) = item(key = key) {
            Column(Modifier.padding(horizontal = margin).padding(bottom = 8.dp)) { content() }
        }

        if (scope.everything.isEmpty()) {
            item {
                EmptyMessage(
                    icon = AppIcons.ChartBar,
                    title = stringResource(R.string.entries_none),
                    body = stringResource(R.string.entries_none_body),
                    actionLabel = stringResource(R.string.entries_none_action).takeIf { scope.cars.isNotEmpty() },
                    onAction = actions.onWrite,
                )
            }
            return@StageScreen
        }
        if (scope.entries.isEmpty()) {
            item { NothingInFilter(scope, filters.onReset) }
            return@StageScreen
        }

        section("where") { SplitSection(
                entries = scope.entries,
                showCar = scope.countedCars.size > 1,
                onEntry = actions.onEntry,
                onAll = { actions.onAll(scope.filter, it) },
            )
        }
        section("figures") { Figures(scope, totals, actions) }
        if (scope.countedCars.size > 1) section("cars") { ByCar(scope, actions.onCar) }
        section("months") { MonthsCard(months, actions) }
        section("deeper") { Deeper(scope, forecasting, actions, oneCar = onBack != null) }
    }

    FilterSheetHost(scope, filters, sheets)
}

/** One bar for the whole, then each category against the largest. */
@Composable
fun SplitCard(totals: Totals, title: String, modifier: Modifier = Modifier, onGroup: ((CostGroup) -> Unit)? = null) {
    val percent = remember(totals) { shares(totals.groups.map { it.amount }) }
    val largest = totals.groups.maxOf { it.amount }.coerceAtLeast(0.01)
    SectionCard(modifier, title = title) {
        StackedCostBar(
            segments = totals.groups.map { CostSegment(it.amount, it.group.color(), stringResource(it.group.labelRes)) },
            height = 20.dp,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(8.dp))
        totals.groups.forEachIndexed { index, group ->
            if (group.count > 0) {
                BarRow(
                    icon = group.group.icon,
                    label = stringResource(group.group.labelRes),
                    value = stringResource(R.string.currency_eur_format, group.amount.formatNumber(2)),
                    fraction = (group.amount / largest).toFloat(),
                    color = group.group.color(),
                    detail = stringResource(
                        R.string.stats_share,
                        if (percent[index] == 0) "<1" else percent[index].toString(),
                        pluralStringResource(R.plurals.entries_count, group.count, group.count),
                    ),
                    onClick = onGroup?.let { open -> { open(group.group) } },
                )
            }
        }
    }
}

@Composable
private fun Figures(scope: StatsScope, totals: Totals, actions: StatisticsActions) {
    val trips = scope.trips
    val tripRefills = trips.flatMap { it.refills }.filter { it.tripDistance > 0 && it.litersAdded > 0 }
    KpiGrid(
        buildList {
            add(
                Kpi(
                    label = stringResource(R.string.stats_consumption),
                    value = totals.consumption?.formatNumber(1) ?: "–",
                    unit = "L/100",
                    icon = AppIcons.Drop,
                    onClick = { actions.onTrend(TrendMetric.CONSUMPTION) },
                )
            )
            add(
                Kpi(
                    label = stringResource(R.string.stats_distance),
                    value = totals.distance.formatNumber(0),
                    unit = "km",
                    icon = AppIcons.RoadHorizon,
                    onClick = { actions.onTrend(TrendMetric.DISTANCE) },
                )
            )
            add(
                Kpi(
                    label = stringResource(R.string.stats_refills),
                    value = totals.refills.toString(),
                    icon = AppIcons.GasPump,
                    onClick = { actions.onTrend(TrendMetric.REFILLS) },
                )
            )
            add(
                Kpi(
                    label = stringResource(R.string.stats_month_cost),
                    value = (totals.cost / scope.entries.byMonth().size.coerceAtLeast(1)).formatNumber(0),
                    unit = "€",
                    icon = AppIcons.CurrencyEur,
                    onClick = { actions.onTrend(TrendMetric.COST) },
                )
            )
            // Not everyone keeps trips. Two empty cells would say they should.
            if (trips.isNotEmpty()) {
                add(
                    Kpi(
                        label = stringResource(R.string.stats_trips),
                        value = trips.size.toString(),
                        unit = "${trips.sumOf { t -> t.refills.sumOf { it.tripDistance } }.formatNumber(0)} km",
                        icon = AppIcons.MapTrifold,
                        onClick = actions.onTrips,
                    )
                )
                add(
                    Kpi(
                        label = stringResource(R.string.stats_trips_consumption),
                        value = if (tripRefills.isEmpty()) "–" else
                            (tripRefills.sumOf { it.litersAdded } / tripRefills.sumOf { it.tripDistance } * 100)
                                .formatNumber(1),
                        unit = "L/100",
                        icon = AppIcons.Path,
                        onClick = actions.onTrips,
                    )
                )
            }
        }
    )
}

@Composable
private fun ByCar(scope: StatsScope, onCar: (Long) -> Unit) {
    val scheme = LocalAppColorScheme.current
    // By what a kilometre costs, which is the only fair measure between a car
    // that did 20.000 km and one that did 2.000.
    val rows = remember(scope) {
        scope.countedCars
            .map { car -> car to scope.entries.filter { it.transaction.carId == car.id }.totals() }
            .filter { it.second.count > 0 }
            .sortedBy { it.second.costPerKm ?: Double.MAX_VALUE }
    }
    if (rows.size < 2) return
    val most = rows.mapNotNull { it.second.costPerKm }.maxOrNull() ?: 1.0
    SectionCard(title = stringResource(R.string.stats_by_car)) {
        rows.forEachIndexed { index, (car, totals) ->
            val perKm = totals.costPerKm
            BarRow(
                label = car.name,
                value = if (perKm != null) "${perKm.formatNumber(2)} €/km" else "–",
                fraction = ((perKm ?: 0.0) / most).toFloat(),
                color = if (index == 0) scheme.actionPrimary else scheme.chartMuted(),
                detail = stringResource(R.string.currency_eur_format, totals.cost.formatNumber(2)) + " · " +
                    stringResource(R.string.kilometers_format, totals.distance.formatNumber(0)),
                remark = stringResource(R.string.stats_cheapest).takeIf { index == 0 && perKm != null },
                onClick = { onCar(car.id) },
            )
        }
    }
}

@Composable
private fun MonthsCard(months: List<MonthTotals>, actions: StatisticsActions) {
    SectionCard(
        title = stringResource(R.string.stats_months),
        action = stringResource(R.string.stats_months_all, months.size).takeIf { months.size > 5 },
        onAction = actions.onMonths,
    ) {
        val most = months.maxOf { it.totals.cost }
        months.take(5).forEach { MonthRow(it, most, actions.onMonth) }
    }
}

@Composable
fun MonthRow(month: MonthTotals, most: Double, onMonth: (YearMonth) -> Unit) {
    val totals = month.totals
    BarRow(
        label = "${month.month.nominative(appLocale())} ${month.month.year}",
        value = stringResource(R.string.currency_eur_format, totals.cost.formatNumber(2)),
        fraction = (totals.cost / most.coerceAtLeast(0.01)).toFloat(),
        color = LocalAppColorScheme.current.actionPrimary,
        detail = buildList {
            add(pluralStringResource(R.plurals.entries_count, totals.count, totals.count))
            if (totals.distance > 0) add(stringResource(R.string.kilometers_format, totals.distance.formatNumber(0)))
            totals.consumption?.let { add("${it.formatNumber(1)} L/100") }
        }.joinToString(" · "),
        onClick = { onMonth(month.month) },
    )
}

/** A door is missing, not locked, when there is nothing behind it. */
@Composable
private fun Deeper(scope: StatsScope, forecasting: Boolean, actions: StatisticsActions, oneCar: Boolean) {
    val hasRefills = scope.everything.any { it is TransactionWithData.RefillTransaction }
    SectionCard(title = stringResource(R.string.stats_deeper)) {
        // For one car only what can be narrowed to it: the rest counts them all.
        if (scope.cars.size > 1 && !oneCar) {
            LinkRow(AppIcons.Scales, stringResource(R.string.stats_deeper_cars), actions.onCompareCars,
                detail = stringResource(R.string.stats_deeper_cars_body))
        }
        LinkRow(AppIcons.CalendarBlank, stringResource(R.string.stats_deeper_periods), actions.onComparePeriods,
            detail = stringResource(R.string.stats_deeper_periods_body))
        if (forecasting) {
            LinkRow(AppIcons.ChartLineUp, stringResource(R.string.stats_deeper_forecast), actions.onForecast,
                detail = stringResource(R.string.stats_deeper_forecast_body))
        }
        if (!oneCar) {
            LinkRow(AppIcons.Lightbulb, stringResource(R.string.stats_deeper_insights), actions.onInsights,
                detail = stringResource(R.string.stats_deeper_insights_body))
        }
        if (hasRefills && !oneCar) {
            LinkRow(AppIcons.GasPump, stringResource(R.string.stats_deeper_stations), actions.onStations,
                detail = stringResource(R.string.stats_deeper_stations_body))
            LinkRow(AppIcons.Receipt, stringResource(R.string.stats_deeper_top), actions.onTopRefills,
                detail = stringResource(R.string.stats_deeper_top_body))
        }
        LinkRow(AppIcons.MapTrifold, stringResource(R.string.stats_trips), actions.onTrips,
            detail = stringResource(R.string.stats_deeper_trips_body))
    }
}
