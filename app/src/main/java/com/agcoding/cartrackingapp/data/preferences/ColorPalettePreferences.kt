package com.agcoding.cartrackingapp.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

private val Context.colorPaletteDataStore: DataStore<Preferences> by preferencesDataStore(name = "color_palette_settings")

/**
 * The colours to choose from, in the order they are shown: Cariboo's own, the
 * wallpaper's, and then round the colour wheel.
 *
 * There used to be forty-one. A palette is one accent and the theme steps it
 * until text can be read on it, which left many of them the same on screen,
 * three of them to the last digit. [merged] is what each one took in, so that
 * whoever had picked one of those keeps the colour under its new name.
 */
enum class ColorPalette(vararg val merged: String) {
    OCEAN_TEAL("MINT_BREEZE", "EMERALD_SEA", "ARCTIC_FROST", "TROPICAL_PARADISE"),
    SYSTEM,
    ELECTRIC_CYAN,
    DEFAULT_BLUE("NEON_NIGHT", "OCEAN_SUNSET", "MIDNIGHT_SUN"),
    DEEP_INDIGO("SAPPHIRE_ROSE"),
    ELECTRIC_VIOLET,
    ROYAL_PURPLE("BERRY_BLAST", "LAVENDER_DREAM"),
    ROSE_PINK("NEON_MAGENTA", "CYBER_PINK", "CANDY_CRUSH"),
    CRIMSON_RED("CHERRY_BLOSSOM", "STRAWBERRY_MINT", "HOT_LAVA", "CORAL_SUNSET"),
    SUNSET_ORANGE("SUNSET_FIRE", "GOLDEN_HOUR", "AUTUMN_HARVEST", "AMBER_GOLD", "ROYAL_GOLD"),
    NEON_LIME,
    FOREST_GREEN("EMERALD_FOREST", "FOREST_AMBER", "DARK_OLIVE"),
    SLATE_GRAY("ICE_WHITE", "VOLCANIC_ASH"),
    MIDNIGHT_BLACK;

    companion object {
        /** The palette saved under [name], today's or one that has been merged away. */
        fun saved(name: String?): ColorPalette =
            entries.firstOrNull { it.name == name || name in it.merged } ?: OCEAN_TEAL
    }
}

@Singleton
class ColorPalettePreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object PreferencesKeys {
        val SELECTED_PALETTE = stringPreferencesKey("selected_color_palette")
    }

    val selectedPaletteFlow: Flow<ColorPalette> = context.colorPaletteDataStore.data
        .map { preferences -> ColorPalette.saved(preferences[PreferencesKeys.SELECTED_PALETTE]) }
        .onEach { latest = it }

    /**
     * What [selectedPaletteFlow] last said, for a screen's first frame. The
     * activity reads the flow before it draws anything, so by the time a screen
     * opens this is the real colour and not a guess that flashes past.
     */
    @Volatile
    var latest: ColorPalette = ColorPalette.OCEAN_TEAL
        private set

    suspend fun setColorPalette(palette: ColorPalette) {
        context.colorPaletteDataStore.edit { preferences ->
            preferences[PreferencesKeys.SELECTED_PALETTE] = palette.name
        }
    }
}
