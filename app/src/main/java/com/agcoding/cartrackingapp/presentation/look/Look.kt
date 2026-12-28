package com.agcoding.cartrackingapp.presentation.look

import com.agcoding.cartrackingapp.data.preferences.AppTheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.data.preferences.AppLanguage
import com.agcoding.cartrackingapp.data.preferences.ColorPalette
import com.agcoding.cartrackingapp.presentation.components.AppTextButton
import com.agcoding.cartrackingapp.presentation.components.SectionLabel
import com.agcoding.cartrackingapp.presentation.components.SegmentedControl
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.presentation.theme.resolveAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.shared.ui.tokens.AppNumbers
import com.agcoding.cartrackingapp.util.formatMoney

private const val PER_ROW = 5

/** What the person has chosen, and what each choice does. */
data class LookState(
    val theme: AppTheme = AppTheme.SYSTEM,
    val palette: ColorPalette = ColorPalette.OCEAN_TEAL,
    val language: AppLanguage = AppLanguage.GREEK,
)

/**
 * Theme, colour and language with a small home screen on top that wears them.
 * Shared by the settings and the first run, so the two cannot drift apart.
 */
@Composable
fun LookPicker(
    state: LookState,
    onTheme: (AppTheme) -> Unit,
    onPalette: (ColorPalette) -> Unit,
    onLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
    carName: String = "Corolla",
) {
    val scheme = LocalAppColorScheme.current
    var all by rememberSaveable { mutableStateOf(state.palette !in FeaturedPalettes) }
    val themes = listOf(AppTheme.LIGHT, AppTheme.DARK, AppTheme.SYSTEM)

    Column(modifier) {
        LookPreview(carName)
        Spacer(Modifier.height(16.dp))
        SegmentedControl(
            options = listOf(
                stringResource(R.string.look_light),
                stringResource(R.string.look_dark),
                stringResource(R.string.look_system),
            ),
            selectedIndex = themes.indexOf(state.theme),
            onSelect = { onTheme(themes[it]) },
        )
        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(stringResource(R.string.look_colour), Modifier.weight(1f))
            Text(
                stringResource(state.palette.nameRes),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.contentSecondary,
            )
        }
        Spacer(Modifier.height(8.dp))
        val shown = if (all) FeaturedPalettes + (ColorPalette.entries - FeaturedPalettes.toSet()) else FeaturedPalettes
        shown.chunked(PER_ROW).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { palette ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        PaletteSwatch(palette, palette == state.palette) { onPalette(palette) }
                    }
                }
                repeat(PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (!all) {
            AppTextButton(
                label = stringResource(R.string.look_all_colours, ColorPalette.entries.size),
                onClick = { all = true },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
        Spacer(Modifier.height(16.dp))
        SectionLabel(stringResource(R.string.look_language))
        Spacer(Modifier.height(8.dp))
        val languages = listOf(AppLanguage.GREEK, AppLanguage.ENGLISH)
        SegmentedControl(
            options = listOf(stringResource(R.string.language_greek), stringResource(R.string.language_english)),
            selectedIndex = languages.indexOf(state.language),
            onSelect = { onLanguage(languages[it]) },
        )
    }
}

/** Two halves: the header and the highlight that go with this colour. */
@Composable
private fun PaletteSwatch(palette: ColorPalette, selected: Boolean, onClick: () -> Unit) {
    val context = LocalContext.current
    val current = LocalAppColorScheme.current
    // Read off the theme rather than the setting: "as the phone" is neither.
    val dark = current.backgroundPrimary.luminance() < 0.5f
    val colours = remember(palette, dark) { resolveAppColorScheme(context, palette, dark) }
    val name = stringResource(palette.nameRes)
    val ring by animateColorAsState(if (selected) current.contentPrimary else Color.Transparent, label = "ring")
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name }
            .border(3.dp, ring, CircleShape),
    ) {
        Canvas(Modifier.size(40.dp).clip(CircleShape)) {
            drawRect(colours.stage)
            drawPath(
                Path().apply {
                    moveTo(size.width, 0f)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                },
                colours.selected,
            )
        }
    }
}

/** The top of the home screen, small: the one place where the colour is loud. */
@Composable
private fun LookPreview(carName: String) {
    val scheme = LocalAppColorScheme.current
    val dimens = LocalAppDimens.current
    val shape = RoundedCornerShape(dimens.radius.hero)
    val bars = listOf(.35f, .5f, .42f, .6f, .45f, .9f, .62f, .75f)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(scheme.stage)
            .padding(start = 20.dp, end = 20.dp, top = 16.dp)
            .clearAndSetSemantics {},
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                carName,
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onStage,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(scheme.stageChip)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            )
            Spacer(Modifier.weight(1f))
            Icon(AppIcons.GearSix, null, tint = scheme.onStage, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(312.0.formatMoney(), style = AppNumbers.summary, color = scheme.onStage)
        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxWidth().height(60.dp),
        ) {
            bars.forEachIndexed { index, share ->
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(share)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(if (index == bars.lastIndex) scheme.onStage else scheme.stageBar)
                )
            }
        }
    }
}
