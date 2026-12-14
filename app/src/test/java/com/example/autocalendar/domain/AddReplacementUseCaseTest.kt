package com.example.autocalendar.domain

import com.example.autocalendar.domain.usecase.AddReplacementInput
import com.example.autocalendar.domain.usecase.AddReplacementResult
import com.example.autocalendar.domain.usecase.AddReplacementUseCase
import com.example.autocalendar.domain.validation.ReplacementValidationError
import com.example.autocalendar.model.Fluid
import com.example.autocalendar.testsupport.InMemoryCarRepository
import com.example.autocalendar.testsupport.TestFixtures
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AddReplacementUseCaseTest {

    private fun input(
        dateText: String = "11.12.2026",
        mileageText: String = "46 000".replace(" ", ""),
        costText: String = "5200",
        fluidId: String = "fluid-oil"
    ) = AddReplacementInput(
        carId = "car-1",
        fluidId = fluidId,
        dateText = dateText,
        mileageText = mileageText,
        costText = costText,
        brand = "Shell",
        spec = "5W-40",
        note = "Плановое ТО"
    )

    private fun useCase(repository: InMemoryCarRepository) = AddReplacementUseCase(
        repository = repository,
        today = { TestFixtures.today },
        idGenerator = { "replacement-test" }
    )

    @Test
    fun validReplacementUpdatesFluidHistoryAndCarMileage() = runTest {
        val repository = InMemoryCarRepository(listOf(TestFixtures.car()))
        val result = useCase(repository)(input())

        assertTrue(result is AddReplacementResult.Success)
        val success = result as AddReplacementResult.Success
        assertEquals("replacement-test", success.replacement.id)
        assertEquals("Shell", success.fluid.brand)
        assertEquals("5W-40", success.fluid.spec)
        assertEquals(TestFixtures.today, success.fluid.lastReplacedAt)
        assertEquals(46_000, success.fluid.lastReplacedMileageKm)
        assertEquals(5_200, success.fluid.lastCostRub)
        assertEquals(1, success.fluid.history.size)
        assertEquals(46_000, success.car.mileageKm)

        val saved = repository.getCars().single()
        assertEquals(46_000, saved.mileageKm)
        assertEquals(1, saved.fluidById("fluid-oil")?.history?.size)
    }

    @Test
    fun replacementKeepsEarlierHistory() = runTest {
        val history = listOf(TestFixtures.replacement(id = "old", date = TestFixtures.today.minusMonths(12)))
        val repository = InMemoryCarRepository(
            listOf(TestFixtures.car(fluids = listOf(TestFixtures.fluid(history = history))))
        )

        val result = useCase(repository)(input()) as AddReplacementResult.Success

        assertEquals(2, result.fluid.history.size)
        assertEquals("replacement-test", result.fluid.history.first().id)
    }

    @Test
    fun invalidDateFormatIsRejected() = runTest {
        val repository = InMemoryCarRepository(listOf(TestFixtures.car()))
        val result = useCase(repository)(input(dateText = "2026-12-11"))

        assertEquals(
            AddReplacementResult.Invalid(ReplacementValidationError.INVALID_DATE_FORMAT),
            result
        )
        assertEquals(0, repository.getCars().single().fluidById("fluid-oil")?.history?.size)
    }

    @Test
    fun futureDateIsRejected() = runTest {
        val repository = InMemoryCarRepository(listOf(TestFixtures.car()))
        val result = useCase(repository)(input(dateText = "12.12.2026"))

        assertEquals(AddReplacementResult.Invalid(ReplacementValidationError.FUTURE_DATE), result)
    }

    @Test
    fun dateBeforePreviousReplacementIsRejected() = runTest {
        val repository = InMemoryCarRepository(listOf(TestFixtures.car()))
        val result = useCase(repository)(input(dateText = "10.11.2026"))

        assertEquals(
            AddReplacementResult.Invalid(ReplacementValidationError.DATE_BEFORE_PREVIOUS),
            result
        )
    }

    @Test
    fun invalidMileageIsRejected() = runTest {
        val repository = InMemoryCarRepository(listOf(TestFixtures.car()))
        val result = useCase(repository)(input(mileageText = "abc"))

        assertEquals(AddReplacementResult.Invalid(ReplacementValidationError.INVALID_MILEAGE), result)
    }

    @Test
    fun mileageBeforePreviousReplacementIsRejected() = runTest {
        val repository = InMemoryCarRepository(listOf(TestFixtures.car()))
        val result = useCase(repository)(input(mileageText = "39 999".replace(" ", "")))

        assertEquals(
            AddReplacementResult.Invalid(ReplacementValidationError.MILEAGE_BEFORE_PREVIOUS),
            result
        )
    }

    @Test
    fun invalidCostIsRejected() = runTest {
        val repository = InMemoryCarRepository(listOf(TestFixtures.car()))
        val result = useCase(repository)(input(costText = "-1"))

        assertEquals(AddReplacementResult.Invalid(ReplacementValidationError.INVALID_COST), result)
    }

    @Test
    fun unknownFluidIsRejected() = runTest {
        val repository = InMemoryCarRepository(listOf(TestFixtures.car()))
        val result = useCase(repository)(input(fluidId = "missing"))

        assertEquals(AddReplacementResult.Invalid(ReplacementValidationError.FLUID_NOT_FOUND), result)
    }

    @Test
    fun costOfZeroIsAllowed() = runTest {
        val repository = InMemoryCarRepository(listOf(TestFixtures.car()))
        val result = useCase(repository)(input(costText = "0"))

        assertTrue(result is AddReplacementResult.Success)
        assertEquals(0, (result as AddReplacementResult.Success).fluid.lastCostRub)
    }
}
