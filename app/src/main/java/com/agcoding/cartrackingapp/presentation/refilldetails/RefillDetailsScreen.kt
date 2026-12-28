package com.agcoding.cartrackingapp.presentation.refilldetails

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.datastore.preferences.core.edit
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.AppConfirmDialog
import com.agcoding.cartrackingapp.presentation.components.DeletedSheet
import com.agcoding.cartrackingapp.presentation.components.HeaderIconButton
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.detailGone
import com.agcoding.cartrackingapp.presentation.components.detailSkeleton
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.presentation.refilldetails.components.NewTripSheet
import com.agcoding.cartrackingapp.presentation.refilldetails.components.TripCreatedSheet
import com.agcoding.cartrackingapp.presentation.refilldetails.components.TripPickerSheet
import com.agcoding.cartrackingapp.presentation.refilldetails.components.refillDetails
import com.agcoding.cartrackingapp.presentation.statistics.StatsError
import com.agcoding.cartrackingapp.presentation.theme.CarTrackingAppTheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import kotlinx.coroutines.launch

@Composable
fun RefillDetailsScreen(
    onNavigateBack: () -> Unit,
    onEditClick: () -> Unit = {},
    viewModel: RefillDetailsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val showDeleteDialog by viewModel.showDeleteDialog.collectAsStateWithLifecycle()
    var showDeleted by remember { mutableStateOf(false) }
    val trips by viewModel.trips.collectAsStateWithLifecycle()
    val currentTrip by viewModel.currentTrip.collectAsStateWithLifecycle()
    val tripMessage by viewModel.tripMessage.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showTripPicker by remember { mutableStateOf(false) }
    var showNewTripSheet by remember { mutableStateOf(false) }
    var createdTripName by remember { mutableStateOf<String?>(null) }

    // Report the outcome of a trip action once, then clear it so it cannot repeat on
    // the next recomposition. A newly created trip gets the success sheet instead of a
    // snackbar — one confirmation per action, never both.
    LaunchedEffect(tripMessage) {
        when (val message = tripMessage) {
            null -> return@LaunchedEffect
            is TripActionMessage.Created -> createdTripName = message.tripName
            is TripActionMessage.Assigned -> snackbarHostState.showSnackbar(
                message = context.getString(R.string.refill_added_to_trip, message.tripName),
                duration = SnackbarDuration.Short
            )

            TripActionMessage.Removed -> snackbarHostState.showSnackbar(
                message = context.getString(R.string.refill_removed_from_trip),
                duration = SnackbarDuration.Short
            )

            TripActionMessage.Failed -> snackbarHostState.showSnackbar(
                message = context.getString(R.string.refill_trip_update_failed),
                duration = SnackbarDuration.Short
            )
        }
        viewModel.clearTripMessage()
    }

    val loaded = uiState as? RefillDetailsUiState.Success
    Box(Modifier.fillMaxSize()) {
        Page(
            title = stringResource(R.string.detail_refill),
            onBack = onNavigateBack,
            actions = {
                if (loaded != null) {
                    HeaderIconButton(AppIcons.PencilSimple, stringResource(R.string.edit), onEditClick)
                    HeaderIconButton(AppIcons.Trash, stringResource(R.string.delete), viewModel::showDeleteDialog)
                }
            },
        ) {
            when (val state = uiState) {
                RefillDetailsUiState.Loading -> detailSkeleton()
                RefillDetailsUiState.Missing -> detailGone(onNavigateBack)
                RefillDetailsUiState.Failed -> item { StatsError(onRetry = viewModel::retry) }
                is RefillDetailsUiState.Success -> refillDetails(
                    details = state.details,
                    address = state.addressString,
                    tripName = currentTrip?.name,
                    onTrip = { showTripPicker = true },
                    onMap = {
                        state.details.refill.location?.let { openGoogleMaps(context, it.latitude, it.longitude) }
                    },
                )
            }
        }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())

        if (showTripPicker) {
            TripPickerSheet(
                trips = trips,
                currentTripId = currentTrip?.id,
                onTripSelected = { trip ->
                    showTripPicker = false
                    viewModel.assignToTrip(trip)
                },
                onCreateNewTrip = {
                    showTripPicker = false
                    showNewTripSheet = true
                },
                onRemoveFromTrip = {
                    showTripPicker = false
                    viewModel.removeFromTrip()
                },
                onDismiss = { showTripPicker = false }
            )
        }

        if (showNewTripSheet) {
            NewTripSheet(
                onCreate = { name, description ->
                    showNewTripSheet = false
                    viewModel.createTripAndAssign(name, description)
                },
                onDismiss = { showNewTripSheet = false }
            )
        }

        createdTripName?.let { tripName ->
            TripCreatedSheet(
                tripName = tripName,
                onFinished = { createdTripName = null }
            )
        }

        if (showDeleteDialog) {
            AppConfirmDialog(
                title = stringResource(R.string.delete_refill_title),
                message = stringResource(R.string.delete_refill_confirm),
                confirmLabel = stringResource(R.string.delete),
                dismissLabel = stringResource(R.string.cancel),
                icon = AppIcons.Trash,
                destructive = true,
                // Deletes on confirm, rather than after an undo snackbar has
                // run its course. That snackbar was shown by this screen and
                // awaited in this screen's scope, so going back — which is
                // what anyone does once a dialog says the refill is gone —
                // cancelled the wait and the refill was never deleted at all.
                onConfirm = {
                    viewModel.deleteRefill(
                        onSuccess = { showDeleted = true },
                        onError = {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    context.getString(R.string.refill_delete_failed)
                                )
                            }
                        },
                    )
                },
                onDismiss = { viewModel.hideDeleteDialog() }
            )
        }
    }

    // A modal sheet, so where it sits in the tree does not decide what it
    // covers: the scrim takes the top bar with it either way.
    DeletedSheet(
        visible = showDeleted,
        message = stringResource(R.string.refill_deleted),
        onUndo = {
            showDeleted = false
            viewModel.restoreRefill()
        },
        onFinished = {
            showDeleted = false
            onNavigateBack()
        },
    )
}

private fun openGoogleMaps(context: Context, latitude: Double, longitude: Double) {
    val gmmIntentUri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude")
    val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
    mapIntent.setPackage("com.google.android.apps.maps")

    // Check if Google Maps is installed
    if (mapIntent.resolveActivity(context.packageManager) != null) {
        context.startActivity(mapIntent)
    } else {
        // Fallback to browser if Google Maps is not installed
        val browserIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/maps/search/?api=1&query=$latitude,$longitude")
        )
        context.startActivity(browserIntent)
    }
}

@Preview(showBackground = true)
@Composable
private fun RefillDetailsScreenPreview() {
    CarTrackingAppTheme {
        RefillDetailsScreen(
            onNavigateBack = {},
            onEditClick = {}
        )
    }
}

