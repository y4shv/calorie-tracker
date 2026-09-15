package com.personal.calorietracker.data.repository

import com.personal.calorietracker.data.local.dao.SavedFoodDao
import com.personal.calorietracker.data.local.entity.SavedFood
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SavedFoodRepository @Inject constructor(
    private val savedFoodDao: SavedFoodDao,
) {
    fun observeAll(): Flow<List<SavedFood>> = savedFoodDao.observeAll()

    fun search(query: String): Flow<List<SavedFood>> = savedFoodDao.search(query)

    suspend fun getAllOnce(): List<SavedFood> = savedFoodDao.getAllOnce()

    suspend fun upsert(food: SavedFood): Long = savedFoodDao.upsert(food)

    suspend fun delete(food: SavedFood) = savedFoodDao.delete(food)
}
