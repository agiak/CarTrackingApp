package com.agcoding.cartrackingapp.presentation.notifications

import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.AppConfirmDialog
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.HeaderIconButton
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.detailSkeleton
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.statistics.StatsError
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons

@Composable
fun NotificationHistoryScreen(
    onNavigateBack: () -> Unit,
    viewModel: NotificationHistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    NotificationHistoryContent(state, onNavigateBack, viewModel::clearHistory, viewModel::retry)
}

@Composable
fun NotificationHistoryContent(
    state: NotificationHistoryUiState,
    onNavigateBack: () -> Unit = {},
    onClear: () -> Unit = {},
    onRetry: () -> Unit = {},
) {
    var clearing by rememberSaveable { mutableStateOf(false) }
    Page(
        title = stringResource(R.string.alerts_history_title),
        onBack = onNavigateBack,
        spacing = 0,
        actions = {
            if (state is NotificationHistoryUiState.Success) {
                HeaderIconButton(AppIcons.Trash, stringResource(R.string.alerts_history_clear), { clearing = true })
            }
        },
    ) {
        when (state) {
            NotificationHistoryUiState.Loading -> detailSkeleton()
            NotificationHistoryUiState.Empty -> item {
                EmptyMessage(
                    icon = AppIcons.Bell,
                    title = stringResource(R.string.alerts_received_none),
                    body = stringResource(R.string.alerts_history_none_body),
                )
            }
            is NotificationHistoryUiState.Error -> item { StatsError(onRetry) }
            is NotificationHistoryUiState.Success ->
                items(state.notifications, key = { it.id }) { ReceivedRow(it) }
        }
    }
    if (clearing) {
        AppConfirmDialog(
            title = stringResource(R.string.alerts_history_clear_title),
            message = stringResource(R.string.alerts_history_clear_body),
            confirmLabel = stringResource(R.string.alerts_history_clear),
            onConfirm = {
                clearing = false
                onClear()
            },
            onDismiss = { clearing = false },
            icon = AppIcons.Trash,
            destructive = true,
        )
    }
}
