package com.example.autocalendar.domain.usecase

import com.example.autocalendar.model.Car
import com.example.autocalendar.model.Fluid
import com.example.autocalendar.model.Urgency
import java.time.LocalDate

/** Данные главного экрана, подготовленные domain-слоем. */
data class DashboardData(
    val fluids: List<Fluid>,
    val attentionCount: Int,
    val nextFluid: Fluid?
)

/**
 * Сценарий «Просмотреть статус жидкостей» (FR-01, FR-03).
 * Сортировка и подсчёт внимания не дублируются в Compose-экране.
 */
class BuildDashboardUseCase(
    private val today: () -> LocalDate = LocalDate::now
) {

    operator fun invoke(car: Car): DashboardData {
        val todayDate = today()
        val sorted = car.fluids.sortedWith(
            compareBy<Fluid> { urgencyRank(it.status(car, todayDate)) }
                .thenBy { it.remainingDays(todayDate) }
                .thenBy { it.remainingKm(car) }
        )
        return DashboardData(
            fluids = sorted,
            attentionCount = car.attentionCount(todayDate),
            nextFluid = car.fluids.minByOrNull { it.remainingDays(todayDate) }
        )
    }

    private fun urgencyRank(urgency: Urgency): Int = when (urgency) {
        Urgency.OVERDUE -> 0
        Urgency.SOON -> 1
        Urgency.OK -> 2
    }
}
