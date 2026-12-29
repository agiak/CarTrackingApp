package com.agcoding.cartrackingapp.presentation.onboarding

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.PrimaryButton
import com.agcoding.cartrackingapp.presentation.components.TonalButton
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.settings.permissions.PermissionList
import com.agcoding.cartrackingapp.presentation.settings.permissions.PermissionState
import com.agcoding.cartrackingapp.presentation.settings.permissions.rememberPermissionStates
import com.agcoding.cartrackingapp.util.PermissionUtil

/** What each permission buys, and one button that asks for all of them. */
@Composable
fun PermissionsScreen(onContinue: () -> Unit) {
    val context = LocalContext.current
    val permissions = rememberPermissionStates()
    PermissionsStep(
        states = permissions.states,
        answered = permissions.answered,
        onAskAll = permissions::askAll,
        onOpenSettings = { PermissionUtil.openAppSettings(context) },
        onContinue = onContinue,
    )
}

@Composable
fun PermissionsStep(
    states: Map<PermissionItem, PermissionState>,
    /** The phone has asked. Whatever the answers were, the way on is forward. */
    answered: Boolean = false,
    onAskAll: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onContinue: () -> Unit = {},
) {
    val all = states.values.all { it == PermissionState.GRANTED }
    OnboardingStep(
        step = SetupStep.PERMISSIONS,
        title = stringResource(if (all) R.string.start_permissions_all else R.string.start_permissions_title),
        body = stringResource(if (all) R.string.start_permissions_all_body else R.string.start_permissions_body),
        bottom = {
            if (all || answered) {
                PrimaryButton(stringResource(R.string.start_continue), onContinue)
            } else {
                TonalButton(stringResource(R.string.skip), onContinue)
                Spacer(Modifier.height(8.dp))
                PrimaryButton(stringResource(R.string.start_permissions_grant), onAskAll)
            }
        },
    ) {
        PermissionList(states, onAsk = null, onOpenSettings = onOpenSettings, intro = false)
    }
}
