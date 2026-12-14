package com.example.autocalendar.testsupport

import com.example.autocalendar.data.local.CarSnapshotStore
import com.example.autocalendar.domain.reminder.DueReminder
import com.example.autocalendar.domain.repository.AppSettings
import com.example.autocalendar.domain.repository.CarRepository
import com.example.autocalendar.domain.repository.ReminderNotifier
import com.example.autocalendar.domain.repository.SettingsRepository
import com.example.autocalendar.model.Car
import com.example.autocalendar.model.DrivingMode
import com.example.autocalendar.model.Fluid
import com.example.autocalendar.model.FluidType
import com.example.autocalendar.model.Replacement
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

/** Тестовые данные с зафиксированной датой, чтобы тесты не зависели от календаря. */
object TestFixtures {

    val today: LocalDate = LocalDate.of(2026, 12, 11)

    fun fluid(
        id: String = "fluid-oil",
        type: FluidType = FluidType.ENGINE_OIL,
        intervalKm: Int = 10_000,
        intervalMonths: Int = 12,
        lastReplacedAt: LocalDate = today.minusMonths(1),
        lastReplacedMileageKm: Int = 40_000,
        notifyEnabled: Boolean = true,
        history: List<Replacement> = emptyList()
    ): Fluid = Fluid(
        id = id,
        type = type,
        brand = "Mobil 1",
        spec = "5W-30",
        intervalKm = intervalKm,
        intervalMonths = intervalMonths,
        lastReplacedAt = lastReplacedAt,
        lastReplacedMileageKm = lastReplacedMileageKm,
        lastCostRub = 4_500,
        notifyEnabled = notifyEnabled,
        history = history
    )

    fun car(
        id: String = "car-1",
        mileageKm: Int = 45_000,
        drivingMode: DrivingMode = DrivingMode.MIXED,
        fluids: List<Fluid> = listOf(fluid())
    ): Car = Car(
        id = id,
        brand = "Toyota",
        model = "Camry",
        year = 2020,
        vin = "JTNBE46KXK3124587",
        mileageKm = mileageKm,
        drivingMode = drivingMode,
        fluids = fluids
    )

    fun replacement(
        id: String = "replacement-1",
        date: LocalDate = today.minusMonths(1),
        mileageKm: Int = 40_000,
        costRub: Int = 4_500,
        brand: String = "Mobil 1",
        spec: String = "5W-30",
        note: String = ""
    ): Replacement = Replacement(
        id = id,
        date = date,
        mileageKm = mileageKm,
        costRub = costRub,
        brand = brand,
        spec = spec,
        note = note
    )
}

class InMemoryCarRepository(initialCars: List<Car>) : CarRepository {

    private val state = MutableStateFlow(initialCars)

    override fun observeCars(): Flow<List<Car>> = state.asStateFlow()

    override suspend fun getCars(): List<Car> = state.value

    override suspend fun saveCar(car: Car) {
        state.value = if (state.value.any { it.id == car.id }) {
            state.value.map { existing -> if (existing.id == car.id) car else existing }
        } else {
            state.value + car
        }
    }

    override suspend fun saveCars(cars: List<Car>) {
        state.value = cars
    }
}

class InMemorySettingsRepository(
    initial: AppSettings = AppSettings()
) : SettingsRepository {

    private val state = MutableStateFlow(initial)

    override val settings: Flow<AppSettings> = state.asStateFlow()

    override suspend fun setSelectedCarId(carId: String?) {
        state.value = state.value.copy(selectedCarId = carId)
    }

    override suspend fun setSyncEnabled(enabled: Boolean) {
        state.value = state.value.copy(syncEnabled = enabled)
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        state.value = state.value.copy(notificationsEnabled = enabled)
    }

    override suspend fun setCalendarHorizon(days: Int) {
        state.value = state.value.copy(calendarHorizonDays = days)
    }

    override suspend fun setReminderThresholds(km: Int, days: Int) {
        state.value = state.value.copy(reminderThresholdKm = km, reminderThresholdDays = days)
    }
}

class InMemorySnapshotStore(
    initialContent: String? = null
) : CarSnapshotStore {

    var content: String? = initialContent
        private set

    override suspend fun read(): String? = content

    override suspend fun write(json: String) {
        content = json
    }
}

class RecordingReminderNotifier : ReminderNotifier {

    val batches = mutableListOf<List<DueReminder>>()

    val last: List<DueReminder>
        get() = batches.lastOrNull().orEmpty()

    override suspend fun notifyDue(reminders: List<DueReminder>) {
        batches += reminders
    }
}
