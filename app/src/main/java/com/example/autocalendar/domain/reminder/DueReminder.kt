package com.example.autocalendar.domain.reminder

import com.example.autocalendar.model.Car
import com.example.autocalendar.model.Fluid
import com.example.autocalendar.model.Urgency
import java.time.LocalDate

/** Позиция, по которой платформенному слою нужно показать напоминание (FR-05). */
data class DueReminder(
    val car: Car,
    val fluid: Fluid,
    val urgency: Urgency,
    val remainingKm: Int,
    val remainingDays: Long,
    val nextDate: LocalDate
)
