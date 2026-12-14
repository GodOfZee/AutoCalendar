package com.example.autocalendar.domain

import com.example.autocalendar.domain.factory.StandardFluidSetFactory
import com.example.autocalendar.domain.usecase.AddCarInput
import com.example.autocalendar.domain.usecase.AddCarResult
import com.example.autocalendar.domain.usecase.AddCarUseCase
import com.example.autocalendar.domain.validation.CarValidationError
import com.example.autocalendar.model.DrivingMode
import com.example.autocalendar.model.FluidType
import com.example.autocalendar.testsupport.InMemoryCarRepository
import com.example.autocalendar.testsupport.TestFixtures
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AddCarUseCaseTest {

    private fun useCase(repository: InMemoryCarRepository) = AddCarUseCase(
        repository = repository,
        fluidSetFactory = StandardFluidSetFactory(),
        today = { TestFixtures.today },
        idGenerator = { "car-test" }
    )

    private fun input(
        brand: String = "Toyota",
        model: String = "Camry",
        yearText: String = "2020",
        mileageText: String = "30000",
        vin: String = "jtnbe46kxk3124587"
    ) = AddCarInput(
        brand = brand,
        model = model,
        yearText = yearText,
        mileageText = mileageText,
        vin = vin,
        drivingMode = DrivingMode.CITY
    )

    @Test
    fun validCarCreatesProfileAndStandardFluidSet() = runTest {
        val repository = InMemoryCarRepository(emptyList())

        val result = useCase(repository)(input())

        assertTrue(result is AddCarResult.Success)
        val car = (result as AddCarResult.Success).car
        assertEquals("car-test", car.id)
        assertEquals("JTNBE46KXK3124587", car.vin)
        assertEquals(30_000, car.mileageKm)
        assertEquals(DrivingMode.CITY, car.drivingMode)
        assertEquals(4, car.fluids.size)
        assertEquals(
            setOf(
                FluidType.ENGINE_OIL,
                FluidType.BRAKE_FLUID,
                FluidType.COOLANT,
                FluidType.TRANSMISSION_FLUID
            ),
            car.fluids.map { it.type }.toSet()
        )
        assertEquals(car.id, repository.getCars().single().id)
    }

    @Test
    fun blankBrandIsRejected() = runTest {
        val repository = InMemoryCarRepository(emptyList())
        val result = useCase(repository)(input(brand = " "))

        assertEquals(AddCarResult.Invalid(CarValidationError.BLANK_BRAND), result)
    }

    @Test
    fun blankModelIsRejected() = runTest {
        val repository = InMemoryCarRepository(emptyList())
        val result = useCase(repository)(input(model = " "))

        assertEquals(AddCarResult.Invalid(CarValidationError.BLANK_MODEL), result)
    }

    @Test
    fun yearBefore1950IsRejected() = runTest {
        val repository = InMemoryCarRepository(emptyList())
        val result = useCase(repository)(input(yearText = "1949"))

        assertEquals(AddCarResult.Invalid(CarValidationError.INVALID_YEAR), result)
    }

    @Test
    fun yearAfterNextYearIsRejected() = runTest {
        val repository = InMemoryCarRepository(emptyList())
        val result = useCase(repository)(input(yearText = "2028"))

        assertEquals(AddCarResult.Invalid(CarValidationError.INVALID_YEAR), result)
    }

    @Test
    fun invalidVinIsRejected() = runTest {
        val repository = InMemoryCarRepository(emptyList())
        val result = useCase(repository)(input(vin = "ABC123"))

        assertEquals(AddCarResult.Invalid(CarValidationError.INVALID_VIN), result)
    }

    @Test
    fun emptyVinIsAllowed() = runTest {
        val repository = InMemoryCarRepository(emptyList())
        val result = useCase(repository)(input(vin = ""))

        assertTrue(result is AddCarResult.Success)
        assertEquals("", (result as AddCarResult.Success).car.vin)
    }

    @Test
    fun negativeMileageIsRejected() = runTest {
        val repository = InMemoryCarRepository(emptyList())
        val result = useCase(repository)(input(mileageText = "-1"))

        assertEquals(AddCarResult.Invalid(CarValidationError.INVALID_MILEAGE), result)
    }
}
