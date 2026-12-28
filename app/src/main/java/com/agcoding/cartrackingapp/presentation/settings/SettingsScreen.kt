package com.agcoding.cartrackingapp.presentation.settings

import com.agcoding.cartrackingapp.data.preferences.AppTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.data.preferences.AppLanguage
import com.agcoding.cartrackingapp.domain.model.ExpenseCategories
import com.agcoding.cartrackingapp.domain.model.toLocalDate
import com.agcoding.cartrackingapp.presentation.components.AppBottomSheet
import com.agcoding.cartrackingapp.presentation.components.Banner
import com.agcoding.cartrackingapp.presentation.components.LinkRow
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.SectionLabel
import com.agcoding.cartrackingapp.presentation.components.SheetHeader
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.stage.rememberStageSync
import com.agcoding.cartrackingapp.presentation.papers.asDay
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.presentation.look.nameRes
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons

data class SettingsActions(
    val onBack: () -> Unit = {},
    val onAccount: () -> Unit = {},
    val onCar: (Long) -> Unit = {},
    val onNewCar: () -> Unit = {},
    val onAppearance: () -> Unit = {},
    val onNotifications: () -> Unit = {},
    val onCategories: () -> Unit = {},
    val onData: () -> Unit = {},
    val onPermissions: () -> Unit = {},
    val onGuide: () -> Unit = {},
    val onDeveloper: () -> Unit = {},
)

@Composable
fun SettingsScreen(
    actions: SettingsActions,
    viewModel: SettingsHomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val sync = rememberStageSync(onClick = actions.onAccount)
    var muted by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        muted = !NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose {}
    }
    SettingsContent(state, sync?.label, muted, actions)
}

@Composable
fun SettingsContent(
    state: SettingsHome,
    sync: String?,
    muted: Boolean,
    actions: SettingsActions = SettingsActions(),
) {
    val scheme = LocalAppColorScheme.current
    var widgetHelp by rememberSaveable { mutableStateOf(false) }

    Page(title = stringResource(R.string.settings), onBack = actions.onBack, spacing = 0) {
        item {
            Banner(
                title = state.email ?: stringResource(R.string.settings_no_account),
                body = when {
                    state.email == null -> stringResource(R.string.settings_no_account_body)
                    sync != null -> stringResource(R.string.settings_sync_state, sync)
                    else -> stringResource(R.string.settings_account_body)
                },
                icon = AppIcons.UserCircle,
                onClick = actions.onAccount,
            )
        }

        section(R.string.settings_cars)
        val car = state.car
        if (car != null) {
            row(AppIcons.CarProfile, { car.name }, { stringResource(R.string.settings_car_detail) }) {
                actions.onCar(car.id)
            }
        }
        row(
            AppIcons.Plus,
            { stringResource(R.string.settings_new_car) },
            {
                if (state.cars == 0) stringResource(R.string.settings_no_cars)
                else stringResource(R.string.settings_car_count, state.cars)
            },
            actions.onNewCar,
        )

        section(R.string.settings_app)
        row(
            AppIcons.Palette,
            { stringResource(R.string.look_title) },
            {
                listOf(
                    stringResource(state.palette.nameRes),
                    stringResource(
                        when (state.theme) {
                            AppTheme.LIGHT -> R.string.settings_look_light
                            AppTheme.DARK -> R.string.settings_look_dark
                            AppTheme.SYSTEM -> R.string.settings_look_system
                        }
                    ),
                    stringResource(
                        if (state.language == AppLanguage.GREEK) R.string.language_greek else R.string.language_english
                    ),
                ).joinToString(", ")
            },
            actions.onAppearance,
        )
        row(
            AppIcons.Bell,
            { stringResource(R.string.alerts_title) },
            {
                stringResource(
                    when {
                        muted -> R.string.settings_alerts_blocked
                        state.remindersOn -> R.string.settings_alerts_on
                        else -> R.string.settings_alerts_off
                    }
                )
            },
            actions.onNotifications,
        )
        row(
            AppIcons.Tag,
            { stringResource(R.string.categories_title) },
            {
                val ready = ExpenseCategories.predefinedResIds.size
                if (state.ownCategories == 0) stringResource(R.string.settings_categories_ready, ready)
                else pluralStringResource(
                    R.plurals.settings_categories_own, state.ownCategories, ready, state.ownCategories,
                )
            },
            actions.onCategories,
        )
        row(
            AppIcons.SquaresFour,
            { stringResource(R.string.settings_widgets) },
            { stringResource(R.string.settings_widgets_detail) },
        ) { widgetHelp = true }

        section(R.string.settings_data)
        row(
            AppIcons.Database,
            { stringResource(R.string.data_title) },
            { stringResource(R.string.settings_data_detail) },
            actions.onData,
        )
        row(
            AppIcons.LockSimple,
            { stringResource(R.string.permissions_title) },
            { stringResource(R.string.settings_permissions_detail) },
            actions.onPermissions,
        )

        section(R.string.settings_help)
        row(
            AppIcons.BookOpen,
            { stringResource(R.string.settings_guide) },
            { stringResource(R.string.settings_guide_detail) },
            actions.onGuide,
        )
        if (state.debug) {
            row(
                AppIcons.BracketsCurly,
                { stringResource(R.string.settings_developer) },
                { stringResource(R.string.settings_developer_detail) },
                actions.onDeveloper,
            )
        }

        item {
            val version = stringResource(R.string.settings_version, state.version)
            val changed = state.lastChange?.let {
                stringResource(R.string.settings_last_change, it.toLocalDate().asDay())
            }
            Text(
                listOfNotNull(version, changed).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.contentSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
            )
        }
    }

    if (widgetHelp) WidgetHelpSheet(onDismiss = { widgetHelp = false })
}

private fun LazyListScope.section(title: Int) = item {
    SectionLabel(stringResource(title), Modifier.padding(top = 24.dp, bottom = 4.dp))
}

private fun LazyListScope.row(
    icon: ImageVector,
    title: @Composable () -> String,
    detail: @Composable () -> String,
    onClick: () -> Unit,
) = item { LinkRow(icon, title(), onClick, detail = detail(), horizontalPadding = 0) }

/** Widgets are added from the phone's home screen, so all we can do is say how. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WidgetHelpSheet(onDismiss: () -> Unit) {
    val scheme = LocalAppColorScheme.current
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp),
        ) {
            SheetHeader(title = stringResource(R.string.settings_widgets), onClose = onDismiss)
            listOf(R.string.widget_help_1, R.string.widget_help_2, R.string.widget_help_3).forEachIndexed { i, step ->
                Text(
                    "${i + 1}. ${stringResource(step)}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = scheme.contentPrimary,
                )
            }
        }
    }
}
