package com.agcoding.cartrackingapp.presentation.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.selectionColor
import com.agcoding.cartrackingapp.presentation.components.stage.StageNavHeight
import com.agcoding.cartrackingapp.presentation.components.stage.StageNavMargin
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import kotlin.math.max

/**
 * The three places, and the one thing people open the app to do.
 *
 * "Γράψε" stands beside the bar rather than in it because it is not a place:
 * it opens the entry form and brings you back. It carries its word, since a
 * bare plus could have meant a car, a trip or a file.
 */
@Composable
fun FloatingNav(
    current: String?,
    alerts: Int,
    onSelect: (BottomNavItem) -> Unit,
    onWrite: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val scheme = LocalAppColorScheme.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .padding(horizontal = StageNavMargin, vertical = StageNavMargin),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(StageNavHeight)
                .shadow(6.dp, CircleShape)
                .background(scheme.backgroundCard, CircleShape)
                .padding(4.dp)
                .selectableGroup(),
        ) {
            bottomNavItems.forEach { item ->
                NavItem(
                    item = item,
                    selected = current == item.route,
                    alerts = if (item is BottomNavItem.Cars) alerts else 0,
                    onClick = { onSelect(item) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (onWrite != null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .size(StageNavHeight)
                    .shadow(6.dp, CircleShape)
                    .background(scheme.actionPrimary, CircleShape)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onWrite),
            ) {
                Icon(AppIcons.Plus, null, tint = scheme.actionContent, modifier = Modifier.size(24.dp))
                Text(
                    stringResource(R.string.nav_write),
                    style = navLabel(),
                    color = scheme.actionContent,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun NavItem(
    item: BottomNavItem,
    selected: Boolean,
    alerts: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = LocalAppColorScheme.current
    val container = selectionColor(selected, scheme.selected, scheme.selected.copy(alpha = 0f), 180)
    val ink = if (selected) scheme.onSelected else scheme.contentSecondary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .clip(CircleShape)
            .background(container)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
    ) {
        val icon = @Composable {
            Icon(
                if (selected) item.selectedIcon else item.unselectedIcon,
                null,
                tint = ink,
                modifier = Modifier.size(24.dp),
            )
        }
        if (alerts > 0) {
            val spoken = stringResource(R.string.nav_alerts_cd, alerts)
            BadgedBox(
                badge = {
                    Badge(
                        containerColor = scheme.statusWarning,
                        contentColor = scheme.backgroundCard,
                        modifier = Modifier.semantics { contentDescription = spoken },
                    ) { Text(alerts.toString()) }
                },
            ) { icon() }
        } else {
            icon()
        }
        Spacer(Modifier.height(1.dp))
        Text(
            stringResource(item.labelResId),
            style = navLabel(),
            color = ink,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
        )
    }
}

@Composable
private fun navLabel() = TextStyle(
    fontFamily = MaterialTheme.typography.labelSmall.fontFamily,
    fontSize = 11.sp,
    lineHeight = 14.sp,
    fontWeight = FontWeight.SemiBold,
)
