package com.example.autocalendar.domain.usecase

import com.example.autocalendar.domain.reminder.DueReminder
import com.example.autocalendar.domain.repository.AppSettings
import com.example.autocalendar.model.Car
import com.example.autocalendar.model.Urgency
import java.time.LocalDate

/**
 * Сценарий «Получить напоминание» (FR-05).
 *
 * Решение о том, какие жидкости требуют напоминания, — чистая доменная логика.
 * Порог настраивается в [AppSettings], а у каждой жидкости есть свой флаг
 * [com.example.autocalendar.model.Fluid.notifyEnabled]. Платформенный слой
 * только показывает уведомления.
 */
class SelectDueRemindersUseCase(
    private val today: () -> LocalDate = LocalDate::now
) {

    operator fun invoke(cars: List<Car>, settings: AppSettings): List<DueReminder> {
        if (!settings.notificationsEnabled) return emptyList()
        val todayDate = today()

        return cars.flatMap { car ->
            car.fluids.mapNotNull { fluid ->
                if (!fluid.notifyEnabled) return@mapNotNull null
                val urgency = fluid.status(car, todayDate)
                val remainingKm = fluid.remainingKm(car)
                val remainingDays = fluid.remainingDays(todayDate)
                val due = urgency == Urgency.OVERDUE ||
                    remainingKm <= settings.reminderThresholdKm ||
                    remainingDays <= settings.reminderThresholdDays
                if (!due) {
                    null
                } else {
                    DueReminder(
                        car = car,
                        fluid = fluid,
                        urgency = urgency,
                        remainingKm = remainingKm,
                        remainingDays = remainingDays,
                        nextDate = fluid.nextDate()
                    )
                }
            }
        }.sortedWith(
            compareBy<DueReminder> { if (it.urgency == Urgency.OVERDUE) 0 else 1 }
                .thenBy { it.remainingDays }
                .thenBy { it.remainingKm }
        )
    }
}
