package com.personal.calorietracker.work

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime

class WeeklyReviewScheduleTest {

    private fun firstRunFrom(now: LocalDateTime): LocalDateTime =
        now.plus(Duration.ofMillis(WeeklyReviewWorker.delayUntilNextSundayEvening(now)))

    @Test
    fun `midweek schedules the coming Sunday at 8pm`() {
        val wednesdayNoon = LocalDateTime.of(2026, 3, 4, 12, 0)

        val firstRun = firstRunFrom(wednesdayNoon)

        assertEquals(DayOfWeek.SUNDAY, firstRun.dayOfWeek)
        assertEquals(20, firstRun.hour)
        assertEquals(0, firstRun.minute)
    }

    @Test
    fun `Sunday morning still schedules the same evening`() {
        val sundayMorning = LocalDateTime.of(2026, 3, 8, 9, 0)

        val firstRun = firstRunFrom(sundayMorning)

        assertEquals(sundayMorning.toLocalDate(), firstRun.toLocalDate())
        assertEquals(20, firstRun.hour)
    }

    @Test
    fun `just after Sunday 8pm rolls to the following week`() {
        val sundayEvening = LocalDateTime.of(2026, 3, 8, 20, 1)

        val firstRun = firstRunFrom(sundayEvening)

        assertEquals(DayOfWeek.SUNDAY, firstRun.dayOfWeek)
        assertEquals(sundayEvening.toLocalDate().plusWeeks(1), firstRun.toLocalDate())
    }

    @Test
    fun `exactly 8pm on Sunday waits a week rather than firing immediately`() {
        val exactly8pm = LocalDateTime.of(2026, 3, 8, 20, 0)

        val firstRun = firstRunFrom(exactly8pm)

        assertEquals(exactly8pm.toLocalDate().plusWeeks(1), firstRun.toLocalDate())
    }

    @Test
    fun `the delay is never negative`() {
        val samples = listOf(
            LocalDateTime.of(2026, 3, 2, 0, 0),
            LocalDateTime.of(2026, 3, 8, 19, 59),
            LocalDateTime.of(2026, 3, 8, 20, 0),
            LocalDateTime.of(2026, 3, 8, 23, 59),
        )

        samples.forEach { now ->
            assertTrue(WeeklyReviewWorker.delayUntilNextSundayEvening(now) >= 0)
        }
    }
}
