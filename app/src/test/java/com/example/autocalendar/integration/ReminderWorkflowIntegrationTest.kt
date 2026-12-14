package com.example.autocalendar.integration

import com.example.autocalendar.domain.repository.AppSettings
import com.example.autocalendar.domain.usecase.SyncRemindersUseCase
import com.example.autocalendar.domain.usecase.ToggleFluidNotificationUseCase
import com.example.autocalendar.testsupport.InMemoryCarRepository
import com.example.autocalendar.testsupport.InMemorySettingsRepository
import com.example.autocalendar.testsupport.RecordingReminderNotifier
import com.example.autocalendar.testsupport.TestFixtures
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Интеграционный тест FR-05: настройки, выбор срочных позиций и доставка
 * напоминаний работают вместе, включая отключение по каждой жидкости.
 */
class ReminderWorkflowIntegrationTest {

    private val overdueFluid = TestFixtures.fluid(
        id = "overdue",
        lastReplacedAt = TestFixtures.today.minusDays(1),
        lastReplacedMileageKm = 30_000,
        intervalKm = 10_000,
        intervalMonths = 12
    )
    private val car = TestFixtures.car(mileageKm = 45_000, fluids = listOf(overdueFluid))

    @Test
    fun syncDeliversDueRemindersAndRespectsGlobalSwitch() = runTest {
        val repository = InMemoryCarRepository(listOf(car))
        val settings = InMemorySettingsRepository(AppSettings())
        val notifier = RecordingReminderNotifier()
        val sync = SyncRemindersUseCase(repository, settings, notifier) { TestFixtures.today }

        sync()
        assertEquals(1, notifier.last.size)
        assertEquals("overdue", notifier.last.single().fluid.id)

        settings.setNotificationsEnabled(false)
        sync()
        assertTrue(notifier.last.isEmpty())
    }

    @Test
    fun perFluidToggleStopsAndRestoresReminder() = runTest {
        val repository = InMemoryCarRepository(listOf(car))
        val settings = InMemorySettingsRepository(AppSettings())
        val notifier = RecordingReminderNotifier()
        val toggle = ToggleFluidNotificationUseCase(repository)
        val sync = SyncRemindersUseCase(repository, settings, notifier) { TestFixtures.today }

        assertTrue(toggle(car.id, "overdue"))
        sync()
        assertTrue(notifier.last.isEmpty())

        assertTrue(toggle(car.id, "overdue"))
        sync()
        assertEquals(1, notifier.last.size)
    }
}
