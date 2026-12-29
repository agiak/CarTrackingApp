package com.agcoding.cartrackingapp.presentation.createtrip

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.AppTextField
import com.agcoding.cartrackingapp.presentation.components.Banner
import com.agcoding.cartrackingapp.presentation.components.BannerTone
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.FormScreen
import com.agcoding.cartrackingapp.presentation.components.SkeletonBlock
import com.agcoding.cartrackingapp.presentation.components.SuccessOverlay
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.rememberDiscard
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.presentation.trips.RefillPicks
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons

/** A name, a note, and the refills it was made of. */
@Composable
fun CreateTripScreen(
    onNavigateBack: () -> Unit,
    viewModel: CreateTripViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Box {
        CreateTripContent(
            state = state,
            onName = viewModel::setName,
            onNote = viewModel::setNote,
            onPick = viewModel::pick,
            onSave = viewModel::save,
            onBack = onNavigateBack,
        )
        SuccessOverlay(
            visible = state.saved,
            message = stringResource(R.string.trip_created),
            supportingText = state.name.trim(),
            onFinished = onNavigateBack,
        )
    }
}

@Composable
fun CreateTripContent(
    state: CreateTripState,
    onName: (String) -> Unit = {},
    onNote: (String) -> Unit = {},
    onPick: (Long) -> Unit = {},
    onSave: () -> Unit = {},
    onBack: () -> Unit = {},
) {
    val scheme = LocalAppColorScheme.current
    val leave = rememberDiscard(state.dirty && !state.saved, onBack)
    FormScreen(
        title = stringResource(R.string.trip_new),
        onClose = leave,
        saveLabel = stringResource(R.string.trip_create),
        canSave = state.canSave,
        saving = state.saving,
        onSave = onSave,
        hint = when {
            state.loading || state.refills.isEmpty() -> null
            state.name.isBlank() && state.picked.isEmpty() -> stringResource(R.string.trip_needs_both)
            state.name.isBlank() -> stringResource(R.string.trip_needs_name)
            state.picked.isEmpty() -> stringResource(R.string.trip_needs_refill)
            else -> null
        },
    ) {
        if (state.failed) {
            Banner(stringResource(R.string.entry_failed), AppIcons.WarningCircle, tone = BannerTone.ERROR)
        }
        AppTextField(
            value = state.name,
            onValueChange = onName,
            label = { Text(stringResource(R.string.trip_name)) },
            placeholder = { Text(stringResource(R.string.trip_name_example)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        AppTextField(
            value = state.note,
            onValueChange = onNote,
            label = { Text(stringResource(R.string.trip_note)) },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            maxLines = 5,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.trip_its_refills),
                style = MaterialTheme.typography.titleSmall,
                color = scheme.contentPrimary,
                modifier = Modifier.weight(1f),
            )
            if (state.picked.isNotEmpty()) {
                Text(
                    pluralStringResource(R.plurals.refills_count, state.picked.size, state.picked.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.actionPrimary,
                )
            }
        }
        when {
            state.loading -> repeat(3) { SkeletonBlock(Modifier.fillMaxWidth().height(64.dp)) }
            state.refills.isEmpty() -> EmptyMessage(
                icon = AppIcons.GasPump,
                title = stringResource(R.string.trip_no_refills),
                body = stringResource(R.string.trip_no_refills_body),
            )
            else -> RefillPicks(state.refills, state.picked, onPick)
        }
    }
}
