package com.agcoding.cartrackingapp.domain.usecase.trip

import com.agcoding.cartrackingapp.domain.model.TripStatistics
import com.agcoding.cartrackingapp.domain.model.statistics
import com.agcoding.cartrackingapp.domain.repository.TripRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class GetTripDetailsUseCase @Inject constructor(
    private val tripRepository: TripRepository
) {
    operator fun invoke(tripId: Long): Flow<TripStatistics?> =
        tripRepository.getTripById(tripId).map { it?.statistics() }
}
