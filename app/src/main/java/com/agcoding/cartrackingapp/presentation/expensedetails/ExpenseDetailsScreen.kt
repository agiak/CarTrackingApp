package com.agcoding.cartrackingapp.presentation.expensedetails

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import com.agcoding.cartrackingapp.presentation.expensedetails.components.expenseDetails
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import kotlinx.coroutines.launch

@Composable
fun ExpenseDetailsScreen(
    onNavigateBack: () -> Unit,
    onEditExpense: () -> Unit,
    onReminder: () -> Unit,
    viewModel: ExpenseDetailsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val showDeleteDialog by viewModel.showDeleteDialog.collectAsStateWithLifecycle()
    var showDeleted by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val loaded = uiState as? ExpenseDetailsUiState.Success
    Box(Modifier.fillMaxSize()) {
        Page(
            title = stringResource(R.string.detail_expense),
            onBack = onNavigateBack,
            actions = {
                if (loaded != null) {
                    HeaderIconButton(AppIcons.PencilSimple, stringResource(R.string.edit), onEditExpense)
                    HeaderIconButton(AppIcons.Trash, stringResource(R.string.delete), viewModel::showDeleteDialog)
                }
            },
        ) {
            when (val state = uiState) {
                ExpenseDetailsUiState.Loading -> detailSkeleton()
                ExpenseDetailsUiState.Missing -> detailGone(onNavigateBack)
                is ExpenseDetailsUiState.Success ->
                    expenseDetails(state.expense, state.carName, state.carPlate, state.next, onReminder)
            }
        }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }

    DeletedSheet(
        visible = showDeleted,
        message = stringResource(R.string.expense_deleted),
        onUndo = {
            showDeleted = false
            viewModel.restoreExpense()
        },
        onFinished = {
            showDeleted = false
            onNavigateBack()
        },
    )

    if (showDeleteDialog) {
        AppConfirmDialog(
            title = stringResource(R.string.delete_expense_title),
            message = stringResource(R.string.delete_expense_confirm),
            confirmLabel = stringResource(R.string.delete),
            dismissLabel = stringResource(R.string.cancel),
            icon = AppIcons.Trash,
            destructive = true,
            // See RefillDetailsScreen: the delete used to wait on an undo
            // snackbar awaited in this screen's own scope, so leaving the
            // screen cancelled it and nothing was ever deleted.
            onConfirm = {
                viewModel.deleteExpense(
                    onSuccess = { showDeleted = true },
                    onError = {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.expense_delete_failed)
                            )
                        }
                    },
                )
            },
            onDismiss = { viewModel.hideDeleteDialog() }
        )
    }
}
