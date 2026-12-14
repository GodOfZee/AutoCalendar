package com.example.autocalendar.data

import com.example.autocalendar.domain.export.CsvHistoryFormatter
import com.example.autocalendar.testsupport.TestFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvHistoryFormatterTest {

    private val formatter = CsvHistoryFormatter()

    @Test
    fun csvStartsWithUtf8BomAndHeader() {
        val csv = formatter.format(emptyList())

        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("Автомобиль;Марка;Модель;Год;VIN;Жидкость;Дата"))
    }

    @Test
    fun historyRowContainsAllRequiredColumns() {
        val car = TestFixtures.car(
            fluids = listOf(
                TestFixtures.fluid(
                    history = listOf(
                        TestFixtures.replacement(
                            date = TestFixtures.today.withDayOfMonth(1),
                            mileageKm = 40_000,
                            costRub = 5_000,
                            note = "Плановое ТО"
                        )
                    )
                )
            )
        )

        val csv = formatter.format(listOf(car))

        assertTrue(
            csv.contains(
                "Toyota Camry;Toyota;Camry;2020;JTNBE46KXK3124587;Моторное масло;" +
                    "01.12.2026;40000;5000;Mobil 1;5W-30;Плановое ТО"
            )
        )
    }

    @Test
    fun semicolonsAndQuotesAreEscaped() {
        val car = TestFixtures.car(
            fluids = listOf(
                TestFixtures.fluid(
                    history = listOf(
                        TestFixtures.replacement(note = "Замена; \"акция\"")
                    )
                )
            )
        )

        val csv = formatter.format(listOf(car))

        assertTrue(csv.contains("\"Замена; \"\"акция\"\"\""))
    }

    @Test
    fun rowsUseCrLfLineEndings() {
        val car = TestFixtures.car(
            fluids = listOf(
                TestFixtures.fluid(history = listOf(TestFixtures.replacement()))
            )
        )

        val csv = formatter.format(listOf(car))

        assertEquals(1, Regex("\r\n").findAll(csv).count() - 1)
    }
}
