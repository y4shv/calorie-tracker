package com.personal.calorietracker.data.datastore

enum class Sex { MALE, FEMALE }

enum class ActivityLevel(val multiplier: Double) {
    SEDENTARY(1.2),
    LIGHT(1.375),
    MODERATE(1.55),
    ACTIVE(1.725),
    VERY_ACTIVE(1.9),
}

enum class Goal { LOSE, MAINTAIN, GAIN }

data class UserProfile(
    val age: Int = 30,
    val sex: Sex = Sex.MALE,
    val heightCm: Double = 170.0,
    val activityLevel: ActivityLevel = ActivityLevel.MODERATE,
    val goal: Goal = Goal.MAINTAIN,
    val targetWeightKg: Double = 70.0,
    val weeklyRateKg: Double = 0.0,
    val currentWeightKg: Double = 70.0,
    val isSet: Boolean = false,
)

data class Targets(
    val calorieTarget: Int = 2000,
    val proteinTarget: Int = 100,
    val carbTarget: Int = 225,
    val fatTarget: Int = 65,
    val targetsManuallyOverridden: Boolean = false,
    val guardrailWarning: String? = null,
)

data class AppSettings(
    val geminiModel: String = "gemini-flash-latest",
    val exerciseAddBackPercent: Int = 50,
    val writeNutritionToHealthConnect: Boolean = false,
    val stepGoal: Int = 8000,
)
