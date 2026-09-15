package com.personal.calorietracker.ai.dto

import kotlinx.serialization.Serializable

@Serializable
data class PhotoMealParseResponseDto(
    val items: List<PhotoFoodItemDto> = emptyList(),
    val clarifyingQuestions: List<ClarifyingQuestionDto> = emptyList(),
    val needMorePhotos: Boolean = false,
    val morePhotosReason: String = "",
    val confidence: String = "medium",
)

@Serializable
data class PhotoFoodItemDto(
    val name: String,
    val estimatedGrams: Double,
    val gramsRangeLow: Double = 0.0,
    val gramsRangeHigh: Double = 0.0,
    val kcal: Double,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
)

@Serializable
data class ClarifyingQuestionDto(
    val id: String,
    val question: String,
    val options: List<String> = emptyList(),
)
