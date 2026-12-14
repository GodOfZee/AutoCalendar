package com.example.autocalendar.data.local

import com.example.autocalendar.domain.repository.CarRepository
import com.example.autocalendar.model.Car
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Файловая реализация [CarRepository] (local-first, FR-09, NFR-04).
 *
 * Снимок целиком читается один раз при первом обращении, все изменения
 * сериализуются мьютексом и сразу пишутся на диск. Наблюдатели получают
 * обновления через [MutableStateFlow] — это реализация паттерна Observer
 * средствами Kotlin Flow.
 */
class PersistentCarRepository(
    private val store: CarSnapshotStore,
    private val codec: CarSnapshotCodec,
    private val seedCars: () -> List<Car>,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : CarRepository {

    private val mutex = Mutex()
    private val state = MutableStateFlow<List<Car>?>(null)

    override fun observeCars(): Flow<List<Car>> = flow {
        ensureLoaded()
        emitAll(state.filterNotNull())
    }

    override suspend fun getCars(): List<Car> {
        ensureLoaded()
        return state.value.orEmpty()
    }

    override suspend fun saveCar(car: Car) {
        ensureLoaded()
        mutex.withLock {
            val current = state.value.orEmpty()
            val updated = if (current.any { it.id == car.id }) {
                current.map { existing -> if (existing.id == car.id) car else existing }
            } else {
                current + car
            }
            persist(updated)
        }
    }

    override suspend fun saveCars(cars: List<Car>) {
        mutex.withLock { persist(cars) }
    }

    private suspend fun ensureLoaded() {
        if (state.value != null) return
        mutex.withLock {
            if (state.value != null) return
            val loaded = withContext(ioDispatcher) {
                runCatching { store.read()?.let(codec::decode) }.getOrNull()
            }
            val initial = loaded?.takeIf { it.isNotEmpty() } ?: seedCars()
            if (loaded.isNullOrEmpty()) {
                withContext(ioDispatcher) { store.write(codec.encode(initial)) }
            }
            state.value = initial
        }
    }

    private suspend fun persist(cars: List<Car>) {
        withContext(ioDispatcher) { store.write(codec.encode(cars)) }
        state.value = cars
    }
}
