package com.agcoding.cartrackingapp.domain.model


/** Days before the date on which something is worth saying, nearest first. */
private val STEP_DAYS = listOf(0L, 1L, URGENT_DAYS, SOON_DAYS)

/** After this long nobody needs a notification to know; the lists still show it. */
private const val STALE_DAYS = 7L

/**
 * What to say about this deadline today, or null for nothing.
 *
 * Each value is said once: the caller keeps the ones it has already sent. The
 * steps are ranges and not exact days, so a phone that was off on the thirtieth
 * day still hears about it on the twenty-eighth.
 */
fun Deadline.reminderStep(): String? {
    val days = daysLeft
    val byDate = when {
        days == null || days < -STALE_DAYS -> null
        days < 0 -> "late"
        else -> STEP_DAYS.firstOrNull { days <= it }?.toString()
    }?.let { "$date:$it" }
    val km = remainingKm
    val byKm = when {
        km == null || km > URGENT_KM -> null
        km <= 0 -> "late"
        else -> "near"
    }?.let { "${targetKm}km:$it" }
    return listOfNotNull(byDate, byKm).ifEmpty { null }?.joinToString("|")
}

/** True once there is nothing further ahead to say about it. */
val Deadline.isLastStep: Boolean
    get() = (daysLeft ?: Long.MAX_VALUE) <= 0 || (remainingKm ?: Int.MAX_VALUE) <= 0
