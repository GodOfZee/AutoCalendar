package com.example.autocalendar

import com.example.autocalendar.data.sampleCars
import com.example.autocalendar.data.upcomingItems
import com.example.autocalendar.model.Car
import com.example.autocalendar.model.DrivingMode
import com.example.autocalendar.model.Fluid
import com.example.autocalendar.model.FluidType
import com.example.autocalendar.model.Urgency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FluidCalculationTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 11)

    @Test
    fun cityModeShortensEffectiveInterval() {
        val fluid = testFluid(intervalKm = 10_000, intervalMonths = 12)
        val cityInterval = fluid.effectiveIntervalKm(DrivingMode.CITY)
        val highwayInterval = fluid.effectiveIntervalKm(DrivingMode.HIGHWAY)

        assertTrue("Город должен сокращать интервал", cityInterval < 10_000)
        assertTrue("Трасса должна продлевать интервал", highwayInterval > 10_000)
    }

    @Test
    fun fluidIsOverdueWhenTimeExpired() {
        val car = testCar()
        val fluid = testFluid(
            lastReplacedAt = today.minusMonths(26),
            intervalMonths = 24
        )

        assertEquals(Urgency.OVERDUE, fluid.status(car, today))
    }

    @Test
    fun fluidIsSoonWhenRemainingKmBelowThreshold() {
        val car = testCar(mileageKm = 49_500)
        val fluid = testFluid(
            lastReplacedMileageKm = 40_000,
            intervalKm = 10_000,
            lastReplacedAt = today.minusMonths(1),
            intervalMonths = 12
        )

        assertEquals(Urgency.SOON, fluid.status(car, today))
    }

    @Test
    fun demoCalendarContainsOverdueItem() {
        val cars = sampleCars(today)
        val upcoming = cars.upcomingItems(today, horizonDays = 30)

        assertTrue("Календарь не должен быть пустым", upcoming.isNotEmpty())
        assertTrue(
            "В демо-данных должна быть просроченная позиция",
            upcoming.any { it.urgency == Urgency.OVERDUE }
        )
    }

    private fun testCar(
        mileageKm: Int = 45_000,
        mode: DrivingMode = DrivingMode.MIXED
    ): Car = Car(
        id = "test-car",
        brand = "Test",
        model = "Car",
        year = 2020,
        vin = "",
        mileageKm = mileageKm,
        drivingMode = mode,
        fluids = emptyList()
    )

    private fun testFluid(
        lastReplacedAt: LocalDate = today.minusMonths(1),
        lastReplacedMileageKm: Int = 40_000,
        intervalKm: Int = 10_000,
        intervalMonths: Int = 12
    ): Fluid = Fluid(
        id = "test-fluid",
        type = FluidType.ENGINE_OIL,
        brand = "Test",
        spec = "Test",
        intervalKm = intervalKm,
        intervalMonths = intervalMonths,
        lastReplacedAt = lastReplacedAt,
        lastReplacedMileageKm = lastReplacedMileageKm,
        lastCostRub = 0
    )
}
