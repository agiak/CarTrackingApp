package com.agcoding.cartrackingapp.domain.usecase.car

import com.agcoding.cartrackingapp.shared.domain.error.AppError
import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import com.agcoding.cartrackingapp.domain.repository.RefillRepository
import com.agcoding.cartrackingapp.shared.domain.result.Result
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Saves [Car] with the reading its odometer shows now.
 *
 * What is stored is the reading it started from; everything after that comes
 * from the trips. So a corrected odometer moves the start, not the trips.
 */
class UpdateCarUseCase @Inject constructor(
    private val carRepository: CarRepository,
    private val refillRepository: RefillRepository,
) {
    suspend operator fun invoke(car: Car): Result<Unit> = try {
        val driven = refillRepository.getRefillsByCarId(car.id).first().sumOf { it.tripDistance }
        carRepository.updateCar(
            car.copy(
                initialOdometer = maxOf(0.0, car.currentOdometer - driven),
                updatedAt = System.currentTimeMillis(),
            )
        )
        Result.Success(Unit)
    } catch (e: Exception) {
        Result.Error(AppError.DatabaseError(e))
    }
}
