package com.personal.calorietracker.data.repository

import com.personal.calorietracker.data.local.dao.WeightDao
import com.personal.calorietracker.data.local.entity.WeightEntry
import com.personal.calorietracker.data.local.entity.WeightSource
import com.personal.calorietracker.util.DateUtils
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WeightRepository @Inject constructor(
    private val weightDao: WeightDao,
) {
    fun observeAll(): Flow<List<WeightEntry>> = weightDao.observeAll()

    fun observeRecent(limit: Int): Flow<List<WeightEntry>> = weightDao.observeRecent(limit)

    suspend fun logWeight(date: LocalDate, kg: Double, source: WeightSource = WeightSource.MANUAL) {
        weightDao.upsert(WeightEntry(date = DateUtils.epochDay(date), kg = kg, source = source))
    }

    suspend fun hasEntryForDate(date: LocalDate): Boolean =
        weightDao.getByDate(DateUtils.epochDay(date)) != null
}
