package com.example.autocalendar.platform.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.autocalendar.AutoCalendarApplication

/**
 * Периодическая задача проверки напоминаний (FR-05, FR-09).
 *
 * Работает офлайн и не требует сети: читает локальный снимок автомобилей
 * и настройки, после чего передаёт срочные позиции notifier-у.
 */
class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val application = applicationContext as? AutoCalendarApplication ?: return Result.failure()
        return runCatching {
            application.container.syncReminders()
            Result.success()
        }.getOrElse { Result.retry() }
    }
}
