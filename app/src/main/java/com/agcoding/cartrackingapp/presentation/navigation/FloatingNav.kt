package com.agcoding.cartrackingapp.presentation.navigation

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlin.math.max

/** The three places. What you do there is up in the bar of each one. */
@Composable
fun FloatingNav(
    current: String?,
    alerts: Int,
    onSelect: (BottomNavItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = LocalAppColorScheme.current
    // Going to a screen without the bar picks nothing. The pill waits where it was while the bar fades.
    var place by remember { mutableIntStateOf(0) }
    val index = bottomNavItems.indexOfFirst { it.route == current }
    if (index >= 0) place = index
    Row(
        modifier = modifier
            .padding(StageNavMargin)
            .widthIn(max = 448.dp)
            .fillMaxWidth()
            .height(StageNavHeight)
            .shadow(6.dp, CircleShape)
            .background(scheme.backgroundCard, CircleShape)
            .padding(4.dp)
            .travellingPill(place, bottomNavItems.size, scheme.selected)
            .selectableGroup(),
    ) {
        bottomNavItems.forEachIndexed { i, item ->
            NavItem(
                item = item,
                selected = i == place,
                alerts = if (item is BottomNavItem.Cars) alerts else 0,
                onClick = { onSelect(item) },
                modifier = Modifier.weight(1f),
            )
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
    val ink = selectionColor(selected, scheme.onSelected, scheme.contentSecondary)
    val touch = remember { MutableInteractionSource() }
    val press = pressScale(touch)
    val pop = iconPop(selected)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .clip(CircleShape)
            .selectable(
                selected = selected,
                interactionSource = touch,
                indication = LocalIndication.current,
                role = Role.Tab,
                onClick = onClick,
            )
            .graphicsLayer {
                scaleX = press.value
                scaleY = press.value
            },
    ) {
        val icon = @Composable {
            Icon(
                if (selected) item.selectedIcon else item.unselectedIcon,
                null,
                tint = ink,
                modifier = Modifier.size(24.dp).graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                },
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
