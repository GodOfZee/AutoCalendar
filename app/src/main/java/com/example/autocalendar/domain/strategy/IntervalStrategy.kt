package com.example.autocalendar.domain.strategy

import com.example.autocalendar.model.DrivingMode

/**
 * Паттерн Strategy (GoF).
 *
 * Базовая логика расчёта ресурса не зависит от режима езды: каждая стратегия
 * инкапсулирует свой коэффициент износа и правило округления. Добавление
 * нового режима (например, «прицеп») сводится к новой реализации стратегии
 * без изменения [com.example.autocalendar.model.Fluid].
 */
interface IntervalStrategy {
    fun effectiveIntervalKm(baseIntervalKm: Int): Int
}

/** Общая реализация для коэффициентов износа: чем выше коэффициент, тем короче интервал. */
internal class WearCoefficientIntervalStrategy(
    private val wearCoefficient: Double
) : IntervalStrategy {
    override fun effectiveIntervalKm(baseIntervalKm: Int): Int {
        require(baseIntervalKm > 0) { "Базовый интервал должен быть положительным" }
        return (baseIntervalKm / wearCoefficient).toInt().coerceAtLeast(MIN_INTERVAL_KM)
    }

    private companion object {
        const val MIN_INTERVAL_KM = 1_000
    }
}

/** Точка выбора стратегии по профилю эксплуатации. */
object IntervalStrategies {
    private val city = WearCoefficientIntervalStrategy(DrivingMode.CITY.wearCoefficient)
    private val highway = WearCoefficientIntervalStrategy(DrivingMode.HIGHWAY.wearCoefficient)
    private val mixed = WearCoefficientIntervalStrategy(DrivingMode.MIXED.wearCoefficient)

    fun forMode(mode: DrivingMode): IntervalStrategy = when (mode) {
        DrivingMode.CITY -> city
        DrivingMode.HIGHWAY -> highway
        DrivingMode.MIXED -> mixed
    }
}
