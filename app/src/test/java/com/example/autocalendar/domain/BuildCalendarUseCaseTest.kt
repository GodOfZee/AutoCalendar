package com.example.autocalendar.domain

import com.example.autocalendar.domain.usecase.BuildCalendarUseCase
import com.example.autocalendar.model.Urgency
import com.example.autocalendar.testsupport.TestFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildCalendarUseCaseTest {

    private val useCase = BuildCalendarUseCase(today = { TestFixtures.today })

    @Test
    fun overdueByMileageIsIncludedEvenOutsideDateHorizon() {
        val overdue = TestFixtures.fluid(
            id = "overdue",
            lastReplacedAt = TestFixtures.today.minusDays(1),
            lastReplacedMileageKm = 30_000,
            intervalKm = 10_000,
            intervalMonths = 12
        )
        val car = TestFixtures.car(mileageKm = 45_000, fluids = listOf(overdue))

        val items = useCase(listOf(car), horizonDays = 30)

        assertEquals(1, items.size)
        assertEquals(Urgency.OVERDUE, items.single().urgency)
        assertTrue(items.single().remainingKm < 0)
    }

    @Test
    fun healthyFluidOutsideHorizonIsExcluded() {
        val healthy = TestFixtures.fluid(
            id = "healthy",
            lastReplacedAt = TestFixtures.today,
            lastReplacedMileageKm = 45_000,
            intervalKm = 10_000,
            intervalMonths = 12
        )
        val car = TestFixtures.car(mileageKm = 45_000, fluids = listOf(healthy))

        val items = useCase(listOf(car), horizonDays = 30)

        assertTrue(items.isEmpty())
    }

    @Test
    fun fluidInsideHorizonIsIncluded() {
        val upcoming = TestFixtures.fluid(
            id = "upcoming",
            lastReplacedAt = TestFixtures.today.minusMonths(12).plusDays(10),
            lastReplacedMileageKm = 40_000,
            intervalKm = 10_000,
            intervalMonths = 12
        )
        val car = TestFixtures.car(mileageKm = 45_000, fluids = listOf(upcoming))

        val items = useCase(listOf(car), horizonDays = 30)

        assertEquals(1, items.size)
        assertEquals("upcoming", items.single().fluid.id)
    }

    @Test
    fun overdueItemsAreSortedBeforeUpcomingOnes() {
        val overdue = TestFixtures.fluid(
            id = "overdue",
            lastReplacedAt = TestFixtures.today.minusDays(1),
            lastReplacedMileageKm = 30_000,
            intervalMonths = 12
        )
        val upcoming = TestFixtures.fluid(
            id = "upcoming",
            lastReplacedAt = TestFixtures.today.minusMonths(12).plusDays(10),
            lastReplacedMileageKm = 44_000,
            intervalKm = 10_000,
            intervalMonths = 12
        )
        val car = TestFixtures.car(
            mileageKm = 45_000,
            fluids = listOf(upcoming, overdue)
        )

        val items = useCase(listOf(car), horizonDays = 30)

        assertEquals(listOf("overdue", "upcoming"), items.map { it.fluid.id })
    }

    @Test
    fun emptyFluidListProducesEmptyCalendar() {
        val car = TestFixtures.car(fluids = emptyList())

        assertTrue(useCase(listOf(car), horizonDays = 90).isEmpty())
    }
}
