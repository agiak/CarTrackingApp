package com.agcoding.cartrackingapp.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.agcoding.cartrackingapp.presentation.statistics.trend.label

/**
 * A colour that slides from [off] to [on] when something is picked.
 *
 * The picking is what is animated, not the colour. `animateColorAsState` would
 * also animate when the theme changes both ends, and then every chip on the
 * screen keeps the old theme for a moment after the page behind it has moved on.
 */
@Composable
fun selectionColor(selected: Boolean, on: Color, off: Color, millis: Int = 150): Color {
    val share by animateFloatAsState(if (selected) 1f else 0f, tween(millis), label = "selection")
    return lerp(off, on, share)
}
