package com.example.autocalendar.domain.repository

import kotlinx.coroutines.flow.Flow

/** Пользовательские настройки, которые переживают перезапуск приложения. */
data class AppSettings(
    val selectedCarId: String? = null,
    val syncEnabled: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val calendarHorizonDays: Int = 30,
    val reminderThresholdKm: Int = 1_000,
    val reminderThresholdDays: Int = 30
)

interface SettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun setSelectedCarId(carId: String?)
    suspend fun setSyncEnabled(enabled: Boolean)
    suspend fun setNotificationsEnabled(enabled: Boolean)
    suspend fun setCalendarHorizon(days: Int)
    suspend fun setReminderThresholds(km: Int, days: Int)
}
