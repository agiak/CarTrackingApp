package com.agcoding.cartrackingapp.domain.model

import java.time.LocalDate
import java.time.ZoneId

/** How far back the car's recent-activity summary looks. */
const val RECENT_PERIOD_DAYS = 30

/**
 * A rolling window of whole days ending today, as a range of milliseconds.
 *
 * Deliberately not a [DateFilter]: that one selects whole years and months, and
 * "the last 30 days" is neither. A rolling window is the honest answer to "how
 * is this car doing lately" on, say, the fourth of the month, when the calendar
 * month holds three days of records and the month before it is already history.
 *
 * Whole days rather than exactly 30×24 hours, so that the figures do not change
 * under the user as the clock passes this morning's refill: a day is in or out,
 * and only midnight moves the edge.
 */
data class RecentPeriod(
    val startMillis: Long,
    val endMillis: Long,
    val days: Int,
) {
    /** Both ends included — [endMillis] is the last millisecond of today. */
    val range: LongRange get() = startMillis..endMillis

    companion object {
        /**
         * The last [days] calendar days in [zone], today included.
         *
         * [zone] is a parameter so this can be tested without the test's own
         * clock deciding the answer.
         */
        fun lastDays(
            days: Int = RECENT_PERIOD_DAYS,
            zone: ZoneId = ZoneId.systemDefault(),
        ): RecentPeriod {
            val today = LocalDate.now(zone)
            // days - 1: today is one of them, so a 30-day window reaches back 29.
            val start = today.minusDays(days - 1L).atStartOfDay(zone).toInstant().toEpochMilli()
            val end = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
            return RecentPeriod(startMillis = start, endMillis = end, days = days)
        }
    }
}
