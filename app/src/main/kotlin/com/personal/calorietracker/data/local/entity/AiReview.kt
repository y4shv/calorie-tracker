package com.personal.calorietracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ai_reviews")
data class AiReview(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val periodStart: Long,
    val periodEnd: Long,
    /** Raw JSON response from Gemini, per the weekly-review schema in BUILD_SPEC 5.4. */
    val json: String,
)
