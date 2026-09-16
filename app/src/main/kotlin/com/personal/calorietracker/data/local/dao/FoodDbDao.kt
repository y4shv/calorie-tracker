package com.personal.calorietracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.personal.calorietracker.data.local.entity.FoodDbItem
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDbDao {
    @Insert
    suspend fun insertAll(items: List<FoodDbItem>)

    @Query("SELECT COUNT(*) FROM food_db")
    suspend fun count(): Int

    /** Most-used foods first, so the things you eat every day stay at the top. */
    @Query("SELECT * FROM food_db ORDER BY useCount DESC, lastUsedAt DESC, name ASC LIMIT :limit")
    fun observeFrequent(limit: Int = 20): Flow<List<FoodDbItem>>

    @Query(
        """
        SELECT * FROM food_db
        WHERE name LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%'
        ORDER BY
            CASE WHEN name LIKE :query || '%' THEN 0 ELSE 1 END,
            useCount DESC,
            name ASC
        LIMIT 60
        """,
    )
    fun search(query: String): Flow<List<FoodDbItem>>

    @Query("UPDATE food_db SET useCount = useCount + 1, lastUsedAt = :now WHERE id = :id")
    suspend fun markUsed(id: Long, now: Long = System.currentTimeMillis())
}
