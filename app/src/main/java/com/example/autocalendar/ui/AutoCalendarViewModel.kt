package com.example.autocalendar.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.autocalendar.data.defaultFluidsForNewCar
import com.example.autocalendar.data.sampleCars
import com.example.autocalendar.model.Car
import com.example.autocalendar.model.DrivingMode
import com.example.autocalendar.model.Fluid
import com.example.autocalendar.model.Replacement
import com.example.autocalendar.model.RU_DATE_FORMAT
import com.example.autocalendar.model.Urgency
import com.example.autocalendar.model.formatRu
import java.time.LocalDate
import java.time.format.DateTimeParseException
import kotlin.math.max

/**
 * Состояние интерактивного прототипа. В целевой архитектуре (см. ADR-001)
 * ViewModel вызывает use case-ы и репозитории; в прототипе данные хранятся
 * в памяти, чтобы приложение запускалось без БД и сетевых зависимостей.
 */
class AutoCalendarViewModel : ViewModel() {

    private val today: LocalDate = LocalDate.now()

    var cars by mutableStateOf(sampleCars(today))
        private set

    var selectedCarId by mutableStateOf(cars.first().id)
        private set

    var destination by mutableStateOf<AppDestination>(AppDestination.Dashboard)
        private set

    var selectedFluidId by mutableStateOf<String?>(null)
        private set

    var calendarHorizonDays by mutableStateOf(30)
        private set

    var syncEnabled by mutableStateOf(false)
        private set

    var notificationsEnabled by mutableStateOf(true)
        private set

    var message by mutableStateOf<String?>(null)
        private set

    /** Текст ошибки формы; показывается на экране добавления записи. */
    var formError by mutableStateOf<String?>(null)
        private set

    /** Текст ошибки формы добавления автомобиля. */
    var carFormError by mutableStateOf<String?>(null)
        private set

    val todayDate: LocalDate get() = today

    val selectedCar: Car
        get() = cars.firstOrNull { it.id == selectedCarId } ?: cars.first()

    val selectedFluid: Fluid?
        get() = selectedCar.fluids.firstOrNull { it.id == selectedFluidId }

    fun selectCar(carId: String) {
        if (cars.any { it.id == carId }) {
            selectedCarId = carId
            selectedFluidId = null
        }
    }

    fun navigateTo(destination: AppDestination) {
        this.destination = destination
        if (destination != AppDestination.AddReplacement) formError = null
        if (destination != AppDestination.AddCar) carFormError = null
    }

    fun openFluid(fluidId: String) {
        selectedFluidId = fluidId
        destination = AppDestination.FluidDetail
    }

    fun openUpcoming(carId: String, fluidId: String) {
        selectedCarId = carId
        selectedFluidId = fluidId
        destination = AppDestination.FluidDetail
    }

    fun openAddReplacement(fluidId: String? = null) {
        selectedFluidId = fluidId
            ?: selectedFluidId
            ?: selectedCar.fluids.firstOrNull()?.id
        formError = null
        destination = AppDestination.AddReplacement
    }

    fun openAddCar() {
        carFormError = null
        destination = AppDestination.AddCar
    }

    fun openSettings() {
        destination = AppDestination.Settings
    }

    fun back() {
        destination = when (destination) {
            AppDestination.FluidDetail -> AppDestination.Dashboard
            AppDestination.AddReplacement ->
                if (selectedFluid != null) AppDestination.FluidDetail else AppDestination.Dashboard
            AppDestination.AddCar -> AppDestination.Garage
            AppDestination.Settings -> AppDestination.Dashboard
            else -> destination
        }
    }

    fun setCalendarHorizon(days: Int) {
        calendarHorizonDays = if (days == 90) 90 else 30
    }

    fun toggleSync(enabled: Boolean) {
        syncEnabled = enabled
        message = if (enabled) {
            "Синхронизация включена (демо-режим, данные остаются на устройстве)"
        } else {
            "Синхронизация отключена. Приложение работает офлайн"
        }
    }

    fun toggleNotifications(enabled: Boolean) {
        notificationsEnabled = enabled
        message = if (enabled) {
            "Push-уведомления включены"
        } else {
            "Push-уведомления отключены"
        }
    }

    fun toggleFluidNotification(fluidId: String) {
        updateFluid(fluidId) { it.copy(notifyEnabled = !it.notifyEnabled) }
    }

    fun showMessage(text: String) {
        message = text
    }

    fun consumeMessage() {
        message = null
    }

    fun clearFormError() {
        formError = null
    }

    fun clearCarFormError() {
        carFormError = null
    }

    /**
     * Добавляет запись о замене и пересчитывает прогноз (FR-01, FR-06).
     * Возвращает false и заполняет [formError], если данные не прошли валидацию.
     */
    fun addReplacement(
        fluidId: String,
        dateText: String,
        mileageText: String,
        costText: String,
        brand: String,
        note: String
    ): Boolean {
        val car = selectedCar
        val fluid = car.fluidById(fluidId) ?: run {
            formError = "Жидкость не найдена. Выберите жидкость из списка."
            return false
        }

        val date = try {
            LocalDate.parse(dateText.trim(), RU_DATE_FORMAT)
        } catch (_: DateTimeParseException) {
            formError = "Дата должна быть в формате ДД.ММ.ГГГГ, например ${today.formatRu()}."
            return false
        }

        if (date.isAfter(today)) {
            formError = "Дата замены не может быть в будущем."
            return false
        }

        if (date.isBefore(fluid.lastReplacedAt)) {
            formError = "Дата не может быть раньше предыдущей замены " +
                "(${fluid.lastReplacedAt.formatRu()})."
            return false
        }

        val mileage = mileageText.trim().toIntOrNull()
        if (mileage == null || mileage < 0) {
            formError = "Пробег должен быть целым неотрицательным числом."
            return false
        }

        if (mileage < fluid.lastReplacedMileageKm) {
            formError = "Пробег не может быть меньше пробега предыдущей замены " +
                "(${fluid.lastReplacedMileageKm} км)."
            return false
        }

        val cost = costText.trim().toIntOrNull()
        if (cost == null || cost < 0) {
            formError = "Стоимость должна быть целым неотрицательным числом."
            return false
        }

        val record = Replacement(
            id = "replacement-${System.currentTimeMillis()}",
            date = date,
            mileageKm = mileage,
            costRub = cost,
            brand = brand.trim().ifBlank { fluid.brand },
            note = note.trim()
        )

        val updatedFluid = fluid.copy(
            brand = record.brand,
            lastReplacedAt = date,
            lastReplacedMileageKm = mileage,
            lastCostRub = cost,
            history = (fluid.history + record).sortedByDescending { it.date }
        )

        val updatedCar = car.copy(
            mileageKm = max(car.mileageKm, mileage),
            fluids = car.fluids.map { if (it.id == fluidId) updatedFluid else it }
        )

        cars = cars.map { if (it.id == car.id) updatedCar else it }
        selectedFluidId = fluidId
        formError = null
        message = "Замена сохранена. Прогноз ресурса пересчитан."
        destination = AppDestination.FluidDetail
        return true
    }

    /** Создаёт новый автомобиль с базовым набором жидкостей (FR-03, FR-04). */
    fun addCar(
        brand: String,
        model: String,
        yearText: String,
        mileageText: String,
        vin: String,
        drivingMode: DrivingMode
    ): Boolean {
        if (brand.isBlank()) {
            carFormError = "Укажите марку автомобиля."
            return false
        }
        if (model.isBlank()) {
            carFormError = "Укажите модель автомобиля."
            return false
        }

        val year = yearText.trim().toIntOrNull()
        if (year == null || year !in 1950..today.year + 1) {
            carFormError = "Год выпуска должен быть числом от 1950 до ${today.year + 1}."
            return false
        }

        val mileage = mileageText.trim().toIntOrNull()
        if (mileage == null || mileage < 0) {
            carFormError = "Пробег должен быть целым неотрицательным числом."
            return false
        }

        val normalizedVin = vin.trim().uppercase()
        if (normalizedVin.isNotEmpty() && normalizedVin.length != 17) {
            carFormError = "VIN должен содержать 17 символов или быть пустым."
            return false
        }

        val id = "car-${System.currentTimeMillis()}"
        val accents = listOf(0xFF176B4D, 0xFF1B4F8A, 0xFF8A5A00, 0xFF6A3E8A)
        val newCar = Car(
            id = id,
            brand = brand.trim(),
            model = model.trim(),
            year = year,
            vin = normalizedVin,
            mileageKm = mileage,
            drivingMode = drivingMode,
            fluids = defaultFluidsForNewCar(id, mileage, today),
            accentColor = accents[cars.size % accents.size]
        )

        cars = cars + newCar
        selectedCarId = id
        selectedFluidId = null
        carFormError = null
        message = "Автомобиль добавлен. Интервалы можно уточнить на карточках жидкостей."
        destination = AppDestination.Dashboard
        return true
    }

    fun resetDemoData() {
        cars = sampleCars(today)
        selectedCarId = cars.first().id
        selectedFluidId = null
        destination = AppDestination.Dashboard
        message = "Демонстрационные данные восстановлены."
    }

    fun dashboardFluids(): List<Fluid> = selectedCar.fluids.sortedWith(
        compareBy<Fluid> { urgencyRank(it.status(selectedCar, today)) }
            .thenBy { it.remainingDays(today) }
            .thenBy { it.remainingKm(selectedCar) }
    )

    fun attentionCount(): Int = selectedCar.attentionCount(today)

    fun totalAttentionCount(): Int = cars.sumOf { it.attentionCount(today) }

    fun nextUpcoming(): Fluid? = selectedCar.fluids.minByOrNull { it.remainingDays(today) }

    private fun urgencyRank(urgency: Urgency): Int = when (urgency) {
        Urgency.OVERDUE -> 0
        Urgency.SOON -> 1
        Urgency.OK -> 2
    }

    private fun updateFluid(fluidId: String, transform: (Fluid) -> Fluid) {
        val car = selectedCar
        if (car.fluidById(fluidId) == null) return
        val updatedCar = car.copy(
            fluids = car.fluids.map { if (it.id == fluidId) transform(it) else it }
        )
        cars = cars.map { if (it.id == car.id) updatedCar else it }
    }
}
