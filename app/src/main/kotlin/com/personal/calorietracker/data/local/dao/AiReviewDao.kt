package com.personal.calorietracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.personal.calorietracker.data.local.entity.AiReview
import kotlinx.coroutines.flow.Flow

@Dao
interface AiReviewDao {
    @Insert
    suspend fun insert(review: AiReview): Long

    @Query("SELECT * FROM ai_reviews ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<AiReview>>

    @Query("SELECT * FROM ai_reviews WHERE id = :id")
    suspend fun getById(id: Long): AiReview?
}
