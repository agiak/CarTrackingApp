package com.agcoding.cartrackingapp.presentation.cloud.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.cloud.domain.model.CloudMode
import com.agcoding.cartrackingapp.presentation.cloud.auth.CloudAuthMode
import com.agcoding.cartrackingapp.presentation.cloud.messageRes
import com.agcoding.cartrackingapp.presentation.components.ActionRow
import com.agcoding.cartrackingapp.presentation.components.AppBottomSheet
import com.agcoding.cartrackingapp.presentation.components.AppTextButton
import com.agcoding.cartrackingapp.presentation.components.AppTextField
import com.agcoding.cartrackingapp.presentation.components.Banner
import com.agcoding.cartrackingapp.presentation.components.BannerTone
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.FactRow
import com.agcoding.cartrackingapp.presentation.components.LinkRow
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.PrimaryButton
import com.agcoding.cartrackingapp.presentation.components.SectionCard
import com.agcoding.cartrackingapp.presentation.components.SectionLabel
import com.agcoding.cartrackingapp.presentation.components.SheetHeader
import com.agcoding.cartrackingapp.presentation.components.TonalButton
import com.agcoding.cartrackingapp.presentation.components.asMoment
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.detail
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.shared.ui.brand.RoadProgress
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.util.formatNumber

data class AccountActions(
    val onBack: () -> Unit = {},
    val onAuth: (CloudAuthMode) -> Unit = {},
    val onSync: () -> Unit = {},
    val onPassword: () -> Unit = {},
    val onSignOut: () -> Unit = {},
    val onDelete: () -> Unit = {},
)

/**
 * The account: what is safe, since when, and the ways out of it.
 *
 * Nothing else in the app depends on there being one. It is a backup and not a
 * wall, and the empty state says so.
 */
@Composable
fun CloudAccountScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAuth: (CloudAuthMode) -> Unit,
    onNavigateToChangePassword: () -> Unit,
    /** Back to the question they started from: account, or no account? */
    onSignedOut: () -> Unit = {},
    viewModel: CloudAccountViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.message) {
        if (state.message == CloudAccountMessage.SignedOut) {
            viewModel.consumeMessage()
            onSignedOut()
        }
    }

    AccountContent(
        state = state,
        actions = AccountActions(
            onBack = onNavigateBack,
            onAuth = onNavigateToAuth,
            onSync = {
                viewModel.consumeMessage()
                viewModel.syncNow()
            },
            onPassword = onNavigateToChangePassword,
            onSignOut = { viewModel.openDialog(CloudAccountDialog.SignOut) },
            onDelete = { viewModel.openDialog(CloudAccountDialog.DeleteAccount) },
        ),
    )

    val error = state.error?.let { stringResource(it.messageRes()) }
    when (state.dialog) {
        CloudAccountDialog.SignOut ->
            LeaveSheet(false, state.isBusy, error, viewModel::confirmSignOut, viewModel::closeDialog)
        CloudAccountDialog.DeleteAccount ->
            LeaveSheet(true, state.isBusy, error, viewModel::confirmDeleteAccount, viewModel::closeDialog)
        null -> Unit
    }
}

@Composable
fun AccountContent(state: CloudAccountUiState, actions: AccountActions = AccountActions()) {
    val scheme = LocalAppColorScheme.current
    val session = state.cloudState.session

    Page(title = stringResource(R.string.account_title), onBack = actions.onBack, spacing = 0) {
        if (!state.cloudState.isSignedIn) {
            if (state.message == CloudAccountMessage.AccountDeleted) {
                item { Banner(stringResource(R.string.cloud_account_deleted), AppIcons.CheckCircle) }
            }
            item {
                EmptyMessage(
                    icon = AppIcons.UserCircle,
                    title = stringResource(R.string.account_none_title),
                    body = stringResource(R.string.account_none_body),
                    actionLabel = stringResource(R.string.account_create),
                    onAction = { actions.onAuth(CloudAuthMode.SignUp) },
                )
            }
            item {
                AppTextButton(
                    stringResource(R.string.account_have_one),
                    { actions.onAuth(CloudAuthMode.SignIn) },
                    Modifier.fillMaxWidth(),
                )
            }
            return@Page
        }

        if (session?.mustChangePassword == true) {
            item {
                Banner(
                    title = stringResource(R.string.cloud_change_password_forced_title),
                    body = stringResource(R.string.account_temporary),
                    icon = AppIcons.Key,
                    tone = BannerTone.WARNING,
                    actionLabel = stringResource(R.string.cloud_change_password_title),
                    onClick = actions.onPassword,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
        }
        // While a dialog is open the same error is shown there.
        if (state.error != null && state.dialog == null && state.mode != CloudMode.SYNC_ERROR) {
            item {
                Banner(
                    title = stringResource(R.string.account_sync_failed),
                    body = stringResource(state.error.messageRes()),
                    icon = AppIcons.CloudSlash,
                    tone = BannerTone.ERROR,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
        }
        item { SyncCard(state, actions.onSync) }

        item {
            SectionLabel(
                listOfNotNull(state.displayName?.ifBlank { null }, session?.email).joinToString(" · "),
                Modifier.padding(top = 24.dp, bottom = 4.dp),
            )
        }
        item {
            LinkRow(
                AppIcons.Key, stringResource(R.string.cloud_change_password_title), actions.onPassword,
                detail = stringResource(R.string.account_password_detail), horizontalPadding = 0,
            )
        }
        item {
            LinkRow(
                AppIcons.SignOut, stringResource(R.string.cloud_sign_out), actions.onSignOut,
                detail = stringResource(R.string.account_sign_out_detail), horizontalPadding = 0,
            )
        }
        item {
            ActionRow(
                AppIcons.Trash, stringResource(R.string.cloud_delete_account), actions.onDelete,
                detail = stringResource(R.string.account_delete_detail),
                destructive = true,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

@Composable
private fun SyncCard(state: CloudAccountUiState, onSync: () -> Unit) {
    val scheme = LocalAppColorScheme.current
    val syncing = state.isBusy && state.dialog == null || state.mode == CloudMode.SYNCING
    val waiting = state.cloudState.hasPendingChanges
    val title = when {
        !state.dataSyncAvailable -> R.string.cloud_mode_account_only_title
        syncing -> R.string.account_syncing
        state.mode == CloudMode.NO_INTERNET -> R.string.account_offline
        state.mode == CloudMode.SYNC_ERROR -> R.string.account_sync_failed
        waiting -> R.string.account_waiting
        else -> R.string.account_all_safe
    }
    val note = when {
        !state.dataSyncAvailable -> R.string.cloud_mode_account_only_desc
        state.mode == CloudMode.NO_INTERNET -> R.string.account_offline_body
        state.mode == CloudMode.SYNC_ERROR -> state.error?.messageRes() ?: R.string.account_failed_body
        state.message == CloudAccountMessage.NothingToSync -> R.string.account_nothing_new
        else -> null
    }
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                stringResource(title),
                style = MaterialTheme.typography.titleMedium,
                color = scheme.contentPrimary,
                modifier = Modifier.weight(1f),
            )
            Icon(
                when {
                    syncing -> AppIcons.ArrowsClockwise
                    state.mode == CloudMode.NO_INTERNET || state.mode == CloudMode.SYNC_ERROR -> AppIcons.CloudSlash
                    waiting -> AppIcons.CloudArrowUp
                    else -> AppIcons.CloudCheck
                },
                null, tint = scheme.contentPrimary, modifier = Modifier.size(24.dp),
            )
        }
        if (note != null) {
            Text(
                stringResource(note),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.contentSecondary,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        state.stats?.let {
            FactRow(stringResource(R.string.cloud_summary_cars), it.cars.toDouble().formatNumber(0))
            FactRow(stringResource(R.string.cloud_summary_refills), it.refills.toDouble().formatNumber(0))
            FactRow(stringResource(R.string.cloud_summary_expenses), it.expenses.toDouble().formatNumber(0))
            FactRow(stringResource(R.string.cloud_summary_trips), it.trips.toDouble().formatNumber(0))
        }
        FactRow(
            stringResource(R.string.account_last_sync),
            state.cloudState.lastSyncAt?.asMoment() ?: stringResource(R.string.account_never),
        )
        state.progress?.takeIf { syncing }?.let {
            Spacer(Modifier.height(8.dp))
            RoadProgress(it.fraction, Modifier.padding(horizontal = 20.dp))
        }
        Spacer(Modifier.height(12.dp))
        TonalButton(
            stringResource(R.string.account_sync_now), onSync,
            modifier = Modifier.padding(horizontal = 20.dp),
            enabled = !syncing, icon = AppIcons.ArrowsClockwise,
        )
    }
}

/**
 * Signing out, or closing the account. Both empty this phone, so both say it;
 * only the second has to be typed, because nothing is left to come back to.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaveSheet(delete: Boolean, busy: Boolean, error: String?, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AppBottomSheet(onDismissRequest = { if (!busy) onDismiss() }) {
        LeaveForm(delete, busy, error, onConfirm, onDismiss)
    }
}

@Composable
fun LeaveForm(delete: Boolean, busy: Boolean, error: String?, onConfirm: () -> Unit = {}, onDismiss: () -> Unit = {}) {
    val scheme = LocalAppColorScheme.current
    val word = stringResource(R.string.account_delete_word)
    var typed by rememberSaveable { mutableStateOf("") }
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth().imePadding().padding(horizontal = 24.dp).padding(bottom = 24.dp),
    ) {
        SheetHeader(
            title = stringResource(if (delete) R.string.account_delete_title else R.string.account_sign_out_title),
        )
        Text(
            stringResource(if (delete) R.string.account_delete_body else R.string.account_sign_out_body),
            style = MaterialTheme.typography.bodyLarge,
            color = scheme.contentPrimary,
        )
        if (delete) {
            AppTextField(
                value = typed,
                onValueChange = { typed = it },
                label = { Text(stringResource(R.string.account_delete_type, word)) },
                singleLine = true,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (error != null) {
            Text(error, style = MaterialTheme.typography.bodyMedium, color = scheme.statusError)
        }
        PrimaryButton(
            label = stringResource(if (delete) R.string.cloud_delete_account else R.string.cloud_sign_out),
            onClick = onConfirm,
            // Accents and case are the keyboard's business, not a test.
            enabled = !delete || typed.trim().equals(word, ignoreCase = true),
            isBusy = busy,
            destructive = delete,
        )
        AppTextButton(stringResource(R.string.cancel), onDismiss, Modifier.fillMaxWidth(), enabled = !busy)
    }
}
