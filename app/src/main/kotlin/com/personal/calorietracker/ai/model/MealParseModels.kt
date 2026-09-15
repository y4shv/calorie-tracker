package com.personal.calorietracker.ai.model

/** Domain model for one estimated food item, shared by the text and photo parse flows. */
data class FoodItemEstimate(
    val id: String,
    val name: String,
    val grams: Double,
    val kcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val assumed: Boolean = false,
    val assumptionNote: String? = null,
    val gramsRangeLow: Double? = null,
    val gramsRangeHigh: Double? = null,
)

data class ClarifyingQuestion(
    val id: String,
    val question: String,
    val options: List<String>,
)

/** Result of a text or photo meal parse, ready for the review screen. */
data class MealParseResult(
    val items: List<FoodItemEstimate>,
    val confidence: String,
    val notes: String = "",
    val clarifyingQuestions: List<ClarifyingQuestion> = emptyList(),
    val needMorePhotos: Boolean = false,
    val morePhotosReason: String = "",
)
