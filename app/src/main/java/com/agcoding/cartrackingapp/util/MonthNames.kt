package com.agcoding.cartrackingapp.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import java.text.Normalizer
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** The language the screen is in, which is not always the phone's. */
@Composable
fun appLocale(): Locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()

/** "Δεκέμβριος" */
fun YearMonth.nominative(locale: Locale): String =
    month.getDisplayName(TextStyle.FULL_STANDALONE, locale).replaceFirstChar { it.titlecase(locale) }

/** "Δεκεμβρίου", for "κόστος …". Languages without the case get the same name. */
fun YearMonth.genitive(locale: Locale): String =
    month.getDisplayName(TextStyle.FULL, locale).replaceFirstChar { it.titlecase(locale) }

/** "Νοέμβριο", for "από …". Every Greek month is masculine and drops its ς. */
fun YearMonth.accusative(locale: Locale): String =
    nominative(locale).let { if (locale.language == "el") it.removeSuffix("ς") else it }

/** "Ιουν", "Ιουλ": short enough for an axis, long enough to tell the two apart. */
fun YearMonth.short(locale: Locale): String {
    val name = month.getDisplayName(TextStyle.SHORT_STANDALONE, locale)
    // The accent goes with the shortening: "Ιούν" is half a word, "Ιουν" a label.
    return Normalizer.normalize(name, Normalizer.Form.NFD)
        .filter { it.isLetter() }
        .replaceFirstChar { it.titlecase(locale) }
}
