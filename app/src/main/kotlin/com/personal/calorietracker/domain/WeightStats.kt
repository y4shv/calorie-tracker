package com.personal.calorietracker.domain

import java.time.LocalDate

data class WeighIn(val date: LocalDate, val kg: Double)

data class TrendPoint(val date: LocalDate, val kg: Double)

object WeightStats {

    /**
     * Trailing moving average over [window] days. Each weigh-in averages itself with every other
     * weigh-in inside the preceding window, which smooths out day-to-day water weight.
     */
    fun movingAverage(weighIns: List<WeighIn>, window: Int = 7): List<TrendPoint> {
        if (weighIns.isEmpty()) return emptyList()
        val sorted = weighIns.sortedBy { it.date }

        return sorted.map { point ->
            val windowStart = point.date.minusDays((window - 1).toLong())
            val inWindow = sorted.filter { it.date >= windowStart && it.date <= point.date }
            TrendPoint(point.date, inWindow.sumOf { it.kg } / inWindow.size)
        }
    }

    /** Change in the moving average between its first and last point, in kg. */
    fun trendChangeKg(weighIns: List<WeighIn>, window: Int = 7): Double? {
        val trend = movingAverage(weighIns, window)
        if (trend.size < 2) return null
        return trend.last().kg - trend.first().kg
    }

    /**
     * Days in a row, counting back from the most recent day, that hit the protein target.
     * A day with no logged protein breaks the streak.
     */
    fun proteinStreak(proteinByDay: Map<LocalDate, Int>, target: Int, today: LocalDate = LocalDate.now()): Int {
        if (target <= 0) return 0
        var streak = 0
        var day = today
        while (true) {
            val protein = proteinByDay[day] ?: break
            if (protein < target) break
            streak++
            day = day.minusDays(1)
        }
        return streak
    }
}
