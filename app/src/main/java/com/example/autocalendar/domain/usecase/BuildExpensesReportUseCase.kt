package com.example.autocalendar.domain.usecase

import com.example.autocalendar.model.Car
import com.example.autocalendar.model.ExpenseEntry
import com.example.autocalendar.model.FluidType
import java.time.LocalDate

data class CategoryExpense(
    val type: FluidType,
    val amountRub: Int
)

data class ExpensesReport(
    val monthTotalRub: Int,
    val yearTotalRub: Int,
    val byType: List<CategoryExpense>,
    val entries: List<ExpenseEntry>
)

/**
 * Сценарий «Посмотреть расходы» (FR-08).
 *
 * Суммы считаются по фактическим записям о заменах, поэтому отчёт всегда
 * сходится с историей. Фильтр по автомобилю — необязательный параметр.
 */
class BuildExpensesReportUseCase(
    private val today: () -> LocalDate = LocalDate::now
) {

    operator fun invoke(cars: List<Car>, scopeCarId: String? = null): ExpensesReport {
        val scopedCars = if (scopeCarId == null) cars else cars.filter { it.id == scopeCarId }
        val entries = scopedCars.flatMap { car ->
            car.fluids.flatMap { fluid ->
                fluid.history.map { ExpenseEntry(car, fluid, it) }
            }
        }.sortedByDescending { it.replacement.date }

        val todayDate = today()
        val monthTotal = entries
            .filter { it.replacement.date.year == todayDate.year && it.replacement.date.month == todayDate.month }
            .sumOf { it.replacement.costRub }
        val yearTotal = entries
            .filter { it.replacement.date.year == todayDate.year }
            .sumOf { it.replacement.costRub }

        val byType = entries
            .groupBy { it.fluid.type }
            .map { (type, items) -> CategoryExpense(type, items.sumOf { it.replacement.costRub }) }
            .sortedByDescending { it.amountRub }

        return ExpensesReport(
            monthTotalRub = monthTotal,
            yearTotalRub = yearTotal,
            byType = byType,
            entries = entries
        )
    }
}
