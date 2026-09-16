package com.personal.calorietracker.data.repository

import com.personal.calorietracker.data.local.dao.AiReviewDao
import com.personal.calorietracker.data.local.entity.AiReview
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AiReviewRepository @Inject constructor(
    private val aiReviewDao: AiReviewDao,
) {
    fun observeAll(): Flow<List<AiReview>> = aiReviewDao.observeAll()

    suspend fun insert(review: AiReview): Long = aiReviewDao.insert(review)

    suspend fun getById(id: Long): AiReview? = aiReviewDao.getById(id)
}
