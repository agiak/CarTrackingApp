package com.agcoding.cartrackingapp.presentation.cardetails

import com.agcoding.cartrackingapp.domain.model.CarStatistics
import com.agcoding.cartrackingapp.domain.model.PeriodStatistics
import com.agcoding.cartrackingapp.domain.model.RecentPeriod

sealed class CarDetailsUiState {
    object Loading : CarDetailsUiState()
    data class Success(val statistics: CarStatistics) : CarDetailsUiState()
    data class Error(val message: String) : CarDetailsUiState()
}

/**
 * What the car has done lately, and over exactly which days.
 *
 * The two travel together because the card shows both: figures mean little
 * without the span they were added up over, and the span moves on its own at
 * midnight rather than because the user chose it.
 */
data class RecentActivity(
    val period: RecentPeriod = RecentPeriod.lastDays(),
    val statistics: PeriodStatistics = PeriodStatistics(),
)