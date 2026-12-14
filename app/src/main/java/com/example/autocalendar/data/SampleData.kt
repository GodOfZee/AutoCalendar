package com.example.autocalendar.data

import com.example.autocalendar.model.Car
import com.example.autocalendar.model.DrivingMode
import com.example.autocalendar.model.ExpenseEntry
import com.example.autocalendar.model.Fluid
import com.example.autocalendar.model.FluidType
import com.example.autocalendar.model.Replacement
import com.example.autocalendar.model.UpcomingItem
import com.example.autocalendar.model.Urgency
import java.time.LocalDate

/**
 * Демонстрационный набор данных. Даты привязаны к «сегодня», поэтому
 * прототип всегда показывает актуальные статусы: просроченные жидкости,
 * ближайшие замены и историю за последние годы.
 */
fun sampleCars(today: LocalDate = LocalDate.now()): List<Car> {
    val camry = Car(
        id = "car-camry",
        brand = "Toyota",
        model = "Camry",
        year = 2019,
        vin = "JTNBE46KXK3124587",
        mileageKm = 84_200,
        drivingMode = DrivingMode.MIXED,
        accentColor = 0xFF176B4D,
        fluids = listOf(
            Fluid(
                id = "fluid-camry-oil",
                type = FluidType.ENGINE_OIL,
                brand = "Mobil 1",
                spec = "5W-30, API SP",
                intervalKm = 10_000,
                intervalMonths = 12,
                lastReplacedAt = today.minusMonths(11).minusDays(20),
                lastReplacedMileageKm = 80_000,
                lastCostRub = 5_200,
                history = listOf(
                    replacement("oil-c-3", today.minusMonths(11).minusDays(20), 80_000, 5_200, "Mobil 1"),
                    replacement("oil-c-2", today.minusMonths(22).minusDays(10), 69_000, 4_800, "Mobil 1"),
                    replacement("oil-c-1", today.minusMonths(34), 58_000, 4_500, "Toyota")
                )
            ),
            Fluid(
                id = "fluid-camry-brake",
                type = FluidType.BRAKE_FLUID,
                brand = "Bosch",
                spec = "DOT 4, ISO 4925",
                intervalKm = 40_000,
                intervalMonths = 24,
                lastReplacedAt = today.minusMonths(26),
                lastReplacedMileageKm = 50_000,
                lastCostRub = 3_800,
                history = listOf(
                    replacement("brake-c-2", today.minusMonths(26), 50_000, 3_800, "Bosch"),
                    replacement("brake-c-1", today.minusMonths(51), 28_000, 3_400, "Bosch")
                )
            ),
            Fluid(
                id = "fluid-camry-coolant",
                type = FluidType.COOLANT,
                brand = "Toyota LLC",
                spec = "SLLC, розовый",
                intervalKm = 60_000,
                intervalMonths = 48,
                lastReplacedAt = today.minusMonths(20),
                lastReplacedMileageKm = 55_000,
                lastCostRub = 4_200,
                history = listOf(
                    replacement("cool-c-1", today.minusMonths(20), 55_000, 4_200, "Toyota LLC")
                )
            ),
            Fluid(
                id = "fluid-camry-transmission",
                type = FluidType.TRANSMISSION_FLUID,
                brand = "Toyota ATF WS",
                spec = "WS, автоматическая КПП",
                intervalKm = 60_000,
                intervalMonths = 60,
                lastReplacedAt = today.minusMonths(40),
                lastReplacedMileageKm = 45_000,
                lastCostRub = 7_500,
                history = listOf(
                    replacement("atf-c-1", today.minusMonths(40), 45_000, 7_500, "Toyota ATF WS")
                )
            ),
            Fluid(
                id = "fluid-camry-washer",
                type = FluidType.WASHER_FLUID,
                brand = "Liqui Moly",
                spec = "−30 °C, готовая",
                intervalKm = 20_000,
                intervalMonths = 12,
                lastReplacedAt = today.minusMonths(2),
                lastReplacedMileageKm = 83_000,
                lastCostRub = 600,
                history = listOf(
                    replacement("wash-c-1", today.minusMonths(2), 83_000, 600, "Liqui Moly")
                )
            )
        )
    )

    val sportage = Car(
        id = "car-sportage",
        brand = "Kia",
        model = "Sportage",
        year = 2021,
        vin = "KNAPM81ABM7456120",
        mileageKm = 45_300,
        drivingMode = DrivingMode.CITY,
        accentColor = 0xFF1B4F8A,
        fluids = listOf(
            Fluid(
                id = "fluid-sportage-oil",
                type = FluidType.ENGINE_OIL,
                brand = "Shell Helix",
                spec = "0W-20, API SP",
                intervalKm = 10_000,
                intervalMonths = 12,
                lastReplacedAt = today.minusMonths(3),
                lastReplacedMileageKm = 40_000,
                lastCostRub = 4_900,
                history = listOf(
                    replacement("oil-s-2", today.minusMonths(3), 40_000, 4_900, "Shell Helix"),
                    replacement("oil-s-1", today.minusMonths(15), 30_000, 4_600, "Shell Helix")
                )
            ),
            Fluid(
                id = "fluid-sportage-brake",
                type = FluidType.BRAKE_FLUID,
                brand = "ATE",
                spec = "DOT 4 SL.6",
                intervalKm = 40_000,
                intervalMonths = 24,
                lastReplacedAt = today.minusMonths(22),
                lastReplacedMileageKm = 28_000,
                lastCostRub = 3_500,
                history = listOf(
                    replacement("brake-s-2", today.minusMonths(22), 28_000, 3_500, "ATE"),
                    replacement("brake-s-1", today.minusMonths(46), 15_000, 3_200, "ATE")
                )
            ),
            Fluid(
                id = "fluid-sportage-coolant",
                type = FluidType.COOLANT,
                brand = "Hyundai LLC",
                spec = "Green, phosphate",
                intervalKm = 60_000,
                intervalMonths = 48,
                lastReplacedAt = today.minusMonths(10),
                lastReplacedMileageKm = 35_000,
                lastCostRub = 3_900,
                history = listOf(
                    replacement("cool-s-1", today.minusMonths(10), 35_000, 3_900, "Hyundai LLC")
                )
            ),
            Fluid(
                id = "fluid-sportage-transmission",
                type = FluidType.TRANSMISSION_FLUID,
                brand = "Hyundai SP-IV",
                spec = "SP-IV, АКПП",
                intervalKm = 60_000,
                intervalMonths = 60,
                lastReplacedAt = today.minusMonths(30),
                lastReplacedMileageKm = 20_000,
                lastCostRub = 6_800,
                history = listOf(
                    replacement("atf-s-1", today.minusMonths(30), 20_000, 6_800, "Hyundai SP-IV")
                )
            )
        )
    )

    val vesta = Car(
        id = "car-vesta",
        brand = "Lada",
        model = "Vesta",
        year = 2017,
        vin = "XTAGFL110HY654321",
        mileageKm = 127_000,
        drivingMode = DrivingMode.HIGHWAY,
        accentColor = 0xFF8A5A00,
        fluids = listOf(
            Fluid(
                id = "fluid-vesta-oil",
                type = FluidType.ENGINE_OIL,
                brand = "Lukoil Genesis",
                spec = "5W-40, API SN",
                intervalKm = 15_000,
                intervalMonths = 12,
                lastReplacedAt = today.minusMonths(4),
                lastReplacedMileageKm = 120_000,
                lastCostRub = 2_800,
                history = listOf(
                    replacement("oil-v-2", today.minusMonths(4), 120_000, 2_800, "Lukoil Genesis"),
                    replacement("oil-v-1", today.minusMonths(16), 108_000, 2_600, "Lukoil Genesis")
                )
            ),
            Fluid(
                id = "fluid-vesta-brake",
                type = FluidType.BRAKE_FLUID,
                brand = "RosDOT",
                spec = "DOT 4",
                intervalKm = 40_000,
                intervalMonths = 24,
                lastReplacedAt = today.minusMonths(8),
                lastReplacedMileageKm = 118_000,
                lastCostRub = 2_400,
                history = listOf(
                    replacement("brake-v-1", today.minusMonths(8), 118_000, 2_400, "RosDOT")
                )
            ),
            Fluid(
                id = "fluid-vesta-coolant",
                type = FluidType.COOLANT,
                brand = "Felix Carbox",
                spec = "G12+, красный",
                intervalKm = 60_000,
                intervalMonths = 48,
                lastReplacedAt = today.minusMonths(18),
                lastReplacedMileageKm = 112_000,
                lastCostRub = 3_100,
                history = listOf(
                    replacement("cool-v-1", today.minusMonths(18), 112_000, 3_100, "Felix Carbox")
                )
            ),
            Fluid(
                id = "fluid-vesta-transmission",
                type = FluidType.TRANSMISSION_FLUID,
                brand = "Lada MTF",
                spec = "75W-90, МКПП",
                intervalKm = 60_000,
                intervalMonths = 60,
                lastReplacedAt = today.minusMonths(28),
                lastReplacedMileageKm = 100_000,
                lastCostRub = 5_400,
                history = listOf(
                    replacement("atf-v-1", today.minusMonths(28), 100_000, 5_400, "Lada MTF")
                )
            )
        )
    )

    return listOf(camry, sportage, vesta)
}

private fun replacement(
    id: String,
    date: LocalDate,
    mileageKm: Int,
    costRub: Int,
    brand: String,
    note: String = ""
): Replacement = Replacement(id, date, mileageKm, costRub, brand, note = note)

/** Набор жидкостей, который создаётся вместе с новым автомобилем. */
fun defaultFluidsForNewCar(
    carId: String,
    mileageKm: Int,
    today: LocalDate = LocalDate.now()
): List<Fluid> = listOf(
    Fluid(
        id = "$carId-oil",
        type = FluidType.ENGINE_OIL,
        brand = "Не указано",
        spec = "Уточните вручную",
        intervalKm = 10_000,
        intervalMonths = 12,
        lastReplacedAt = today,
        lastReplacedMileageKm = mileageKm,
        lastCostRub = 0
    ),
    Fluid(
        id = "$carId-brake",
        type = FluidType.BRAKE_FLUID,
        brand = "Не указано",
        spec = "DOT 4",
        intervalKm = 40_000,
        intervalMonths = 24,
        lastReplacedAt = today,
        lastReplacedMileageKm = mileageKm,
        lastCostRub = 0
    ),
    Fluid(
        id = "$carId-coolant",
        type = FluidType.COOLANT,
        brand = "Не указано",
        spec = "Уточните вручную",
        intervalKm = 60_000,
        intervalMonths = 48,
        lastReplacedAt = today,
        lastReplacedMileageKm = mileageKm,
        lastCostRub = 0
    ),
    Fluid(
        id = "$carId-transmission",
        type = FluidType.TRANSMISSION_FLUID,
        brand = "Не указано",
        spec = "Уточните вручную",
        intervalKm = 60_000,
        intervalMonths = 60,
        lastReplacedAt = today,
        lastReplacedMileageKm = mileageKm,
        lastCostRub = 0
    )
)

/** Все записи о заменах в хронологическом порядке (новые сверху). */
fun List<Car>.expenseEntries(): List<ExpenseEntry> =
    flatMap { car ->
        car.fluids.flatMap { fluid ->
            fluid.history.map { ExpenseEntry(car, fluid, it) }
        }
    }.sortedByDescending { it.replacement.date }

/**
 * Формирует календарь ближайших замен (FR-18). В список попадают
 * просроченные позиции и всё, что наступит в пределах горизонта.
 */
fun List<Car>.upcomingItems(
    today: LocalDate,
    horizonDays: Int
): List<UpcomingItem> {
    val limit = today.plusDays(horizonDays.toLong())
    return flatMap { car ->
        car.fluids.mapNotNull { fluid ->
            val nextDate = fluid.nextDate()
            val remainingKm = fluid.remainingKm(car)
            val urgency = fluid.status(car, today)
            if (nextDate <= limit || remainingKm <= 1_000) {
                UpcomingItem(
                    car = car,
                    fluid = fluid,
                    date = nextDate,
                    remainingKm = remainingKm,
                    remainingDays = fluid.remainingDays(today),
                    urgency = urgency
                )
            } else {
                null
            }
        }
    }.sortedWith(
        compareBy<UpcomingItem> { if (it.urgency == Urgency.OVERDUE) 0 else 1 }
            .thenBy { it.date }
    )
}
