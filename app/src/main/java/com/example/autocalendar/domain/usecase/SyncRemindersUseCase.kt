package com.example.autocalendar.domain.usecase

import com.example.autocalendar.domain.repository.CarRepository
import com.example.autocalendar.domain.repository.ReminderNotifier
import com.example.autocalendar.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/**
 * Сценарий «Проверить и доставить напоминания» (FR-05, FR-09).
 *
 * Объединяет чтение настроек, выбор срочных позиций и передачу их
 * платформенному notifier-у. Вызывается периодической задачей WorkManager
 * и после изменения данных.
 */
class SyncRemindersUseCase(
    private val carRepository: CarRepository,
    private val settingsRepository: SettingsRepository,
    private val notifier: ReminderNotifier,
    private val today: () -> LocalDate = LocalDate::now
) {

    private val selectDueReminders = SelectDueRemindersUseCase(today)

    suspend operator fun invoke() {
        val settings = settingsRepository.settings.first()
        val cars = carRepository.getCars()
        notifier.notifyDue(selectDueReminders(cars, settings))
    }
}
