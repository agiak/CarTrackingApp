package com.agcoding.cartrackingapp.shared.ui.tokens

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Figures.
 *
 * Almost every number in this app sits in a column, a legend or a tile that
 * updates in place, so they all ask for tabular digits: a total ticking from
 * 988 to 1.012 keeps its decimal point where it was. The face is the same as
 * the text's; size and weight are what set a figure apart.
 */
private val NumberFamily = Commissioner

object AppNumbers {

    /** The one number a screen is about: a hero card's total. */
    val hero = TextStyle(
        fontFamily = NumberFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 38.sp,
        lineHeight = 44.sp,
        letterSpacing = (-1.33).sp,
        fontFeatureSettings = TabularFigures,
    )

    /**
     * The cents after a hero number, set smaller and quieter: "154.611" at
     * full size with ",52 €" trailing it, so the figure that matters reads
     * first.
     */
    val heroFraction = TextStyle(
        fontFamily = NumberFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = TabularFigures,
    )

    /** The total on the primary-coloured month summary, the largest in the app. */
    val summary = TextStyle(
        fontFamily = NumberFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-1.4).sp,
        fontFeatureSettings = TabularFigures,
    )

    /**
     * A figure being typed, in the amount card.
     *
     * Smaller than the hero: a hero is read from across the room, but this one
     * sits above a keyboard with the field, its label and its unit around it,
     * and at 40sp a four-figure amount ran out of card.
     */
    val input = TextStyle(
        fontFamily = NumberFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = TabularFigures,
    )

    /** Centre of the donut. */
    val donut = TextStyle(
        fontFamily = NumberFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = TabularFigures,
    )

    /** A KPI cell, and the day number on a transaction's date tile. */
    val tile = TextStyle(
        fontFamily = NumberFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = TabularFigures,
    )

    /** A row's amount: the right-hand column of a transaction or legend. */
    val value = TextStyle(
        fontFamily = NumberFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = TabularFigures,
    )

    /** Legend amounts and the index in a ranked list ("01", "02"). */
    val compact = TextStyle(
        fontFamily = NumberFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = TabularFigures,
    )

    /** The pills under a refill: "69,9 L", "700 km", "10,0 L/100". */
    val tag = TextStyle(
        fontFamily = NumberFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = TabularFigures,
    )

    /** A licence plate, which is lettering rather than a quantity. */
    val plate = TextStyle(
        fontFamily = NumberFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.69.sp,
        fontFeatureSettings = TabularFigures,
    )
}
