package com.agcoding.cartrackingapp.presentation.papers

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.coerceAtLeast
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.CarPaper
import com.agcoding.cartrackingapp.domain.model.Deadline
import com.agcoding.cartrackingapp.domain.model.ExpiryLevel
import com.agcoding.cartrackingapp.domain.model.SOON_DAYS
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.util.formatNumber
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs

private val DayFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

fun LocalDate.asDay(): String = format(DayFormat)

@get:StringRes
val CarPaper.nameRes: Int
    get() = when (this) {
        CarPaper.INSURANCE -> R.string.paper_insurance
        CarPaper.KTEO -> R.string.paper_kteo
        CarPaper.EMISSIONS -> R.string.paper_emissions
        CarPaper.ROAD_TAX -> R.string.paper_road_tax
    }

/** The name as the start of a sentence, with its article in Greek. */
@get:StringRes
val CarPaper.subjectRes: Int
    get() = when (this) {
        CarPaper.INSURANCE -> R.string.paper_subject_insurance
        CarPaper.KTEO -> R.string.paper_subject_kteo
        CarPaper.EMISSIONS -> R.string.paper_subject_emissions
        CarPaper.ROAD_TAX -> R.string.paper_subject_road_tax
    }

val CarPaper.icon: ImageVector
    get() = when (this) {
        CarPaper.INSURANCE -> AppIcons.ShieldCheck
        CarPaper.KTEO -> AppIcons.CheckCircle
        CarPaper.EMISSIONS -> AppIcons.Leaf
        CarPaper.ROAD_TAX -> AppIcons.Receipt
    }

val Deadline.icon: ImageVector get() = paper?.icon ?: AppIcons.Wrench

@Composable
fun Deadline.name(): String =
    paper?.let { stringResource(it.nameRes) } ?: reminder?.category.orEmpty()

/** A whole sentence: "Η ασφάλεια λήγει σε 5 μέρες". */
@Composable
fun Deadline.sentence(): String {
    LocalConfiguration.current // a change of language has to say it again
    return sentence(LocalContext.current.resources)
}

/** The same outside a screen, for a notification. */
fun Deadline.sentence(resources: Resources): String {
    val days = daysLeft?.toInt() ?: 0
    val late = abs(days)
    val p = paper
    if (p != null) {
        val who = resources.getString(p.subjectRes)
        val many = p == CarPaper.ROAD_TAX
        return when {
            days < 0 -> resources.getQuantityString(
                if (many) R.plurals.paper_expired_plural else R.plurals.paper_expired, late, late, who,
            )
            days == 0 -> resources.getString(
                if (many) R.string.paper_due_today_plural else R.string.paper_due_today, who,
            )
            else -> resources.getQuantityString(
                if (many) R.plurals.paper_due_in_plural else R.plurals.paper_due_in, days, days, who,
            )
        }
    }
    val what = reminder?.category.orEmpty()
    val km = remainingKm ?: 0
    return when {
        dueByKm && km <= 0 -> resources.getString(R.string.reminder_late_km, what, abs(km).formatNumber())
        dueByKm -> resources.getString(R.string.reminder_in_km, what, km.formatNumber())
        days < 0 -> resources.getQuantityString(R.plurals.reminder_late, late, late, what)
        days == 0 -> resources.getString(R.string.reminder_due_today, what)
        else -> resources.getQuantityString(R.plurals.reminder_due_in, days, days, what)
    }
}

/** The short form at the end of a row: "Σε 5 μέρες", "Έληξε". */
@Composable
fun Deadline.tag(): String = when {
    level == ExpiryLevel.NONE -> stringResource(R.string.deadline_tag_add)
    level == ExpiryLevel.EXPIRED ->
        stringResource(if (paper != null) R.string.deadline_tag_expired else R.string.deadline_tag_late)
    dueByKm -> stringResource(R.string.deadline_tag_km, (remainingKm ?: 0).formatNumber())
    level == ExpiryLevel.TODAY -> stringResource(R.string.deadline_tag_today)
    else -> {
        val days = daysLeft ?: 0
        val end = date ?: today
        // The day after "in 30 days" is already "in a month", never "in 0 months".
        val months = ChronoUnit.MONTHS.between(today, end).toInt().coerceAtLeast(1)
        when {
            days <= SOON_DAYS -> pluralStringResource(R.plurals.deadline_tag_days, days.toInt(), days.toInt())
            months < 24 -> pluralStringResource(R.plurals.deadline_tag_months, months, months)
            else -> pluralStringResource(R.plurals.deadline_tag_years, months / 12, months / 12)
        }
    }
}

/** Under the name: the date itself, or the mileage. */
@Composable
fun Deadline.detail(): String {
    val day = date?.asDay()
    if (paper != null) {
        return when {
            day == null -> stringResource(R.string.deadline_no_date)
            level == ExpiryLevel.EXPIRED -> stringResource(R.string.deadline_expired_on, day)
            else -> stringResource(R.string.deadline_expires_on, day)
        }
    }
    val km = targetKm?.formatNumber()
    return when {
        day != null && km != null -> stringResource(R.string.deadline_until_both, day, km)
        km != null -> stringResource(R.string.deadline_until_km, km)
        day != null -> stringResource(R.string.deadline_until_date, day)
        else -> stringResource(R.string.deadline_no_date)
    }
}
