package com.agcoding.cartrackingapp.presentation.cardetails.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.PeriodStatistics
import com.agcoding.cartrackingapp.presentation.components.Kpi
import com.agcoding.cartrackingapp.presentation.components.KpiGrid
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppNumbers
import com.agcoding.cartrackingapp.util.formatMoney
import com.agcoding.cartrackingapp.util.formatNumber

/**
 * What a period cost and what the car did in it: the spend, then the figures.
 *
 * Shared by the two cards on the car's screen that answer that question for
 * different periods — [PeriodStatisticsCard] for a period the user picks and
 * [RecentPeriodCard] for the last few weeks. One definition so that the same
 * figure cannot be labelled or rounded one way in one card and another way in
 * the other.
 *
 * The caller owns the heading and the empty state, because those are the parts
 * that genuinely differ: one names a month, the other names a span of days.
 */
@Composable
fun PeriodFigures(
    statistics: PeriodStatistics,
    modifier: Modifier = Modifier,
) {
    val scheme = LocalAppColorScheme.current
    val dimens = LocalAppDimens.current

    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.stat_total_spent),
            style = MaterialTheme.typography.labelLarge,
            color = scheme.contentSecondary,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            // Between a tile figure and a hero one: this is a section of the
            // screen, not the screen's answer, so it must not outshout the
            // car's own total spending above it.
            text = statistics.totalCost.formatMoney(),
            style = AppNumbers.hero.copy(fontSize = 30.sp, lineHeight = 36.sp),
            color = scheme.actionPrimary,
            maxLines = 1,
        )

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(thickness = dimens.size.divider, color = scheme.borderDefault)
        Spacer(Modifier.height(14.dp))

        KpiGrid(
            items = listOf(
                Kpi(
                    // The count rides along with the label rather than as a
                    // caption under the value: "Fuel cost (12)" is one line
                    // and keeps every cell in the grid the same height.
                    label = stringResource(R.string.fuel_cost) +
                        " (${statistics.refillCount})",
                    value = statistics.fuelCost.formatMoney(),
                ),
                Kpi(
                    label = stringResource(R.string.expenses) +
                        " (${statistics.expenseCount})",
                    value = statistics.expensesCost.formatMoney(),
                ),
                Kpi(
                    label = stringResource(R.string.distance),
                    value = statistics.totalDistance.toInt().toLong().formatNumber(),
                    unit = "km",
                ),
                Kpi(
                    label = stringResource(R.string.stat_liters),
                    value = statistics.totalLiters.formatNumber(1),
                    unit = "L",
                ),
                Kpi(
                    label = stringResource(R.string.avg_consumption),
                    value = if (statistics.averageConsumption > 0) {
                        statistics.averageConsumption.formatNumber(1)
                    } else {
                        stringResource(R.string.not_available)
                    },
                    unit = if (statistics.averageConsumption > 0) "L/100" else null,
                ),
                Kpi(
                    label = stringResource(R.string.cost_per_km),
                    value = if (statistics.costPerKilometer > 0) {
                        statistics.costPerKilometer.formatMoney()
                    } else {
                        stringResource(R.string.not_available)
                    },
                ),
            ),
        )
    }
}
