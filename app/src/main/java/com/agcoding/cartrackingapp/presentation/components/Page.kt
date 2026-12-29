package com.agcoding.cartrackingapp.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import kotlin.math.max

/** A screen you go into: back, a title, a list no wider than is comfortable to read. */
@Composable
fun Page(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    meta: String? = null,
    actions: @Composable () -> Unit = {},
    pinned: (@Composable () -> Unit)? = null,
    listState: LazyListState = rememberLazyListState(),
    spacing: Int = 8,
    bottom: (@Composable () -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val scheme = LocalAppColorScheme.current
    Box(modifier.fillMaxSize().background(scheme.backgroundPrimary), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 672.dp).fillMaxSize()) {
            ScreenHeader(title = title, onBack = onBack, meta = meta, horizontalPadding = 16.dp, actions = actions)
            if (pinned != null) {
                Box(Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp)) { pinned() }
            }
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(spacing.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                content = content,
            )
            if (bottom != null) {
                Box(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 12.dp)) { bottom() }
            }
        }
    }
}

/** A white card with an optional title, and an optional word on the right of it. */
@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    action: String? = null,
    onAction: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = LocalAppColorScheme.current
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LocalAppDimens.current.radius.card))
            .background(scheme.backgroundCard)
            .padding(vertical = 16.dp),
    ) {
        if (title != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp),
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.contentPrimary,
                    modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                )
                if (action != null) {
                    Text(
                        action,
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.actionPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onAction)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        content()
    }
}

/** "Μέσος μήνας … 6,9 L/100", with a note under the figure. */
@Composable
fun FactRow(label: String, value: String, modifier: Modifier = Modifier, note: String? = null) {
    val scheme = LocalAppColorScheme.current
    Row(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = scheme.contentPrimary,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        // Never more than its share: a long note must not squeeze the label out.
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.widthIn(max = 180.dp)) {
            Text(value, style = MaterialTheme.typography.titleSmall, color = scheme.contentPrimary, textAlign = TextAlign.End)
            if (note != null) {
                Text(
                    note,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.contentSecondary,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Opens something: an icon, what it is, a line about it, a caret. */
@Composable
fun LinkRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    detailColor: Color = LocalAppColorScheme.current.contentSecondary,
    horizontalPadding: Int = 20,
    trailing: (@Composable () -> Unit)? = null,
) {
    val scheme = LocalAppColorScheme.current
    val dimens = LocalAppDimens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(horizontal = horizontalPadding.dp, vertical = 8.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(dimens.size.iconTile)
                .clip(RoundedCornerShape(dimens.radius.iconTile))
                .background(scheme.backgroundSecondary),
        ) {
            Icon(icon, null, tint = scheme.contentPrimary, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.contentPrimary)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = detailColor)
            }
        }
        Spacer(Modifier.width(8.dp))
        if (trailing != null) trailing()
        else Icon(AppIcons.CaretRight, null, tint = scheme.contentSecondary, modifier = Modifier.size(18.dp))
    }
}

/** A name, its figure, and a bar for how it stands against the largest. */
@Composable
fun BarRow(
    label: String,
    value: String,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    detail: String? = null,
    remark: String? = null,
    remarkColor: Color = LocalAppColorScheme.current.actionPrimary,
    onClick: (() -> Unit)? = null,
) {
    val scheme = LocalAppColorScheme.current
    val dimens = LocalAppDimens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        if (icon != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(dimens.size.iconTile)
                    .clip(RoundedCornerShape(dimens.radius.iconTile))
                    .background(scheme.backgroundSecondary),
            ) {
                Icon(icon, null, tint = scheme.contentPrimary, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label,
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.contentPrimary,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                Text(value, style = MaterialTheme.typography.titleMedium, color = scheme.contentPrimary)
            }
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
            if (detail != null) {
                Spacer(Modifier.height(4.dp))
                Text(detail, style = MaterialTheme.typography.bodySmall, color = scheme.contentSecondary)
            }
            if (remark != null) {
                Spacer(Modifier.height(2.dp))
                Text(remark, style = MaterialTheme.typography.labelMedium, color = remarkColor)
            }
        }
    }
}
