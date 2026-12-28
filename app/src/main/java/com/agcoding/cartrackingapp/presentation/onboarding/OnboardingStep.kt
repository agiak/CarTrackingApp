package com.agcoding.cartrackingapp.presentation.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import kotlin.math.max

/** The questions after the guide, numbered so nobody wonders how many are left. */
enum class SetupStep(val nameRes: Int) {
    PERMISSIONS(R.string.start_step_permissions),
    LOOK(R.string.start_step_look),
    ACCOUNT(R.string.start_step_account),
    DATA(R.string.start_step_data),
}

/** One question of the first run: where we are, what is asked, and the way on. */
@Composable
fun OnboardingStep(
    step: SetupStep,
    title: String,
    body: String?,
    modifier: Modifier = Modifier,
    bottom: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = LocalAppColorScheme.current
    Box(
        modifier.fillMaxSize().background(scheme.backgroundPrimary).systemBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxSize().padding(horizontal = 20.dp)) {
            Text(
                stringResource(
                    R.string.start_step, step.ordinal + 1, SetupStep.entries.size, stringResource(step.nameRes),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.contentSecondary,
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                SetupStep.entries.forEach {
                    val color = if (it <= step) scheme.actionPrimary else scheme.surfaceTrack
                    Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(color))
                }
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 24.dp, bottom = 16.dp),
            ) {
                Text(title, style = MaterialTheme.typography.headlineMedium, color = scheme.contentPrimary)
                if (body != null) {
                    Text(
                        body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.contentSecondary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Spacer(Modifier.height(20.dp))
                content()
            }
            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), content = bottom)
        }
    }
}
