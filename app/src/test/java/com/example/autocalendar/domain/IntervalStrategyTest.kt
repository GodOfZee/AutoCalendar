package com.example.autocalendar.domain

import com.example.autocalendar.domain.strategy.IntervalStrategies
import com.example.autocalendar.model.DrivingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class IntervalStrategyTest {

    @Test
    fun cityStrategyShortensInterval() {
        assertEquals(8_695, IntervalStrategies.forMode(DrivingMode.CITY).effectiveIntervalKm(10_000))
    }

    @Test
    fun highwayStrategyExtendsInterval() {
        assertEquals(11_111, IntervalStrategies.forMode(DrivingMode.HIGHWAY).effectiveIntervalKm(10_000))
    }

    @Test
    fun mixedStrategyKeepsBaseInterval() {
        assertEquals(10_000, IntervalStrategies.forMode(DrivingMode.MIXED).effectiveIntervalKm(10_000))
    }

    @Test
    fun nonPositiveBaseIntervalIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            IntervalStrategies.forMode(DrivingMode.CITY).effectiveIntervalKm(0)
        }
    }
}
