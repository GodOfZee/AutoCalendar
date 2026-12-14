package com.example.autocalendar.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.autocalendar.data.sampleCars
import com.example.autocalendar.di.AppContainer
import com.example.autocalendar.domain.usecase.AddCarInput
import com.example.autocalendar.domain.usecase.AddCarResult
import com.example.autocalendar.domain.usecase.AddReplacementInput
import com.example.autocalendar.domain.usecase.AddReplacementResult
import com.example.autocalendar.domain.usecase.ExpensesReport
import com.example.autocalendar.domain.usecase.ImportBackupResult
import com.example.autocalendar.model.Car
import com.example.autocalendar.model.DrivingMode
import com.example.autocalendar.model.Fluid
import com.example.autocalendar.model.UpcomingItem
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import kotlinx.coroutines.launch

/**
 * Presentation-слой: хранит состояние экранов и вызывает use case-ы.
 *
 * ViewModel не содержит бизнес-правил и не работает с файлами напрямую.
 * Все операции проходят через [AppContainer], поэтому сценарии тестируются
 * отдельно от Compose (см. domain/usecase и тесты).
 */
class AutoCalendarViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val today: LocalDate = LocalDate.now()

    /** Начальное значение совпадает с seed-набором репозитория, затем заменяется потоком. */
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

    var reminderThresholdKm by mutableStateOf(1_000)
        private set

    var reminderThresholdDays by mutableStateOf(30)
        private set

    var message by mutableStateOf<String?>(null)
        private set

    /** Текст ошибки формы; показывается на экране добавления записи. */
    var formError by mutableStateOf<String?>(null)
        private set

    /** Текст ошибки формы добавления автомобиля. */
    var carFormError by mutableStateOf<String?>(null)
        private set

    private var persistedCarId: String? = null
    private var restoredSelection = false

    init {
        viewModelScope.launch {
            container.carRepository.observeCars().collect { loaded ->
                if (loaded.isEmpty()) return@collect
                cars = loaded
                if (cars.none { it.id == selectedCarId }) {
                    selectedCarId = persistedCarId
                        ?.takeIf { id -> cars.any { it.id == id } }
                        ?: cars.first().id
                }
            }
        }
        viewModelScope.launch {
            container.settingsRepository.settings.collect { settings ->
                persistedCarId = settings.selectedCarId
                calendarHorizonDays = settings.calendarHorizonDays
                syncEnabled = settings.syncEnabled
                notificationsEnabled = settings.notificationsEnabled
                reminderThresholdKm = settings.reminderThresholdKm
                reminderThresholdDays = settings.reminderThresholdDays
                if (!restoredSelection) {
                    restoredSelection = true
                    settings.selectedCarId
                        ?.takeIf { id -> cars.any { it.id == id } }
                        ?.let { selectedCarId = it }
                }
            }
        }
    }

    val todayDate: LocalDate get() = today

    val selectedCar: Car
        get() = cars.firstOrNull { it.id == selectedCarId } ?: cars.first()

    val selectedFluid: Fluid?
        get() = selectedCar.fluids.firstOrNull { it.id == selectedFluidId }

    fun selectCar(carId: String) {
        if (cars.any { it.id == carId }) {
            selectedCarId = carId
            selectedFluidId = null
            viewModelScope.launch { container.settingsRepository.setSelectedCarId(carId) }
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
        viewModelScope.launch { container.settingsRepository.setSelectedCarId(carId) }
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
        val normalized = if (days == 90) 90 else 30
        calendarHorizonDays = normalized
        viewModelScope.launch { container.settingsRepository.setCalendarHorizon(normalized) }
    }

    fun toggleSync(enabled: Boolean) {
        syncEnabled = enabled
        message = if (enabled) {
            "Синхронизация включена (демо-режим, данные остаются на устройстве)"
        } else {
            "Синхронизация отключена. Приложение работает офлайн"
        }
        viewModelScope.launch { container.settingsRepository.setSyncEnabled(enabled) }
    }

    fun toggleNotifications(enabled: Boolean) {
        notificationsEnabled = enabled
        message = if (enabled) {
            "Push-уведомления включены"
        } else {
            "Push-уведомления отключены"
        }
        viewModelScope.launch {
            container.settingsRepository.setNotificationsEnabled(enabled)
            refreshReminders()
        }
    }

    /**
     * Настраивает порог напоминаний (FR-05.1). Значение сохраняется в DataStore
     * и сразу применяется к следующей проверке.
     */
    fun setReminderThreshold(km: Int? = null, days: Int? = null) {
        val newKm = (km ?: reminderThresholdKm).coerceAtLeast(0)
        val newDays = (days ?: reminderThresholdDays).coerceAtLeast(0)
        reminderThresholdKm = newKm
        reminderThresholdDays = newDays
        message = "Порог напоминаний: $newKm км или $newDays дн."
        viewModelScope.launch {
            container.settingsRepository.setReminderThresholds(newKm, newDays)
            refreshReminders()
        }
    }

    fun toggleFluidNotification(fluidId: String) {
        viewModelScope.launch {
            val wasEnabled = selectedCar.fluidById(fluidId)?.notifyEnabled == true
            if (container.toggleFluidNotification(selectedCar.id, fluidId)) {
                message = if (wasEnabled) {
                    "Напоминание для жидкости отключено"
                } else {
                    "Напоминание для жидкости включено"
                }
                refreshReminders()
            }
        }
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
     * Добавляет запись о замене через use case (FR-01, FR-06, FR-13).
     * Ошибки валидации возвращаются доменным слоем и показываются в форме.
     */
    fun addReplacement(
        fluidId: String,
        dateText: String,
        mileageText: String,
        costText: String,
        brand: String,
        spec: String,
        note: String
    ) {
        viewModelScope.launch {
            val result = container.addReplacement(
                AddReplacementInput(
                    carId = selectedCar.id,
                    fluidId = fluidId,
                    dateText = dateText,
                    mileageText = mileageText,
                    costText = costText,
                    brand = brand,
                    spec = spec,
                    note = note
                )
            )
            when (result) {
                is AddReplacementResult.Invalid -> formError = result.error.message
                is AddReplacementResult.Success -> {
                    selectedFluidId = fluidId
                    formError = null
                    message = "Замена сохранена. Прогноз ресурса пересчитан."
                    destination = AppDestination.FluidDetail
                    refreshReminders()
                }
            }
        }
    }

    /** Создаёт новый автомобиль через use case (FR-03, FR-04). */
    fun addCar(
        brand: String,
        model: String,
        yearText: String,
        mileageText: String,
        vin: String,
        drivingMode: DrivingMode
    ) {
        viewModelScope.launch {
            val result = container.addCar(
                AddCarInput(
                    brand = brand,
                    model = model,
                    yearText = yearText,
                    mileageText = mileageText,
                    vin = vin,
                    drivingMode = drivingMode
                )
            )
            when (result) {
                is AddCarResult.Invalid -> carFormError = result.error.message
                is AddCarResult.Success -> {
                    selectedCarId = result.car.id
                    selectedFluidId = null
                    carFormError = null
                    message = "Автомобиль добавлен. Интервалы можно уточнить на карточках жидкостей."
                    destination = AppDestination.Dashboard
                    viewModelScope.launch {
                        container.settingsRepository.setSelectedCarId(result.car.id)
                    }
                    refreshReminders()
                }
            }
        }
    }

    fun resetDemoData() {
        viewModelScope.launch {
            val restored = container.resetDemoData()
            selectedCarId = restored.first().id
            selectedFluidId = null
            destination = AppDestination.Dashboard
            message = "Демонстрационные данные восстановлены."
            viewModelScope.launch {
                container.settingsRepository.setSelectedCarId(selectedCarId)
            }
            refreshReminders()
        }
    }

    /** Экспорт резервной копии в поток, открытый через SAF (FR-11). */
    fun exportBackup(output: OutputStream) {
        viewModelScope.launch {
            try {
                output.use { container.exportBackup(it) }
                message = "Резервная копия сохранена."
            } catch (error: Exception) {
                message = "Не удалось создать копию: ${error.message}"
            }
        }
    }

    /** Импорт резервной копии; текущие данные не меняются при ошибке (FR-11). */
    fun importBackup(input: InputStream) {
        viewModelScope.launch {
            val result = try {
                input.use { container.importBackup(it) }
            } catch (error: Exception) {
                ImportBackupResult.Invalid("Не удалось прочитать файл: ${error.message}")
            }
            when (result) {
                is ImportBackupResult.Invalid -> message = result.reason
                is ImportBackupResult.Success -> {
                    selectedCarId = result.settings?.selectedCarId
                        ?.takeIf { id -> result.cars.any { it.id == id } }
                        ?: result.cars.first().id
                    selectedFluidId = null
                    message = "Восстановлено автомобилей: ${result.cars.size}."
                    viewModelScope.launch {
                        container.settingsRepository.setSelectedCarId(selectedCarId)
                    }
                    refreshReminders()
                }
            }
        }
    }

    /** Экспорт истории выбранного автомобиля в CSV (FR-16). */
    fun exportCsv(output: OutputStream) {
        viewModelScope.launch {
            try {
                output.use { container.exportCsv(it, scopeCarId = selectedCar.id) }
                message = "CSV-файл сохранён."
            } catch (error: Exception) {
                message = "Не удалось сохранить CSV: ${error.message}"
            }
        }
    }

    fun dashboardFluids(): List<Fluid> = container.buildDashboard(selectedCar).fluids

    fun attentionCount(): Int = container.buildDashboard(selectedCar).attentionCount

    fun totalAttentionCount(): Int = cars.sumOf { it.attentionCount(today) }

    fun nextUpcoming(): Fluid? = container.buildDashboard(selectedCar).nextFluid

    fun calendarItems(): List<UpcomingItem> =
        container.buildCalendar(cars, calendarHorizonDays)

    fun expensesReport(allCars: Boolean): ExpensesReport =
        container.buildExpenses(cars, scopeCarId = if (allCars) null else selectedCar.id)

    private suspend fun refreshReminders() {
        runCatching { container.syncReminders() }
    }

    companion object {
        /** Фабрика для Compose: передаёт DI-контейнер в ViewModel. */
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    AutoCalendarViewModel(container) as T
            }
    }
}
