package com.agcoding.cartrackingapp.presentation.look

import androidx.annotation.StringRes
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.data.preferences.ColorPalette

@get:StringRes
val ColorPalette.nameRes: Int
    get() = when (this) {
        ColorPalette.SYSTEM -> R.string.palette_system
        ColorPalette.DEFAULT_BLUE -> R.string.palette_default_blue
        ColorPalette.SUNSET_ORANGE -> R.string.palette_sunset_orange
        ColorPalette.FOREST_GREEN -> R.string.palette_forest_green
        ColorPalette.ROYAL_PURPLE -> R.string.palette_royal_purple
        ColorPalette.OCEAN_TEAL -> R.string.palette_ocean_teal
        ColorPalette.CRIMSON_RED -> R.string.palette_crimson_red
        ColorPalette.DEEP_INDIGO -> R.string.palette_deep_indigo
        ColorPalette.SLATE_GRAY -> R.string.palette_slate_gray
        ColorPalette.ROSE_PINK -> R.string.palette_rose_pink
        ColorPalette.ELECTRIC_CYAN -> R.string.palette_electric_cyan
        ColorPalette.MIDNIGHT_BLACK -> R.string.palette_midnight_black
        ColorPalette.NEON_LIME -> R.string.palette_neon_lime
        ColorPalette.ELECTRIC_VIOLET -> R.string.palette_electric_violet
    }
