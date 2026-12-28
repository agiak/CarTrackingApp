package com.agcoding.cartrackingapp.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** How close a due date is. The order is the order of urgency. */
enum class ExpiryLevel {
    EXPIRED, TODAY, URGENT, SOON, NONE, FINE;

    /** Worth a banner, a badge and a coloured row. */
    val needsAttention: Boolean get() = this <= URGENT
}

const val URGENT_DAYS = 7L
const val SOON_DAYS = 30L
const val URGENT_KM = 500
const val SOON_KM = 1_500

/**
 * The one answer to "is it due?". The home screen, the list of papers and the
 * reminder worker all ask here, so they cannot disagree.
 */
fun expiryLevel(date: LocalDate?, today: LocalDate): ExpiryLevel {
    val days = date?.let { ChronoUnit.DAYS.between(today, it) } ?: return ExpiryLevel.NONE
    return when {
        days < 0 -> ExpiryLevel.EXPIRED
        days == 0L -> ExpiryLevel.TODAY
        days <= URGENT_DAYS -> ExpiryLevel.URGENT
        days <= SOON_DAYS -> ExpiryLevel.SOON
        else -> ExpiryLevel.FINE
    }
}

/** The same ladder for something due after a number of kilometres. */
fun expiryLevelForKm(remainingKm: Int?): ExpiryLevel = when {
    remainingKm == null -> ExpiryLevel.NONE
    remainingKm <= 0 -> ExpiryLevel.EXPIRED
    remainingKm <= URGENT_KM -> ExpiryLevel.URGENT
    remainingKm <= SOON_KM -> ExpiryLevel.SOON
    else -> ExpiryLevel.FINE
}

/** The papers a car has to keep valid. */
enum class CarPaper { INSURANCE, KTEO, EMISSIONS, ROAD_TAX }

/**
 * Something a car needs by a date, by a mileage, or by whichever comes first:
 * one of its papers, or a reminder left on an expense.
 */
data class Deadline(
    val paper: CarPaper? = null,
    val reminder: Expense? = null,
    val date: LocalDate? = null,
    val targetKm: Int? = null,
    val remainingKm: Int? = null,
    val today: LocalDate,
) {
    val daysLeft: Long? get() = date?.let { ChronoUnit.DAYS.between(today, it) }

    private val dateLevel get() = expiryLevel(date, today)
    private val kmLevel get() = expiryLevelForKm(remainingKm)

    /** The more severe of the two limits, ignoring one that was never set. */
    val level: ExpiryLevel
        get() = listOf(dateLevel, kmLevel).filter { it != ExpiryLevel.NONE }.minOrNull()
            ?: ExpiryLevel.NONE

    /** True when the kilometres, not the date, are what makes this urgent. */
    val dueByKm: Boolean
        get() = kmLevel != ExpiryLevel.NONE &&
            (dateLevel == ExpiryLevel.NONE || kmLevel < dateLevel)
}

fun Car.paperDate(paper: CarPaper): Long? = when (paper) {
    CarPaper.INSURANCE -> insuranceExpirationDate
    CarPaper.KTEO -> kteoExpirationDate
    CarPaper.EMISSIONS -> emissionsCardExpirationDate
    CarPaper.ROAD_TAX -> roadTaxDueDate
}

fun Car.withPaperDate(paper: CarPaper, millis: Long?): Car = when (paper) {
    CarPaper.INSURANCE -> copy(insuranceExpirationDate = millis)
    CarPaper.KTEO -> copy(kteoExpirationDate = millis)
    CarPaper.EMISSIONS -> copy(emissionsCardExpirationDate = millis)
    CarPaper.ROAD_TAX -> copy(roadTaxDueDate = millis)
}

/**
 * Everything this car has coming up, most urgent first and what has no date at
 * the end. Of several reminders in one category only the furthest counts: the
 * earlier ones were answered by the entry that set the later one.
 */
fun Car.deadlines(
    expenses: List<Expense>,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault(),
): List<Deadline> {
    val papers = CarPaper.entries.map { paper ->
        Deadline(paper = paper, date = paperDate(paper)?.toLocalDate(zone), today = today)
    }
    val reminders = expenses
        .filter { it.carId == id && (it.reminderDate != null || it.reminderMileage != null) }
        .groupBy { it.category }
        .values
        .map { inCategory ->
            inCategory.maxWith(
                compareBy<Expense> { it.reminderDate ?: Long.MIN_VALUE }
                    .thenBy { it.reminderMileage ?: Int.MIN_VALUE }
            )
        }
        .filter { it.reminderEnabled && !it.reminderDismissed }
        .map { expense ->
            Deadline(
                reminder = expense,
                date = expense.reminderDate?.toLocalDate(zone),
                targetKm = expense.reminderMileage,
                remainingKm = expense.reminderMileage?.minus(currentOdometer.toInt()),
                today = today,
            )
        }
    return (papers + reminders).sortedWith(
        compareBy<Deadline> { if (it.level == ExpiryLevel.NONE) Int.MAX_VALUE else it.level.ordinal }
            .thenBy { it.daysLeft ?: Long.MAX_VALUE }
    )
}

fun Long.toLocalDate(zone: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(this).atZone(zone).toLocalDate()
