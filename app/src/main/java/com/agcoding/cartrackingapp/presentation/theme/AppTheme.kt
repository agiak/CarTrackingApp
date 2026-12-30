package com.agcoding.cartrackingapp.presentation.theme

import android.content.Context
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.agcoding.cartrackingapp.data.preferences.ColorPalette
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppShapes
import com.agcoding.cartrackingapp.shared.ui.tokens.AppTypography
import com.agcoding.cartrackingapp.shared.ui.tokens.buildAppColorSchemeFromPrimary
import com.agcoding.cartrackingapp.shared.ui.tokens.caribooScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.toMaterial3ColorScheme

/**
 * The language, as something the whole tree depends on.
 *
 * Numbers and dates are formatted by plain functions that ask for the default
 * locale, and Compose cannot see that they do. A static local redraws everything
 * under it when it changes, which is what a change of language needs now that it
 * no longer rebuilds the activity.
 */
private val LocalAppLanguage = staticCompositionLocalOf { "" }

/**
 * Root theme composable. Provides [LocalAppColorScheme] and [LocalAppDimens],
 * then wraps [MaterialTheme] for backward compatibility with composables not yet
 * migrated to the token system.
 */
@Composable
fun AppTheme(
    colorPalette: ColorPalette = ColorPalette.OCEAN_TEAL,
    isDark: Boolean,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current

    val appColorScheme: AppColorScheme = remember(colorPalette, isDark) {
        resolveAppColorScheme(context, colorPalette, isDark)
    }

    CompositionLocalProvider(
        LocalAppColorScheme provides appColorScheme,
        LocalAppDimens      provides AppDimens(),
        LocalAppLanguage    provides LocalConfiguration.current.locales.toLanguageTags(),
    ) {
        MaterialTheme(
            colorScheme = appColorScheme.toMaterial3ColorScheme(),
            typography  = AppTypography,
            shapes      = AppShapes,
            content     = content,
        )
    }
}

/**
 * The palette the user picked, resolved into the app's semantic roles.
 *
 * Deliberately not a composable. The home-screen widget has to paint itself in
 * the same colours as the app, and Glance composes in its own world with no
 * `MaterialTheme` and no `LocalAppColorScheme` to read from — it only has a
 * `Context`. Leaving this logic inside [AppTheme] would have meant a second
 * copy of it in the widget, and two copies of a colour decision drift apart
 * the first time either is touched.
 *
 * Every palette gives one accent and the roles are worked out from it; Cariboo's
 * own teal is the exception, written out as the design system has it.
 */
fun resolveAppColorScheme(
    context: Context,
    colorPalette: ColorPalette,
    isDark: Boolean,
): AppColorScheme = when {
    // The wallpaper's accent, put through the same rules as every other colour,
    // so the header and the cards keep their contrast whatever the wallpaper is.
    colorPalette == ColorPalette.SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
        buildAppColorSchemeFromPrimary(dynamicLightColorScheme(context).primary, isDark)

    // Cariboo's own, and below Android 12 there is no wallpaper colour to follow.
    else -> colorPalette.accent(isDark)?.let { buildAppColorSchemeFromPrimary(it, isDark) }
        ?: caribooScheme(isDark)
}

/** The one colour a palette stands for, or null for the two that are not made from one. */
internal fun ColorPalette.accent(isDark: Boolean): Color? = when (this) {
    ColorPalette.OCEAN_TEAL, ColorPalette.SYSTEM -> null
    ColorPalette.ELECTRIC_CYAN -> if (isDark) Color(0xFF26C6DA) else Color(0xFF0097A7)
    ColorPalette.DEFAULT_BLUE -> Color(0xFF1976D2)
    ColorPalette.DEEP_INDIGO -> if (isDark) Color(0xFF7986CB) else Color(0xFF283593)
    ColorPalette.ELECTRIC_VIOLET -> if (isDark) Color(0xFFB388FF) else Color(0xFF6200EA)
    ColorPalette.ROYAL_PURPLE -> if (isDark) Color(0xFFBA68C8) else Color(0xFF6A1B9A)
    ColorPalette.ROSE_PINK -> if (isDark) Color(0xFFF06292) else Color(0xFFAD1457)
    ColorPalette.CRIMSON_RED -> if (isDark) Color(0xFFEF5350) else Color(0xFFC62828)
    ColorPalette.SUNSET_ORANGE -> if (isDark) Color(0xFFFFB74D) else Color(0xFFFF6F00)
    ColorPalette.NEON_LIME -> if (isDark) Color(0xFFF4FF81) else Color(0xFFAEEA00)
    ColorPalette.FOREST_GREEN -> if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
    ColorPalette.SLATE_GRAY -> if (isDark) Color(0xFF90A4AE) else Color(0xFF455A64)
    ColorPalette.MIDNIGHT_BLACK -> if (isDark) Color(0xFF9E9E9E) else Color(0xFF212121)
}
