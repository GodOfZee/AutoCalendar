package com.example.autocalendar.domain

import com.example.autocalendar.domain.repository.AppSettings
import com.example.autocalendar.domain.usecase.SelectDueRemindersUseCase
import com.example.autocalendar.model.Urgency
import com.example.autocalendar.testsupport.TestFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SelectDueRemindersUseCaseTest {

    private val useCase = SelectDueRemindersUseCase(today = { TestFixtures.today })

    private val overdueFluid = TestFixtures.fluid(
        id = "overdue",
        lastReplacedAt = TestFixtures.today.minusDays(1),
        lastReplacedMileageKm = 30_000,
        intervalKm = 10_000,
        intervalMonths = 12
    )
    private val healthyFluid = TestFixtures.fluid(
        id = "healthy",
        lastReplacedAt = TestFixtures.today,
        lastReplacedMileageKm = 45_000,
        intervalKm = 10_000,
        intervalMonths = 12
    )
    private val car = TestFixtures.car(
        mileageKm = 45_000,
        fluids = listOf(overdueFluid, healthyFluid)
    )

    @Test
    fun overdueFluidProducesReminder() {
        val reminders = useCase(listOf(car), AppSettings())

        assertEquals(1, reminders.size)
        assertEquals("overdue", reminders.single().fluid.id)
        assertEquals(Urgency.OVERDUE, reminders.single().urgency)
        assertTrue(reminders.single().remainingKm < 0)
    }

    @Test
    fun globalNotificationsDisabledProducesNoReminders() {
        val reminders = useCase(listOf(car), AppSettings(notificationsEnabled = false))

        assertTrue(reminders.isEmpty())
    }

    @Test
    fun fluidLevelNotificationsDisabledProducesNoReminders() {
        val muted = car.copy(
            fluids = listOf(overdueFluid.copy(notifyEnabled = false), healthyFluid)
        )

        assertTrue(useCase(listOf(muted), AppSettings()).isEmpty())
    }

    @Test
    fun customThresholdsControlReminderWindow() {
        val soonByKm = TestFixtures.fluid(
            id = "soon-km",
            lastReplacedAt = TestFixtures.today,
            lastReplacedMileageKm = 40_000,
            intervalKm = 10_000,
            intervalMonths = 12
        )
        val nearCar = TestFixtures.car(mileageKm = 45_000, fluids = listOf(soonByKm))

        assertTrue(useCase(listOf(nearCar), AppSettings()).isEmpty())
        assertEquals(
            1,
            useCase(
                listOf(nearCar),
                AppSettings(reminderThresholdKm = 6_000)
            ).size
        )
    }

    @Test
    fun remindersAreSortedWithOverdueFirst() {
        val soon = TestFixtures.fluid(
            id = "soon-days",
            lastReplacedAt = TestFixtures.today.minusMonths(12).plusDays(10),
            lastReplacedMileageKm = 44_000,
            intervalKm = 10_000,
            intervalMonths = 12
        )
        val mixedCar = TestFixtures.car(
            mileageKm = 45_000,
            fluids = listOf(soon, overdueFluid)
        )

        val reminders = useCase(listOf(mixedCar), AppSettings())

        assertEquals(listOf("overdue", "soon-days"), reminders.map { it.fluid.id })
    }
}
