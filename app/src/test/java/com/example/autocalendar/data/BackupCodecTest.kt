package com.example.autocalendar.data

import com.example.autocalendar.data.local.JsonBackupCodec
import com.example.autocalendar.domain.export.BackupFormatException
import com.example.autocalendar.domain.repository.AppSettings
import com.example.autocalendar.testsupport.TestFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupCodecTest {

    private val codec = JsonBackupCodec()

    @Test
    fun backupRoundTripPreservesCarFluidAndHistory() {
        val car = TestFixtures.car(
            fluids = listOf(
                TestFixtures.fluid(
                    notifyEnabled = false,
                    history = listOf(TestFixtures.replacement(note = "Сервис на Ленина, 1"))
                )
            )
        )

        val decoded = codec.decode(codec.encode(listOf(car))).cars

        assertEquals(listOf(car), decoded)
    }

    @Test
    fun backupRoundTripPreservesSettings() {
        val settings = AppSettings(
            selectedCarId = "car-1",
            syncEnabled = true,
            notificationsEnabled = false,
            calendarHorizonDays = 90,
            reminderThresholdKm = 500,
            reminderThresholdDays = 7
        )

        val decoded = codec.decode(codec.encode(listOf(TestFixtures.car()), settings))

        assertEquals(settings, decoded.settings)
    }

    @Test
    fun wrongFormatIsRejected() {
        val text = """{"format":"other","version":1,"cars":[]}"""

        assertThrows(BackupFormatException::class.java) { codec.decode(text) }
    }

    @Test
    fun unsupportedVersionIsRejected() {
        val text = """{"format":"autocalendar-backup","version":99,"cars":[]}"""

        assertThrows(BackupFormatException::class.java) { codec.decode(text) }
    }

    @Test
    fun emptyBackupIsRejected() {
        val text = """{"format":"autocalendar-backup","version":1,"cars":[]}"""

        assertThrows(BackupFormatException::class.java) { codec.decode(text) }
    }

    @Test
    fun brokenJsonIsRejected() {
        assertThrows(BackupFormatException::class.java) { codec.decode("not json") }
    }
}
