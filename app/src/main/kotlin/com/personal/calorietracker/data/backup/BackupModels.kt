package com.personal.calorietracker.data.backup

import kotlinx.serialization.Serializable

@Serializable
data class BackupData(
    val version: Int = 1,
    val exportedAt: Long,
    val meals: List<BackupMeal> = emptyList(),
    val weights: List<BackupWeight> = emptyList(),
    val savedFoods: List<BackupSavedFood> = emptyList(),
    val reviews: List<BackupReview> = emptyList(),
    val profile: BackupProfile? = null,
    val targets: BackupTargets? = null,
)

@Serializable
data class BackupMeal(
    val timestamp: Long,
    val mealType: String,
    val source: String,
    val note: String? = null,
    val photoUris: List<String> = emptyList(),
    val items: List<BackupFoodItem> = emptyList(),
)

@Serializable
data class BackupFoodItem(
    val name: String,
    val grams: Double,
    val kcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val isEstimated: Boolean,
)

@Serializable
data class BackupWeight(
    val date: Long,
    val kg: Double,
    val source: String,
)

@Serializable
data class BackupSavedFood(
    val name: String,
    val kcalPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val fatPer100g: Double,
    val fiberPer100g: Double,
    val defaultGrams: Double,
)

@Serializable
data class BackupReview(
    val createdAt: Long,
    val periodStart: Long,
    val periodEnd: Long,
    val json: String,
)

@Serializable
data class BackupProfile(
    val age: Int,
    val sex: String,
    val heightCm: Double,
    val activityLevel: String,
    val goal: String,
    val targetWeightKg: Double,
    val weeklyRateKg: Double,
    val currentWeightKg: Double,
)

@Serializable
data class BackupTargets(
    val calorieTarget: Int,
    val proteinTarget: Int,
    val carbTarget: Int,
    val fatTarget: Int,
    val targetsManuallyOverridden: Boolean,
)

data class ImportResult(
    val meals: Int,
    val weights: Int,
    val savedFoods: Int,
    val reviews: Int,
)
