package com.agcoding.cartrackingapp.presentation.cardetails.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.PeriodStatistics
import com.agcoding.cartrackingapp.domain.model.RecentPeriod
import com.agcoding.cartrackingapp.presentation.components.StyledCard
import com.agcoding.cartrackingapp.presentation.theme.CarTrackingAppTheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * How this car has been doing lately: what it cost over the last few weeks,
 * how far it went, how many times it was filled and what it drank.
 *
 * Above the card where the user picks a period, and answering without being
 * asked. The period card below can say the same thing, but only once someone
 * opens the sheet and chooses a month — and on the fourth of the month that
 * choice is between three days of records and a month that has already closed.
 * A rolling window has neither problem, which is why this card does not offer
 * to change its period: the one it has is the one worth glancing at.
 */
@Composable
fun RecentPeriodCard(
    period: RecentPeriod,
    statistics: PeriodStatistics,
    modifier: Modifier = Modifier,
) {
    val scheme = LocalAppColorScheme.current

    val datePattern = stringResource(R.string.date_format_dd_mmm)
    // The window only moves at midnight, so formatting it once per change of
    // period is enough — this is a card the user scrolls past, not one that
    // animates.
    val rangeLabel = remember(datePattern, period) {
        val format = SimpleDateFormat(datePattern, Locale.getDefault())
        format.format(Date(period.startMillis)) + " – " + format.format(Date(period.endMillis))
    }

    StyledCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = stringResource(R.string.recent_period_title, period.days),
                style = MaterialTheme.typography.titleSmall,
                color = scheme.contentPrimary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = rangeLabel,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.contentSecondary,
            )

            Spacer(Modifier.height(14.dp))

            if (!statistics.hasData) {
                Text(
                    text = stringResource(R.string.recent_period_no_data, period.days),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.contentSecondary,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                return@Column
            }

            PeriodFigures(statistics)
        }
    }
}

@Preview(showBackground = true, widthDp = 380)
@Composable
private fun RecentPeriodCardPreview() {
    CarTrackingAppTheme(darkTheme = true) {
        Column(Modifier.padding(18.dp)) {
            RecentPeriodCard(
                period = RecentPeriod(
                    startMillis = 1795644000000L,
                    endMillis = 1798235999999L,
                    days = 30,
                ),
                statistics = PeriodStatistics(
                    totalCost = 312.40,
                    fuelCost = 218.90,
                    expensesCost = 93.50,
                    totalDistance = 1480.0,
                    totalLiters = 118.4,
                    averageConsumption = 8.0,
                    averagePricePerLiter = 1.849,
                    costPerKilometer = 0.21,
                    refillCount = 3,
                    expenseCount = 2,
                ),
            )
        }
    }
}

@Preview(name = "Recent period — empty", showBackground = true, widthDp = 380)
@Composable
private fun RecentPeriodCardEmptyPreview() {
    CarTrackingAppTheme(darkTheme = true) {
        Column(Modifier.padding(18.dp)) {
            RecentPeriodCard(
                period = RecentPeriod(
                    startMillis = 1795644000000L,
                    endMillis = 1798235999999L,
                    days = 30,
                ),
                statistics = PeriodStatistics(),
            )
        }
    }
}
