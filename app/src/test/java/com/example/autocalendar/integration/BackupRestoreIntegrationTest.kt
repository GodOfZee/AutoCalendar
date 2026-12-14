package com.example.autocalendar.integration

import com.example.autocalendar.data.local.JsonBackupCodec
import com.example.autocalendar.domain.repository.AppSettings
import com.example.autocalendar.domain.usecase.ExportBackupUseCase
import com.example.autocalendar.domain.usecase.ImportBackupResult
import com.example.autocalendar.domain.usecase.ImportBackupUseCase
import com.example.autocalendar.testsupport.InMemoryCarRepository
import com.example.autocalendar.testsupport.InMemorySettingsRepository
import com.example.autocalendar.testsupport.TestFixtures
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/**
 * Интеграционный тест FR-11: экспорт в файл и восстановление всех данных.
 */
class BackupRestoreIntegrationTest {

    private val sourceCar = TestFixtures.car(
        fluids = listOf(
            TestFixtures.fluid(
                notifyEnabled = false,
                history = listOf(
                    TestFixtures.replacement(
                        id = "history-1",
                        date = TestFixtures.today.minusMonths(1),
                        note = "Плановое ТО"
                    )
                )
            )
        )
    )

    @Test
    fun exportedBackupRestoresAllCarsAndHistory() = runTest {
        val source = InMemoryCarRepository(listOf(sourceCar))
        val sourceSettings = InMemorySettingsRepository(
            AppSettings(
                selectedCarId = sourceCar.id,
                syncEnabled = true,
                notificationsEnabled = false,
                calendarHorizonDays = 90,
                reminderThresholdKm = 500,
                reminderThresholdDays = 7
            )
        )
        val output = ByteArrayOutputStream()

        ExportBackupUseCase(source, JsonBackupCodec(), sourceSettings)(output)

        val target = InMemoryCarRepository(listOf(TestFixtures.car(id = "other-car")))
        val targetSettings = InMemorySettingsRepository(AppSettings())
        val result = ImportBackupUseCase(target, JsonBackupCodec(), targetSettings)(
            ByteArrayInputStream(output.toByteArray())
        )

        assertTrue(result is ImportBackupResult.Success)
        assertEquals(source.getCars(), target.getCars())
        assertEquals(
            "Плановое ТО",
            target.getCars().single().fluids.single().history.single().note
        )
        assertEquals(sourceSettings.settings.first(), targetSettings.settings.first())
    }

    @Test
    fun invalidBackupDoesNotOverwriteCurrentData() = runTest {
        val target = InMemoryCarRepository(listOf(TestFixtures.car(id = "current-car")))
        val before = target.getCars()

        val result = ImportBackupUseCase(target, JsonBackupCodec())(
            ByteArrayInputStream("not a backup".toByteArray())
        )

        assertTrue(result is ImportBackupResult.Invalid)
        assertEquals(before, target.getCars())
    }
}
