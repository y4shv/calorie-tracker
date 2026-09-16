package com.personal.calorietracker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WeightStatsTest {

    private val day0 = LocalDate.of(2026, 3, 1)

    private fun weighIns(vararg kg: Double): List<WeighIn> =
        kg.mapIndexed { index, value -> WeighIn(day0.plusDays(index.toLong()), value) }

    @Test
    fun `moving average of a single weigh-in is that weigh-in`() {
        val trend = WeightStats.movingAverage(weighIns(80.0))

        assertEquals(1, trend.size)
        assertEquals(80.0, trend.first().kg, EPSILON)
    }

    @Test
    fun `moving average smooths day to day noise`() {
        // Alternating 80/82 should settle near 81 once the window fills.
        val trend = WeightStats.movingAverage(weighIns(80.0, 82.0, 80.0, 82.0))

        assertEquals(81.0, trend.last().kg, EPSILON)
    }

    @Test
    fun `moving average only looks back, never forward`() {
        val trend = WeightStats.movingAverage(weighIns(80.0, 90.0))

        // The first point cannot see the later spike.
        assertEquals(80.0, trend.first().kg, EPSILON)
        assertEquals(85.0, trend.last().kg, EPSILON)
    }

    @Test
    fun `entries outside the window drop out of the average`() {
        // 8 days: the first day is outside the 7-day window of the last day.
        val trend = WeightStats.movingAverage(weighIns(100.0, 80.0, 80.0, 80.0, 80.0, 80.0, 80.0, 80.0))

        assertEquals(80.0, trend.last().kg, EPSILON)
    }

    @Test
    fun `trend change reports loss as a negative number`() {
        val change = WeightStats.trendChangeKg(weighIns(82.0, 81.0, 80.0))

        assertTrue(change!! < 0)
    }

    @Test
    fun `trend change needs at least two weigh-ins`() {
        assertNull(WeightStats.trendChangeKg(weighIns(80.0)))
        assertNull(WeightStats.trendChangeKg(emptyList()))
    }

    @Test
    fun `unsorted weigh-ins are still handled in date order`() {
        val shuffled = listOf(
            WeighIn(day0.plusDays(2), 78.0),
            WeighIn(day0, 80.0),
            WeighIn(day0.plusDays(1), 79.0),
        )

        val trend = WeightStats.movingAverage(shuffled)

        assertEquals(day0, trend.first().date)
        assertEquals(80.0, trend.first().kg, EPSILON)
    }

    @Test
    fun `protein streak counts consecutive days that hit the target`() {
        val today = day0.plusDays(3)
        val proteinByDay = mapOf(
            day0 to 150,
            day0.plusDays(1) to 150,
            day0.plusDays(2) to 150,
            today to 150,
        )

        assertEquals(4, WeightStats.proteinStreak(proteinByDay, target = 120, today = today))
    }

    @Test
    fun `a day below target ends the streak`() {
        val today = day0.plusDays(3)
        val proteinByDay = mapOf(
            day0 to 150,
            day0.plusDays(1) to 50,
            day0.plusDays(2) to 150,
            today to 150,
        )

        assertEquals(2, WeightStats.proteinStreak(proteinByDay, target = 120, today = today))
    }

    @Test
    fun `a missing day ends the streak`() {
        val today = day0.plusDays(2)
        val proteinByDay = mapOf(day0 to 150, today to 150)

        assertEquals(1, WeightStats.proteinStreak(proteinByDay, target = 120, today = today))
    }

    @Test
    fun `streak is zero when today is already short`() {
        val today = day0.plusDays(1)
        val proteinByDay = mapOf(day0 to 150, today to 10)

        assertEquals(0, WeightStats.proteinStreak(proteinByDay, target = 120, today = today))
    }

    private companion object {
        const val EPSILON = 0.0001
    }
}
