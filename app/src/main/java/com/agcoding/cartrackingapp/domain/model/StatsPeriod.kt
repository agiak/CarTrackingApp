package com.agcoding.cartrackingapp.domain.model

import java.time.Instant
import java.time.ZoneId

/**
 * How far back the Statistics screen looks.
 *
 * Deliberately not [StationPeriod], which is the same idea for the Fuel
 * stations screen. That one is written into a navigation route as a string, so
 * its entries are effectively a stored format: adding a period here must not
 * change what a saved route means there.
 */
enum class StatsPeriod(val months: Int?) {
    LAST_3_MONTHS(3),
    LAST_6_MONTHS(6),
    LAST_YEAR(12),
    ALL_TIME(null),
}

/**
 * The timestamp range this period selects.
 *
 * Open-ended at the top, for the same reason the fuel stations one is: a
 * refill's date is typed by the user, who can and does date one a day ahead
 * after filling up late at night. Closing the window at "now" would drop it
 * out of "Last 3 months" until the clock caught up, which reads as lost data.
 */
fun StatsPeriod.window(now: Long = System.currentTimeMillis()): LongRange {
    val months = months ?: return 0L..Long.MAX_VALUE
    val start = Instant.ofEpochMilli(now)
        .atZone(ZoneId.systemDefault())
        .minusMonths(months.toLong())
        .toInstant()
        .toEpochMilli()
    return start..Long.MAX_VALUE
}
