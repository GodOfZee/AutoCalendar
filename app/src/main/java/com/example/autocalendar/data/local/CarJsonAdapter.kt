package com.example.autocalendar.data.local

import com.example.autocalendar.model.Car
import com.example.autocalendar.model.DrivingMode
import com.example.autocalendar.model.Fluid
import com.example.autocalendar.model.FluidType
import com.example.autocalendar.model.Replacement
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Паттерн Adapter (GoF).
 *
 * Доменные модели не знают про JSON, а слой хранения не знает про бизнес-поля.
 * Адаптер переводит `Car`/`Fluid`/`Replacement` в транспортное представление
 * и обратно. При переходе на Room меняется только этот класс и кодек.
 */
class CarJsonAdapter {

    fun toJson(car: Car): JSONObject = JSONObject().apply {
        put("id", car.id)
        put("brand", car.brand)
        put("model", car.model)
        put("year", car.year)
        put("vin", car.vin)
        put("mileageKm", car.mileageKm)
        put("drivingMode", car.drivingMode.name)
        put("accentColor", car.accentColor)
        put("fluids", JSONArray().apply { car.fluids.forEach { put(fluidToJson(it)) } })
    }

    fun fromJson(json: JSONObject): Car {
        val id = json.requiredString("id")
        val brand = json.requiredString("brand")
        val model = json.requiredString("model")
        val mode = try {
            DrivingMode.valueOf(json.getString("drivingMode"))
        } catch (error: Exception) {
            throw IllegalArgumentException("Неизвестный режим езды у автомобиля $id", error)
        }
        val fluidsJson = json.optJSONArray("fluids") ?: JSONArray()
        return Car(
            id = id,
            brand = brand,
            model = model,
            year = json.getInt("year"),
            vin = json.optString("vin", ""),
            mileageKm = json.getInt("mileageKm"),
            drivingMode = mode,
            accentColor = json.optLong("accentColor", 0xFF176B4D),
            fluids = (0 until fluidsJson.length()).map { fluidFromJson(fluidsJson.getJSONObject(it)) }
        )
    }

    private fun fluidToJson(fluid: Fluid): JSONObject = JSONObject().apply {
        put("id", fluid.id)
        put("type", fluid.type.name)
        put("brand", fluid.brand)
        put("spec", fluid.spec)
        put("intervalKm", fluid.intervalKm)
        put("intervalMonths", fluid.intervalMonths)
        put("lastReplacedAt", fluid.lastReplacedAt.toString())
        put("lastReplacedMileageKm", fluid.lastReplacedMileageKm)
        put("lastCostRub", fluid.lastCostRub)
        put("notifyEnabled", fluid.notifyEnabled)
        put("history", JSONArray().apply { fluid.history.forEach { put(replacementToJson(it)) } })
    }

    private fun fluidFromJson(json: JSONObject): Fluid {
        val type = try {
            FluidType.valueOf(json.getString("type"))
        } catch (error: Exception) {
            throw IllegalArgumentException("Неизвестный тип жидкости", error)
        }
        val historyJson = json.optJSONArray("history") ?: JSONArray()
        return Fluid(
            id = json.requiredString("id"),
            type = type,
            brand = json.optString("brand", ""),
            spec = json.optString("spec", ""),
            intervalKm = json.getInt("intervalKm"),
            intervalMonths = json.getInt("intervalMonths"),
            lastReplacedAt = json.requiredDate("lastReplacedAt"),
            lastReplacedMileageKm = json.getInt("lastReplacedMileageKm"),
            lastCostRub = json.optInt("lastCostRub", 0),
            notifyEnabled = json.optBoolean("notifyEnabled", true),
            history = (0 until historyJson.length())
                .map { replacementFromJson(historyJson.getJSONObject(it)) }
                .sortedByDescending { it.date }
        )
    }

    private fun replacementToJson(replacement: Replacement): JSONObject = JSONObject().apply {
        put("id", replacement.id)
        put("date", replacement.date.toString())
        put("mileageKm", replacement.mileageKm)
        put("costRub", replacement.costRub)
        put("brand", replacement.brand)
        put("spec", replacement.spec)
        put("note", replacement.note)
    }

    private fun replacementFromJson(json: JSONObject): Replacement = Replacement(
        id = json.requiredString("id"),
        date = json.requiredDate("date"),
        mileageKm = json.getInt("mileageKm"),
        costRub = json.getInt("costRub"),
        brand = json.optString("brand", ""),
        spec = json.optString("spec", ""),
        note = json.optString("note", "")
    )

    private fun JSONObject.requiredString(key: String): String {
        val value = optString(key, "")
        require(value.isNotBlank()) { "Отсутствует обязательное поле «$key»" }
        return value
    }

    private fun JSONObject.requiredDate(key: String): LocalDate {
        val value = requiredString(key)
        return try {
            LocalDate.parse(value)
        } catch (error: Exception) {
            throw IllegalArgumentException("Некорректная дата в поле «$key»: $value", error)
        }
    }
}
