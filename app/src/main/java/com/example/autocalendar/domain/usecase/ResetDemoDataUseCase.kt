package com.example.autocalendar.domain.usecase

import com.example.autocalendar.domain.repository.CarRepository
import com.example.autocalendar.model.Car

/**
 * Сценарий «Сбросить демонстрационные данные».
 *
 * Набор демо-данных передаётся функцией, чтобы domain-слой не зависел
 * от data-слоя и оставался тестируемым.
 */
class ResetDemoDataUseCase(
    private val repository: CarRepository,
    private val demoCars: () -> List<Car>
) {

    suspend operator fun invoke(): List<Car> {
        val cars = demoCars()
        repository.saveCars(cars)
        return cars
    }
}
