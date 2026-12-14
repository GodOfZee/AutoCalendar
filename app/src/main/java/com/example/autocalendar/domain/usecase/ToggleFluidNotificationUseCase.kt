package com.example.autocalendar.domain.usecase

import com.example.autocalendar.domain.repository.CarRepository

/** Включает или выключает напоминание для одной жидкости (FR-05). */
class ToggleFluidNotificationUseCase(
    private val repository: CarRepository
) {

    suspend operator fun invoke(carId: String, fluidId: String): Boolean {
        val car = repository.getCars().firstOrNull { it.id == carId } ?: return false
        if (car.fluidById(fluidId) == null) return false
        val updated = car.copy(
            fluids = car.fluids.map { fluid ->
                if (fluid.id == fluidId) fluid.copy(notifyEnabled = !fluid.notifyEnabled) else fluid
            }
        )
        repository.saveCar(updated)
        return true
    }
}
