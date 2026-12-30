package com.agcoding.cartrackingapp.presentation.carcomparison

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.domain.model.CostGroup
import com.agcoding.cartrackingapp.presentation.components.AppBottomSheet
import com.agcoding.cartrackingapp.presentation.components.BarRow
import com.agcoding.cartrackingapp.presentation.components.CarChoiceRow
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.HeaderIconButton
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.SectionCard
import com.agcoding.cartrackingapp.presentation.components.SegmentedControl
import com.agcoding.cartrackingapp.presentation.components.SheetHeader
import com.agcoding.cartrackingapp.presentation.components.consumption
import com.agcoding.cartrackingapp.presentation.components.group
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.home.ListSkeleton
import com.agcoding.cartrackingapp.presentation.statistics.StatsError
import com.agcoding.cartrackingapp.presentation.statistics.Totals
import com.agcoding.cartrackingapp.presentation.statistics.filter.FilterActions
import com.agcoding.cartrackingapp.presentation.statistics.filter.FilterSheetHost
import com.agcoding.cartrackingapp.presentation.statistics.filter.NothingInFilter
import com.agcoding.cartrackingapp.presentation.statistics.filter.PageFilter
import com.agcoding.cartrackingapp.presentation.statistics.filter.StatsScope
import com.agcoding.cartrackingapp.presentation.statistics.filter.StatsScopeViewModel
import com.agcoding.cartrackingapp.presentation.statistics.filter.StatsState
import com.agcoding.cartrackingapp.presentation.statistics.filter.filterActions
import com.agcoding.cartrackingapp.presentation.statistics.filter.rememberFilterSheets
import com.agcoding.cartrackingapp.presentation.statistics.totals
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.shared.ui.tokens.actionVersus
import com.agcoding.cartrackingapp.shared.ui.tokens.chartMuted
import com.agcoding.cartrackingapp.util.formatNumber
import kotlin.math.abs

/** Which car is the cheap one: two side by side, or all of them in a row. */
@Composable
fun CarComparisonScreen(
    onNavigateBack: () -> Unit,
    viewModel: StatsScopeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CarComparisonContent(
        state, remember(viewModel) { viewModel.filterActions() }, onNavigateBack, viewModel::retry,
    )
}

/** A car and what it adds up to in the chosen period, whichever cars are filtered elsewhere. */
private data class CarTotals(val car: Car, val totals: Totals)

private fun StatsScope.totalsOf(car: Car) = CarTotals(
    car,
    everything
        .filter { it.transaction.carId == car.id && filter.period.matches(it.transaction.timestamp) }
        .totals(),
)

@Composable
fun CarComparisonContent(
    state: StatsState,
    filters: FilterActions = FilterActions(),
    onBack: () -> Unit = {},
    onRetry: () -> Unit = {},
    startRanked: Boolean = false,
    startWith: Pair<Long, Long>? = null,
) {
    val scope = (state as? StatsState.Ready)?.scope
    val sheets = rememberFilterSheets()
    var ranked by rememberSaveable { mutableStateOf(startRanked) }
    var firstId by rememberSaveable { mutableLongStateOf(startWith?.first ?: 0L) }
    var secondId by rememberSaveable { mutableLongStateOf(startWith?.second ?: 0L) }
    var picking by rememberSaveable { mutableStateOf<Int?>(null) }

    // Until chosen, the first two that are being counted elsewhere.
    val order = scope?.let { (it.countedCars + it.cars).distinctBy(Car::id) }.orEmpty()
    val first = order.firstOrNull { it.id == firstId } ?: order.firstOrNull { it.id != secondId }
    val second = order.firstOrNull { it.id == secondId } ?: order.firstOrNull { it.id != first?.id }

    Page(
        title = stringResource(R.string.compare_title),
        onBack = onBack,
        pinned = scope?.takeIf { it.cars.size > 1 }?.let {
            { PageFilter(it, filters, sheets, showCars = ranked) }
        },
    ) {
        when {
            state is StatsState.Loading -> item { ListSkeleton() }
            scope == null -> item { StatsError(onRetry) }
            first == null || second == null -> item {
                EmptyMessage(
                    icon = AppIcons.Scales,
                    title = stringResource(R.string.compare_one_title),
                    body = stringResource(R.string.compare_one_body),
                )
            }
            else -> {
                item(key = "mode") {
                    SegmentedControl(
                        options = listOf(stringResource(R.string.compare_two), stringResource(R.string.compare_rank)),
                        selectedIndex = if (ranked) 1 else 0,
                        onSelect = { ranked = it == 1 },
                    )
                }
                if (ranked) {
                    ranking(scope, filters)
                } else {
                    item(key = "pick") {
                        Pickers(
                            first, second,
                            onPick = { picking = it },
                            onSwap = {
                                firstId = second.id
                                secondId = first.id
                            },
                        )
                    }
                    if (first.id != second.id) {
                        item(key = "result") { TwoCars(scope.totalsOf(first), scope.totalsOf(second)) }
                    }
                }
            }
        }
    }
    if (scope != null) FilterSheetHost(scope, filters, sheets)

    picking?.let { slot ->
        CarPickSheet(
            title = stringResource(if (slot == 0) R.string.compare_first else R.string.compare_second),
            cars = scope?.cars.orEmpty(),
            selected = if (slot == 0) first?.id else second?.id,
            onPick = {
                // The other slot is pinned too: it may still be on its default,
                // which would otherwise move to make room.
                if (slot == 0) {
                    firstId = it
                    secondId = second?.id ?: 0L
                } else {
                    secondId = it
                    firstId = first?.id ?: 0L
                }
                picking = null
            },
            onDismiss = { picking = null },
        )
    }
}

@Composable
private fun Pickers(first: Car, second: Car, onPick: (Int) -> Unit, onSwap: () -> Unit) {
    val scheme = LocalAppColorScheme.current
    val same = first.id == second.id
    Column(Modifier.padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Slot(stringResource(R.string.compare_first), first.name, scheme.actionPrimary, same, Modifier.weight(1f)) { onPick(0) }
            HeaderIconButton(
                AppIcons.ArrowsLeftRight,
                stringResource(R.string.compare_swap),
                onSwap,
                Modifier.padding(vertical = 4.dp),
            )
            Slot(stringResource(R.string.compare_second), second.name, scheme.actionVersus, same, Modifier.weight(1f)) { onPick(1) }
        }
        if (same) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
                Icon(AppIcons.WarningCircle, null, tint = scheme.statusError, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.compare_same),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.statusError,
                )
            }
        }
    }
}

@Composable
private fun Slot(
    label: String,
    name: String,
    colour: Color,
    error: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val scheme = LocalAppColorScheme.current
    val shape = RoundedCornerShape(LocalAppDimens.current.radius.button)
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(colour))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = scheme.contentSecondary)
        }
        Spacer(Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(shape)
                .background(scheme.backgroundCard)
                .border(
                    if (error) BorderStroke(2.dp, scheme.statusError) else BorderStroke(1.dp, scheme.borderStrong),
                    shape,
                )
                .clickable(role = Role.DropdownList, onClick = onClick)
                .padding(horizontal = 14.dp),
        ) {
            Text(
                name,
                style = MaterialTheme.typography.titleSmall,
                color = scheme.contentPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
            )
            Spacer(Modifier.width(4.dp))
            Icon(AppIcons.CaretDown, null, tint = scheme.contentPrimary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun TwoCars(a: CarTotals, b: CarTotals) {
    val missing = listOf(a, b).filter { it.totals.costPerKm == null }
    if (missing.isNotEmpty()) {
        EmptyMessage(
            icon = AppIcons.Scales,
            title = stringResource(R.string.compare_missing_title),
            body = stringResource(R.string.compare_missing_body, missing.joinToString(", ") { it.car.name }),
        )
        return
    }
    val scheme = LocalAppColorScheme.current
    val costA = a.totals.costPerKm!!
    val costB = b.totals.costPerKm!!
    val (cheap, dear) = if (costA <= costB) a to b else b to a
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionCard(
            title = if (costA.formatNumber(3) == costB.formatNumber(3)) stringResource(R.string.compare_equal)
            else stringResource(R.string.compare_winner, cheap.car.name),
        ) {
            Text(
                stringResource(
                    R.string.compare_winner_body,
                    cheap.totals.costPerKm!!.formatNumber(2),
                    dear.totals.costPerKm!!.formatNumber(2),
                    (abs(costA - costB) * 1000).formatNumber(2),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.contentSecondary,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
        SectionCard {
            TableRow("", a.car.name, b.car.name, header = true)
            val euros = @Composable { v: Double -> stringResource(R.string.currency_eur_format, v.formatNumber(2)) }
            val perHundred = @Composable { v: Double? ->
                v?.let { stringResource(R.string.compare_per_hundred, it.formatNumber(1)) } ?: "–"
            }
            val km = @Composable { v: Double -> stringResource(R.string.kilometers_format, v.formatNumber(0)) }
            TableRow(stringResource(R.string.compare_total), euros(a.totals.cost), euros(b.totals.cost))
            TableRow(
                stringResource(R.string.stats_consumption),
                perHundred(a.totals.consumption),
                perHundred(b.totals.consumption),
            )
            TableRow(stringResource(R.string.stats_distance), km(a.totals.distance), km(b.totals.distance))
            TableRow(stringResource(R.string.compare_per_km), costA.formatNumber(2), costB.formatNumber(2))
            listOf(
                CostGroup.FUEL to R.string.group_fuel,
                CostGroup.SERVICE to R.string.group_service,
                CostGroup.PAPERS to R.string.group_papers,
                CostGroup.OTHER to R.string.group_other,
            ).forEach { (group, label) ->
                TableRow(stringResource(label), euros(a.totals.of(group).amount), euros(b.totals.of(group).amount))
            }
            TableRow(
                stringResource(R.string.compare_service_year),
                euros(a.totals.servicePerYear),
                euros(b.totals.servicePerYear),
            )
            TableRow(
                stringResource(R.string.compare_liters),
                stringResource(R.string.liters_format, a.totals.liters.formatNumber(1)),
                stringResource(R.string.liters_format, b.totals.liters.formatNumber(1)),
                last = true,
            )
        }
    }
}

@Composable
private fun TableRow(label: String, a: String, b: String, header: Boolean = false, last: Boolean = false) {
    val scheme = LocalAppColorScheme.current
    Column(Modifier.padding(horizontal = 20.dp)) {
        Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.contentPrimary,
                modifier = Modifier.weight(1f),
            )
            listOf(a to scheme.actionPrimary, b to scheme.actionVersus).forEach { (value, colour) ->
                Text(
                    value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (header) FontWeight.SemiBold else FontWeight.Medium,
                    color = colour,
                    textAlign = TextAlign.End,
                    maxLines = if (header) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 8.dp),
                )
            }
        }
        if (!last) HorizontalDivider(color = scheme.surfaceTrack)
    }
}

private fun LazyListScope.ranking(scope: StatsScope, filters: FilterActions) {
    if (scope.entries.isEmpty()) {
        item { NothingInFilter(scope, filters.onReset) }
        return
    }
    item(key = "per-km") {
        Ranking(scope, R.string.trend_cost_per_km, R.string.stats_cheapest, { it.costPerKm }) {
            "${it.formatNumber(2)} €"
        }
    }
    item(key = "consumption") {
        Ranking(scope, R.string.stats_consumption, R.string.stats_burns_least, { it.consumption }) {
            "${it.formatNumber(1)} L/100"
        }
    }
    item(key = "service") {
        Ranking(scope, R.string.compare_service_year, R.string.stats_spends_least, { t ->
            t.servicePerYear.takeIf { t.count > 0 }
        }) { "${it.formatNumber(0)} €" }
    }
}

/** Lowest first, because on all three of these low is good. */
@Composable
private fun Ranking(
    scope: StatsScope,
    title: Int,
    best: Int,
    value: (Totals) -> Double?,
    format: (Double) -> String,
) {
    val scheme = LocalAppColorScheme.current
    val all = remember(scope) { scope.countedCars.map(scope::totalsOf) }
    val rows = all.mapNotNull { row -> value(row.totals)?.let { row.car to it } }.sortedBy { it.second }
    val missing = all.filter { value(it.totals) == null }
    val most = rows.maxOfOrNull { it.second }?.takeIf { it > 0 } ?: 1.0
    SectionCard(title = stringResource(title)) {
        rows.forEachIndexed { index, (car, amount) ->
            BarRow(
                label = car.name,
                value = format(amount),
                fraction = (amount / most).toFloat(),
                color = if (index == 0) scheme.actionPrimary else scheme.chartMuted(),
                remark = stringResource(best).takeIf { index == 0 && rows.size > 1 },
            )
        }
        if (missing.isNotEmpty()) {
            Text(
                stringResource(R.string.compare_rank_missing, missing.joinToString(", ") { it.car.name }),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.contentSecondary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CarPickSheet(
    title: String,
    cars: List<Car>,
    selected: Long?,
    onPick: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            SheetHeader(title = title, onClose = onDismiss)
            Spacer(Modifier.height(12.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                cars.forEach { car ->
                    CarChoiceRow(
                        car = car,
                        selected = car.id == selected,
                        modifier = Modifier.clickable { onPick(car.id) },
                    )
                }
            }
        }
    }
}
