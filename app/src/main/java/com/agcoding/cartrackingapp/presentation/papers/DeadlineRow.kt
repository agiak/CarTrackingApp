package com.agcoding.cartrackingapp.presentation.papers

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.domain.model.Deadline
import com.agcoding.cartrackingapp.domain.model.ExpiryLevel
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons

/**
 * One thing that falls due. Colour is saved for what needs attention, and even
 * then it comes with an icon and words, never on its own.
 */
@Composable
fun DeadlineRow(
    deadline: Deadline,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 20.dp,
) {
    val scheme = LocalAppColorScheme.current
    val dimens = LocalAppDimens.current
    val level = deadline.level
    val (container, ink) = when (level) {
        ExpiryLevel.EXPIRED -> scheme.statusErrorSubtle to scheme.onErrorContainer
        ExpiryLevel.TODAY, ExpiryLevel.URGENT -> scheme.statusWarningSubtle to scheme.onWarningContainer
        else -> scheme.backgroundSecondary to scheme.contentPrimary
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 68.dp)
            .padding(horizontal = horizontalPadding, vertical = 10.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(dimens.size.iconTile)
                .clip(RoundedCornerShape(dimens.radius.iconTile))
                .background(container),
        ) {
            Icon(deadline.icon, null, tint = ink, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                deadline.name(),
                style = MaterialTheme.typography.titleSmall,
                color = scheme.contentPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                deadline.detail(),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.contentSecondary,
            )
        }
        Spacer(Modifier.width(8.dp))
        if (level.needsAttention) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(container)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Icon(
                    if (level == ExpiryLevel.EXPIRED) AppIcons.WarningCircle else AppIcons.Warning,
                    null,
                    tint = ink,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(deadline.tag(), style = MaterialTheme.typography.labelLarge, color = ink, maxLines = 1)
            }
        } else {
            Text(
                deadline.tag(),
                style = MaterialTheme.typography.labelLarge,
                color = when (level) {
                    ExpiryLevel.SOON -> scheme.statusWarning
                    ExpiryLevel.NONE -> scheme.actionPrimary
                    else -> scheme.contentSecondary
                },
                maxLines = 1,
            )
        }
    }
}
