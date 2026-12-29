package com.agcoding.cartrackingapp.domain.model

data class TripStatistics(
    val trip: Trip,
    val totalDistance: Double,
    val totalFuelConsumed: Double,
    val totalCost: Double,
    val averageConsumption: Double,
    val refillCount: Int,
    val startDate: Long?,
    val endDate: Long?
)


/** What a trip came to, from the refills that were put into it. */
fun Trip.statistics(): TripStatistics {
    val distance = refills.sumOf { it.tripDistance }
    val liters = refills.sumOf { it.litersAdded }
    return TripStatistics(
        trip = this,
        totalDistance = distance,
        totalFuelConsumed = liters,
        totalCost = refills.sumOf { it.amountPaid },
        averageConsumption = if (distance > 0) liters / distance * 100 else 0.0,
        refillCount = refills.size,
        startDate = refills.minOfOrNull { it.timestamp },
        endDate = refills.maxOfOrNull { it.timestamp },
    )
}
