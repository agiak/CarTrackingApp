package com.agcoding.cartrackingapp.presentation.tripdetails

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.FuelRefill
import com.agcoding.cartrackingapp.domain.model.TripStatistics
import com.agcoding.cartrackingapp.presentation.components.AppBottomSheet
import com.agcoding.cartrackingapp.presentation.components.AppConfirmDialog
import com.agcoding.cartrackingapp.presentation.components.DeletedSheet
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.HeaderIconButton
import com.agcoding.cartrackingapp.presentation.components.Kpi
import com.agcoding.cartrackingapp.presentation.components.KpiGrid
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.PrimaryButton
import com.agcoding.cartrackingapp.presentation.components.RefillRow
import com.agcoding.cartrackingapp.presentation.components.SectionCard
import com.agcoding.cartrackingapp.presentation.components.SheetHeader
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.detailGone
import com.agcoding.cartrackingapp.presentation.components.detailSkeleton
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.presentation.statistics.StatsError
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.presentation.trips.RefillPicks
import com.agcoding.cartrackingapp.presentation.trips.days
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.util.formatNumber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripDetailsScreen(
    onNavigateBack: () -> Unit,
    onRefillClick: (Long) -> Unit,
    viewModel: TripDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var asking by rememberSaveable { mutableStateOf(false) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var deleted by rememberSaveable { mutableStateOf(false) }

    val takenOut = stringResource(R.string.trip_refill_out)
    val undo = stringResource(R.string.undo)
    val failed = stringResource(R.string.refill_trip_update_failed)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                TripEvent.Deleted -> deleted = true
                TripEvent.Failed -> snackbar.showSnackbar(failed)
                is TripEvent.TakenOut -> {
                    val answer = snackbar.showSnackbar(takenOut, undo, duration = SnackbarDuration.Long)
                    if (answer == SnackbarResult.ActionPerformed) viewModel.add(setOf(event.refillId))
                }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        TripDetailsContent(
            state = state,
            onBack = onNavigateBack,
            onRefill = onRefillClick,
            onAdd = { adding = true },
            onTakeOut = viewModel::takeOut,
            onDelete = { asking = true },
            onRetry = viewModel::retry,
        )
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }

    if (asking) {
        AppConfirmDialog(
            title = stringResource(R.string.trip_delete_title),
            message = stringResource(R.string.trip_delete_body),
            confirmLabel = stringResource(R.string.delete),
            dismissLabel = stringResource(R.string.cancel),
            icon = AppIcons.Trash,
            destructive = true,
            onConfirm = {
                asking = false
                viewModel.delete()
            },
            onDismiss = { asking = false },
        )
    }
    if (adding) {
        AppBottomSheet(onDismissRequest = { adding = false }) {
            AddRefillsContent(
                refills = (state as? TripDetailsState.Ready)?.free.orEmpty(),
                onAdd = {
                    adding = false
                    viewModel.add(it)
                },
            )
        }
    }
    DeletedSheet(
        visible = deleted,
        message = stringResource(R.string.trip_deleted),
        onUndo = {
            deleted = false
            viewModel.restore()
        },
        onFinished = {
            deleted = false
            onNavigateBack()
        },
    )
}

@Composable
fun TripDetailsContent(
    state: TripDetailsState,
    onBack: () -> Unit = {},
    onRefill: (Long) -> Unit = {},
    onAdd: () -> Unit = {},
    onTakeOut: (Long) -> Unit = {},
    onDelete: () -> Unit = {},
    onRetry: () -> Unit = {},
) {
    val trip = (state as? TripDetailsState.Ready)?.trip
    Page(
        title = trip?.trip?.name ?: stringResource(R.string.detail_trip),
        meta = trip?.days(),
        onBack = onBack,
        actions = {
            if (trip != null) HeaderIconButton(AppIcons.Trash, stringResource(R.string.delete), onDelete)
        },
    ) {
        when (state) {
            TripDetailsState.Loading -> detailSkeleton()
            TripDetailsState.Missing -> detailGone(onBack)
            TripDetailsState.Failed -> item { StatsError(onRetry) }
            is TripDetailsState.Ready -> {
                item { TripFigures(state.trip) }
                state.trip.trip.description?.takeIf { it.isNotBlank() }?.let { note ->
                    item {
                        SectionCard(title = stringResource(R.string.trip_note_title)) {
                            Text(
                                note,
                                style = MaterialTheme.typography.bodyLarge,
                                color = LocalAppColorScheme.current.contentPrimary,
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                        }
                    }
                }
                item { TripRefills(state.trip, onRefill, onAdd, onTakeOut) }
            }
        }
    }
}

@Composable
private fun TripFigures(trip: TripStatistics) {
    KpiGrid(
        buildList {
            add(Kpi(stringResource(R.string.trip_cost), trip.totalCost.formatNumber(2), "€"))
            add(Kpi(stringResource(R.string.trip_distance_total), trip.totalDistance.formatNumber(0), "km"))
            add(
                Kpi(
                    stringResource(R.string.trip_consumption),
                    trip.averageConsumption.takeIf { it > 0 }?.formatNumber(1) ?: "–",
                    "L/100".takeIf { trip.averageConsumption > 0 },
                )
            )
            add(Kpi(stringResource(R.string.trip_fuel), trip.totalFuelConsumed.formatNumber(1), "L"))
        }
    )
}

@Composable
private fun TripRefills(
    trip: TripStatistics,
    onRefill: (Long) -> Unit,
    onAdd: () -> Unit,
    onTakeOut: (Long) -> Unit,
) {
    val scheme = LocalAppColorScheme.current
    SectionCard(
        title = pluralStringResource(R.plurals.refills_count, trip.refillCount, trip.refillCount),
        action = stringResource(R.string.trip_add_refills),
        onAction = onAdd,
    ) {
        if (trip.trip.refills.isEmpty()) {
            Text(
                stringResource(R.string.trip_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.contentSecondary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
        trip.trip.refills.sortedBy { it.timestamp }.forEach { refill ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RefillRow(
                    refill = refill,
                    horizontalPadding = 20.dp,
                    modifier = Modifier.weight(1f).clickable { onRefill(refill.id) },
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onTakeOut(refill.id) },
                ) {
                    Icon(
                        AppIcons.X,
                        stringResource(R.string.trip_take_out),
                        tint = scheme.contentSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun AddRefillsContent(refills: List<FuelRefill>, onAdd: (Set<Long>) -> Unit = {}) {
    var picked by remember { mutableStateOf(emptySet<Long>()) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
        SheetHeader(title = stringResource(R.string.trip_add_title))
        if (refills.isEmpty()) {
            EmptyMessage(
                icon = AppIcons.GasPump,
                title = stringResource(R.string.trip_no_refills),
                body = stringResource(R.string.trip_no_refills_body),
            )
        } else {
            RefillPicks(
                refills = refills,
                picked = picked,
                onPick = { picked = if (it in picked) picked - it else picked + it },
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(LocalAppDimens.current.radius.tile))
                    .verticalScroll(rememberScrollState()),
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                label = if (picked.isEmpty()) stringResource(R.string.trip_add_pick)
                else stringResource(R.string.trip_add_count, picked.size),
                onClick = { onAdd(picked) },
                enabled = picked.isNotEmpty(),
            )
        }
    }
}
