package com.agcoding.cartrackingapp.presentation.trips

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.TripStatistics
import com.agcoding.cartrackingapp.presentation.components.AppFilterChip
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.EntryRow
import com.agcoding.cartrackingapp.presentation.components.FactRow
import com.agcoding.cartrackingapp.presentation.components.HeaderIconButton
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.ScrollingChips
import com.agcoding.cartrackingapp.presentation.components.SectionCard
import com.agcoding.cartrackingapp.presentation.components.TonalButton
import com.agcoding.cartrackingapp.presentation.components.asEntryDay
import com.agcoding.cartrackingapp.presentation.components.detail
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.home.ListSkeleton
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.presentation.statistics.StatsError
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.util.formatNumber

enum class TripOrder(@StringRes val labelRes: Int, val key: (TripStatistics) -> Double) {
    TIME(R.string.months_by_time, { (it.startDate ?: it.trip.createdAt).toDouble() }),
    COST(R.string.months_by_cost, { it.totalCost }),
    DISTANCE(R.string.months_by_km, { it.totalDistance }),
    CONSUMPTION(R.string.trips_by_consumption, { it.averageConsumption }),
}

/** The trips of one car, or of all of them, with what stands out on top. */
@Composable
fun TripsScreen(
    onBack: () -> Unit,
    onTrip: (Long) -> Unit,
    onNewTrip: (Long) -> Unit,
    viewModel: TripsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TripsContent(
        state = state,
        onBack = onBack,
        onTrip = onTrip,
        // A trip belongs to a car, so it is made where the car is known.
        onNewTrip = viewModel.carId?.let { carId -> { onNewTrip(carId) } },
        onRetry = viewModel::retry,
    )
}

@Composable
fun TripsContent(
    state: TripsState,
    onBack: () -> Unit = {},
    onTrip: (Long) -> Unit = {},
    onNewTrip: (() -> Unit)? = null,
    onRetry: () -> Unit = {},
) {
    val trips = (state as? TripsState.Ready)?.trips.orEmpty()
    var order by rememberSaveable { mutableStateOf(TripOrder.TIME) }
    var ascending by rememberSaveable { mutableStateOf(false) }
    val sorted = remember(trips, order, ascending) {
        val (known, unknown) = trips.partition { order != TripOrder.CONSUMPTION || it.averageConsumption > 0 }
        (if (ascending) known.sortedBy(order.key) else known.sortedByDescending(order.key)) + unknown
    }
    val newTrip = stringResource(R.string.trip_new)

    Page(
        title = stringResource(R.string.stats_trips),
        onBack = onBack,
        bottom = if (onNewTrip != null && trips.isNotEmpty()) {
            { TonalButton(label = newTrip, onClick = onNewTrip, icon = AppIcons.Plus) }
        } else null,
    ) {
        when {
            state is TripsState.Loading -> item { ListSkeleton() }
            state is TripsState.Failed -> item { StatsError(onRetry) }
            trips.isEmpty() -> item {
                EmptyMessage(
                    icon = AppIcons.MapTrifold,
                    title = stringResource(R.string.trips_none),
                    body = stringResource(
                        if (onNewTrip != null) R.string.trips_none_body else R.string.trips_none_body_all
                    ),
                    actionLabel = newTrip.takeIf { onNewTrip != null },
                    onAction = onNewTrip,
                )
            }
            else -> {
                if (trips.size > 1) {
                    // One with nothing in it yet is not the cheapest.
                    val costed = trips.filter { it.totalCost > 0 }
                    if (costed.size > 1) item(key = "extremes") { TripExtremes(costed) }
                    item(key = "order") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 8.dp),
                        ) {
                            ScrollingChips(Modifier.weight(1f)) {
                                TripOrder.entries.forEach {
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
                }
                items(sorted, key = { it.trip.id }) { trip ->
                    TripRow(
                        trip = trip,
                        carName = (state as TripsState.Ready).carNames[trip.trip.carId],
                        onClick = { onTrip(trip.trip.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TripRow(trip: TripStatistics, carName: String?, onClick: () -> Unit) {
    val scheme = LocalAppColorScheme.current
    val car = carName?.let { "$it · " }.orEmpty()
    EntryRow(
        icon = AppIcons.MapTrifold,
        title = trip.trip.name,
        detail = car + trip.days(),
        amount = stringResource(R.string.currency_eur_format, trip.totalCost.formatNumber(2)),
        amountDetail = trip.totalDistance.takeIf { it > 0 }
            ?.let { stringResource(R.string.kilometers_format, it.formatNumber(0)) },
        extra = buildList {
            add(pluralStringResource(R.plurals.refills_count, trip.refillCount, trip.refillCount))
            if (trip.averageConsumption > 0) add("${trip.averageConsumption.formatNumber(1)} L/100")
        }.joinToString(" · "),
        modifier = Modifier
            .clip(RoundedCornerShape(LocalAppDimens.current.radius.card))
            .background(scheme.backgroundCard)
            .clickable(onClick = onClick),
    )
}

/** "12 Αυγ – 19 Αυγ", or the one day it took. */
@Composable
internal fun TripStatistics.days(): String {
    val start = (startDate ?: trip.createdAt).asEntryDay()
    val end = endDate?.asEntryDay()
    return if (end == null || end == start) start else "$start – $end"
}

/** The ends of the range: dearest and cheapest, longest and shortest, thirstiest and thriftiest. */
@Composable
private fun TripExtremes(trips: List<TripStatistics>) {
    val burned = trips.filter { it.averageConsumption > 0 }
    val driven = trips.filter { it.totalDistance > 0 }
    SectionCard(title = stringResource(R.string.trips_extremes)) {
        val money = @Composable { it: TripStatistics ->
            stringResource(R.string.currency_eur_format, it.totalCost.formatNumber(0))
        }
        FactRow(stringResource(R.string.trips_dearest), money(trips.maxBy { it.totalCost }),
            note = trips.maxBy { it.totalCost }.trip.name)
        FactRow(stringResource(R.string.trips_cheapest), money(trips.minBy { it.totalCost }),
            note = trips.minBy { it.totalCost }.trip.name)
        if (driven.size > 1) {
            val longest = driven.maxBy { it.totalDistance }
            val shortest = driven.minBy { it.totalDistance }
            FactRow(stringResource(R.string.trips_longest),
                stringResource(R.string.kilometers_format, longest.totalDistance.formatNumber(0)), note = longest.trip.name)
            FactRow(stringResource(R.string.trips_shortest),
                stringResource(R.string.kilometers_format, shortest.totalDistance.formatNumber(0)), note = shortest.trip.name)
        }
        if (burned.size > 1) {
            val least = burned.minBy { it.averageConsumption }
            val most = burned.maxBy { it.averageConsumption }
            FactRow(stringResource(R.string.trips_thriftiest),
                "${least.averageConsumption.formatNumber(1)} L/100", note = least.trip.name)
            FactRow(stringResource(R.string.trips_thirstiest),
                "${most.averageConsumption.formatNumber(1)} L/100", note = most.trip.name)
        }
    }
}
