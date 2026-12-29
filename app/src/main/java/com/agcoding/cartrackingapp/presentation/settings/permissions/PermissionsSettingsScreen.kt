package com.agcoding.cartrackingapp.presentation.settings.permissions

import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.Banner
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.TonalButton
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.onboarding.AppPermissions
import com.agcoding.cartrackingapp.presentation.onboarding.PermissionItem
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.util.PermissionUtil

/** How a permission stands, and so what there is to do about it. */
enum class PermissionState { GRANTED, ASKABLE, BLOCKED }

@Composable
fun PermissionsSettingsScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val states = rememberPermissionStates()
    Page(title = stringResource(R.string.permissions_title), onBack = onNavigateBack) {
        item {
            PermissionList(
                states = states.states,
                onAsk = states::ask,
                onOpenSettings = { PermissionUtil.openAppSettings(context) },
            )
        }
    }
}

/** The permissions this phone knows about, re-read whenever the app returns. */
class PermissionStates internal constructor(
    val states: Map<PermissionItem, PermissionState>,
    /** The phone has put its questions at least once since this opened. */
    val answered: Boolean,
    private val launch: (List<PermissionItem>) -> Unit,
) {
    fun ask(item: PermissionItem) = launch(listOf(item))

    /** One after the other, everything that is still missing. */
    fun askAll() = launch(states.filterValues { it != PermissionState.GRANTED }.keys.toList())
}

@Composable
fun rememberPermissionStates(): PermissionStates {
    val context = LocalContext.current
    val items = remember { AppPermissions.onThisPhone }
    val states = remember { mutableStateMapOf<PermissionItem, PermissionState>() }
    // "Never ask again" is only visible after asking: before the first time
    // Android gives the same answer as it does for a flat refusal.
    val asked = remember { mutableStateMapOf<String, Boolean>() }
    var answered by rememberSaveable { mutableStateOf(false) }

    fun read() = items.forEach { item ->
        val granted = item.all.any {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        val activity = context as? Activity
        states[item] = when {
            granted -> PermissionState.GRANTED
            asked[item.permission] == true && activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, item.permission) ->
                PermissionState.BLOCKED
            else -> PermissionState.ASKABLE
        }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { answers ->
        // Empty when the question was cut short, which is not an answer.
        answers.keys.forEach { asked[it] = true }
        if (answers.isNotEmpty()) answered = true
        read()
    }
    LifecycleResumeEffect(Unit) {
        read()
        onPauseOrDispose {}
    }
    val ordered = items.associateWith { states[it] ?: PermissionState.ASKABLE }
    return PermissionStates(ordered, answered) { wanted ->
        launcher.launch(wanted.flatMap { it.all }.toTypedArray())
    }
}

/** What each permission buys, and one thing to do where it is missing. */
@Composable
fun PermissionList(
    states: Map<PermissionItem, PermissionState>,
    /** Null where one button asks for all of them. */
    onAsk: ((PermissionItem) -> Unit)?,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    /** Off where the screen around it has already said what this is for. */
    intro: Boolean = true,
) {
    val scheme = LocalAppColorScheme.current
    Column(modifier) {
        if (!intro) Unit else if (states.values.all { it == PermissionState.GRANTED }) {
            Banner(
                title = stringResource(R.string.permissions_all_title),
                body = stringResource(R.string.permissions_all_body),
                icon = AppIcons.CheckCircle,
            )
        } else {
            Text(
                stringResource(R.string.permissions_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.contentSecondary,
            )
        }
        if (intro) Spacer(Modifier.height(16.dp))
        states.forEach { (item, state) ->
            PermissionEntry(item, state, onAsk?.let { ask -> { ask(item) } }, onOpenSettings)
        }
    }
}

@Composable
private fun PermissionEntry(
    item: PermissionItem,
    state: PermissionState,
    onAsk: (() -> Unit)?,
    onOpenSettings: () -> Unit,
) {
    val scheme = LocalAppColorScheme.current
    val dimens = LocalAppDimens.current
    val blocked = state == PermissionState.BLOCKED
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(dimens.size.iconTile)
                .clip(RoundedCornerShape(dimens.radius.iconTile))
                .background(if (blocked) scheme.statusWarningSubtle else scheme.backgroundSecondary),
        ) {
            Icon(
                item.icon, null,
                tint = if (blocked) scheme.onWarningContainer else scheme.contentPrimary,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(item.titleRes),
                style = MaterialTheme.typography.titleMedium,
                color = scheme.contentPrimary,
            )
            Text(
                stringResource(if (blocked) R.string.permissions_blocked else item.descriptionRes),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.contentSecondary,
            )
            when (state) {
                PermissionState.GRANTED -> Unit
                PermissionState.ASKABLE -> if (onAsk != null) {
                    Spacer(Modifier.height(8.dp))
                    TonalButton(stringResource(R.string.permissions_allow), onAsk, Modifier.width(IntrinsicSize.Max).widthIn(min = 200.dp))
                }
                PermissionState.BLOCKED -> {
                    Spacer(Modifier.height(8.dp))
                    TonalButton(
                        stringResource(R.string.permissions_open_settings),
                        onOpenSettings,
                        Modifier.width(IntrinsicSize.Max).widthIn(min = 200.dp),
                        icon = AppIcons.ArrowSquareOut,
                    )
                }
            }
        }
        if (state == PermissionState.GRANTED) {
            Spacer(Modifier.width(8.dp))
            Icon(AppIcons.Check, null, tint = scheme.statusSuccess, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                stringResource(R.string.permissions_granted),
                style = MaterialTheme.typography.labelLarge,
                color = scheme.statusSuccess,
            )
        }
    }
}
