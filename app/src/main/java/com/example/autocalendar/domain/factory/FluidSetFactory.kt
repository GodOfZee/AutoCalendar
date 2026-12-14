package com.example.autocalendar.domain.factory

import com.example.autocalendar.model.Fluid
import com.example.autocalendar.model.FluidType
import java.time.LocalDate

/**
 * Паттерн Factory Method (GoF).
 *
 * Use case добавления автомобиля не знает, какой именно набор жидкостей
 * нужен новому профилю. Фабрика создаёт согласованный набор продуктов
 * (жидкостей с интервалами), а вызывающий код работает с абстракцией.
 */
interface FluidSetFactory {
    fun create(carId: String, mileageKm: Int, today: LocalDate): List<Fluid>
}

/** Стандартный набор из четырёх обслуживаемых жидкостей для нового автомобиля. */
class StandardFluidSetFactory : FluidSetFactory {

    override fun create(carId: String, mileageKm: Int, today: LocalDate): List<Fluid> = listOf(
        fluid(carId, "oil", FluidType.ENGINE_OIL, "Уточните вручную", 10_000, 12, mileageKm, today),
        fluid(carId, "brake", FluidType.BRAKE_FLUID, "DOT 4", 40_000, 24, mileageKm, today),
        fluid(carId, "coolant", FluidType.COOLANT, "Уточните вручную", 60_000, 48, mileageKm, today),
        fluid(carId, "transmission", FluidType.TRANSMISSION_FLUID, "Уточните вручную", 60_000, 60, mileageKm, today)
    )

    private fun fluid(
        carId: String,
        suffix: String,
        type: FluidType,
        spec: String,
        intervalKm: Int,
        intervalMonths: Int,
        mileageKm: Int,
        today: LocalDate
    ): Fluid = Fluid(
        id = "$carId-$suffix",
        type = type,
        brand = "Не указано",
        spec = spec,
        intervalKm = intervalKm,
        intervalMonths = intervalMonths,
        lastReplacedAt = today,
        lastReplacedMileageKm = mileageKm,
        lastCostRub = 0
    )
}
