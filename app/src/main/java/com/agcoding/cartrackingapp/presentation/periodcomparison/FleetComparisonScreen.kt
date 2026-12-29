package com.agcoding.cartrackingapp.presentation.periodcomparison

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.domain.model.DateFilter
import com.agcoding.cartrackingapp.domain.model.PeriodComparison
import com.agcoding.cartrackingapp.presentation.components.AppFilterChip
import com.agcoding.cartrackingapp.presentation.components.DateFilterSheet
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.ScrollingChips
import com.agcoding.cartrackingapp.presentation.components.StyledCard
import com.agcoding.cartrackingapp.presentation.components.dateFilterLabel
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.presentation.papers.tag
import com.agcoding.cartrackingapp.presentation.theme.CarTrackingAppTheme
import com.agcoding.cartrackingapp.presentation.transactions.sorted
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppNumbers
import com.agcoding.cartrackingapp.util.formatMoney
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/** Which of the two periods a picker is editing. */
internal enum class ComparisonSide { PRIMARY, SECONDARY }

/**
 * Two periods side by side: for all the cars, for some, or for the one it was
 * opened from. With no chip on, it counts them all.
 */
@Composable
fun FleetComparisonScreen(
    onNavigateBack: () -> Unit,
    viewModel: FleetComparisonViewModel = hiltViewModel()
) {
    val comparison by viewModel.comparison.collectAsStateWithLifecycle()
    val primaryFilter by viewModel.primaryFilter.collectAsStateWithLifecycle()
    val secondaryFilter by viewModel.secondaryFilter.collectAsStateWithLifecycle()
    val availableYears by viewModel.availableYears.collectAsStateWithLifecycle()
    val monthlyBreakdown by viewModel.monthlyBreakdown.collectAsStateWithLifecycle()
    val cars by viewModel.cars.collectAsStateWithLifecycle()
    val selectedCarIds by viewModel.selectedCarIds.collectAsStateWithLifecycle()

    var editingSide by remember { mutableStateOf<ComparisonSide?>(null) }

    PeriodsContent(
        comparison = comparison,
        breakdown = monthlyBreakdown,
        primary = primaryFilter,
        secondary = secondaryFilter,
        cars = cars,
        selectedCarIds = selectedCarIds,
        onCar = viewModel::toggleCar,
        onAllCars = viewModel::clearCarFilter,
        onEditPrimary = { editingSide = ComparisonSide.PRIMARY },
        onEditSecondary = { editingSide = ComparisonSide.SECONDARY },
        onSwap = viewModel::swapPeriods,
        onBack = onNavigateBack,
    )

    editingSide?.let { side ->
        DateFilterSheet(
            selected = if (side == ComparisonSide.PRIMARY) primaryFilter else secondaryFilter,
            availableYears = availableYears,
            onFilterChange = { filter ->
                when (side) {
                    ComparisonSide.PRIMARY -> viewModel.setPrimaryFilter(filter)
                    ComparisonSide.SECONDARY -> viewModel.setSecondaryFilter(filter)
                }
            },
            onDismiss = { editingSide = null }
        )
    }
}

@Composable
fun PeriodsContent(
    comparison: PeriodComparison,
    breakdown: MonthlyBreakdown,
    primary: DateFilter,
    secondary: DateFilter,
    cars: List<Car>,
    selectedCarIds: Set<Long> = emptySet(),
    onCar: (Long) -> Unit = {},
    onAllCars: () -> Unit = {},
    onEditPrimary: () -> Unit = {},
    onEditSecondary: () -> Unit = {},
    onSwap: () -> Unit = {},
    onBack: () -> Unit = {},
) {
    Page(
        title = stringResource(R.string.stats_deeper_periods),
        onBack = onBack,
        spacing = 12,
        pinned = if (cars.size > 1) {
            {
                ScrollingChips {
                    AppFilterChip(stringResource(R.string.filter_all), selectedCarIds.isEmpty(), onAllCars)
                    cars.forEach { AppFilterChip(it.name, it.id in selectedCarIds, { onCar(it.id) }) }
                }
            }
        } else null,
    ) {
        periodComparisonItems(
            comparison = comparison,
            primaryFilter = primary,
            secondaryFilter = secondary,
            onEditPrimary = onEditPrimary,
            onEditSecondary = onEditSecondary,
            onSwap = onSwap,
        )
        if (comparison.hasData && breakdown.hasData) {
            item(key = "monthly_breakdown") { MonthlyBreakdownCard(breakdown, primary, secondary) }
        }
    }
}

/**
 * How the spending of each period is spread across the year.
 *
 * Whole-year periods are grouped into quarters to keep the table short; as soon as the
 * user narrows either period to specific months, the rows switch to those months — with
 * twelve quarters' worth of empty rows there would be nothing to see otherwise.
 *
 * Three columns of money became two bars per row. The question this card answers is
 * not "what was March" — that figure is in the table above — it is "which months are
 * the expensive ones, and did that shape change". A column of right-aligned euro
 * amounts hides that; two bars drawn against the same scale show it without the eye
 * doing arithmetic. The figures stay on the ends of the bars, so nothing is lost.
 */
@Composable
private fun MonthlyBreakdownCard(
    breakdown: MonthlyBreakdown,
    primaryFilter: DateFilter,
    secondaryFilter: DateFilter,
    modifier: Modifier = Modifier
) {
    val scheme = LocalAppColorScheme.current
    val byQuarter = primaryFilter.months.isEmpty() && secondaryFilter.months.isEmpty()
    val locale = Locale.getDefault()
    val rows = remember(breakdown, byQuarter, locale) {
        breakdownRows(breakdown, byQuarter, locale)
    }
    if (rows.isEmpty()) return

    // One scale for every bar on the card. Scaling each row to its own maximum
    // would make a 40 € month and a 400 € month draw the same width.
    val max = rows.maxOf { maxOf(it.primary, it.secondary) }

    StyledCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.period_comparison_monthly_breakdown),
                style = MaterialTheme.typography.titleSmall,
                color = scheme.contentPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                BreakdownLegend(
                    label = dateFilterLabel(primaryFilter),
                    color = scheme.actionPrimary
                )
                Spacer(modifier = Modifier.width(16.dp))
                BreakdownLegend(
                    label = dateFilterLabel(secondaryFilter),
                    color = scheme.contentDisabled
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            rows.forEachIndexed { index, row ->
                if (index > 0) Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = row.label,
                        modifier = Modifier.width(34.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.contentSecondary,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        BreakdownBar(
                            value = row.primary,
                            max = max,
                            color = scheme.actionPrimary
                        )
                        BreakdownBar(
                            value = row.secondary,
                            max = max,
                            color = scheme.contentDisabled
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BreakdownLegend(label: String, color: Color) {
    val scheme = LocalAppColorScheme.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(width = 14.dp, height = 4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = scheme.contentSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BreakdownBar(value: Double, max: Double, color: Color) {
    val scheme = LocalAppColorScheme.current
    val fraction = if (max > 0.0) (value / max).toFloat().coerceIn(0f, 1f) else 0f

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(scheme.backgroundSecondary)
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fraction)
                        .clip(RoundedCornerShape(4.dp))
                        .background(color)
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = value.formatMoney(0),
            modifier = Modifier.width(62.dp),
            style = AppNumbers.tag,
            color = if (value > 0.0) scheme.contentPrimary else scheme.contentDisabled,
            textAlign = TextAlign.End,
            maxLines = 1
        )
    }
}

private data class BreakdownRow(val label: String, val primary: Double, val secondary: Double)

private fun breakdownRows(
    breakdown: MonthlyBreakdown,
    byQuarter: Boolean,
    locale: Locale
): List<BreakdownRow> = if (byQuarter) {
    (1..4).map { quarter ->
        val months = (quarter * 3 - 2)..(quarter * 3)
        BreakdownRow(
            label = "Q$quarter",
            primary = months.sumOf { breakdown.primary[it] ?: 0.0 },
            secondary = months.sumOf { breakdown.secondary[it] ?: 0.0 }
        )
    }
} else {
    (breakdown.primary.keys + breakdown.secondary.keys).sorted().map { month ->
        BreakdownRow(
            label = Month.of(month).getDisplayName(TextStyle.SHORT_STANDALONE, locale)
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() },
            primary = breakdown.primary[month] ?: 0.0,
            secondary = breakdown.secondary[month] ?: 0.0
        )
    }
}

// ============================================
// Preview Composables
// ============================================

@Preview(name = "Monthly breakdown - quarters", showBackground = true, widthDp = 400)
@Composable
private fun PreviewMonthlyBreakdownQuarters() {
    CarTrackingAppTheme(darkTheme = false) {
        MonthlyBreakdownCard(
            breakdown = MonthlyBreakdown(
                primary = mapOf(1 to 210.0, 2 to 180.0, 5 to 260.0, 11 to 320.0),
                secondary = mapOf(1 to 190.0, 3 to 240.0, 6 to 205.0, 12 to 280.0)
            ),
            primaryFilter = DateFilter.of(year = 2025),
            secondaryFilter = DateFilter.of(year = 2024)
        )
    }
}

@Preview(name = "Monthly breakdown - months", showBackground = true, widthDp = 400)
@Composable
private fun PreviewMonthlyBreakdownMonths() {
    CarTrackingAppTheme(darkTheme = true) {
        MonthlyBreakdownCard(
            breakdown = MonthlyBreakdown(
                primary = mapOf(3 to 210.0, 4 to 180.0),
                secondary = mapOf(3 to 190.0, 4 to 240.0)
            ),
            primaryFilter = DateFilter(years = setOf(2025), months = setOf(3, 4)),
            secondaryFilter = DateFilter(years = setOf(2024), months = setOf(3, 4))
        )
    }
}
