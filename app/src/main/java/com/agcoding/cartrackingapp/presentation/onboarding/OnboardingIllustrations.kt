package com.agcoding.cartrackingapp.presentation.onboarding

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.shared.ui.tokens.AppNumbers
import com.agcoding.cartrackingapp.util.formatMoney
import com.agcoding.cartrackingapp.util.formatNumber

private const val ODO = 145_678.0
private const val TRIP = 494.0

/**
 * What each page of the guide is talking about, drawn on the stage colour.
 *
 * Drawn and not bundled as images, so they wear whichever palette is chosen
 * and there is nothing to export at five densities.
 */
@Composable
fun GuidePicture(page: Int, moving: Boolean = true) = when (page) {
    0 -> Dashboard(wanted = Reading.ODO)
    1 -> RefillPicture(moving)
    2 -> CostsPicture()
    else -> ResultPicture()
}

private enum class Reading { ODO, TRIP }

/**
 * The two readings of a dashboard and which one to write. Both are shown
 * because the mistake to prevent is typing the other number.
 */
@Composable
private fun Dashboard(wanted: Reading, trip: Double = TRIP) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(LocalAppDimens.current.radius.card))
            .background(Color(0xFF0E1412)).padding(8.dp),
    ) {
        Readout(R.string.guide_odo, ODO.formatNumber(0), wanted == Reading.ODO, R.string.guide_odo_is)
        Readout(R.string.guide_trip, trip.formatNumber(1), wanted == Reading.TRIP, R.string.guide_trip_is)
    }
}

@Composable
private fun Readout(name: Int, digits: String, wanted: Boolean, otherwise: Int) {
    val scheme = LocalAppColorScheme.current
    val ink = if (wanted) scheme.onSelected else Color(0xFFA9B5B1)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (wanted) scheme.selected else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(stringResource(name), style = MaterialTheme.typography.labelMedium, color = ink, modifier = Modifier.width(44.dp))
        Text(digits, style = AppNumbers.tile, color = ink)
        Spacer(Modifier.width(12.dp))
        Text(
            stringResource(if (wanted) R.string.guide_write_this else otherwise),
            style = MaterialTheme.typography.labelMedium,
            color = ink,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Three numbers, then the reset. The trip really does fall to zero and start
 * again: it is the one instruction people get wrong by not doing it at all.
 */
@Composable
private fun RefillPicture(moving: Boolean) {
    val still = LocalInspectionMode.current || !moving
    val trip = if (still) TRIP else {
        val loop = rememberInfiniteTransition(label = "trip")
        val phase = loop.animateFloat(
            0f, 1f, infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "phase",
        )
        // Mostly the distance driven, then zero just long enough to be read.
        val driven by remember { derivedStateOf { phase.value < .7f } }
        if (driven) TRIP else 0.0
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StageTile(34.1.formatNumber(1), stringResource(R.string.guide_litres), Modifier.weight(1f))
            StageTile(62.4.formatNumber(2), stringResource(R.string.guide_euros), Modifier.weight(1f))
            StageTile(TRIP.formatNumber(0), stringResource(R.string.guide_trip_km), Modifier.weight(1f))
        }
        Dashboard(wanted = Reading.TRIP, trip = trip)
    }
}

@Composable
private fun StageTile(value: String, label: String, modifier: Modifier = Modifier) {
    val scheme = LocalAppColorScheme.current
    Column(
        modifier.clip(RoundedCornerShape(LocalAppDimens.current.radius.tile)).background(scheme.stageChip)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(value, style = AppNumbers.tile, color = scheme.onStage, maxLines = 1)
        Text(label, style = MaterialTheme.typography.bodySmall, color = scheme.onStage, maxLines = 1)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CostsPicture() {
    val scheme = LocalAppColorScheme.current
    Column {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                AppIcons.Wrench to R.string.guide_chip_service,
                AppIcons.Drop to R.string.guide_chip_wash,
                AppIcons.Tire to R.string.guide_chip_tyres,
                AppIcons.ShieldCheck to R.string.guide_chip_insurance,
            ).forEach { (icon, label) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(scheme.stageChip)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Icon(icon, null, tint = scheme.onStage, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(label), style = MaterialTheme.typography.labelLarge, color = scheme.onStage)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(LocalAppDimens.current.radius.card))
                .background(scheme.selected).padding(16.dp),
        ) {
            Icon(AppIcons.Bell, null, tint = scheme.onSelected, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    stringResource(R.string.guide_next_service),
                    style = MaterialTheme.typography.titleSmall, color = scheme.onSelected,
                )
                Text(
                    stringResource(R.string.guide_next_service_when),
                    style = MaterialTheme.typography.bodyMedium, color = scheme.onSelected,
                )
            }
        }
    }
}

@Composable
private fun ResultPicture() {
    val scheme = LocalAppColorScheme.current
    val bars = listOf(.52f, .3f, .64f, .44f, .96f, .54f, .75f)
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StageTile(6.8.formatNumber(1), stringResource(R.string.guide_consumption), Modifier.weight(1f))
            StageTile(.2.formatMoney(), stringResource(R.string.guide_per_km), Modifier.weight(1f))
        }
        Spacer(Modifier.height(20.dp))
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().height(110.dp),
        ) {
            bars.forEachIndexed { index, share ->
                Box(
                    Modifier.weight(1f).fillMaxHeight(share)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(if (index == bars.lastIndex) scheme.selected else scheme.stageBar)
                )
            }
        }
    }
}
