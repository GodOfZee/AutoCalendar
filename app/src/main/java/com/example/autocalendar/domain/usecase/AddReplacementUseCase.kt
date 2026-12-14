package com.example.autocalendar.domain.usecase

import com.example.autocalendar.domain.repository.CarRepository
import com.example.autocalendar.domain.validation.ReplacementValidationError
import com.example.autocalendar.model.Car
import com.example.autocalendar.model.Fluid
import com.example.autocalendar.model.RU_DATE_FORMAT
import com.example.autocalendar.model.Replacement
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.UUID

/** Необработанные данные формы замены: разбор и проверка — задача use case-а. */
data class AddReplacementInput(
    val carId: String,
    val fluidId: String,
    val dateText: String,
    val mileageText: String,
    val costText: String,
    val brand: String,
    val spec: String = "",
    val note: String = ""
)

sealed interface AddReplacementResult {
    data class Success(
        val car: Car,
        val fluid: Fluid,
        val replacement: Replacement
    ) : AddReplacementResult

    data class Invalid(val error: ReplacementValidationError) : AddReplacementResult
}

/**
 * Сценарий «Добавить запись о замене» (FR-01, FR-06, FR-13).
 *
 * Валидация, создание записи и пересчёт последней замены живут в domain-слое;
 * сохранение делегируется репозиторию. Благодаря этому сценарий тестируется
 * без Android, Compose и файловой системы.
 */
class AddReplacementUseCase(
    private val repository: CarRepository,
    private val today: () -> LocalDate = LocalDate::now,
    private val idGenerator: () -> String = { "replacement-${UUID.randomUUID()}" }
) {

    suspend operator fun invoke(input: AddReplacementInput): AddReplacementResult {
        val cars = repository.getCars()
        val car = cars.firstOrNull { it.id == input.carId }
            ?: return AddReplacementResult.Invalid(ReplacementValidationError.FLUID_NOT_FOUND)
        val fluid = car.fluidById(input.fluidId)
            ?: return AddReplacementResult.Invalid(ReplacementValidationError.FLUID_NOT_FOUND)

        val date = try {
            LocalDate.parse(input.dateText.trim(), RU_DATE_FORMAT)
        } catch (_: DateTimeParseException) {
            return AddReplacementResult.Invalid(ReplacementValidationError.INVALID_DATE_FORMAT)
        }

        val todayDate = today()
        if (date.isAfter(todayDate)) {
            return AddReplacementResult.Invalid(ReplacementValidationError.FUTURE_DATE)
        }
        if (date.isBefore(fluid.lastReplacedAt)) {
            return AddReplacementResult.Invalid(ReplacementValidationError.DATE_BEFORE_PREVIOUS)
        }

        val mileage = input.mileageText.trim().toIntOrNull()
        if (mileage == null || mileage < 0) {
            return AddReplacementResult.Invalid(ReplacementValidationError.INVALID_MILEAGE)
        }
        if (mileage < fluid.lastReplacedMileageKm) {
            return AddReplacementResult.Invalid(ReplacementValidationError.MILEAGE_BEFORE_PREVIOUS)
        }

        val cost = input.costText.trim().toIntOrNull()
        if (cost == null || cost < 0) {
            return AddReplacementResult.Invalid(ReplacementValidationError.INVALID_COST)
        }

        val replacement = Replacement(
            id = idGenerator(),
            date = date,
            mileageKm = mileage,
            costRub = cost,
            brand = input.brand.trim().ifBlank { fluid.brand },
            spec = input.spec.trim().ifBlank { fluid.spec },
            note = input.note.trim()
        )

        val updatedFluid = fluid.copy(
            brand = replacement.brand,
            spec = replacement.spec,
            lastReplacedAt = date,
            lastReplacedMileageKm = mileage,
            lastCostRub = cost,
            history = (fluid.history + replacement).sortedByDescending { it.date }
        )
        val updatedCar = car.copy(
            mileageKm = maxOf(car.mileageKm, mileage),
            fluids = car.fluids.map { if (it.id == fluid.id) updatedFluid else it }
        )

        repository.saveCar(updatedCar)
        return AddReplacementResult.Success(updatedCar, updatedFluid, replacement)
    }
}
