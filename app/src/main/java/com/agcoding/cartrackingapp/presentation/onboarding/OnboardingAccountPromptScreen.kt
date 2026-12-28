package com.agcoding.cartrackingapp.presentation.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.AppTextButton
import com.agcoding.cartrackingapp.presentation.components.IconTile
import com.agcoding.cartrackingapp.presentation.components.PrimaryButton
import com.agcoding.cartrackingapp.presentation.components.SectionCard
import com.agcoding.cartrackingapp.presentation.components.TonalButton
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons

/**
 * With an account, or without one?
 *
 * Both answers say what they bring, because going without is a perfectly good
 * one: the app is built to work that way. Asked once; afterwards the same
 * choice lives in the settings.
 */
@Composable
fun OnboardingAccountPromptScreen(
    onCreateAccount: () -> Unit,
    onSignIn: () -> Unit,
    onContinueOffline: () -> Unit,
    /** While nothing is synced an account keeps nothing safe, and must not claim to. */
    dataSyncAvailable: Boolean = true,
) {
    OnboardingStep(
        step = SetupStep.ACCOUNT,
        title = stringResource(R.string.start_account_title),
        body = null,
        bottom = { AppTextButton(stringResource(R.string.account_have_one), onSignIn, Modifier.fillMaxWidth()) },
    ) {
        Choice(
            icon = AppIcons.CloudCheck,
            title = stringResource(R.string.start_account_with),
            points = if (dataSyncAvailable) {
                listOf(R.string.start_account_with_1, R.string.start_account_with_2, R.string.start_account_with_3)
            } else listOf(R.string.start_account_pending),
        ) {
            PrimaryButton(stringResource(R.string.account_create), onCreateAccount)
        }
        Spacer(Modifier.height(12.dp))
        Choice(
            icon = AppIcons.DeviceMobile,
            title = stringResource(R.string.account_none_title),
            points = listOf(R.string.start_account_without_1, R.string.start_account_without_2),
        ) {
            TonalButton(stringResource(R.string.start_account_without), onContinueOffline)
        }
    }
}

@Composable
private fun Choice(icon: ImageVector, title: String, points: List<Int>, action: @Composable () -> Unit) {
    val scheme = LocalAppColorScheme.current
    SectionCard {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(icon)
                Spacer(Modifier.width(12.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.contentPrimary)
            }
            Spacer(Modifier.height(12.dp))
            points.forEach { point ->
                Row(Modifier.padding(vertical = 4.dp)) {
                    Icon(AppIcons.Check, null, tint = scheme.actionPrimary, modifier = Modifier.padding(top = 2.dp).size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(point), style = MaterialTheme.typography.bodyMedium, color = scheme.contentPrimary)
                }
            }
            Spacer(Modifier.height(12.dp))
            action()
        }
    }
}
