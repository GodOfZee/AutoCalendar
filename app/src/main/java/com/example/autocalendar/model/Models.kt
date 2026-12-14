package com.example.autocalendar.model

import com.example.autocalendar.domain.strategy.IntervalStrategies
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Типы жидкостей, которые ведёт приложение. */
enum class FluidType(val displayName: String) {
    ENGINE_OIL("Моторное масло"),
    COOLANT("Антифриз"),
    BRAKE_FLUID("Тормозная жидкость"),
    TRANSMISSION_FLUID("Трансмиссионная жидкость"),
    POWER_STEERING("Жидкость ГУР"),
    WASHER_FLUID("Омывающая жидкость")
}

/**
 * Профиль эксплуатации. Коэффициент износа влияет на расчётный интервал:
 * чем выше коэффициент, тем быстрее расходуется ресурс жидкости.
 */
enum class DrivingMode(
    val displayName: String,
    val wearCoefficient: Double,
    val description: String
) {
    CITY("Город", 1.15, "Пробки и частые остановки ускоряют износ"),
    HIGHWAY("Трасса", 0.90, "Равномерная нагрузка продлевает ресурс"),
    MIXED("Смешанный", 1.00, "Базовый коэффициент без поправки")
}

/** Степень срочности обслуживания. */
enum class Urgency(val label: String) {
    OVERDUE("Просрочено"),
    SOON("Скоро"),
    OK("В норме")
}

/** Одна запись о фактической замене жидкости. */
data class Replacement(
    val id: String,
    val date: LocalDate,
    val mileageKm: Int,
    val costRub: Int,
    val brand: String,
    val spec: String = "",
    val note: String = ""
)

/**
 * Плановое обслуживание конкретной жидкости конкретного автомобиля.
 * История замен хранится внутри жидкости, чтобы карточка и отчёт
 * формировались без дополнительных запросов.
 */
data class Fluid(
    val id: String,
    val type: FluidType,
    val brand: String,
    val spec: String,
    val intervalKm: Int,
    val intervalMonths: Int,
    val lastReplacedAt: LocalDate,
    val lastReplacedMileageKm: Int,
    val lastCostRub: Int,
    val notifyEnabled: Boolean = true,
    val history: List<Replacement> = emptyList()
) {
    fun nextDate(): LocalDate = lastReplacedAt.plusMonths(intervalMonths.toLong())

    /**
     * Интервал с поправкой на стиль езды (FR-02). Конкретная стратегия
     * выбирается по режиму (паттерн Strategy, см. domain/strategy).
     */
    fun effectiveIntervalKm(mode: DrivingMode): Int =
        IntervalStrategies.forMode(mode).effectiveIntervalKm(intervalKm)

    fun remainingKm(car: Car): Int =
        lastReplacedMileageKm + effectiveIntervalKm(car.drivingMode) - car.mileageKm

    fun remainingDays(today: LocalDate): Long =
        ChronoUnit.DAYS.between(today, nextDate())

    fun status(car: Car, today: LocalDate): Urgency {
        val km = remainingKm(car)
        val days = remainingDays(today)
        return when {
            km <= 0 || days <= 0 -> Urgency.OVERDUE
            km <= 1_000 || days <= 30 -> Urgency.SOON
            else -> Urgency.OK
        }
    }

    /** Доля израсходованного ресурса от 0 до 1 — для индикатора на карточке. */
    fun progress(car: Car, today: LocalDate): Float {
        val effectiveInterval = effectiveIntervalKm(car.drivingMode)
        val kmProgress = 1f - remainingKm(car).toFloat() / effectiveInterval
        val totalDays = ChronoUnit.DAYS
            .between(lastReplacedAt, nextDate())
            .coerceAtLeast(1)
        val daysProgress = 1f - remainingDays(today).toFloat() / totalDays
        return maxOf(kmProgress, daysProgress).coerceIn(0f, 1f)
    }
}

/** Автомобиль пользователя вместе с набором обслуживаемых жидкостей. */
data class Car(
    val id: String,
    val brand: String,
    val model: String,
    val year: Int,
    val vin: String,
    val mileageKm: Int,
    val drivingMode: DrivingMode,
    val fluids: List<Fluid>,
    val accentColor: Long = 0xFF176B4D
) {
    val displayName: String get() = "$brand $model"
    val fullName: String get() = "$brand $model, $year"

    fun fluidById(id: String): Fluid? = fluids.firstOrNull { it.id == id }

    fun allReplacements(): List<Pair<Fluid, Replacement>> =
        fluids.flatMap { fluid -> fluid.history.map { fluid to it } }

    fun overdueCount(today: LocalDate): Int =
        fluids.count { it.status(this, today) == Urgency.OVERDUE }

    fun attentionCount(today: LocalDate): Int =
        fluids.count { it.status(this, today) != Urgency.OK }
}

/** Пара «жидкость — запись» для отчётов и списков. */
data class ExpenseEntry(
    val car: Car,
    val fluid: Fluid,
    val replacement: Replacement
)

/** Ближайшая к обслуживанию позиция в календаре. */
data class UpcomingItem(
    val car: Car,
    val fluid: Fluid,
    val date: LocalDate,
    val remainingKm: Int,
    val remainingDays: Long,
    val urgency: Urgency
)

private val RU_LOCALE: Locale = Locale.forLanguageTag("ru")

val RU_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", RU_LOCALE)

fun LocalDate.formatRu(): String = format(RU_DATE_FORMAT)

fun Int.formatNumber(): String {
    val formatted = NumberFormat.getIntegerInstance(RU_LOCALE).format(this)
    return formatted.replace('\u00A0', ' ').replace('\u202F', ' ')
}

fun Int.formatRubles(): String = "${formatNumber()} ₽"

fun Int.formatKm(): String = "${formatNumber()} км"

fun Long.formatDays(): String = when {
    this == 0L -> "истекает сегодня"
    this > 0L -> "$this дн."
    else -> "просрочено на ${-this} дн."
}

fun Int.remainingKmText(): String = when {
    this >= 0 -> "${formatNumber()} км"
    else -> "просрочено на ${(-this).formatNumber()} км"
}
