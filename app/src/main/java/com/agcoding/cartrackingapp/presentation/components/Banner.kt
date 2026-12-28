package com.agcoding.cartrackingapp.presentation.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons

enum class BannerTone { INFO, QUIET, WARNING, ERROR }

/**
 * One thing to know, and at most one thing to do about it.
 *
 * With [actionLabel] the action is a full button, for what should not be
 * missed. Without it the whole banner is the button and ends in an arrow.
 */
@Composable
fun Banner(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    body: String? = null,
    tone: BannerTone = BannerTone.INFO,
    onClick: (() -> Unit)? = null,
    actionLabel: String? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val scheme = LocalAppColorScheme.current
    val (container, ink) = when (tone) {
        BannerTone.INFO -> scheme.selected to scheme.onSelected
        BannerTone.QUIET -> scheme.backgroundSecondary to scheme.contentPrimary
        BannerTone.WARNING -> scheme.statusWarningSubtle to scheme.onWarningContainer
        BannerTone.ERROR -> scheme.statusErrorSubtle to scheme.onErrorContainer
    }
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LocalAppDimens.current.radius.card))
            .background(container)
            .then(if (onClick != null && actionLabel == null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = if (actionLabel == null) Alignment.CenterVertically else Alignment.Top) {
            Icon(icon, null, tint = ink, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = ink)
                if (body != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(body, style = MaterialTheme.typography.bodyMedium, color = ink)
                }
            }
            if (onDismiss != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onDismiss),
                ) {
                    Icon(AppIcons.X, stringResource(R.string.dismiss), tint = ink, modifier = Modifier.size(20.dp))
                }
            } else if (onClick != null && actionLabel == null) {
                Spacer(Modifier.width(12.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(ink),
                ) {
                    Icon(AppIcons.ArrowRight, null, tint = container, modifier = Modifier.size(18.dp))
                }
            }
        }
        if (onClick != null && actionLabel != null) {
            Spacer(Modifier.height(12.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(ink)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = container,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Nothing here yet: why, and what to do about it. */
@Composable
fun EmptyMessage(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val scheme = LocalAppColorScheme.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 40.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(scheme.backgroundSecondary),
        ) {
            Icon(icon, null, tint = scheme.actionPrimary, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = scheme.contentPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp),
        )
        if (body != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                body,
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.contentSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp),
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(scheme.selected)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 24.dp, vertical = 8.dp),
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge, color = scheme.onSelected)
            }
        }
    }
}

/** A grey stand-in while something loads, the size of what is coming. */
@Composable
fun SkeletonBlock(modifier: Modifier = Modifier, color: Color = LocalAppColorScheme.current.surfaceTrack) {
    if (LocalInspectionMode.current) {
        // A preview never settles on an animation that never ends.
        Box(modifier.clip(RoundedCornerShape(12.dp)).background(color))
        return
    }
    val infinite = rememberInfiniteTransition(label = "skeleton")
    val alpha = infinite.animateFloat(
        initialValue = 1f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(
            tween(900),
            RepeatMode.Reverse,
        ),
        label = "skeletonAlpha",
    )
    Box(
        modifier
            .graphicsLayer { this.alpha = alpha.value }
            .clip(RoundedCornerShape(12.dp))
            .background(color)
    )
}
