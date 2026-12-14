package com.example.autocalendar.domain

import com.example.autocalendar.domain.usecase.BuildDashboardUseCase
import com.example.autocalendar.testsupport.TestFixtures
import org.junit.Assert.assertEquals
import org.junit.Test

class BuildDashboardUseCaseTest {

    private val useCase = BuildDashboardUseCase(today = { TestFixtures.today })

    private val overdue = TestFixtures.fluid(
        id = "overdue",
        lastReplacedAt = TestFixtures.today.minusDays(1),
        lastReplacedMileageKm = 30_000,
        intervalKm = 10_000,
        intervalMonths = 12
    )
    private val soon = TestFixtures.fluid(
        id = "soon",
        lastReplacedAt = TestFixtures.today.minusMonths(12).plusDays(10),
        lastReplacedMileageKm = 44_000,
        intervalKm = 10_000,
        intervalMonths = 12
    )
    private val healthy = TestFixtures.fluid(
        id = "healthy",
        lastReplacedAt = TestFixtures.today,
        lastReplacedMileageKm = 45_000,
        intervalKm = 10_000,
        intervalMonths = 12
    )

    @Test
    fun dashboardSortsByUrgencyAndCountsAttention() {
        val car = TestFixtures.car(
            mileageKm = 45_000,
            fluids = listOf(healthy, soon, overdue)
        )

        val dashboard = useCase(car)

        assertEquals(listOf("overdue", "soon", "healthy"), dashboard.fluids.map { it.id })
        assertEquals(2, dashboard.attentionCount)
        // «Следующая замена» — ближайшая по календарю, а не по срочности.
        assertEquals("soon", dashboard.nextFluid?.id)
    }

    @Test
    fun overdueFluidBecomesNextWhenItIsClosestByDate() {
        val overdue = TestFixtures.fluid(
            id = "overdue",
            lastReplacedAt = TestFixtures.today.minusMonths(12).minusDays(5),
            lastReplacedMileageKm = 30_000,
            intervalKm = 10_000,
            intervalMonths = 12
        )

        val dashboard = useCase(TestFixtures.car(mileageKm = 45_000, fluids = listOf(healthy, overdue)))

        assertEquals("overdue", dashboard.nextFluid?.id)
    }
}
