package com.example.autocalendar.domain.repository

import com.example.autocalendar.model.Car
import kotlinx.coroutines.flow.Flow

/**
 * Контракт доступа к автомобилям и истории замен.
 *
 * Domain-слой зависит только от этого интерфейса; реализация в data-слое
 * может быть файловой, Room или сетевой без изменения use case-ов.
 */
interface CarRepository {

    /** Наблюдаемый снимок всех автомобилей. */
    fun observeCars(): Flow<List<Car>>

    /** Актуальный снимок для одноразовых операций. */
    suspend fun getCars(): List<Car>

    /** Вставляет или обновляет один автомобиль. */
    suspend fun saveCar(car: Car)

    /** Полностью заменяет набор автомобилей (импорт, сброс демо). */
    suspend fun saveCars(cars: List<Car>)
}
