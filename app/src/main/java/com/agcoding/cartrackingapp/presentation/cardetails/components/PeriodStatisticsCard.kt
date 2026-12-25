package com.agcoding.cartrackingapp.presentation.cardetails.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.DateFilter
import com.agcoding.cartrackingapp.domain.model.PeriodStatistics
import com.agcoding.cartrackingapp.presentation.components.DateFilterButton
import com.agcoding.cartrackingapp.presentation.components.StyledCard
import com.agcoding.cartrackingapp.presentation.theme.CarTrackingAppTheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme

/**
 * What this car cost over a period the user chooses — all time, a year, a
 * single month.
 *
 * The date control in the header is the shared chip, so it now reads as the
 * active period rather than as a button labelled "filter", and carries an x
 * when something is selected. That matters most here, where a surprisingly
 * small total is far more likely to be a forgotten filter than a cheap month.
 */
@Composable
fun PeriodStatisticsCard(
    statistics: PeriodStatistics,
    onDateFilterClick: () -> Unit,
    modifier: Modifier = Modifier,
    onClearDateFilter: (() -> Unit)? = null,
) {
    val scheme = LocalAppColorScheme.current

    StyledCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.period_statistics_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.contentPrimary,
                )
                DateFilterButton(
                    filter = statistics.filter,
                    onClick = onDateFilterClick,
                    onClear = onClearDateFilter,
                )
            }

            Spacer(Modifier.height(14.dp))

            if (!statistics.hasData) {
                Text(
                    text = stringResource(R.string.period_no_data),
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
private fun PeriodStatisticsCardPreview() {
    CarTrackingAppTheme(darkTheme = true) {
        Column(Modifier.padding(18.dp)) {
            PeriodStatisticsCard(
                statistics = PeriodStatistics(
                    filter = DateFilter.of(2026, 10),
                    totalCost = 988.46,
                    fuelCost = 463.0,
                    expensesCost = 525.46,
                    refillCount = 6,
                    expenseCount = 3,
                    totalDistance = 1840.0,
                    totalLiters = 136.4,
                    averageConsumption = 7.4,
                    costPerKilometer = 0.54,
                ),
                onDateFilterClick = {},
                onClearDateFilter = {},
            )
        }
    }
}
