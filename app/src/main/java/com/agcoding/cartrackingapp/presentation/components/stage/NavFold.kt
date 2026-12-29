package com.agcoding.cartrackingapp.presentation.components.stage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * Whether the bar at the bottom has made room for what is being read.
 *
 * It folds on the way down a page and opens on the way back up. It takes
 * [threshold] pixels in one direction, so a finger that trembles moves nothing.
 */
@Stable
class NavFold(private val threshold: Float) {
    var folded by mutableStateOf(false)
        private set

    private var travel = 0f

    /** The page moved by [delta]: below zero is further down it. Only what moved counts, not what was dragged. */
    fun moved(delta: Float, atTop: Boolean) {
        if (delta == 0f) return
        if ((delta < 0) != (travel < 0)) travel = 0f
        travel += delta
        when {
            delta > 0 && (atTop || travel > threshold) -> folded = false
            travel < -threshold -> folded = true
        }
    }

    fun open() {
        travel = 0f
        folded = false
    }
}

/** Null where there is no bar to fold: a preview, a test. */
val LocalNavFold = staticCompositionLocalOf<NavFold?> { null }

/** Goes around the navigation, so that the tabs can tell the bar how they move. */
@Composable
fun ProvideNavFold(content: @Composable () -> Unit) {
    val threshold = with(LocalDensity.current) { 24.dp.toPx() }
    val fold = remember(threshold) { NavFold(threshold) }
    CompositionLocalProvider(LocalNavFold provides fold, content = content)
}
