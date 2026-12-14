package com.example.autocalendar.domain.export

import com.example.autocalendar.domain.repository.AppSettings
import com.example.autocalendar.model.Car

/** Содержимое резервной копии: данные и, если есть, настройки приложения. */
data class BackupData(
    val cars: List<Car>,
    val settings: AppSettings? = null
)

/** Контракт сериализации резервной копии (FR-11). */
interface BackupCodec {
    fun encode(cars: List<Car>, settings: AppSettings? = null): String
    fun decode(text: String): BackupData
}

/** Резервная копия повреждена или имеет неизвестную версию схемы. */
class BackupFormatException(message: String, cause: Throwable? = null) : Exception(message, cause)
