package com.agcoding.cartrackingapp.shared.ui.tokens

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.agcoding.cartrackingapp.R

/** One variable file for every weight, Greek included. SIL Open Font License. */
@OptIn(ExperimentalTextApi::class)
private fun commissioner(weight: FontWeight) = Font(
    resId = R.font.commissioner,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

val Commissioner = FontFamily(
    commissioner(FontWeight.Normal),
    commissioner(FontWeight.Medium),
    commissioner(FontWeight.SemiBold),
    commissioner(FontWeight.Bold),
    commissioner(FontWeight.ExtraBold),
)

/** Digits that all take the same width, so a figure does not jump as it changes. */
internal const val TabularFigures = "tnum"

private fun style(
    size: Int,
    line: Int,
    weight: FontWeight,
    spacing: TextUnit = 0.sp,
) = TextStyle(
    fontFamily = Commissioner,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing,
    fontFeatureSettings = TabularFigures,
)

/**
 * The type scale. Weight and size carry the hierarchy; nothing is set in
 * capitals. Figures with a role of their own are in [AppNumbers].
 */
val AppTypography = Typography(
    displayLarge   = style(64, 70, FontWeight.Bold, (-1.9).sp),
    displayMedium  = style(44, 50, FontWeight.Bold, (-1.1).sp),
    displaySmall   = style(28, 36, FontWeight.Bold, (-0.28).sp),
    headlineLarge  = style(28, 36, FontWeight.Bold, (-0.28).sp),
    headlineMedium = style(28, 36, FontWeight.Bold, (-0.28).sp),
    // Sheet titles.
    headlineSmall  = style(22, 28, FontWeight.SemiBold),
    titleLarge     = style(22, 28, FontWeight.SemiBold),
    titleMedium    = style(16, 24, FontWeight.SemiBold),
    // The title line of a row.
    titleSmall     = style(15, 20, FontWeight.SemiBold),
    bodyLarge      = style(16, 24, FontWeight.Normal),
    bodyMedium     = style(14, 20, FontWeight.Normal),
    bodySmall      = style(12, 16, FontWeight.Normal),
    labelLarge     = style(14, 20, FontWeight.SemiBold),
    // The quiet heading above a group.
    labelMedium    = style(14, 20, FontWeight.SemiBold),
    labelSmall     = style(12, 16, FontWeight.Medium),
)
