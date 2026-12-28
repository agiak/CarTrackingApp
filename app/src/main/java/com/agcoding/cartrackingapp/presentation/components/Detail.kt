package com.agcoding.cartrackingapp.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.stage.splitAmount
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.shared.ui.tokens.AppNumbers
import com.agcoding.cartrackingapp.util.appLocale
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** An icon on its square, the way every row of the app begins. */
@Composable
fun IconTile(icon: ImageVector, modifier: Modifier = Modifier) {
    val scheme = LocalAppColorScheme.current
    val dimens = LocalAppDimens.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(dimens.size.iconTile)
            .clip(RoundedCornerShape(dimens.radius.iconTile))
            .background(scheme.backgroundSecondary),
    ) {
        Icon(icon, null, tint = scheme.contentPrimary, modifier = Modifier.size(24.dp))
    }
}

/** "Πέμ 24/12/2026, 18:42" */
@Composable
fun Long.asMoment(): String {
    val locale = appLocale()
    val format = remember(locale) { DateTimeFormatter.ofPattern("EEE dd/MM/yyyy, HH:mm", locale) }
    return Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).format(format)
        .replaceFirstChar { it.titlecase(locale) }
}

/** The card a detail opens on: when, what kind, how much, and [content] under it. */
@Composable
fun AmountCard(
    timestamp: Long,
    icon: ImageVector,
    amount: Double,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = LocalAppColorScheme.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LocalAppDimens.current.radius.hero))
            .background(scheme.backgroundCard)
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                timestamp.asMoment(),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.contentSecondary,
                modifier = Modifier.weight(1f),
            )
            IconTile(icon)
        }
        Spacer(Modifier.height(4.dp))
        BasicText(
            text = splitAmount(amount),
            style = AppNumbers.summary.copy(
                fontWeight = FontWeight.Bold,
                color = scheme.contentPrimary,
                lineHeight = 1.1.em,
                letterSpacing = (-0.03).em,
            ),
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 48.sp, stepSize = 1.sp),
            modifier = Modifier.fillMaxWidth().height(56.dp),
        )
        content()
    }
}

/** A small word above what it names. With [onClick], something to open or to fill in. */
@Composable
fun InfoLine(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    trailing: ImageVector = AppIcons.CaretRight,
    onClick: (() -> Unit)? = null,
) {
    val scheme = LocalAppColorScheme.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 60.dp)
            .padding(vertical = 6.dp),
    ) {
        IconTile(icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = scheme.contentSecondary)
            Text(value, style = MaterialTheme.typography.bodyLarge, color = scheme.contentPrimary)
        }
        if (onClick != null) {
            Spacer(Modifier.width(8.dp))
            Icon(trailing, null, tint = scheme.contentSecondary, modifier = Modifier.size(20.dp))
        }
    }
}

/** A detail that is still loading, in its own shape. */
fun LazyListScope.detailSkeleton() {
    item { SkeletonBlock(Modifier.fillMaxWidth().height(168.dp)) }
    items(4) { SkeletonBlock(Modifier.fillMaxWidth().height(64.dp)) }
}

/** What it opened on was deleted in the meantime. */
fun LazyListScope.detailGone(onBack: () -> Unit) {
    item { EntryGone(onBack) }
}

/** The same, on a form. */
@Composable
fun EntryGone(onBack: () -> Unit) {
    EmptyMessage(
        icon = AppIcons.Tray,
        title = stringResource(R.string.detail_gone_title),
        body = stringResource(R.string.detail_gone_body),
        actionLabel = stringResource(R.string.detail_gone_action),
        onAction = onBack,
    )
}
