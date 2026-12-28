package com.agcoding.cartrackingapp.shared.ui.tokens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import kotlin.math.abs

/**
 * The spending categories as colours: fuel, service, papers, everything else.
 *
 * They mean the same thing on every chart and they do not follow the palette:
 * somebody who has learned that the teal band is fuel keeps that when they
 * change theme. They live only in charts; the text beside them stays ink.
 */
val AppColorScheme.categoryFuel: Color
    get() = if (isDark) Color(0xFF26A69A) else Color(0xFF009688)

val AppColorScheme.categoryService: Color
    get() = if (isDark) Color(0xFFE0692E) else Color(0xFFD9541E)

/** Insurance, road tax, inspection: what the state and the insurer ask for. */
val AppColorScheme.categoryPapers: Color
    get() = if (isDark) Color(0xFF8F7CF0) else Color(0xFF5B3FD6)

val AppColorScheme.categoryOther: Color
    get() = if (isDark) Color(0xFF82938C) else Color(0xFF76857F)

/**
 * [count] colours for a chart whose series are not a fixed set of categories —
 * the stations bar, where the bands are whatever places the user refuelled at.
 *
 * Built the same way as the three above, by turning the chosen primary around
 * the wheel, so a stations chart belongs to the user's palette exactly as the
 * cost breakdown does. The first band is the primary itself, which keeps the
 * biggest share the accent colour here too.
 *
 * The spread stops short of a full lap so the last colour cannot come back
 * round to look like the first.
 */
fun AppColorScheme.seriesColors(count: Int): List<Color> {
    if (count <= 0) return emptyList()
    if (count == 1) return listOf(actionPrimary)
    val step = SERIES_ARC / (count - 1)
    return List(count) { index -> actionPrimary.rotateHue(index * step) }
}

/** Short of 360° on purpose: see [seriesColors]. */
private const val SERIES_ARC = 280f

/**
 * Turns a colour around the hue wheel, keeping how saturated and how bright it
 * is. A grey has no hue to turn, so it is returned untouched rather than
 * becoming an arbitrary colour.
 */
internal fun Color.rotateHue(degrees: Float): Color {
    val max = maxOf(red, green, blue)
    val min = minOf(red, green, blue)
    val delta = max - min
    if (delta == 0f) return this

    val hue = when (max) {
        red -> 60f * (((green - blue) / delta) % 6f)
        green -> 60f * (((blue - red) / delta) + 2f)
        else -> 60f * (((red - green) / delta) + 4f)
    }
    // Two modulos: the first can leave a negative angle, and a negative hue
    // would send the conversion below into the wrong sector.
    val rotated = ((hue + degrees) % 360f + 360f) % 360f
    val saturation = if (max == 0f) 0f else delta / max

    return hsvToColor(rotated, saturation, max, alpha)
}

private fun hsvToColor(hue: Float, saturation: Float, value: Float, alpha: Float): Color {
    val chroma = value * saturation
    val second = chroma * (1f - abs((hue / 60f) % 2f - 1f))
    val base = value - chroma

    val (r, g, b) = when {
        hue < 60f -> Triple(chroma, second, 0f)
        hue < 120f -> Triple(second, chroma, 0f)
        hue < 180f -> Triple(0f, chroma, second)
        hue < 240f -> Triple(0f, second, chroma)
        hue < 300f -> Triple(second, 0f, chroma)
        else -> Triple(chroma, 0f, second)
    }
    return Color(r + base, g + base, b + base, alpha)
}

/** The rest of a chart, next to the one mark in the accent. */
fun AppColorScheme.chartMuted(): Color = actionPrimary.copy(alpha = 0.42f).compositeOver(backgroundCard)
