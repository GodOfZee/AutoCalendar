package com.example.autocalendar.domain

import com.example.autocalendar.domain.usecase.BuildExpensesReportUseCase
import com.example.autocalendar.model.FluidType
import com.example.autocalendar.testsupport.TestFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildExpensesReportUseCaseTest {

    private val useCase = BuildExpensesReportUseCase(today = { TestFixtures.today })

    private val oilHistory = listOf(
        TestFixtures.replacement(
            id = "dec-oil",
            date = TestFixtures.today.withDayOfMonth(1),
            costRub = 5_000
        ),
        TestFixtures.replacement(
            id = "jan-oil",
            date = TestFixtures.today.minusMonths(11).withDayOfMonth(5),
            costRub = 3_000
        )
    )
    private val brakeHistory = listOf(
        TestFixtures.replacement(
            id = "dec-brake",
            date = TestFixtures.today.minusDays(2),
            costRub = 2_000
        )
    )
    private val car1 = TestFixtures.car(
        id = "car-1",
        fluids = listOf(TestFixtures.fluid(id = "oil", history = oilHistory))
    )
    private val car2 = TestFixtures.car(
        id = "car-2",
        fluids = listOf(
            TestFixtures.fluid(
                id = "brake",
                type = FluidType.BRAKE_FLUID,
                history = brakeHistory
            )
        )
    )

    @Test
    fun monthAndYearTotalsMatchActualRecords() {
        val report = useCase(listOf(car1, car2))

        assertEquals(7_000, report.monthTotalRub)
        assertEquals(10_000, report.yearTotalRub)
        assertEquals(report.entries.sumOf { it.replacement.costRub }, report.yearTotalRub)
    }

    @Test
    fun categoryBreakdownSumsToYearTotal() {
        val report = useCase(listOf(car1, car2))

        assertEquals(8_000, report.byType.first { it.type == FluidType.ENGINE_OIL }.amountRub)
        assertEquals(2_000, report.byType.first { it.type == FluidType.BRAKE_FLUID }.amountRub)
        assertEquals(report.yearTotalRub, report.byType.sumOf { it.amountRub })
    }

    @Test
    fun scopeByCarFiltersEntriesAndTotals() {
        val report = useCase(listOf(car1, car2), scopeCarId = "car-1")

        assertEquals(5_000, report.monthTotalRub)
        assertEquals(8_000, report.yearTotalRub)
        assertEquals(2, report.entries.size)
        assertTrue(report.entries.all { it.car.id == "car-1" })
    }

    @Test
    fun entriesAreSortedByDateDescending() {
        val report = useCase(listOf(car1, car2))

        val dates = report.entries.map { it.replacement.date }
        assertEquals(dates.sortedDescending(), dates)
    }

    @Test
    fun emptyCarsProduceZeroReport() {
        val report = useCase(emptyList())

        assertEquals(0, report.monthTotalRub)
        assertEquals(0, report.yearTotalRub)
        assertTrue(report.byType.isEmpty())
        assertTrue(report.entries.isEmpty())
    }
}
