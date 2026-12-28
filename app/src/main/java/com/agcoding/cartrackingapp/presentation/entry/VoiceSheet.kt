@file:OptIn(ExperimentalMaterial3Api::class)

package com.agcoding.cartrackingapp.presentation.entry

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.AppBottomSheet
import com.agcoding.cartrackingapp.presentation.components.AppTextButton
import com.agcoding.cartrackingapp.presentation.components.PrimaryButton
import com.agcoding.cartrackingapp.presentation.components.SheetHeader
import com.agcoding.cartrackingapp.presentation.refill.VoiceRefillState
import com.agcoding.cartrackingapp.presentation.refill.components.VoiceCapturedFieldsRow
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons

/** What the microphone is doing. The keyboard is always one tap away. */
@Composable
fun VoiceSheet(
    state: VoiceRefillState,
    blocked: Boolean,
    onStop: () -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onCancel: () -> Unit,
) {
    AppBottomSheet(onDismissRequest = onCancel) {
        VoiceContent(state, blocked, onStop, onRetry, onOpenSettings, onCancel)
    }
}

@Composable
fun VoiceContent(
    state: VoiceRefillState,
    blocked: Boolean,
    onStop: () -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onCancel: () -> Unit,
) {
    val scheme = LocalAppColorScheme.current
    val listening = state as? VoiceRefillState.Listening
    val failed = state as? VoiceRefillState.Error
    val title = when {
        blocked -> R.string.voice_blocked
        failed != null -> R.string.voice_not_heard
        state is VoiceRefillState.Processing -> R.string.voice_processing
        else -> R.string.voice_listening
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
    ) {
        SheetHeader(title = stringResource(title), onClose = onCancel)
        Spacer(Modifier.height(20.dp))
        val active = !blocked && failed == null
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(112.dp)
                .clip(CircleShape)
                .background(if (active) scheme.selected else scheme.backgroundSecondary),
        ) {
            if (state is VoiceRefillState.Processing) {
                CircularProgressIndicator(color = scheme.onSelected)
            } else {
                Icon(
                    if (blocked) AppIcons.MicrophoneSlash else AppIcons.Microphone,
                    null,
                    tint = if (active) scheme.onSelected else scheme.contentPrimary,
                    modifier = Modifier.size(40.dp),
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        val heard = listening?.partialText ?: (state as? VoiceRefillState.Processing)?.transcript
        if (!heard.isNullOrBlank()) {
            Text(
                "«$heard»",
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.contentPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(scheme.surfaceInset)
                    .padding(16.dp),
            )
            Spacer(Modifier.height(12.dp))
        }
        if (listening != null) {
            VoiceCapturedFieldsRow(listening.captured)
            Spacer(Modifier.height(12.dp))
        }
        Text(
            when {
                blocked -> stringResource(R.string.voice_blocked_body)
                failed != null && failed.transcript.isNotBlank() ->
                    stringResource(R.string.voice_not_understood, failed.transcript)
                failed != null -> stringResource(R.string.voice_not_heard_body)
                heard.isNullOrBlank() -> stringResource(R.string.voice_hint)
                else -> stringResource(R.string.voice_auto_stop)
            },
            style = MaterialTheme.typography.bodyLarge,
            color = scheme.contentSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Spacer(Modifier.height(20.dp))
        when {
            blocked -> PrimaryButton(
                stringResource(R.string.voice_open_settings), onOpenSettings, icon = AppIcons.ArrowSquareOut,
            )
            failed != null -> PrimaryButton(
                stringResource(R.string.voice_try_again), onRetry, icon = AppIcons.Microphone,
            )
            listening != null -> PrimaryButton(stringResource(R.string.voice_done), onStop)
        }
        AppTextButton(stringResource(R.string.voice_by_hand), onCancel)
    }
}
