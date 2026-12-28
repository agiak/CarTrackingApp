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
        ColorPalette.AMBER_GOLD -> R.string.palette_amber_gold
        ColorPalette.DEEP_INDIGO -> R.string.palette_deep_indigo
        ColorPalette.SLATE_GRAY -> R.string.palette_slate_gray
        ColorPalette.ROSE_PINK -> R.string.palette_rose_pink
        ColorPalette.MINT_BREEZE -> R.string.palette_mint_breeze
        ColorPalette.LAVENDER_DREAM -> R.string.palette_lavender_dream
        ColorPalette.CORAL_SUNSET -> R.string.palette_coral_sunset
        ColorPalette.EMERALD_FOREST -> R.string.palette_emerald_forest
        ColorPalette.ELECTRIC_CYAN -> R.string.palette_electric_cyan
        ColorPalette.MIDNIGHT_BLACK -> R.string.palette_midnight_black
        ColorPalette.ICE_WHITE -> R.string.palette_ice_white
        ColorPalette.NEON_MAGENTA -> R.string.palette_neon_magenta
        ColorPalette.DARK_OLIVE -> R.string.palette_dark_olive
        ColorPalette.VOLCANIC_ASH -> R.string.palette_volcanic_ash
        ColorPalette.SUNSET_FIRE -> R.string.palette_sunset_fire
        ColorPalette.TROPICAL_PARADISE -> R.string.palette_tropical_paradise
        ColorPalette.ROYAL_GOLD -> R.string.palette_royal_gold
        ColorPalette.BERRY_BLAST -> R.string.palette_berry_blast
        ColorPalette.NEON_NIGHT -> R.string.palette_neon_night
        ColorPalette.AUTUMN_HARVEST -> R.string.palette_autumn_harvest
        ColorPalette.ARCTIC_FROST -> R.string.palette_arctic_frost
        ColorPalette.CHERRY_BLOSSOM -> R.string.palette_cherry_blossom
        ColorPalette.EMERALD_SEA -> R.string.palette_emerald_sea
        ColorPalette.GOLDEN_HOUR -> R.string.palette_golden_hour
        ColorPalette.NEON_LIME -> R.string.palette_neon_lime
        ColorPalette.HOT_LAVA -> R.string.palette_hot_lava
        ColorPalette.CYBER_PINK -> R.string.palette_cyber_pink
        ColorPalette.OCEAN_SUNSET -> R.string.palette_ocean_sunset
        ColorPalette.FOREST_AMBER -> R.string.palette_forest_amber
        ColorPalette.SAPPHIRE_ROSE -> R.string.palette_sapphire_rose
        ColorPalette.ELECTRIC_VIOLET -> R.string.palette_electric_violet
        ColorPalette.CANDY_CRUSH -> R.string.palette_candy_crush
        ColorPalette.MIDNIGHT_SUN -> R.string.palette_midnight_sun
        ColorPalette.STRAWBERRY_MINT -> R.string.palette_strawberry_mint
    }

/** The ones shown before "see them all": one of each family. */
val FeaturedPalettes = listOf(
    ColorPalette.OCEAN_TEAL,
    ColorPalette.SYSTEM,
    ColorPalette.DEFAULT_BLUE,
    ColorPalette.DEEP_INDIGO,
    ColorPalette.ROYAL_PURPLE,
    ColorPalette.ROSE_PINK,
    ColorPalette.CRIMSON_RED,
    ColorPalette.SUNSET_ORANGE,
    ColorPalette.FOREST_GREEN,
    ColorPalette.SLATE_GRAY,
)
