package com.agcoding.cartrackingapp.domain.usecase.car

import com.agcoding.cartrackingapp.domain.model.CarPaper
import com.agcoding.cartrackingapp.domain.model.withPaperDate
import com.agcoding.cartrackingapp.domain.repository.CarRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Writes the expiry of one paper and leaves the rest of the car alone. */
class SetPaperDateUseCase @Inject constructor(
    private val carRepository: CarRepository,
) {
    suspend operator fun invoke(carId: Long, paper: CarPaper, millis: Long?) {
        val car = carRepository.getCarById(carId).first() ?: return
        carRepository.updateCar(
            car.withPaperDate(paper, millis).copy(updatedAt = System.currentTimeMillis())
        )
    }
}
