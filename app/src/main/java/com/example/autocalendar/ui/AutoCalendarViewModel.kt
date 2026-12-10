package com.example.autocalendar.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.autocalendar.R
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

    var message by mutableStateOf<UiMessage?>(null)
        private set

    /** Текст ошибки формы; показывается на экране добавления записи. */
    var formError by mutableStateOf<UiMessage?>(null)
        private set

    /** Текст ошибки формы добавления автомобиля. */
    var carFormError by mutableStateOf<UiMessage?>(null)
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
            UiMessage(R.string.msg_sync_enabled)
        } else {
            UiMessage(R.string.msg_sync_disabled)
        }
    }

    fun toggleNotifications(enabled: Boolean) {
        notificationsEnabled = enabled
        message = if (enabled) {
            UiMessage(R.string.msg_notifications_enabled)
        } else {
            UiMessage(R.string.msg_notifications_disabled)
        }
    }

    fun toggleFluidNotification(fluidId: String) {
        updateFluid(fluidId) { it.copy(notifyEnabled = !it.notifyEnabled) }
    }

    fun showMessage(message: UiMessage) {
        this.message = message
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
            formError = UiMessage(R.string.error_fluid_not_found)
            return false
        }

        val date = try {
            LocalDate.parse(dateText.trim(), RU_DATE_FORMAT)
        } catch (_: DateTimeParseException) {
            formError = UiMessage(R.string.error_date_format, listOf(today.formatRu()))
            return false
        }

        if (date.isAfter(today)) {
            formError = UiMessage(R.string.error_date_future)
            return false
        }

        if (date.isBefore(fluid.lastReplacedAt)) {
            formError = UiMessage(
                R.string.error_date_before_previous,
                listOf(fluid.lastReplacedAt.formatRu())
            )
            return false
        }

        val mileage = mileageText.trim().toIntOrNull()
        if (mileage == null || mileage < 0) {
            formError = UiMessage(R.string.error_mileage_invalid)
            return false
        }

        if (mileage < fluid.lastReplacedMileageKm) {
            formError = UiMessage(
                R.string.error_mileage_before_previous,
                listOf(fluid.lastReplacedMileageKm)
            )
            return false
        }

        val cost = costText.trim().toIntOrNull()
        if (cost == null || cost < 0) {
            formError = UiMessage(R.string.error_cost_invalid)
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
        message = UiMessage(R.string.msg_replacement_saved)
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
            carFormError = UiMessage(R.string.error_brand_required)
            return false
        }
        if (model.isBlank()) {
            carFormError = UiMessage(R.string.error_model_required)
            return false
        }

        val year = yearText.trim().toIntOrNull()
        if (year == null || year !in 1950..today.year + 1) {
            carFormError = UiMessage(R.string.error_year_range, listOf(today.year + 1))
            return false
        }

        val mileage = mileageText.trim().toIntOrNull()
        if (mileage == null || mileage < 0) {
            carFormError = UiMessage(R.string.error_mileage_invalid)
            return false
        }

        val normalizedVin = vin.trim().uppercase()
        if (normalizedVin.isNotEmpty() && normalizedVin.length != 17) {
            carFormError = UiMessage(R.string.error_vin_length)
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
        message = UiMessage(R.string.msg_car_added)
        destination = AppDestination.Dashboard
        return true
    }

    fun resetDemoData() {
        cars = sampleCars(today)
        selectedCarId = cars.first().id
        selectedFluidId = null
        destination = AppDestination.Dashboard
        message = UiMessage(R.string.msg_demo_restored)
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
