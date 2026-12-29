package com.agcoding.cartrackingapp.presentation.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.RefillRow
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.home.ListSkeleton
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons

/**
 * Every refill at one station, under the filters the stations list was using.
 *
 * Deliberately not the Transactions tab with a station filter bolted on: that
 * screen is a bottom-nav destination the user returns to with its own filters
 * set, and pushing a station into it would either clobber those or leave the
 * list silently narrowed the next time they opened it.
 */
@Composable
fun StationRefillsScreen(
    onNavigateBack: () -> Unit,
    onRefillClick: (Long) -> Unit,
    viewModel: StationRefillsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    StationRefillsContent(state, onNavigateBack, onRefillClick)
}

@Composable
fun StationRefillsContent(
    state: StationRefillsUiState,
    onBack: () -> Unit = {},
    onRefill: (Long) -> Unit = {},
) {
    val scheme = LocalAppColorScheme.current
    Page(
        title = state.stationName.ifBlank {
            stringResource(if (state.isLoading) R.string.station_refills_title else R.string.fuel_stations_unknown)
        },
        meta = state.stationAddress,
        onBack = onBack,
    ) {
        when {
            state.isLoading -> item { ListSkeleton() }
            state.refills.isEmpty() -> item {
                EmptyMessage(icon = AppIcons.GasPump, title = stringResource(R.string.fuel_stations_empty))
            }
            else -> items(state.refills, key = { it.id }) { refill ->
                RefillRow(
                    refill = refill,
                    extra = state.carNameFor(refill).takeIf { state.cars.size > 1 },
                    modifier = Modifier
                        .clip(RoundedCornerShape(LocalAppDimens.current.radius.card))
                        .background(scheme.backgroundCard)
                        .clickable { onRefill(refill.id) },
                )
            }
        }
    }
}
