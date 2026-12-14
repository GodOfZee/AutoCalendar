package com.example.autocalendar.domain.usecase

import com.example.autocalendar.domain.export.CsvHistoryFormatter
import com.example.autocalendar.domain.repository.CarRepository
import java.io.OutputStream

/** Сценарий «Экспортировать историю в CSV» (FR-16). */
class ExportCsvUseCase(
    private val repository: CarRepository,
    private val formatter: CsvHistoryFormatter = CsvHistoryFormatter()
) {

    suspend operator fun invoke(output: OutputStream, scopeCarId: String? = null) {
        val cars = repository.getCars().let { all ->
            if (scopeCarId == null) all else all.filter { it.id == scopeCarId }
        }
        val csv = formatter.format(cars)
        output.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(csv)
            writer.flush()
        }
    }
}
