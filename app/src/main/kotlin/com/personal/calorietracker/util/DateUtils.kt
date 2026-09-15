package com.personal.calorietracker.util

import java.time.LocalDate
import java.time.ZoneId

object DateUtils {
    fun startOfDayMillis(date: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    fun endOfDayMillis(date: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Long =
        date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

    fun epochDay(date: LocalDate): Long = date.toEpochDay()
}
