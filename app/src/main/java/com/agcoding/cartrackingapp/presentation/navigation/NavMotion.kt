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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.agcoding.cartrackingapp.presentation.components.stage.StageNavHeight
import kotlin.math.roundToInt

private val FoldedWidth = 204.dp
private val FoldedHeight = 52.dp

/** How the bar moves. The design system has the same numbers, under FloatingNav. */
private object NavMotion {
    /** The edge in front gets there first and the one behind catches up: the pill stretches. */
    val front: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.85f, stiffness = 700f)
    val back: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.8f, stiffness = 260f)

    const val POP_FROM = 0.78f
    val pop: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.45f, stiffness = 600f)

    /** Folding and opening again, as the page scrolls. */
    val fold: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.82f, stiffness = 380f)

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

/** 0 when the bar is open with its names, 1 when it is down to its icons. */
@Composable
fun navFoldShare(folded: Boolean): State<Float> =
    animateFloatAsState(if (folded) 1f else 0f, NavMotion.fold, label = "fold")

/** Shrinks towards the middle of the bottom edge. Read while measuring, so folding composes nothing. */
fun Modifier.foldingBar(share: State<Float>): Modifier = layout { measurable, constraints ->
    val width = lerp(constraints.maxWidth.toFloat(), FoldedWidth.toPx(), share.value).roundToInt()
        .coerceIn(0, constraints.maxWidth)
    val height = lerp(StageNavHeight.toPx(), FoldedHeight.toPx(), share.value).roundToInt()
    val bar = measurable.measure(Constraints.fixed(width, height))
    layout(width, height) { bar.place(0, 0) }
}

/** The name under an icon: gone before the bar gets too narrow for it, and still there for TalkBack. */
fun Modifier.foldingLabel(share: State<Float>): Modifier = layout { measurable, constraints ->
    val label = measurable.measure(constraints)
    val height = (label.height * (1f - share.value)).roundToInt().coerceAtLeast(0)
    layout(label.width, height) {
        label.placeWithLayer(0, 0) { alpha = (1f - share.value * 2f).coerceIn(0f, 1f) }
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
