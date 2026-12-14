package com.example.autocalendar.domain.export

import com.example.autocalendar.model.Car
import com.example.autocalendar.model.formatRu

/**
 * Формирование CSV для Excel/LibreOffice (FR-16).
 * Кириллица сохраняется за счёт UTF-8 с BOM; разделитель — точка с запятой,
 * чтобы Excel в русской локали не склеивал колонки.
 */
class CsvHistoryFormatter {

    fun format(cars: List<Car>): String {
        val builder = StringBuilder()
        builder.append('\uFEFF')
        builder.append(HEADER).append(CRLF)

        cars.flatMap { car ->
            car.fluids.flatMap { fluid ->
                fluid.history.map { Triple(car, fluid, it) }
            }
        }
            .sortedByDescending { it.third.date }
            .forEach { (car, fluid, replacement) ->
                val row = listOf(
                    car.displayName,
                    car.brand,
                    car.model,
                    car.year.toString(),
                    car.vin,
                    fluid.type.displayName,
                    replacement.date.formatRu(),
                    replacement.mileageKm.toString(),
                    replacement.costRub.toString(),
                    replacement.brand,
                    replacement.spec,
                    replacement.note
                )
                builder.append(row.joinToString(";") { escape(it) }).append(CRLF)
            }

        return builder.toString()
    }

    private fun escape(value: String): String {
        val normalized = value.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
        return if (normalized.contains(';') || normalized.contains('"')) {
            '"' + normalized.replace("\"", "\"\"") + '"'
        } else {
            normalized
        }
    }

    private companion object {
        const val CRLF = "\r\n"
        const val HEADER =
            "Автомобиль;Марка;Модель;Год;VIN;Жидкость;Дата;Пробег, км;Стоимость, ₽;Бренд;Спецификация;Комментарий"
    }
}
