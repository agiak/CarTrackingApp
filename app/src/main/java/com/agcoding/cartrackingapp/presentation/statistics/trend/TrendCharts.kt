package com.agcoding.cartrackingapp.presentation.statistics.trend

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.chartMuted
import com.agcoding.cartrackingapp.util.appLocale
import com.agcoding.cartrackingapp.util.formatNumber
import com.agcoding.cartrackingapp.util.nominative
import com.agcoding.cartrackingapp.util.short
import java.time.YearMonth
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private val ChartHeight = 160.dp

/** "Ιαν", and the year on the months where it changes, if there is more than one. */
@Composable
private fun AxisLabel(points: List<TrendPoint>, index: Int, on: Boolean, shown: Boolean) {
    val scheme = LocalAppColorScheme.current
    val month = points[index].month
    val years = points.first().month.year != points.last().month.year
    val style = MaterialTheme.typography.labelSmall
    Text(
        if (shown) month.short(appLocale()) else "",
        style = style,
        fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
        color = if (on) scheme.contentPrimary else scheme.contentSecondary,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Visible,
    )
    if (years) {
        val turns = index == 0 || points[index - 1].month.year != month.year
        Text(
            if (turns) "%02d".format(month.year % 100) else "",
            style = style,
            color = scheme.contentSecondary,
            maxLines = 1,
        )
    }
}

/** Bars from zero. Tapping one brings its figure above the chart. */
@Composable
fun MonthBars(
    points: List<TrendPoint>,
    selected: Int,
    onSelect: (Int) -> Unit,
    describe: (TrendPoint) -> String,
    modifier: Modifier = Modifier,
) {
    val scheme = LocalAppColorScheme.current
    val muted = scheme.chartMuted()
    val max = points.maxOf { it.value ?: 0.0 }.coerceAtLeast(0.0001)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        // Twelve fit a phone. More of them scroll, starting from the latest.
        val column = maxOf(maxWidth / points.size.coerceAtLeast(6), 24.dp)
        Row(
            horizontalArrangement = Arrangement.Start,
            modifier = Modifier.horizontalScroll(rememberScrollState(Int.MAX_VALUE)),
        ) {
            points.forEachIndexed { index, point ->
                val on = index == selected
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(column)
                        .clearAndSetSemantics {
                            contentDescription = describe(point)
                            this.selected = on
                        }
                        .selectable(on, remember { MutableInteractionSource() }, null) { onSelect(index) },
                ) {
                    Box(Modifier.height(ChartHeight).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                        Box(
                            Modifier
                                .width((column - 4.dp).coerceAtMost(32.dp))
                                .fillMaxHeight(((point.value ?: 0.0) / max).toFloat().coerceIn(0.01f, 1f))
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(if (on) scheme.actionPrimary else muted)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    // Every other name when they would run into each other.
                    AxisLabel(points, index, on, column >= 32.dp || (points.lastIndex - index) % 2 == 0)
                }
            }
        }
    }
}

/** A line for a rate, on an axis that need not start at zero. Gaps are bridged. */
@Composable
fun MonthLine(
    points: List<TrendPoint>,
    selected: Int,
    onSelect: (Int) -> Unit,
    describe: (TrendPoint) -> String,
    modifier: Modifier = Modifier,
) {
    val scheme = LocalAppColorScheme.current
    val measurer = rememberTextMeasurer()
    val label = MaterialTheme.typography.labelSmall.copy(color = scheme.contentSecondary)
    val locale = appLocale()
    val known = points.mapNotNull { it.value }
    val low = floor(known.min() - 0.001)
    val high = ceil(known.max() + 0.001).coerceAtLeast(low + 1)
    val step = ceil((high - low) / 4).coerceAtLeast(1.0)
    val lines = generateSequence(low) { it + step }.takeWhile { it <= high }.toList()
    val summary = points.filter { it.value != null }.joinToString("\n", transform = describe)

    Canvas(
        modifier
            .fillMaxWidth()
            .height(ChartHeight + 24.dp)
            .clearAndSetSemantics { contentDescription = summary }
            .pointerInput(points) {
                detectTapGestures { tap ->
                    val left = 28.dp.toPx()
                    val span = (size.width - left - 8.dp.toPx()) / (points.size - 1).coerceAtLeast(1)
                    val near = ((tap.x - left) / span).roundToInt().coerceIn(points.indices)
                    points.indices.filter { points[it].value != null }
                        .minByOrNull { kotlin.math.abs(it - near) }
                        ?.let(onSelect)
                }
            }
    ) {
        val left = 28.dp.toPx()
        val right = size.width - 8.dp.toPx()
        val top = 8.dp.toPx()
        val bottom = ChartHeight.toPx()
        fun x(i: Int) = if (points.size == 1) (left + right) / 2 else left + (right - left) * i / (points.size - 1)
        fun y(v: Double) = (bottom - (bottom - top) * ((v - low) / (high - low))).toFloat()

        lines.forEach { value ->
            drawLine(scheme.surfaceTrack, Offset(left, y(value)), Offset(right, y(value)), 1.dp.toPx())
            val text = measurer.measure(value.formatNumber(0), label)
            drawText(text, topLeft = Offset(0f, y(value) - text.size.height / 2))
        }

        val path = Path()
        points.forEachIndexed { i, point ->
            val value = point.value ?: return@forEachIndexed
            if (path.isEmpty) path.moveTo(x(i), y(value)) else path.lineTo(x(i), y(value))
        }
        drawPath(path, scheme.actionPrimary, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        points.getOrNull(selected)?.value?.let { value ->
            val at = Offset(x(selected), y(value))
            drawCircle(scheme.backgroundCard, 7.dp.toPx(), at)
            drawCircle(scheme.actionPrimary, 5.dp.toPx(), at)
        }

        // As many labels as fit without touching, the first and last among them.
        val two = points.first().month.year != points.last().month.year
        fun text(m: YearMonth) = m.short(locale) + if (two) " %02d".format(m.year % 100) else ""
        val room = ((right - left) / (if (two) 56 else 36).dp.toPx()).toInt().coerceAtLeast(1)
        val every = ceil((points.size - 1).toFloat() / room).toInt().coerceAtLeast(1)
        points.indices.filter { (points.lastIndex - it) % every == 0 }.forEach { i ->
            val laid = measurer.measure(text(points[i].month), label)
            val start = (x(i) - laid.size.width / 2).coerceIn(0f, size.width - laid.size.width)
            drawText(laid, topLeft = Offset(start, bottom + 8.dp.toPx()))
        }
    }
}

@Composable
fun YearMonth.label(): String = "${nominative(appLocale())} $year"
