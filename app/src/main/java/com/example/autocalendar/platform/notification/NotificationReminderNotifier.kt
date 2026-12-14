package com.example.autocalendar.platform.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.autocalendar.domain.reminder.DueReminder
import com.example.autocalendar.domain.repository.ReminderNotifier
import com.example.autocalendar.model.formatDays
import com.example.autocalendar.model.formatRu
import com.example.autocalendar.model.remainingKmText

/**
 * Платформенная реализация [ReminderNotifier] (FR-05).
 *
 * Показывает одно сводное уведомление со списком ближайших замен. Текст
 * содержит название жидкости и оставшийся ресурс — требование FR-05.2.
 */
class NotificationReminderNotifier(
    private val context: Context
) : ReminderNotifier {

    override suspend fun notifyDue(reminders: List<DueReminder>) {
        if (reminders.isEmpty()) return
        ensureChannel()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val lines = reminders.take(MAX_LINES).joinToString(separator = "\n") { reminder ->
            val fluid = reminder.fluid
            "${fluid.type.displayName} · ${reminder.car.displayName}: " +
                "${reminder.remainingKm.remainingKmText()} / " +
                "${reminder.remainingDays.formatDays()} до ${reminder.nextDate.formatRu()}"
        }
        val title = if (reminders.size == 1) {
            "Пора заменить ${reminders.first().fluid.type.displayName.lowercase()}"
        } else {
            "Требуют внимания: ${reminders.size} жидкости"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(lines.lineSequence().firstOrNull().orEmpty())
            .setStyle(NotificationCompat.BigTextStyle().bigText(lines))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Напоминания о замене жидкостей",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Сообщения о приближении срока замены жидкости"
        }
        manager.createNotificationChannel(channel)
    }

    private companion object {
        const val CHANNEL_ID = "autocalendar-reminders"
        const val NOTIFICATION_ID = 1001
        const val MAX_LINES = 6
    }
}
