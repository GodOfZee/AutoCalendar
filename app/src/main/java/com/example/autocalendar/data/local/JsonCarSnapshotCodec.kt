package com.example.autocalendar.data.local

import com.example.autocalendar.model.Car
import org.json.JSONArray
import org.json.JSONObject

/** Сериализация локального снимка автомобилей. */
interface CarSnapshotCodec {
    fun encode(cars: List<Car>): String
    fun decode(text: String): List<Car>
}

/** JSON-формат локального хранилища: версия схемы + массив автомобилей. */
class JsonCarSnapshotCodec(
    private val adapter: CarJsonAdapter = CarJsonAdapter()
) : CarSnapshotCodec {

    override fun encode(cars: List<Car>): String = JSONObject().apply {
        put("version", SCHEMA_VERSION)
        put("cars", JSONArray().apply { cars.forEach { put(adapter.toJson(it)) } })
    }.toString()

    override fun decode(text: String): List<Car> {
        val root = JSONObject(text)
        val version = root.optInt("version", -1)
        require(version == SCHEMA_VERSION) { "Неподдерживаемая версия локальных данных: $version" }
        val array = root.optJSONArray("cars") ?: JSONArray()
        return (0 until array.length()).map { adapter.fromJson(array.getJSONObject(it)) }
    }

    private companion object {
        const val SCHEMA_VERSION = 1
    }
}
