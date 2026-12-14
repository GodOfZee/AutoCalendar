package com.example.autocalendar.domain.usecase

import com.example.autocalendar.domain.factory.FluidSetFactory
import com.example.autocalendar.domain.repository.CarRepository
import com.example.autocalendar.domain.validation.CarValidationError
import com.example.autocalendar.model.Car
import com.example.autocalendar.model.DrivingMode
import java.time.LocalDate
import java.util.UUID

data class AddCarInput(
    val brand: String,
    val model: String,
    val yearText: String,
    val mileageText: String,
    val vin: String,
    val drivingMode: DrivingMode
)

sealed interface AddCarResult {
    data class Success(val car: Car) : AddCarResult
    data class Invalid(val error: CarValidationError) : AddCarResult
}

/**
 * Сценарий «Добавить автомобиль» (FR-03, FR-04).
 *
 * Use case проверяет ввод, создаёт профиль и получает базовый набор жидкостей
 * из [FluidSetFactory]. Набор цветов — деталь presentation, поэтому он
 * передаётся снаружи как чистая функция.
 */
class AddCarUseCase(
    private val repository: CarRepository,
    private val fluidSetFactory: FluidSetFactory,
    private val today: () -> LocalDate = LocalDate::now,
    private val idGenerator: () -> String = { "car-${UUID.randomUUID()}" },
    private val accentPalette: List<Long> = DEFAULT_ACCENTS
) {

    suspend operator fun invoke(input: AddCarInput): AddCarResult {
        if (input.brand.isBlank()) return AddCarResult.Invalid(CarValidationError.BLANK_BRAND)
        if (input.model.isBlank()) return AddCarResult.Invalid(CarValidationError.BLANK_MODEL)

        val todayDate = today()
        val year = input.yearText.trim().toIntOrNull()
        if (year == null || year !in MIN_YEAR..todayDate.year + 1) {
            return AddCarResult.Invalid(CarValidationError.INVALID_YEAR)
        }

        val mileage = input.mileageText.trim().toIntOrNull()
        if (mileage == null || mileage < 0) {
            return AddCarResult.Invalid(CarValidationError.INVALID_MILEAGE)
        }

        val normalizedVin = input.vin.trim().uppercase()
        if (normalizedVin.isNotEmpty() && normalizedVin.length != VIN_LENGTH) {
            return AddCarResult.Invalid(CarValidationError.INVALID_VIN)
        }

        val existingCars = repository.getCars()
        val id = idGenerator()
        val car = Car(
            id = id,
            brand = input.brand.trim(),
            model = input.model.trim(),
            year = year,
            vin = normalizedVin,
            mileageKm = mileage,
            drivingMode = input.drivingMode,
            fluids = fluidSetFactory.create(id, mileage, todayDate),
            accentColor = accentPalette[existingCars.size % accentPalette.size]
        )

        repository.saveCar(car)
        return AddCarResult.Success(car)
    }

    private companion object {
        const val MIN_YEAR = 1950
        const val VIN_LENGTH = 17
        val DEFAULT_ACCENTS = listOf(0xFF176B4D, 0xFF1B4F8A, 0xFF8A5A00, 0xFF6A3E8A)
    }
}
