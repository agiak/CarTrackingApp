package com.agcoding.cartrackingapp.presentation.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme

/**
 * Makes the clock and the battery readable on whatever is drawn behind them.
 *
 * The stage is dark in the light theme too, so a screen that starts with it
 * needs light icons. When such a screen leaves, the icons go back to what the
 * plain background asks for.
 */
@Composable
fun StatusBarIcons(over: Color) {
    val plain = LocalAppColorScheme.current.backgroundPrimary
    val view = LocalView.current
    fun show(behind: Color) {
        val window = view.context.findActivity()?.window ?: return
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = behind.luminance() > 0.5f
    }
    SideEffect { show(over) }
    // The latest one, and only on leaving: re-running this on a theme change
    // would put the old theme's icons up for a moment.
    val leaveBehind by rememberUpdatedState(plain)
    DisposableEffect(Unit) { onDispose { show(leaveBehind) } }
}

/** Walk up the context wrappers to reach the hosting Activity, if any. */
internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
