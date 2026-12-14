package com.example.autocalendar.integration

import com.example.autocalendar.data.local.JsonCarSnapshotCodec
import com.example.autocalendar.data.local.PersistentCarRepository
import com.example.autocalendar.domain.usecase.AddReplacementInput
import com.example.autocalendar.domain.usecase.AddReplacementResult
import com.example.autocalendar.domain.usecase.AddReplacementUseCase
import com.example.autocalendar.testsupport.InMemorySnapshotStore
import com.example.autocalendar.testsupport.TestFixtures
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Интеграционный тест: use case + файловый репозиторий + JSON-кодек.
 * Проверяет, что запись о замене переживает пересоздание репозитория.
 */
class ReplacementPersistenceIntegrationTest {

    @Test
    fun replacementSurvivesRepositoryRecreation() = runTest {
        val store = InMemorySnapshotStore()
        val dispatcher = UnconfinedTestDispatcher(testScheduler)

        fun repository() = PersistentCarRepository(
            store = store,
            codec = JsonCarSnapshotCodec(),
            seedCars = { listOf(TestFixtures.car()) },
            ioDispatcher = dispatcher
        )

        val writer = repository()
        val result = AddReplacementUseCase(
            repository = writer,
            today = { TestFixtures.today },
            idGenerator = { "replacement-persisted" }
        )(
            AddReplacementInput(
                carId = "car-1",
                fluidId = "fluid-oil",
                dateText = "11.12.2026",
                mileageText = "46000",
                costText = "5200",
                brand = "Shell",
                spec = "5W-40",
                note = "Плановое ТО"
            )
        )

        assertTrue(result is AddReplacementResult.Success)

        val reader = repository()
        val restored = reader.getCars().single()
        val fluid = restored.fluidById("fluid-oil")!!

        assertEquals(46_000, restored.mileageKm)
        assertEquals(TestFixtures.today, fluid.lastReplacedAt)
        assertEquals(46_000, fluid.lastReplacedMileageKm)
        assertEquals(5_200, fluid.lastCostRub)
        assertEquals("5W-40", fluid.spec)
        assertEquals(1, fluid.history.size)
        assertEquals("replacement-persisted", fluid.history.single().id)
    }
}
