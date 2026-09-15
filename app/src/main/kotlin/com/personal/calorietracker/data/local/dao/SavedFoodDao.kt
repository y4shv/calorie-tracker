package com.personal.calorietracker.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.personal.calorietracker.data.local.entity.SavedFood
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedFoodDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(food: SavedFood): Long

    @Delete
    suspend fun delete(food: SavedFood)

    @Query("SELECT * FROM saved_foods ORDER BY name ASC")
    fun observeAll(): Flow<List<SavedFood>>

    @Query("SELECT * FROM saved_foods WHERE name LIKE '%' || :query || '%' ORDER BY name ASC")
    fun search(query: String): Flow<List<SavedFood>>

    @Query("SELECT * FROM saved_foods")
    suspend fun getAllOnce(): List<SavedFood>
}
