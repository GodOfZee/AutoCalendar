package com.example.autocalendar.domain.repository

import com.example.autocalendar.domain.reminder.DueReminder

/**
 * Порт доставки напоминаний. Domain-слой решает, что показать, а реализация
 * в platform-слое отвечает за системные уведомления Android.
 */
interface ReminderNotifier {
    suspend fun notifyDue(reminders: List<DueReminder>)
}
