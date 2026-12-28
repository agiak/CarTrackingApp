package com.agcoding.cartrackingapp.domain.usecase.car

import com.agcoding.cartrackingapp.shared.domain.error.AppError
import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import com.agcoding.cartrackingapp.shared.domain.result.Result
import javax.inject.Inject

class AddCarUseCase @Inject constructor(
    private val carRepository: CarRepository,
) {
    /** [car] with the reading its odometer shows today. */
    suspend operator fun invoke(car: Car): Result<Long> = try {
        val now = System.currentTimeMillis()
        Result.Success(
            carRepository.insertCar(
                car.copy(id = 0, initialOdometer = car.currentOdometer, createdAt = now, updatedAt = now)
            )
        )
    } catch (e: Exception) {
        Result.Error(AppError.DatabaseError(e))
    }
}
