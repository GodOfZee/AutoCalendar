package com.example.autocalendar.data.local

import com.example.autocalendar.domain.export.BackupCodec
import com.example.autocalendar.domain.export.BackupData
import com.example.autocalendar.domain.export.BackupFormatException
import com.example.autocalendar.domain.repository.AppSettings
import com.example.autocalendar.model.Car
import org.json.JSONArray
import org.json.JSONObject

/**
 * JSON-кодек резервной копии (FR-11).
 *
 * Формат отделён от локального снимка: у файла копии есть собственный
 * заголовок и версия схемы. Благодаря этому пользователь может перенести
 * данные на другую установку, а приложение — проверить целостность до
 * перезаписи текущего состояния. Настройки сохраняются вместе с данными,
 * чтобы после восстановления сохранились выбранный автомобиль, горизонт
 * календаря и пороги напоминаний.
 */
class JsonBackupCodec(
    private val adapter: CarJsonAdapter = CarJsonAdapter()
) : BackupCodec {

    override fun encode(cars: List<Car>, settings: AppSettings?): String = JSONObject().apply {
        put("format", FORMAT)
        put("version", SCHEMA_VERSION)
        put("exportedAt", java.time.LocalDate.now().toString())
        put("cars", JSONArray().apply { cars.forEach { put(adapter.toJson(it)) } })
        if (settings != null) {
            put("settings", JSONObject().apply {
                settings.selectedCarId?.let { put("selectedCarId", it) }
                put("syncEnabled", settings.syncEnabled)
                put("notificationsEnabled", settings.notificationsEnabled)
                put("calendarHorizonDays", settings.calendarHorizonDays)
                put("reminderThresholdKm", settings.reminderThresholdKm)
                put("reminderThresholdDays", settings.reminderThresholdDays)
            })
        }
    }.toString(2)

    override fun decode(text: String): BackupData {
        val root = try {
            JSONObject(text)
        } catch (error: Exception) {
            throw BackupFormatException("Файл не является резервной копией AutoCalendar.", error)
        }

        if (root.optString("format") != FORMAT) {
            throw BackupFormatException("Неизвестный формат резервной копии.")
        }
        val version = root.optInt("version", -1)
        if (version != SCHEMA_VERSION) {
            throw BackupFormatException("Неподдерживаемая версия резервной копии: $version.")
        }

        val cars = try {
            val array = root.optJSONArray("cars") ?: JSONArray()
            (0 until array.length()).map { adapter.fromJson(array.getJSONObject(it)) }
        } catch (error: Exception) {
            throw BackupFormatException("Резервная копия повреждена: ${error.message}", error)
        }

        if (cars.isEmpty()) {
            throw BackupFormatException("В резервной копии нет автомобилей.")
        }

        val settings = root.optJSONObject("settings")?.let { json ->
            AppSettings(
                selectedCarId = json.optString("selectedCarId", "").ifBlank { null },
                syncEnabled = json.optBoolean("syncEnabled", false),
                notificationsEnabled = json.optBoolean("notificationsEnabled", true),
                calendarHorizonDays = json.optInt("calendarHorizonDays", 30),
                reminderThresholdKm = json.optInt("reminderThresholdKm", 1_000),
                reminderThresholdDays = json.optInt("reminderThresholdDays", 30)
            )
        }
        return BackupData(cars = cars, settings = settings)
    }

    private companion object {
        const val FORMAT = "autocalendar-backup"
        const val SCHEMA_VERSION = 1
    }
}
