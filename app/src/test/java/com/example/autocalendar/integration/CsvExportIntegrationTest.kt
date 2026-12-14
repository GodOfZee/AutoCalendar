package com.example.autocalendar.integration

import com.example.autocalendar.domain.export.CsvHistoryFormatter
import com.example.autocalendar.domain.usecase.AddReplacementInput
import com.example.autocalendar.domain.usecase.AddReplacementUseCase
import com.example.autocalendar.domain.usecase.ExportCsvUseCase
import com.example.autocalendar.testsupport.InMemoryCarRepository
import com.example.autocalendar.testsupport.TestFixtures
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

/**
 * Интеграционный тест FR-16: данные, добавленные через use case, попадают
 * в CSV-экспорт выбранного автомобиля с UTF-8 BOM и разделителем «;».
 */
class CsvExportIntegrationTest {

    @Test
    fun csvExportContainsReplacementOfSelectedCarOnly() = runTest {
        val repository = InMemoryCarRepository(
            listOf(
                TestFixtures.car(id = "car-1"),
                TestFixtures.car(id = "car-2").copy(model = "Corolla")
            )
        )
        AddReplacementUseCase(
            repository = repository,
            today = { TestFixtures.today },
            idGenerator = { "csv-replacement" }
        )(
            AddReplacementInput(
                carId = "car-1",
                fluidId = "fluid-oil",
                dateText = "11.12.2026",
                mileageText = "46000",
                costText = "5200",
                brand = "Shell",
                spec = "5W-40",
                note = "Экспорт"
            )
        )

        val output = ByteArrayOutputStream()
        ExportCsvUseCase(repository, CsvHistoryFormatter())(
            output,
            scopeCarId = "car-1"
        )
        val csv = output.toString(Charsets.UTF_8.name())

        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("Toyota Camry"))
        assertTrue(csv.contains("Моторное масло"))
        assertTrue(csv.contains("5200"))
        assertTrue(csv.contains("Shell"))
        assertFalse(csv.contains("Corolla"))
    }
}
