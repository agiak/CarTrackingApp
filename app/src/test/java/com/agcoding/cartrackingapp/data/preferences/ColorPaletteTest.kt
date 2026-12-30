package com.agcoding.cartrackingapp.data.preferences

import com.agcoding.cartrackingapp.presentation.theme.accent
import com.agcoding.cartrackingapp.shared.ui.tokens.actionVersus
import com.agcoding.cartrackingapp.shared.ui.tokens.buildAppColorSchemeFromPrimary
import com.agcoding.cartrackingapp.shared.ui.tokens.caribooScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.contrastWith
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorPaletteTest {

    private fun scheme(palette: ColorPalette, dark: Boolean) =
        palette.accent(dark)?.let { buildAppColorSchemeFromPrimary(it, dark) } ?: caribooScheme(dark)

    @Test
    fun `a colour that was merged away opens as the one that took it in`() {
        assertEquals(ColorPalette.ROYAL_PURPLE, ColorPalette.saved("BERRY_BLAST"))
        assertEquals(ColorPalette.CRIMSON_RED, ColorPalette.saved("CHERRY_BLOSSOM"))
        assertEquals(ColorPalette.NEON_LIME, ColorPalette.saved("NEON_LIME"))
        assertEquals(ColorPalette.OCEAN_TEAL, ColorPalette.saved("NEVER_EXISTED"))
        assertEquals(ColorPalette.OCEAN_TEAL, ColorPalette.saved(null))
    }

    @Test
    fun `no name is claimed twice`() {
        val names = ColorPalette.entries.flatMap { listOf(it.name) + it.merged }
        assertEquals(names.size, names.toSet().size)
    }

    @Test
    fun `every colour looks like itself on screen`() {
        val palettes = ColorPalette.entries - ColorPalette.SYSTEM
        palettes.forEachIndexed { i, one ->
            palettes.drop(i + 1).forEach { other ->
                val apart = listOf(false, true).maxOf { dark ->
                    val a = scheme(one, dark).stage
                    val b = scheme(other, dark).stage
                    abs(a.red - b.red) + abs(a.green - b.green) + abs(a.blue - b.blue)
                }
                assertTrue("$one and $other look the same", apart > 0.15f)
            }
        }
    }

    @Test
    fun `two cars side by side can both be read`() {
        ColorPalette.entries.forEach { palette ->
            listOf(false, true).forEach { dark ->
                val scheme = scheme(palette, dark)
                assertTrue("$palette", scheme.actionVersus.contrastWith(scheme.backgroundCard) >= 4.5f)
                assertTrue("$palette", scheme.actionPrimary.contrastWith(scheme.backgroundCard) >= 4.5f)
            }
        }
    }
}
