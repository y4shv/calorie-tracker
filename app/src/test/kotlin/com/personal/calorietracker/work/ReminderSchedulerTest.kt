package com.personal.calorietracker.work

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

class ReminderSchedulerTest {

    private fun firstRunFrom(target: LocalTime, now: LocalDateTime): LocalDateTime =
        now.plus(Duration.ofMillis(ReminderScheduler.delayUntilNext(target, now)))

    @Test
    fun `a time later today schedules for today`() {
        val now = LocalDateTime.of(2026, 3, 4, 8, 0)

        val firstRun = firstRunFrom(LocalTime.of(20, 0), now)

        assertEquals(now.toLocalDate(), firstRun.toLocalDate())
        assertEquals(20, firstRun.hour)
    }

    @Test
    fun `a time already past today rolls to tomorrow`() {
        val now = LocalDateTime.of(2026, 3, 4, 21, 0)

        val firstRun = firstRunFrom(LocalTime.of(20, 0), now)

        assertEquals(now.toLocalDate().plusDays(1), firstRun.toLocalDate())
        assertEquals(20, firstRun.hour)
    }

    @Test
    fun `the exact current time rolls to tomorrow rather than firing now`() {
        val now = LocalDateTime.of(2026, 3, 4, 20, 0)

        val firstRun = firstRunFrom(LocalTime.of(20, 0), now)

        assertEquals(now.toLocalDate().plusDays(1), firstRun.toLocalDate())
    }

    @Test
    fun `minutes are preserved`() {
        val now = LocalDateTime.of(2026, 3, 4, 6, 0)

        val firstRun = firstRunFrom(LocalTime.of(7, 30), now)

        assertEquals(7, firstRun.hour)
        assertEquals(30, firstRun.minute)
    }

    @Test
    fun `the delay never exceeds a day and is never negative`() {
        val now = LocalDateTime.of(2026, 3, 4, 23, 59)

        listOf(LocalTime.of(0, 0), LocalTime.of(12, 0), LocalTime.of(23, 58)).forEach { target ->
            val delay = ReminderScheduler.delayUntilNext(target, now)
            assertTrue(delay >= 0)
            assertTrue(delay <= Duration.ofDays(1).toMillis())
        }
    }
}
