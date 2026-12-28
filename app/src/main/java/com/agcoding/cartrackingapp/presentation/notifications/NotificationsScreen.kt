package com.agcoding.cartrackingapp.presentation.notifications

import com.agcoding.cartrackingapp.presentation.papers.detail
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.Deadline
import com.agcoding.cartrackingapp.domain.model.Expense
import com.agcoding.cartrackingapp.domain.model.NotificationHistoryItem
import com.agcoding.cartrackingapp.domain.model.NotificationKind
import com.agcoding.cartrackingapp.domain.model.deadlines
import com.agcoding.cartrackingapp.domain.model.toLocalDate
import com.agcoding.cartrackingapp.presentation.components.ActionRow
import com.agcoding.cartrackingapp.presentation.components.AppBottomSheet
import com.agcoding.cartrackingapp.presentation.components.AppTextButton
import com.agcoding.cartrackingapp.presentation.components.Banner
import com.agcoding.cartrackingapp.presentation.components.BannerTone
import com.agcoding.cartrackingapp.presentation.components.IconTile
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.SectionLabel
import com.agcoding.cartrackingapp.presentation.components.SheetHeader
import com.agcoding.cartrackingapp.presentation.components.SwitchRow
import com.agcoding.cartrackingapp.presentation.components.asMoment
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.detail
import com.agcoding.cartrackingapp.presentation.components.detailSkeleton
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.papers.DeadlineRow
import com.agcoding.cartrackingapp.presentation.papers.RenewSheet
import com.agcoding.cartrackingapp.presentation.papers.asDay
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.util.formatNumber
import kotlinx.coroutines.launch

data class NotificationsActions(
    val onBack: () -> Unit = {},
    val onSwitch: (Boolean) -> Unit = {},
    val onTurnOn: () -> Unit = {},
    val onOpen: (Long, Deadline) -> Unit = { _, _ -> },
    val onResume: (Expense) -> Unit = {},
    val onHistory: () -> Unit = {},
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    onNavigateBack: () -> Unit,
    onEditExpense: (Long) -> Unit,
    onViewAllReceived: () -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var muted by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        muted = !NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose {}
    }
    val openSettings = {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        muted = !granted
        val activity = context as? Activity
        // Refused for good: the question no longer appears, only the settings help.
        if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && activity != null &&
            !activity.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
        ) openSettings()
    }
    var renewing by remember { mutableStateOf<Pair<Long, Deadline>?>(null) }
    var reminder by remember { mutableStateOf<Deadline?>(null) }

    NotificationsContent(
        state = state,
        muted = muted,
        actions = NotificationsActions(
            onBack = onNavigateBack,
            onSwitch = viewModel::setReminders,
            onTurnOn = {
                val canAsk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED
                if (canAsk) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else openSettings()
            },
            onOpen = { carId, deadline ->
                if (deadline.paper != null) renewing = carId to deadline else reminder = deadline
            },
            onResume = { viewModel.setEnabled(it, true) },
            onHistory = onViewAllReceived,
        ),
    )

    renewing?.let { (carId, deadline) ->
        val paper = deadline.paper ?: return@let
        RenewSheet(
            paper = paper,
            current = deadline.date,
            onDismiss = { renewing = null },
            onSave = { date ->
                viewModel.renew(carId, paper, date)
                renewing = null
            },
        )
    }
    reminder?.let { deadline ->
        val expense = deadline.reminder ?: return@let
        AppBottomSheet(onDismissRequest = { reminder = null }) {
            ReminderActions(
                deadline = deadline,
                onClose = { reminder = null },
                onEdit = {
                    reminder = null
                    onEditExpense(expense.id)
                },
                onStop = {
                    reminder = null
                    viewModel.setEnabled(expense, false)
                },
                onDone = {
                    reminder = null
                    viewModel.dismiss(expense)
                },
            )
        }
    }
}

@Composable
fun NotificationsContent(
    state: NotificationsUiState,
    muted: Boolean,
    actions: NotificationsActions = NotificationsActions(),
) {
    val scheme = LocalAppColorScheme.current
    Page(title = stringResource(R.string.alerts_title), onBack = actions.onBack, spacing = 0) {
        if (state.loading) {
            detailSkeleton()
            return@Page
        }
        if (muted) {
            item {
                Banner(
                    title = stringResource(R.string.papers_muted_title),
                    body = stringResource(R.string.alerts_blocked_body),
                    icon = AppIcons.BellSlash,
                    tone = BannerTone.WARNING,
                    actionLabel = stringResource(R.string.papers_muted_action),
                    onClick = actions.onTurnOn,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
        }
        item {
            SwitchRow(
                icon = AppIcons.Bell,
                title = stringResource(R.string.alerts_reminders),
                detail = stringResource(R.string.alerts_reminders_detail),
                checked = state.remindersOn && !muted,
                onChange = actions.onSwitch,
                enabled = !muted,
            )
        }

        label(R.string.alerts_upcoming)
        if (state.upcoming.isEmpty()) {
            quiet(R.string.alerts_upcoming_none)
        }
        state.upcoming.forEach { car ->
            if (state.upcoming.size > 1) {
                item {
                    Text(
                        car.carName,
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.contentSecondary,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }
            items(car.deadlines) { DeadlineRow(it, { actions.onOpen(car.carId, it) }, horizontalPadding = 0.dp) }
        }

        if (state.stopped.isNotEmpty()) {
            label(R.string.alerts_stopped)
            items(state.stopped, key = { "stopped${it.id}" }) { expense ->
                SwitchRow(
                    icon = AppIcons.BellSlash,
                    title = expense.category,
                    detail = expense.reminderDate?.toLocalDate()?.asDay()
                        ?: expense.reminderMileage?.let {
                            stringResource(R.string.deadline_until_km, it.formatNumber())
                        },
                    checked = false,
                    onChange = { actions.onResume(expense) },
                )
            }
        }

        label(R.string.alerts_received)
        if (state.received.isEmpty()) quiet(R.string.alerts_received_none)
        items(state.received, key = { "received${it.id}" }) { ReceivedRow(it) }
        if (state.received.isNotEmpty()) {
            item {
                AppTextButton(
                    stringResource(R.string.alerts_history_all),
                    actions.onHistory,
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }
        }
    }
}

private fun LazyListScope.label(title: Int) = item {
    SectionLabel(stringResource(title), Modifier.padding(top = 24.dp, bottom = 4.dp))
}

private fun LazyListScope.quiet(text: Int) = item {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.bodyMedium,
        color = LocalAppColorScheme.current.contentSecondary,
        modifier = Modifier.padding(vertical = 8.dp),
    )
}

/** Something that already arrived: read again, not acted on. */
@Composable
fun ReceivedRow(item: NotificationHistoryItem, modifier: Modifier = Modifier) {
    val scheme = LocalAppColorScheme.current
    Row(modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        IconTile(if (item.kind == NotificationKind.ANNOUNCEMENT) AppIcons.Megaphone else AppIcons.BellRinging)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.titleMedium, color = scheme.contentPrimary)
            Text(item.description, style = MaterialTheme.typography.bodyMedium, color = scheme.contentPrimary)
            Text(item.timestamp.asMoment(), style = MaterialTheme.typography.bodySmall, color = scheme.contentSecondary)
        }
    }
}

@Composable
fun ReminderActions(
    deadline: Deadline,
    onClose: () -> Unit = {},
    onEdit: () -> Unit = {},
    onStop: () -> Unit = {},
    onDone: () -> Unit = {},
) {
    Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        SheetHeader(
            title = deadline.name(),
            subtitle = deadline.detail(),
            onClose = onClose,
            modifier = Modifier.padding(start = 20.dp, end = 12.dp),
        )
        Column(Modifier.padding(horizontal = 8.dp)) {
            ActionRow(AppIcons.PencilSimple, stringResource(R.string.alerts_edit), onEdit)
            ActionRow(
                AppIcons.CheckCircle, stringResource(R.string.alerts_done), onDone,
                detail = stringResource(R.string.alerts_done_detail),
            )
            ActionRow(
                AppIcons.BellSlash, stringResource(R.string.alerts_stop), onStop,
                detail = stringResource(R.string.alerts_stop_detail),
            )
        }
    }
}
