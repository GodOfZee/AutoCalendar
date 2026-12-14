package com.example.autocalendar.domain.usecase

import com.example.autocalendar.model.Car
import com.example.autocalendar.model.UpcomingItem
import com.example.autocalendar.model.Urgency
import java.time.LocalDate

/**
 * Сценарий «Посмотреть календарь замен» (FR-18).
 *
 * В выборку попадают просроченные позиции и всё, что наступит в пределах
 * горизонта. Сначала идут просроченные, затем — по дате следующей замены.
 */
class BuildCalendarUseCase(
    private val today: () -> LocalDate = LocalDate::now
) {

    operator fun invoke(cars: List<Car>, horizonDays: Int): List<UpcomingItem> {
        val todayDate = today()
        val limit = todayDate.plusDays(horizonDays.toLong())
        return cars.flatMap { car ->
            car.fluids.mapNotNull { fluid ->
                val nextDate = fluid.nextDate()
                val remainingKm = fluid.remainingKm(car)
                if (nextDate <= limit || remainingKm <= 1_000) {
                    UpcomingItem(
                        car = car,
                        fluid = fluid,
                        date = nextDate,
                        remainingKm = remainingKm,
                        remainingDays = fluid.remainingDays(todayDate),
                        urgency = fluid.status(car, todayDate)
                    )
                } else {
                    null
                }
            }
        }.sortedWith(
            compareBy<UpcomingItem> { if (it.urgency == Urgency.OVERDUE) 0 else 1 }
                .thenBy { it.date }
        )
    }
}
