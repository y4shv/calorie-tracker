package com.personal.calorietracker.ai.dto

import kotlinx.serialization.Serializable

@Serializable
data class WeeklyReviewDto(
    val summary: String = "",
    val wins: List<String> = emptyList(),
    val issues: List<String> = emptyList(),
    val suggestions: List<SuggestionDto> = emptyList(),
    val adjustTargets: AdjustTargetsDto? = null,
)

@Serializable
data class SuggestionDto(
    val title: String = "",
    val detail: String = "",
)

@Serializable
data class AdjustTargetsDto(
    val calorieTarget: Int = 0,
    val proteinTarget: Int = 0,
    val reason: String = "",
)

/** The compact daily rollup sent to Gemini. Field names stay short to keep the payload small. */
@Serializable
data class DailySummaryDto(
    val date: String,
    val kcal: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val fiberG: Int,
    val steps: Long,
    val activeKcal: Int,
    val weightKg: Double? = null,
)

@Serializable
data class WeeklyReviewInputDto(
    val days: List<DailySummaryDto>,
    val calorieTarget: Int,
    val proteinTarget: Int,
    val goal: String,
    val weeklyRateKg: Double,
    val currentWeightKg: Double,
    val targetWeightKg: Double,
    val movingAverageChangeKg: Double?,
    val topFoods: List<String>,
)
