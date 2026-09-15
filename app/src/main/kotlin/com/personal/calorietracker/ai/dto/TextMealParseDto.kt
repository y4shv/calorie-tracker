package com.personal.calorietracker.ai.dto

import kotlinx.serialization.Serializable

@Serializable
data class TextMealParseResponseDto(
    val items: List<TextFoodItemDto> = emptyList(),
    val totalKcal: Double = 0.0,
    val confidence: String = "medium",
    val notes: String = "",
)

@Serializable
data class TextFoodItemDto(
    val name: String,
    val grams: Double,
    val kcal: Double,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val assumed: Boolean = false,
    val assumptionNote: String = "",
)
