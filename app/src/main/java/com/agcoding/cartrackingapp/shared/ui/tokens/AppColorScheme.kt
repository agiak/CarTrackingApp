package com.agcoding.cartrackingapp.shared.ui.tokens

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

data class AppColorScheme(
    val backgroundPrimary: Color,
    val backgroundSecondary: Color,
    val backgroundCard: Color,
    val backgroundOverlay: Color,
    val contentPrimary: Color,
    val contentSecondary: Color,
    val contentDisabled: Color,
    val actionPrimary: Color,
    val actionPrimaryHover: Color,
    val actionContent: Color,
    val actionSecondary: Color,
    val actionSecondaryContent: Color,
    val borderDefault: Color,
    val borderFocused: Color,
    val borderStrong: Color,
    val statusSuccess: Color,
    val statusSuccessSubtle: Color,
    val statusError: Color,
    val statusErrorSubtle: Color,
    val statusWarning: Color,
    val statusWarningSubtle: Color,

    // ── The stage: the coloured header the three tabs open with ──────────────
    val stage: Color,
    val onStage: Color,
    val stageMuted: Color,
    /** Pills and buttons that sit on the stage. */
    val stageChip: Color,
    val stageBar: Color,

    // ── Chosen, or the next thing to do. Nothing else uses these two ─────────
    val selected: Color,
    val onSelected: Color,

    /** An idle segmented control, or a group inside a card. */
    val surfaceInset: Color,
    /** Skeletons, the empty part of a progress bar, a disabled button. */
    val surfaceTrack: Color,

    val onErrorContainer: Color,
    val onWarningContainer: Color,

    val inverseSurface: Color,
    val inverseContent: Color,
    val inverseAccent: Color,
) {
    val isDark: Boolean get() = backgroundPrimary.luminance() < 0.5f
}

// ── One accent → every role ──────────────────────────────────────────────────

/**
 * Cariboo's own teal, written out role by role as the design system has it.
 *
 * It is also what [buildAppColorSchemeFromPrimary] is modelled on: the
 * other palettes hand over one colour each and the same relationships are
 * applied to it.
 */
fun caribooScheme(isDark: Boolean): AppColorScheme =
    if (isDark) {
        scheme(
            surface = Color(0xFF101715), card = Color(0xFF17211F), inset = Color(0xFF1C2725),
            high = Color(0xFF25322F), track = Color(0xFF30403C),
            ink = Color(0xFFDFE9E6), inkSoft = Color(0xFFB3C3BE),
            outline = Color(0xFF84968F), hairline = Color(0xFF3A4A46),
            primary = Color(0xFF80CBC4), onPrimary = Color(0xFF00332C),
            stage = Color(0xFF0B4A42), onStage = Color(0xFFE6F6F3), stageMuted = Color(0xFFB5DCD5),
            stageChip = Color(0xFF17594F), stageBar = Color(0xFF4F9087),
            selected = Color(0xFF80CBC4), onSelected = Color(0xFF00332C),
            inverseSurface = Color(0xFFDFE9E6), inverseContent = Color(0xFF1C2927),
            inverseAccent = Color(0xFF00695C), isDark = true,
        )
    } else {
        scheme(
            surface = Color(0xFFF1F8F6), card = Color.White, inset = Color(0xFFE7F1EE),
            high = Color(0xFFDEEBE7), track = Color(0xFFD5E4E0),
            ink = Color(0xFF111D1A), inkSoft = Color(0xFF47564F),
            outline = Color(0xFF6C7D77), hairline = Color(0xFFC6D6D1),
            primary = Color(0xFF00695C), onPrimary = Color.White,
            stage = Color(0xFF00695C), onStage = Color.White, stageMuted = Color(0xFFCDEAE4),
            stageChip = Color(0xFF00554A), stageBar = Color(0xFF67B3A8),
            selected = Color(0xFFA3E2D7), onSelected = Color(0xFF00332C),
            inverseSurface = Color(0xFF22312D), inverseContent = Color(0xFFEDF5F2),
            inverseAccent = Color(0xFF80CBC4), isDark = false,
        )
    }

/**
 * Every role from a single colour, for the palettes the user picks.
 *
 * The accent is not used as it comes. Half the palettes hand over a colour
 * that white text cannot be read on, or that cannot itself be read on a pale
 * surface, so it is walked darker (or, in dark mode, lighter) until it passes.
 * That is why nothing downstream has to ask whether a palette is a pale one.
 */
fun buildAppColorSchemeFromPrimary(primary: Color, isDark: Boolean): AppColorScheme {
    if (isDark) {
        val base = Color(0xFF0E1010)
        val surface = primary.over(base, 0.06f)
        val accent = primary.steppedUntil(Color.White) { it.contrastWith(surface) >= 8f }
        val stage = primary.steppedUntil(Color.Black) { it.contrastWith(Color.White) >= 9f }
        val onAccent = primary.over(Color.Black, 0.22f)
        return scheme(
            surface = surface, card = accent.over(base, 0.10f), inset = accent.over(base, 0.13f),
            high = accent.over(base, 0.18f), track = accent.over(base, 0.25f),
            ink = accent.over(Color(0xFFF0F0F0), 0.10f), inkSoft = accent.over(Color(0xFFC4C4C4), 0.12f),
            outline = accent.over(Color(0xFF8A8A8A), 0.14f), hairline = accent.over(Color(0xFF383838), 0.12f),
            primary = accent, onPrimary = onAccent,
            stage = stage, onStage = Color.White, stageMuted = Color.White.copy(alpha = 0.78f).over(stage),
            stageChip = Color.White.over(stage, 0.10f), stageBar = accent.over(stage, 0.45f),
            selected = accent, onSelected = onAccent,
            inverseSurface = accent.over(Color(0xFFF0F0F0), 0.10f), inverseContent = surface,
            inverseAccent = stage, isDark = true,
        )
    }
    val accent = primary.steppedUntil(Color.Black) { it.contrastWith(Color.White) >= 5f }
    return scheme(
        surface = accent.over(Color.White, 0.055f), card = Color.White, inset = accent.over(Color.White, 0.095f),
        high = accent.over(Color.White, 0.13f), track = accent.over(Color.White, 0.18f),
        ink = accent.over(Color(0xFF161616), 0.10f), inkSoft = accent.over(Color(0xFF4E4E4E), 0.12f),
        outline = accent.over(Color(0xFF747474), 0.12f), hairline = accent.over(Color(0xFFD6D6D6), 0.10f),
        primary = accent, onPrimary = Color.White,
        stage = accent, onStage = Color.White, stageMuted = Color.White.copy(alpha = 0.82f).over(accent),
        stageChip = Color.Black.over(accent, 0.19f), stageBar = Color.White.over(accent, 0.40f),
        selected = primary.over(Color.White, 0.34f), onSelected = accent.over(Color.Black, 0.45f),
        inverseSurface = accent.over(Color(0xFF2A2A2A), 0.10f), inverseContent = accent.over(Color.White, 0.06f),
        inverseAccent = primary.steppedUntil(Color.White) { it.luminance() >= 0.45f }, isDark = false,
    )
}

/** Red and amber never come from the palette: "expired" must not turn green. */
private fun scheme(
    surface: Color, card: Color, inset: Color, high: Color, track: Color,
    ink: Color, inkSoft: Color, outline: Color, hairline: Color,
    primary: Color, onPrimary: Color,
    stage: Color, onStage: Color, stageMuted: Color, stageChip: Color, stageBar: Color,
    selected: Color, onSelected: Color,
    inverseSurface: Color, inverseContent: Color, inverseAccent: Color,
    isDark: Boolean,
) = AppColorScheme(
    backgroundPrimary      = surface,
    backgroundSecondary    = high,
    backgroundCard         = card,
    backgroundOverlay      = Color.Black.copy(alpha = if (isDark) 0.6f else 0.45f),
    contentPrimary         = ink,
    contentSecondary       = inkSoft,
    contentDisabled        = outline,
    actionPrimary          = primary,
    actionPrimaryHover     = primary.copy(alpha = 0.85f),
    actionContent          = onPrimary,
    actionSecondary        = high,
    actionSecondaryContent = primary,
    borderDefault          = hairline,
    borderFocused          = primary,
    borderStrong           = outline,
    statusSuccess          = if (isDark) Color(0xFF7FD6A8) else Color(0xFF0B6B45),
    statusSuccessSubtle    = if (isDark) Color(0xFF17402E) else Color(0xFFCFEEDD),
    statusError            = if (isDark) Color(0xFFF2B8B5) else Color(0xFFB3261E),
    statusErrorSubtle      = if (isDark) Color(0xFF8C1D18) else Color(0xFFF9DEDC),
    statusWarning          = if (isDark) Color(0xFFF2BE6B) else Color(0xFF8A5A00),
    statusWarningSubtle    = if (isDark) Color(0xFF5A3F0E) else Color(0xFFFFE3B3),
    stage = stage, onStage = onStage, stageMuted = stageMuted, stageChip = stageChip, stageBar = stageBar,
    selected = selected, onSelected = onSelected,
    surfaceInset = inset, surfaceTrack = track,
    onErrorContainer       = if (isDark) Color(0xFFF9DEDC) else Color(0xFF410E0B),
    onWarningContainer     = if (isDark) Color(0xFFFFE3B3) else Color(0xFF422A00),
    inverseSurface = inverseSurface, inverseContent = inverseContent, inverseAccent = inverseAccent,
)

// ── Material3 bridge ─────────────────────────────────────────────────────────

/**
 * Every role is set. Material components reach for the container roles rather
 * than for `surface`, and one left out falls back to the stock purple-grey.
 */
fun AppColorScheme.toMaterial3ColorScheme(): ColorScheme =
    if (isDark) darkColorScheme(
        primary                 = actionPrimary,
        onPrimary               = actionContent,
        primaryContainer        = actionSecondary,
        onPrimaryContainer      = contentPrimary,
        inversePrimary          = inverseAccent,
        secondary               = actionPrimary,
        onSecondary             = actionContent,
        secondaryContainer      = selected,
        onSecondaryContainer    = onSelected,
        tertiary                = statusWarning,
        onTertiary              = statusWarning.readableContent(),
        tertiaryContainer       = statusWarningSubtle,
        onTertiaryContainer     = onWarningContainer,
        background              = backgroundPrimary,
        onBackground            = contentPrimary,
        surface                 = backgroundCard,
        onSurface               = contentPrimary,
        surfaceVariant          = backgroundSecondary,
        onSurfaceVariant        = contentSecondary,
        surfaceTint             = Color.Transparent,
        inverseSurface          = inverseSurface,
        inverseOnSurface        = inverseContent,
        surfaceContainerLowest  = backgroundPrimary,
        surfaceContainerLow     = backgroundPrimary,
        surfaceContainer        = backgroundCard,
        surfaceContainerHigh    = backgroundPrimary,
        surfaceContainerHighest = surfaceTrack,
        surfaceBright           = backgroundCard,
        surfaceDim              = backgroundPrimary,
        outline                 = borderStrong,
        outlineVariant          = borderDefault,
        error                   = statusError,
        onError                 = statusError.readableContent(),
        errorContainer          = statusErrorSubtle,
        onErrorContainer        = onErrorContainer,
        scrim                   = Color.Black,
    ) else lightColorScheme(
        primary                 = actionPrimary,
        onPrimary               = actionContent,
        primaryContainer        = actionSecondary,
        onPrimaryContainer      = contentPrimary,
        inversePrimary          = inverseAccent,
        secondary               = actionPrimary,
        onSecondary             = actionContent,
        secondaryContainer      = selected,
        onSecondaryContainer    = onSelected,
        tertiary                = statusWarning,
        onTertiary              = statusWarning.readableContent(),
        tertiaryContainer       = statusWarningSubtle,
        onTertiaryContainer     = onWarningContainer,
        background              = backgroundPrimary,
        onBackground            = contentPrimary,
        surface                 = backgroundCard,
        onSurface               = contentPrimary,
        surfaceVariant          = backgroundSecondary,
        onSurfaceVariant        = contentSecondary,
        surfaceTint             = Color.Transparent,
        inverseSurface          = inverseSurface,
        inverseOnSurface        = inverseContent,
        surfaceContainerLowest  = backgroundPrimary,
        surfaceContainerLow     = backgroundPrimary,
        surfaceContainer        = backgroundCard,
        surfaceContainerHigh    = backgroundPrimary,
        surfaceContainerHighest = surfaceTrack,
        surfaceBright           = backgroundCard,
        surfaceDim              = backgroundPrimary,
        outline                 = borderStrong,
        outlineVariant          = borderDefault,
        error                   = statusError,
        onError                 = statusError.readableContent(),
        errorContainer          = statusErrorSubtle,
        onErrorContainer        = onErrorContainer,
        scrim                   = Color.Black,
    )

// ── Color helpers ─────────────────────────────────────────────────────────────

/**
 * The ink to print on this colour: white on a dark fill, near-black on a light
 * one.
 *
 * `actionContent` used to be `Color.White` for every palette, and that is a
 * statement about light mode only. In dark mode a palette's accent is its
 * *light* tint — Royal Purple's is `#BA68C8` — and white on it scores 3.6:1,
 * under the 4.5 the text needs, while black scores 5.9. Every accent-filled
 * thing in the app read that way in the dark: the primary button, the month
 * summary, selected chips, the segmented control, the widget's own buttons.
 *
 * The threshold is 0.22 rather than the 0.179 where the two contrasts actually
 * cross over. Right at the crossover the choice is a coin toss decided by the
 * last digit of a luminance — the default blue, `#1976D2`, computes to 0.178 —
 * and a button whose label flips from white to black because a palette moved
 * one shade is worse than a few tenths of a point of contrast. 0.22 keeps
 * white on every mid-tone accent and switches only where the fill is plainly
 * light.
 */
fun Color.readableContent(): Color =
    if (luminance() > 0.22f) READABLE_INK else Color.White

/** Not pure black: the same ink the light palettes set text in. */
private val READABLE_INK = Color(0xFF1A1C1E)

/** [amount] of this colour laid over [base]. */
private fun Color.over(base: Color, amount: Float = alpha): Color = Color(
    red   = red   * amount + base.red   * (1f - amount),
    green = green * amount + base.green * (1f - amount),
    blue  = blue  * amount + base.blue  * (1f - amount),
)

fun Color.contrastWith(other: Color): Float {
    val a = luminance() + 0.05f
    val b = other.luminance() + 0.05f
    return maxOf(a, b) / minOf(a, b)
}

/**
 * The second of two things set side by side, where [AppColorScheme.actionPrimary]
 * is the first. Orange or blue, whichever is further from the accent: the two
 * stay apart in every palette, and for eyes that mix up red and green.
 */
val AppColorScheme.actionVersus: Color
    get() {
        val (r, g, b) = actionPrimary
        // From pink round to green: the half of the wheel where orange gets lost.
        val warm = maxOf(r, g, b) - minOf(r, g, b) > 0.08f && (r > b || g > b * 1.25f)
        return if (warm) {
            if (isDark) Color(0xFF9CC4FF) else Color(0xFF0B57B0)
        } else {
            if (isDark) Color(0xFFFFB68A) else Color(0xFF9A4600)
        }
    }

/** Walks towards [target] in small steps until [passes], or arrives there. */
private inline fun Color.steppedUntil(target: Color, passes: (Color) -> Boolean): Color {
    var step = 0f
    while (step < 1f) {
        val candidate = target.over(this, step)
        if (passes(candidate)) return candidate
        step += 0.04f
    }
    return target
}
