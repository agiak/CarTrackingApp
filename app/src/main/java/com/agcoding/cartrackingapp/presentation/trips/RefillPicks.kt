package com.agcoding.cartrackingapp.presentation.trips

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.FuelRefill
import com.agcoding.cartrackingapp.presentation.components.AppTextButton
import com.agcoding.cartrackingapp.presentation.components.RefillRow
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens

private const val STEP = 15

/**
 * Refills to pick from, many at once. The picked ones wear the colour, as every
 * other choice in the app does. Shown a few at a time: a car with years behind
 * it has hundreds, and a trip is nearly always made of the latest ones.
 */
@Composable
fun RefillPicks(
    refills: List<FuelRefill>,
    picked: Set<Long>,
    onPick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = LocalAppColorScheme.current
    var shown by rememberSaveable { mutableIntStateOf(STEP) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        refills.take(shown).forEach { refill ->
            val on = refill.id in picked
            RefillRow(
                refill = refill,
                container = if (on) scheme.backgroundCard else scheme.backgroundSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(LocalAppDimens.current.radius.tile))
                    .background(if (on) scheme.actionSecondary else scheme.backgroundCard)
                    .toggleable(value = on, role = Role.Checkbox, onValueChange = { onPick(refill.id) }),
            )
        }
        if (refills.size > shown) {
            AppTextButton(
                label = stringResource(R.string.trip_older_refills),
                onClick = { shown += STEP },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
