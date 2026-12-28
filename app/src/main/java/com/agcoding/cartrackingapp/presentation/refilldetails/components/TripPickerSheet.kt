@file:OptIn(ExperimentalMaterial3Api::class)

package com.agcoding.cartrackingapp.presentation.refilldetails.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.Trip
import com.agcoding.cartrackingapp.presentation.components.ActionRow
import com.agcoding.cartrackingapp.presentation.components.AppBottomSheet
import com.agcoding.cartrackingapp.presentation.components.SheetHeader
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.detail
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import kotlin.math.max

/**
 * Picks the trip a refill belongs to.
 *
 * Only the refill's own car has trips worth offering. A refill is in at most one
 * trip, so picking another moves it, and the one it is in now wears the colour.
 */
@Composable
fun TripPickerSheet(
    trips: List<Trip>,
    currentTripId: Long?,
    onTripSelected: (Trip) -> Unit,
    onCreateNewTrip: () -> Unit,
    onRemoveFromTrip: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        TripPickerContent(trips, currentTripId, onTripSelected, onCreateNewTrip, onRemoveFromTrip)
    }
}

@Composable
fun TripPickerContent(
    trips: List<Trip>,
    currentTripId: Long?,
    onTripSelected: (Trip) -> Unit,
    onCreateNewTrip: () -> Unit,
    onRemoveFromTrip: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 24.dp)) {
        SheetHeader(
            title = stringResource(R.string.trip_which),
            subtitle = stringResource(R.string.trip_which_body),
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        if (trips.isEmpty()) {
            Text(
                stringResource(R.string.trip_picker_none),
                style = MaterialTheme.typography.bodyLarge,
                color = LocalAppColorScheme.current.contentSecondary,
                modifier = Modifier.padding(12.dp),
            )
        } else {
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                trips.forEach { trip ->
                    ActionRow(
                        icon = AppIcons.MapTrifold,
                        title = trip.name,
                        detail = pluralStringResource(R.plurals.refills_count, trip.refills.size, trip.refills.size),
                        selected = trip.id == currentTripId,
                        onClick = { onTripSelected(trip) },
                    )
                }
            }
        }
        ActionRow(AppIcons.Plus, stringResource(R.string.trip_new), onCreateNewTrip)
        if (currentTripId != null) {
            ActionRow(AppIcons.X, stringResource(R.string.trip_take_out), onRemoveFromTrip, destructive = true)
        }
    }
}
