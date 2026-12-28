package com.agcoding.cartrackingapp.presentation.refilldetails.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.usecase.refill.RefillDetails
import com.agcoding.cartrackingapp.presentation.components.AmountCard
import com.agcoding.cartrackingapp.presentation.components.FactRow
import com.agcoding.cartrackingapp.presentation.components.InfoLine
import com.agcoding.cartrackingapp.presentation.components.Kpi
import com.agcoding.cartrackingapp.presentation.components.KpiGrid
import com.agcoding.cartrackingapp.presentation.components.SectionCard
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.consumption
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.util.formatNumber
import kotlin.math.abs
import kotlin.math.roundToInt

/** One refill: what it cost, whether the tank went far, and where it belongs. */
fun LazyListScope.refillDetails(
    details: RefillDetails,
    address: String?,
    tripName: String?,
    onTrip: () -> Unit,
    onMap: () -> Unit,
) {
    val refill = details.refill
    item {
        AmountCard(refill.timestamp, AppIcons.GasPump, refill.amountPaid) {
            refill.consumption()?.let { consumption ->
                HorizontalDivider(
                    color = LocalAppColorScheme.current.surfaceTrack,
                    modifier = Modifier.padding(vertical = 14.dp),
                )
                Verdict(consumption, details.car?.averageConsumption, details.car?.totalRefills ?: 0)
            }
        }
    }
    item {
        KpiGrid(
            listOf(
                Kpi(stringResource(R.string.detail_liters), refill.litersAdded.formatNumber(1), "L", icon = AppIcons.Drop),
                Kpi(stringResource(R.string.detail_price), refill.pricePerLiter.formatNumber(3), "€", icon = AppIcons.Receipt),
                Kpi(
                    stringResource(R.string.detail_trip_distance), refill.tripDistance.formatNumber(0), "km",
                    icon = AppIcons.RoadHorizon,
                ),
                Kpi(
                    stringResource(R.string.detail_odometer), refill.odometerReading.formatNumber(0), "km",
                    icon = AppIcons.Gauge,
                ),
            )
        )
    }
    if (refill.tripDistance > 0) {
        item {
            SectionCard(title = stringResource(R.string.detail_came_to)) {
                FactRow(
                    stringResource(R.string.detail_per_km),
                    "${(refill.amountPaid / refill.tripDistance).formatNumber(3)} €",
                )
                if (refill.litersAdded > 0) {
                    FactRow(
                        stringResource(R.string.detail_per_liter),
                        "${(refill.tripDistance / refill.litersAdded).formatNumber(1)} km",
                    )
                }
            }
        }
    }
    item {
        InfoLine(
            AppIcons.MapTrifold,
            stringResource(R.string.detail_trip),
            tripName ?: stringResource(R.string.detail_trip_none),
            onClick = onTrip,
        )
    }
    val hasPin = refill.location != null
    if (hasPin || !address.isNullOrBlank()) {
        item {
            InfoLine(
                AppIcons.MapPin,
                stringResource(R.string.detail_station),
                address?.takeIf { it.isNotBlank() } ?: stringResource(R.string.detail_station_unknown),
                trailing = AppIcons.ArrowSquareOut,
                onClick = onMap.takeIf { hasPin },
            )
        }
    }
    details.car?.let { car ->
        item {
            InfoLine(
                AppIcons.CarProfile,
                stringResource(R.string.detail_car),
                listOf(car.name, car.licensePlate).filter { it.isNotBlank() }.joinToString(" · "),
            )
        }
    }
    refill.notes?.takeIf { it.isNotBlank() }?.let { note ->
        item { InfoLine(AppIcons.Note, stringResource(R.string.detail_note), note) }
    }
}

/** This tank against the car's own average. With one refill there is none, so none is claimed. */
@Composable
private fun Verdict(consumption: Double, average: Double?, refills: Int) {
    val scheme = LocalAppColorScheme.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.stats_consumption),
            style = MaterialTheme.typography.bodyLarge,
            color = scheme.contentPrimary,
            modifier = Modifier.weight(1f),
        )
        Text(
            "${consumption.formatNumber(1)} L/100",
            style = MaterialTheme.typography.titleLarge,
            color = scheme.contentPrimary,
        )
    }
    if (average == null || average <= 0 || refills < 2) {
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.detail_first),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.contentSecondary,
        )
        return
    }
    val percent = ((consumption - average) / average * 100).roundToInt()
    val usual = abs(percent) < 5
    val (container, ink) = when {
        usual -> scheme.backgroundSecondary to scheme.contentPrimary
        percent < 0 -> scheme.selected to scheme.onSelected
        else -> scheme.statusWarningSubtle to scheme.onWarningContainer
    }
    Spacer(Modifier.height(8.dp))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            .background(container)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Icon(
            when {
                usual -> AppIcons.Check
                percent < 0 -> AppIcons.TrendDown
                else -> AppIcons.TrendUp
            },
            null,
            tint = ink,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            when {
                usual -> stringResource(R.string.detail_average_same, average.formatNumber(1))
                percent < 0 -> stringResource(R.string.detail_average_better, abs(percent))
                else -> stringResource(R.string.detail_average_worse, percent)
            },
            style = MaterialTheme.typography.labelLarge,
            color = ink,
        )
    }
}
