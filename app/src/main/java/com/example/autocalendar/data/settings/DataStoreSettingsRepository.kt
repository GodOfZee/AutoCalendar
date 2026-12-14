package com.example.autocalendar.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.autocalendar.domain.repository.AppSettings
import com.example.autocalendar.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "autocalendar-settings"
)

/**
 * Реализация [SettingsRepository] поверх Preferences DataStore.
 *
 * Настройки переживают перезапуск приложения и работают офлайн (FR-09).
 * DataStore выбран вместо SharedPreferences из-за асинхронного API и
 * потокобезопасных транзакций; см. обоснование в docs/LR3.md.
 */
class DataStoreSettingsRepository(
    private val context: Context
) : SettingsRepository {

    override val settings: Flow<AppSettings> = context.settingsDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            AppSettings(
                selectedCarId = preferences[Keys.SELECTED_CAR_ID],
                syncEnabled = preferences[Keys.SYNC_ENABLED] ?: false,
                notificationsEnabled = preferences[Keys.NOTIFICATIONS_ENABLED] ?: true,
                calendarHorizonDays = preferences[Keys.CALENDAR_HORIZON_DAYS] ?: 30,
                reminderThresholdKm = preferences[Keys.REMINDER_THRESHOLD_KM] ?: 1_000,
                reminderThresholdDays = preferences[Keys.REMINDER_THRESHOLD_DAYS] ?: 30
            )
        }

    override suspend fun setSelectedCarId(carId: String?) {
        context.settingsDataStore.edit { preferences ->
            if (carId == null) {
                preferences.remove(Keys.SELECTED_CAR_ID)
            } else {
                preferences[Keys.SELECTED_CAR_ID] = carId
            }
        }
    }

    override suspend fun setSyncEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SYNC_ENABLED] = enabled }
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    override suspend fun setCalendarHorizon(days: Int) {
        context.settingsDataStore.edit { it[Keys.CALENDAR_HORIZON_DAYS] = days }
    }

    override suspend fun setReminderThresholds(km: Int, days: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[Keys.REMINDER_THRESHOLD_KM] = km
            preferences[Keys.REMINDER_THRESHOLD_DAYS] = days
        }
    }

    private object Keys {
        val SELECTED_CAR_ID = stringPreferencesKey("selected_car_id")
        val SYNC_ENABLED = booleanPreferencesKey("sync_enabled")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val CALENDAR_HORIZON_DAYS = intPreferencesKey("calendar_horizon_days")
        val REMINDER_THRESHOLD_KM = intPreferencesKey("reminder_threshold_km")
        val REMINDER_THRESHOLD_DAYS = intPreferencesKey("reminder_threshold_days")
    }
}
