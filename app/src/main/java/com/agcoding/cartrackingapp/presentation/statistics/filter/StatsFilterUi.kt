package com.agcoding.cartrackingapp.presentation.statistics.filter

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.DateFilter
import com.agcoding.cartrackingapp.presentation.components.CarFilterSheet
import com.agcoding.cartrackingapp.presentation.components.DateFilterSheet
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.HeaderIconButton
import com.agcoding.cartrackingapp.presentation.components.asEntryDay
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.dateFilterLabel
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.stage.StatsFilterRow
import com.agcoding.cartrackingapp.presentation.components.stage.WriteButton
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import kotlin.math.max

data class FilterActions(
    val onCars: (Set<Long>) -> Unit = {},
    val onPeriod: (DateFilter) -> Unit = {},
    val onReset: () -> Unit = {},
)

fun StatsScopeViewModel.filterActions() = FilterActions(::setCars, ::setPeriod, ::reset)

/** Which of the two choices is open. */
@Stable
class FilterSheets {
    var cars by mutableStateOf(false)
    var period by mutableStateOf(false)
}

@Composable
fun rememberFilterSheets() = remember { FilterSheets() }

@Composable
fun StatsScope.carsLabel(): String = when (filter.carIds.size) {
    0 -> stringResource(R.string.all_cars)
    1 -> countedCars.first().name
    2 -> stringResource(R.string.filter_cars_two, countedCars[0].name, countedCars[1].name)
    else -> pluralStringResource(R.plurals.filter_cars_many, countedCars.size, countedCars.size)
}

/** The filter on a coloured stage. */
@Composable
fun StageFilter(
    scope: StatsScope,
    actions: FilterActions,
    sheets: FilterSheets,
    /** Opened for the car in the title: there is no other car to choose here. */
    oneCar: Boolean = false,
) {
    StatsFilterRow(
        carLabel = if (scope.cars.size > 1 && !oneCar) scope.carsLabel() else null,
        periodLabel = dateFilterLabel(scope.filter.period),
        onCar = { sheets.cars = true },
        onPeriod = { sheets.period = true },
        onReset = actions.onReset.takeIf { scope.filter.isActive && !oneCar },
    )
}

/** The same filter on a plain page. */
@Composable
fun PageFilter(
    scope: StatsScope,
    actions: FilterActions,
    sheets: FilterSheets,
    modifier: Modifier = Modifier,
    showCars: Boolean = true,
    showPeriod: Boolean = true,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
        ) {
            if (showCars && scope.cars.size > 1) DropPill(scope.carsLabel(), { sheets.cars = true })
            if (showPeriod) DropPill(dateFilterLabel(scope.filter.period), { sheets.period = true })
        }
        val active = showPeriod && scope.filter.period != scope.filter.opened.period ||
            showCars && scope.filter.carIds != scope.filter.opened.carIds
        if (active) {
            HeaderIconButton(
                AppIcons.ArrowCounterClockwise,
                stringResource(R.string.stats_filter_reset),
                actions.onReset,
            )
        }
    }
}

/** Outlined, with a caret: opens a choice. */
@Composable
fun DropPill(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = LocalAppColorScheme.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(CircleShape)
            .background(scheme.backgroundCard)
            .border(BorderStroke(1.dp, scheme.borderStrong), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = scheme.contentPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 200.dp),
        )
        Spacer(Modifier.width(4.dp))
        Icon(AppIcons.CaretDown, null, tint = scheme.contentPrimary, modifier = Modifier.size(16.dp))
    }
}

@Composable
fun FilterSheetHost(scope: StatsScope, actions: FilterActions, sheets: FilterSheets) {
    if (sheets.period) {
        DateFilterSheet(
            selected = scope.filter.period,
            availableYears = scope.years,
            onFilterChange = actions.onPeriod,
            onDismiss = { sheets.period = false },
        )
    }
    if (sheets.cars) {
        val all = scope.cars.mapTo(mutableSetOf()) { it.id }
        // A draft: nothing behind the sheet moves until it is applied.
        var draft by remember { mutableStateOf<Set<Long>>(scope.filter.carIds.ifEmpty { all }) }
        CarFilterSheet(
            cars = scope.cars,
            selectedCarIds = draft,
            onCarSelectionChanged = { id, on -> draft = if (on) draft + id else draft - id },
            onDismiss = { sheets.cars = false },
            onApply = {
                actions.onCars(if (draft.containsAll(all)) emptySet() else draft)
                sheets.cars = false
            },
            onSelectAll = { draft = all },
            onClearAll = { draft = emptySet() },
        )
    }
}

/** There are entries, but not here: says which half of the filter is to blame. */
@Composable
fun NothingInFilter(scope: StatsScope, onReset: () -> Unit, modifier: Modifier = Modifier) {
    val latest = scope.ofCars.maxOfOrNull { it.transaction.timestamp }
    EmptyMessage(
        icon = AppIcons.Funnel,
        title = stringResource(R.string.filter_nothing),
        body = if (latest == null) {
            stringResource(R.string.filter_nothing_car, scope.countedCars.joinToString(", ") { it.name })
        } else {
            stringResource(R.string.filter_nothing_period, latest.asEntryDay())
        },
        actionLabel = stringResource(R.string.filter_clear),
        onAction = onReset,
        modifier = modifier,
    )
}

/** An entry belongs to a car, so there is nothing to write until there is one. */
fun writeAction(state: StatsState, onWrite: () -> Unit): (@Composable () -> Unit)? =
    if ((state as? StatsState.Ready)?.scope?.cars?.isEmpty() == true) null else { { WriteButton(onWrite) } }
