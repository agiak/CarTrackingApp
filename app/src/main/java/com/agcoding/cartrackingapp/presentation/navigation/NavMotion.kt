package com.agcoding.cartrackingapp.presentation.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

/** How the bar moves. The design system has the same numbers, under FloatingNav. */
private object NavMotion {
    /** The edge in front gets there first and the one behind catches up: the pill stretches. */
    val front: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.85f, stiffness = 700f)
    val back: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.8f, stiffness = 260f)

    const val POP_FROM = 0.78f
    val pop: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.45f, stiffness = 600f)

    const val PRESSED = 0.92f
    val press: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.7f, stiffness = 800f)
}

/**
 * The pill behind the picked one of [count] places. There is one, and it travels.
 * The edges are read while drawing, so a slide composes nothing.
 */
@Composable
fun Modifier.travellingPill(index: Int, count: Int, color: Color): Modifier {
    val travel = updateTransition(index, label = "pill")
    val left = travel.animateFloat(
        transitionSpec = { if (targetState < initialState) NavMotion.front else NavMotion.back },
        label = "left",
    ) { it.toFloat() }
    val right = travel.animateFloat(
        transitionSpec = { if (targetState > initialState) NavMotion.front else NavMotion.back },
        label = "right",
    ) { it + 1f }
    return drawBehind {
        val step = size.width / count
        drawRoundRect(
            color = color,
            topLeft = Offset(left.value * step, 0f),
            size = Size((right.value - left.value) * step, size.height),
            cornerRadius = CornerRadius(size.height / 2),
        )
    }
}

/** The icon springs up when its place is picked. The one already picked at first sight stays still. */
@Composable
fun iconPop(selected: Boolean): State<Float> {
    val scale = remember { Animatable(1f) }
    var before by remember { mutableStateOf(selected) }
    LaunchedEffect(selected) {
        if (selected && !before) {
            before = true
            scale.snapTo(NavMotion.POP_FROM)
            scale.animateTo(1f, NavMotion.pop)
        } else {
            before = selected
            scale.snapTo(1f)
        }
    }
    return scale.asState()
}

@Composable
fun pressScale(source: InteractionSource): State<Float> {
    val pressed by source.collectIsPressedAsState()
    return animateFloatAsState(if (pressed) NavMotion.PRESSED else 1f, NavMotion.press, label = "press")
}
