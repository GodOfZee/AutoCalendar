package com.example.autocalendar.domain.usecase

import com.example.autocalendar.domain.export.BackupCodec
import com.example.autocalendar.domain.repository.AppSettings
import com.example.autocalendar.domain.repository.CarRepository
import com.example.autocalendar.domain.repository.SettingsRepository
import com.example.autocalendar.model.Car
import kotlinx.coroutines.flow.first
import java.io.InputStream
import java.io.OutputStream

/**
 * Сценарий «Создать резервную копию» (FR-11).
 * Поток открывает presentation-слой через SAF, use case не знает про Android.
 * Если передан [SettingsRepository], настройки попадают в файл вместе с данными.
 */
class ExportBackupUseCase(
    private val repository: CarRepository,
    private val codec: BackupCodec,
    private val settingsRepository: SettingsRepository? = null
) {

    suspend operator fun invoke(output: OutputStream) {
        val settings = settingsRepository?.settings?.first()
        val json = codec.encode(repository.getCars(), settings)
        output.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(json)
            writer.flush()
        }
    }
}

sealed interface ImportBackupResult {
    data class Success(
        val cars: List<Car>,
        val settings: AppSettings? = null
    ) : ImportBackupResult

    data class Invalid(val reason: String) : ImportBackupResult
}

/**
 * Сценарий «Восстановить из резервной копии» (FR-11).
 *
 * Импорт атомарен: при ошибке разбора текущие данные не перезаписываются.
 * После успешной записи автомобилей восстанавливаются настройки, если они
 * есть в файле и передан [SettingsRepository].
 */
class ImportBackupUseCase(
    private val repository: CarRepository,
    private val codec: BackupCodec,
    private val settingsRepository: SettingsRepository? = null
) {

    suspend operator fun invoke(input: InputStream): ImportBackupResult {
        val text = try {
            input.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (error: Exception) {
            return ImportBackupResult.Invalid("Не удалось прочитать файл: ${error.message}")
        }

        val backup = try {
            codec.decode(text)
        } catch (error: Exception) {
            return ImportBackupResult.Invalid(error.message ?: "Файл резервной копии повреждён.")
        }

        if (backup.cars.isEmpty()) {
            return ImportBackupResult.Invalid("В резервной копии нет автомобилей.")
        }

        repository.saveCars(backup.cars)
        backup.settings?.let { settings -> restoreSettings(settings, backup.cars) }
        return ImportBackupResult.Success(backup.cars, backup.settings)
    }

    private suspend fun restoreSettings(settings: AppSettings, cars: List<Car>) {
        val target = settingsRepository ?: return
        val selectedCarId = settings.selectedCarId
            ?.takeIf { id -> cars.any { it.id == id } }
            ?: cars.first().id
        target.setSelectedCarId(selectedCarId)
        target.setSyncEnabled(settings.syncEnabled)
        target.setNotificationsEnabled(settings.notificationsEnabled)
        target.setCalendarHorizon(settings.calendarHorizonDays)
        target.setReminderThresholds(settings.reminderThresholdKm, settings.reminderThresholdDays)
    }
}
