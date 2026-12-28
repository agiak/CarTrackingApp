package com.agcoding.cartrackingapp.presentation.carform

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.toLocalDate
import com.agcoding.cartrackingapp.presentation.components.AppTextButton
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.IconTile
import com.agcoding.cartrackingapp.presentation.components.LicensePlateBadge
import com.agcoding.cartrackingapp.presentation.components.PrimaryButton
import com.agcoding.cartrackingapp.presentation.components.ScreenHeader
import com.agcoding.cartrackingapp.presentation.components.SectionLabel
import com.agcoding.cartrackingapp.presentation.components.SkeletonBlock
import com.agcoding.cartrackingapp.presentation.components.SuccessOverlay
import com.agcoding.cartrackingapp.presentation.components.TonalButton
import com.agcoding.cartrackingapp.presentation.components.icon
import com.agcoding.cartrackingapp.presentation.components.rememberDiscard
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.util.formatNumber
import java.time.LocalDate
import kotlin.math.max

private const val STEPS = 3

/** A new car: what it cannot do without first, the rest if they feel like it. */
@Composable
fun NewCarScreen(onDone: () -> Unit, viewModel: CarFormViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var step by rememberSaveable { mutableIntStateOf(0) }
    val leave = rememberDiscard(state.dirty && !state.saved, onDone)
    // Declared after the one above, so a step back wins over leaving.
    BackHandler(enabled = step > 0 && !state.saved) { step-- }

    NewCarContent(
        state = state,
        step = step,
        edit = viewModel::edit,
        onBack = { if (step > 0) step-- else leave() },
        onNext = { step++ },
        onSave = viewModel::save,
    )

    val due = listOfNotNull(state.draft.insurance, state.draft.kteo, state.draft.emissions, state.draft.roadTaxUntil)
        .count { !it.toLocalDate().isBefore(LocalDate.now()) }
    SuccessOverlay(
        visible = state.saved,
        message = stringResource(R.string.car_form_ready, state.draft.name.trim()),
        supportingText = if (due > 0) pluralStringResource(R.plurals.car_form_ready_body, due, due) else null,
        onFinished = onDone,
    )
}

@Composable
fun NewCarContent(
    state: CarFormState,
    step: Int,
    edit: Edit = {},
    onBack: () -> Unit = {},
    onNext: () -> Unit = {},
    onSave: () -> Unit = {},
) {
    val focus = LocalFocusManager.current
    val last = step == STEPS - 1
    CarFormPage(
        title = stringResource(R.string.car_form_new),
        onBack = onBack,
        // Each step begins at its top.
        scrollKey = step,
        header = { Steps(step) },
        failed = state.failed,
        hint = when {
            state.draft.missing -> stringResource(R.string.car_form_missing)
            !state.valid -> stringResource(R.string.entry_fix)
            else -> null
        },
        bottom = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (step > 0) TonalButton(stringResource(R.string.car_form_back), onBack, Modifier.weight(1f))
                PrimaryButton(
                    label = stringResource(if (last) R.string.entry_save else R.string.car_form_next),
                    onClick = {
                        focus.clearFocus()
                        if (last) onSave() else onNext()
                    },
                    enabled = state.valid,
                    isBusy = state.saving && last,
                    modifier = Modifier.weight(2f),
                )
            }
            if (!last && state.valid) {
                AppTextButton(stringResource(R.string.car_form_later), onSave, enabled = !state.saving)
            }
        },
    ) {
        when (step) {
            0 -> {
                CarPreview(state.draft)
                BasicFields(state, edit)
                Dashboard()
            }
            1 -> {
                Intro(R.string.car_form_due_intro)
                DueFields(state.draft, edit)
            }
            else -> {
                Intro(R.string.car_form_service_intro)
                ServiceFields(state.draft, edit)
                SectionLabel(stringResource(R.string.car_tyres))
                TyreFields(state.draft, edit)
            }
        }
    }
}

/** Everything about a car on one page. */
@Composable
fun EditCarScreen(onNavigateBack: () -> Unit, viewModel: CarFormViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val leave = rememberDiscard(state.dirty && !state.saved, onNavigateBack)
    EditCarContent(state, viewModel::edit, leave, viewModel::save)
    SuccessOverlay(
        visible = state.saved,
        message = stringResource(R.string.changes_saved),
        onFinished = onNavigateBack,
    )
}

@Composable
fun EditCarContent(state: CarFormState, edit: Edit = {}, onBack: () -> Unit = {}, onSave: () -> Unit = {}) {
    val focus = LocalFocusManager.current
    CarFormPage(
        title = stringResource(R.string.car_form_edit),
        onBack = onBack,
        failed = state.failed,
        hint = when {
            state.loading || state.gone -> null
            state.draft.missing -> stringResource(R.string.car_form_missing)
            !state.valid -> stringResource(R.string.entry_fix)
            !state.dirty -> stringResource(R.string.edit_nothing)
            else -> null
        },
        bottom = {
            if (!state.gone) {
                PrimaryButton(
                    label = stringResource(R.string.entry_save),
                    onClick = {
                        focus.clearFocus()
                        onSave()
                    },
                    enabled = state.dirty && state.valid,
                    isBusy = state.saving,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) {
        when {
            state.loading -> repeat(5) { SkeletonBlock(Modifier.fillMaxWidth().height(64.dp)) }
            state.gone -> CarGone(onBack)
            else -> {
                SectionLabel(stringResource(R.string.car_form_basics))
                BasicFields(state, edit)
                SectionLabel(stringResource(R.string.car_form_due))
                DueFields(state.draft, edit)
                SectionLabel(stringResource(R.string.car_form_service))
                ServiceFields(state.draft, edit)
                TyreFields(state.draft, edit)
            }
        }
    }
}

@Composable
fun CarGone(onBack: () -> Unit) = EmptyMessage(
    icon = AppIcons.Tray,
    title = stringResource(R.string.car_gone_title),
    body = stringResource(R.string.detail_gone_body),
    actionLabel = stringResource(R.string.detail_gone_action),
    onAction = onBack,
)

@Composable
private fun CarFormPage(
    title: String,
    onBack: () -> Unit,
    failed: Boolean,
    hint: String?,
    bottom: @Composable ColumnScope.() -> Unit,
    scrollKey: Any = Unit,
    header: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = LocalAppColorScheme.current
    Box(Modifier.fillMaxSize().background(scheme.backgroundPrimary), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxSize().imePadding()) {
            ScreenHeader(title = title, onBack = onBack, horizontalPadding = 16.dp)
            header()
            key(scrollKey) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(top = 4.dp, bottom = 16.dp),
                    content = content,
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 12.dp),
            ) {
                val line = if (failed) stringResource(R.string.entry_failed) else hint
                if (line != null) {
                    Text(
                        line,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (failed) scheme.statusError else scheme.contentSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    )
                }
                bottom()
            }
        }
    }
}

@Composable
private fun Intro(@StringRes text: Int) = Text(
    stringResource(text),
    style = MaterialTheme.typography.bodyLarge,
    color = LocalAppColorScheme.current.contentSecondary,
)

@Composable
private fun Steps(step: Int) {
    val scheme = LocalAppColorScheme.current
    val names = listOf(R.string.car_form_basics, R.string.car_form_due, R.string.car_form_service)
    Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp)) {
        Text(
            stringResource(R.string.car_form_step, step + 1, stringResource(names[step])),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.contentSecondary,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(STEPS) { index ->
                val color by animateColorAsState(
                    if (index <= step) scheme.actionPrimary else scheme.surfaceTrack, label = "step",
                )
                Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(color))
            }
        }
    }
}

/** The card fills in as they type. */
@Composable
private fun CarPreview(draft: CarDraft) {
    val scheme = LocalAppColorScheme.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LocalAppDimens.current.radius.card))
            .background(scheme.backgroundCard)
            .padding(16.dp),
    ) {
        IconTile(AppIcons.CarProfile)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                draft.name.ifBlank { stringResource(R.string.car_form_yours) },
                style = MaterialTheme.typography.titleMedium,
                color = if (draft.name.isBlank()) scheme.contentSecondary else scheme.contentPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            PlateAndKm(draft.plate, draft.km)
        }
    }
}

@Composable
private fun PlateAndKm(plate: String, km: Double?) {
    val scheme = LocalAppColorScheme.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (plate.isBlank()) {
            Text(
                stringResource(R.string.car_no_plate),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.contentSecondary,
            )
        } else {
            LicensePlateBadge(plate)
        }
        Text(
            (km?.formatNumber(0) ?: "–") + " km",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.contentSecondary,
        )
    }
}
