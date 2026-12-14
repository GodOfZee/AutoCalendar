package com.example.autocalendar.di

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.autocalendar.data.local.CarJsonAdapter
import com.example.autocalendar.data.local.FileCarSnapshotStore
import com.example.autocalendar.data.local.JsonBackupCodec
import com.example.autocalendar.data.local.JsonCarSnapshotCodec
import com.example.autocalendar.data.local.PersistentCarRepository
import com.example.autocalendar.data.sampleCars
import com.example.autocalendar.data.settings.DataStoreSettingsRepository
import com.example.autocalendar.domain.export.CsvHistoryFormatter
import com.example.autocalendar.domain.factory.StandardFluidSetFactory
import com.example.autocalendar.domain.repository.CarRepository
import com.example.autocalendar.domain.repository.SettingsRepository
import com.example.autocalendar.domain.usecase.AddCarUseCase
import com.example.autocalendar.domain.usecase.AddReplacementUseCase
import com.example.autocalendar.domain.usecase.BuildCalendarUseCase
import com.example.autocalendar.domain.usecase.BuildDashboardUseCase
import com.example.autocalendar.domain.usecase.BuildExpensesReportUseCase
import com.example.autocalendar.domain.usecase.ExportBackupUseCase
import com.example.autocalendar.domain.usecase.ExportCsvUseCase
import com.example.autocalendar.domain.usecase.ImportBackupUseCase
import com.example.autocalendar.domain.usecase.ResetDemoDataUseCase
import com.example.autocalendar.domain.usecase.SyncRemindersUseCase
import com.example.autocalendar.domain.usecase.ToggleFluidNotificationUseCase
import com.example.autocalendar.platform.notification.NotificationReminderNotifier
import com.example.autocalendar.platform.work.ReminderWorker
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Ручной DI-контейнер приложения.
 *
 * Проект сознательно обходится без Hilt/Koin: граф зависимостей небольшой,
 * а явный контейнер делает архитектурные связи видимыми в коде. Все
 * зависимости создаются один раз в [com.example.autocalendar.AutoCalendarApplication].
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val carRepository: CarRepository = PersistentCarRepository(
        store = FileCarSnapshotStore(File(appContext.filesDir, "autocalendar-cars.json")),
        codec = JsonCarSnapshotCodec(CarJsonAdapter()),
        seedCars = { sampleCars() }
    )

    val settingsRepository: SettingsRepository = DataStoreSettingsRepository(appContext)

    private val backupCodec = JsonBackupCodec()
    private val reminderNotifier = NotificationReminderNotifier(appContext)

    val addCar = AddCarUseCase(
        repository = carRepository,
        fluidSetFactory = StandardFluidSetFactory()
    )
    val addReplacement = AddReplacementUseCase(carRepository)
    val buildCalendar = BuildCalendarUseCase()
    val buildDashboard = BuildDashboardUseCase()
    val buildExpenses = BuildExpensesReportUseCase()
    val toggleFluidNotification = ToggleFluidNotificationUseCase(carRepository)
    val resetDemoData = ResetDemoDataUseCase(carRepository) { sampleCars() }
    val exportBackup = ExportBackupUseCase(carRepository, backupCodec, settingsRepository)
    val importBackup = ImportBackupUseCase(carRepository, backupCodec, settingsRepository)
    val exportCsv = ExportCsvUseCase(carRepository, CsvHistoryFormatter())
    val syncReminders = SyncRemindersUseCase(
        carRepository = carRepository,
        settingsRepository = settingsRepository,
        notifier = reminderNotifier
    )

    /**
     * Планирует периодическую проверку напоминаний. Политика KEEP сохраняет
     * уже запланированную задачу при повторном запуске приложения.
     */
    fun scheduleReminders() {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(12, TimeUnit.HOURS).build()
        WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
            REMINDER_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    private companion object {
        const val REMINDER_WORK_NAME = "autocalendar-reminder-check"
    }
}
