package com.example.autocalendar.data.local

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Абстракция над файлом снимка: позволяет подменить файл на память в тестах. */
interface CarSnapshotStore {
    suspend fun read(): String?
    suspend fun write(json: String)
}

/** Файловое хранилище снимка с атомарной заменой файла. */
class FileCarSnapshotStore(
    private val file: File
) : CarSnapshotStore {

    override suspend fun read(): String? = withContext(Dispatchers.IO) {
        if (file.exists()) file.readText(Charsets.UTF_8) else null
    }

    override suspend fun write(json: String): Unit = withContext(Dispatchers.IO) {
        file.parentFile?.mkdirs()
        val tempFile = File(file.parentFile, "${file.name}.tmp")
        tempFile.writeText(json, Charsets.UTF_8)
        if (file.exists() && !file.delete()) {
            file.writeText(json, Charsets.UTF_8)
            tempFile.delete()
        } else if (!tempFile.renameTo(file)) {
            file.writeText(json, Charsets.UTF_8)
            tempFile.delete()
        }
        Unit
    }
}
