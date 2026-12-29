package com.agcoding.cartrackingapp.presentation.components.stage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.labelRes
import com.agcoding.cartrackingapp.presentation.components.selectionColor
import com.agcoding.cartrackingapp.presentation.entry.EntryKind
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.shared.ui.tokens.AppNumbers
import com.agcoding.cartrackingapp.util.formatNumber

/** What a tab's bar says about syncing: an icon and a word or two. */
data class StageSync(val icon: ImageVector, val label: String, val onClick: () -> Unit)

/** The row at the top of a tab: where you are, whether it is saved, settings. */
@Composable
fun StageTopBar(
    onSettings: () -> Unit,
    sync: StageSync? = null,
    /** One more thing to do here. It takes the room of the words beside the sync icon. */
    action: (@Composable () -> Unit)? = null,
    leading: @Composable RowScope.() -> Unit,
) {
    val scheme = LocalAppColorScheme.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(start = 16.dp, end = 8.dp),
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) { leading() }
        if (sync != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = sync.onClick)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 6.dp),
            ) {
                Icon(
                    sync.icon,
                    if (action != null) sync.label else null,
                    tint = scheme.stageMuted,
                    modifier = Modifier.size(if (action != null) 22.dp else 18.dp),
                )
                if (action == null) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        sync.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.stageMuted,
                        maxLines = 1,
                    )
                }
            }
        }
        action?.invoke()
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onSettings),
        ) {
            Icon(
                AppIcons.GearSix,
                stringResource(R.string.settings),
                tint = scheme.onStage,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/** The two things people open the app to do, for the car on the home screen. */
@Composable
fun WriteButtons(onWrite: (EntryKind) -> Unit) {
    val scheme = LocalAppColorScheme.current
    Row(Modifier.padding(start = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        EntryKind.entries.forEach { kind ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(scheme.selected)
                    .clickable(role = Role.Button) { onWrite(kind) },
            ) {
                Icon(
                    kind.icon,
                    stringResource(kind.labelRes),
                    tint = scheme.onSelected,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/** One line over the bar: something is due. What exactly opens on a tap. */
@Composable
fun StageNotice(text: String, icon: ImageVector, onClick: () -> Unit, onClear: () -> Unit, more: Int = 0) {
    val scheme = LocalAppColorScheme.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, top = 8.dp)
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(scheme.stageChip)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 12.dp),
    ) {
        Icon(icon, null, tint = scheme.selected, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = scheme.onStage,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (more > 0) {
            Spacer(Modifier.width(8.dp))
            Text(
                "+$more",
                style = MaterialTheme.typography.labelLarge,
                color = scheme.stageMuted,
                maxLines = 1,
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 48.dp, height = 40.dp)
                .clickable(role = Role.Button, onClick = onClear),
        ) {
            Icon(AppIcons.X, stringResource(R.string.dismiss), tint = scheme.onStage, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun StageTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        color = LocalAppColorScheme.current.onStage,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.semantics { heading() },
    )
}

/** The bar of a stage that was opened from somewhere: the way back, and whose it is. */
@Composable
fun StageBackBar(title: String, onBack: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 4.dp, end = 16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onBack),
        ) {
            Icon(
                AppIcons.ArrowLeft,
                stringResource(R.string.back),
                tint = LocalAppColorScheme.current.onStage,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(4.dp))
        StageTitle(title)
    }
}

/** Opens a choice: the car, the period. */
@Composable
fun StagePill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    large: Boolean = false,
) {
    val scheme = LocalAppColorScheme.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(if (large) 48.dp else 40.dp)
            .clip(CircleShape)
            .background(scheme.stageChip)
            .clickable(onClick = onClick)
            .padding(horizontal = if (large) 14.dp else 12.dp),
    ) {
        Text(
            label,
            style = if (large) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
            color = scheme.onStage,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 180.dp),
        )
        Spacer(Modifier.width(6.dp))
        Icon(AppIcons.CaretDown, null, tint = scheme.onStage, modifier = Modifier.size(16.dp))
    }
}

/** A short fact under the amount. Not a button, so it does not look like one. */
@Composable
fun StageChip(label: String, modifier: Modifier = Modifier) {
    val scheme = LocalAppColorScheme.current
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = scheme.onStage,
        modifier = modifier
            .clip(CircleShape)
            .background(scheme.stageChip)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/**
 * The amount a stage is about, with what it is above it.
 *
 * The cents are set small so the euros read from arm's length. Long amounts
 * shrink to fit the line and are never cut.
 */
@Composable
fun StageAmount(
    label: String,
    amount: Double,
    modifier: Modifier = Modifier,
    large: Boolean = false,
    chip: String? = null,
) {
    val scheme = LocalAppColorScheme.current
    val max = if (large) 64.sp else 44.sp
    Column(modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = scheme.stageMuted)
        Spacer(Modifier.height(4.dp))
        BasicText(
            text = splitAmount(amount),
            style = AppNumbers.summary.copy(
                fontWeight = FontWeight.Bold,
                color = scheme.onStage,
                lineHeight = 1.1.em,
                letterSpacing = (-0.03).em,
            ),
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = max, stepSize = 1.sp),
            modifier = Modifier.fillMaxWidth().height(if (large) 72.dp else 52.dp),
        )
        if (chip != null) {
            Spacer(Modifier.height(4.dp))
            StageChip(chip)
        }
    }
}

@Composable
fun splitAmount(amount: Double): AnnotatedString {
    val number = amount.formatNumber(2)
    val whole = stringResource(R.string.currency_eur_format, number)
    val euros = number.dropLast(3)
    val start = whole.indexOf(number).coerceAtLeast(0)
    return buildAnnotatedString {
        append(whole)
        val small = SpanStyle(fontSize = 0.45.em, letterSpacing = 0.em, fontWeight = FontWeight.SemiBold)
        addStyle(small, 0, start)
        addStyle(small, start + euros.length, whole.length)
    }
}

data class StageBar(val label: String, val value: Double, val description: String)

/** Twelve months on the stage. The lit one is the month in the amount above. */
@Composable
fun StageBars(bars: List<StageBar>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val scheme = LocalAppColorScheme.current
    val max = bars.maxOfOrNull { it.value }?.takeIf { it > 0 } ?: 1.0
    Row(
        modifier = modifier.fillMaxWidth().selectableGroup(),
    ) {
        bars.forEachIndexed { index, bar ->
            val on = index == selected
            // The whole column answers, empty part and name included: a quiet
            // month would otherwise be a target four pixels high.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .selectable(on, role = Role.Tab) { onSelect(index) }
                    .padding(horizontal = 2.dp)
                    .semantics { contentDescription = bar.description },
            ) {
                Box(Modifier.height(92.dp).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight((bar.value / max).toFloat().coerceIn(0.04f, 1f))
                            .clip(RoundedCornerShape(4.dp))
                            .background(selectionColor(on, scheme.selected, scheme.stageBar))
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    bar.label,
                    style = TextStyle(
                        fontFamily = MaterialTheme.typography.labelSmall.fontFamily,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (on) scheme.onStage else scheme.stageMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
        }
    }
}

/**
 * The filter shared by the statistics and the entries: which cars, when, and a
 * way back once either has been touched.
 */
@Composable
fun StatsFilterRow(
    carLabel: String?,
    periodLabel: String,
    onCar: () -> Unit,
    onPeriod: () -> Unit,
    onReset: (() -> Unit)?,
) {
    val scheme = LocalAppColorScheme.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(end = 8.dp, bottom = 12.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            if (carLabel != null) StagePill(carLabel, onCar)
            StagePill(periodLabel, onPeriod)
        }
        if (onReset != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onReset),
            ) {
                Icon(
                    AppIcons.ArrowCounterClockwise,
                    stringResource(R.string.stats_filter_reset),
                    tint = scheme.onStage,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
