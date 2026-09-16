package com.personal.calorietracker.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.personal.calorietracker.data.local.entity.MealEntry
import com.personal.calorietracker.data.local.entity.MealWithItems
import kotlinx.coroutines.flow.Flow

@Dao
interface MealDao {
    @Insert
    suspend fun insertMeal(meal: MealEntry): Long

    @Update
    suspend fun updateMeal(meal: MealEntry)

    @Delete
    suspend fun deleteMeal(meal: MealEntry)

    @Transaction
    @Query("SELECT * FROM meal_entries WHERE timestamp >= :startMillis AND timestamp < :endMillis ORDER BY timestamp ASC")
    fun observeMealsForRange(startMillis: Long, endMillis: Long): Flow<List<MealWithItems>>

    @Transaction
    @Query("SELECT * FROM meal_entries WHERE timestamp >= :startMillis AND timestamp < :endMillis ORDER BY timestamp ASC")
    suspend fun getMealsForRange(startMillis: Long, endMillis: Long): List<MealWithItems>

    @Transaction
    @Query("SELECT * FROM meal_entries WHERE id = :id")
    suspend fun getMealWithItems(id: Long): MealWithItems?

    @Transaction
    @Query("SELECT * FROM meal_entries WHERE id = :id")
    fun observeMealWithItems(id: Long): Flow<MealWithItems?>
}
