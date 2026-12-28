package com.agcoding.cartrackingapp.presentation.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.PrimaryButton
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.settings.permissions.PermissionList
import com.agcoding.cartrackingapp.presentation.settings.permissions.PermissionState
import com.agcoding.cartrackingapp.presentation.settings.permissions.rememberPermissionStates
import com.agcoding.cartrackingapp.util.PermissionUtil

/** Each permission says what it buys, and is asked for only when tapped. */
@Composable
fun PermissionsScreen(onContinue: () -> Unit) {
    val context = LocalContext.current
    val permissions = rememberPermissionStates()
    PermissionsStep(
        states = permissions.states,
        onAsk = permissions::ask,
        onOpenSettings = { PermissionUtil.openAppSettings(context) },
        onContinue = onContinue,
    )
}

@Composable
fun PermissionsStep(
    states: Map<PermissionItem, PermissionState>,
    onAsk: (PermissionItem) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onContinue: () -> Unit = {},
) {
    val all = states.values.all { it == PermissionState.GRANTED }
    OnboardingStep(
        step = SetupStep.PERMISSIONS,
        title = stringResource(if (all) R.string.start_permissions_all else R.string.start_permissions_title),
        body = stringResource(if (all) R.string.start_permissions_all_body else R.string.start_permissions_body),
        bottom = { PrimaryButton(stringResource(R.string.start_continue), onContinue) },
    ) {
        PermissionList(states, onAsk, onOpenSettings, intro = false)
    }
}
