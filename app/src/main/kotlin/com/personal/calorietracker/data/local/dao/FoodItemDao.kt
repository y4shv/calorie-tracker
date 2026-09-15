package com.personal.calorietracker.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.personal.calorietracker.data.local.entity.FoodItem

@Dao
interface FoodItemDao {
    @Insert
    suspend fun insertItem(item: FoodItem): Long

    @Insert
    suspend fun insertItems(items: List<FoodItem>): List<Long>

    @Update
    suspend fun updateItem(item: FoodItem)

    @Delete
    suspend fun deleteItem(item: FoodItem)

    @Query("SELECT * FROM food_items WHERE mealEntryId = :mealEntryId")
    suspend fun getItemsForMeal(mealEntryId: Long): List<FoodItem>
}
