package com.agcoding.cartrackingapp.domain.model

/** Something odd about a refill as typed. Never a reason to refuse it. */
sealed interface RefillCheck {
    /** The trip meter was not reset last time: it holds two trips. */
    data class TripNotReset(val consumption: Double, val previousTrip: Double) : RefillCheck

    data class OddConsumption(val consumption: Double, val average: Double?) : RefillCheck
}

private const val LOWEST_PLAUSIBLE = 2.0
private const val HIGHEST_PLAUSIBLE = 30.0

/**
 * Compares a refill with the ones before it.
 *
 * Without a history there is only plausibility to go by, so the limits are wide:
 * a van towing a trailer is not a mistake.
 */
fun checkRefill(liters: Double?, trip: Double?, average: Double?, previousTrip: Double?): RefillCheck? {
    if (liters == null || trip == null || liters <= 0 || trip <= 0) return null
    val consumption = liters / trip * 100
    val usual = average?.takeIf { it > 0 }

    if (usual != null && consumption < usual * 0.7 && previousTrip != null && previousTrip > 0 && trip > previousTrip) {
        val corrected = liters / (trip - previousTrip) * 100
        if (corrected in usual * 0.7..usual * 1.4) {
            return RefillCheck.TripNotReset(consumption, previousTrip)
        }
    }
    val odd = if (usual != null) {
        consumption < usual * 0.5 || consumption > usual * 2
    } else {
        consumption < LOWEST_PLAUSIBLE || consumption > HIGHEST_PLAUSIBLE
    }
    return if (odd) RefillCheck.OddConsumption(consumption, usual) else null
}
