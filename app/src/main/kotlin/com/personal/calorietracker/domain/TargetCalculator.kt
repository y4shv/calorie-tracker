package com.personal.calorietracker.domain

import com.personal.calorietracker.data.datastore.Goal
import com.personal.calorietracker.data.datastore.Sex
import com.personal.calorietracker.data.datastore.UserProfile
import kotlin.math.roundToInt

data class TargetCalculation(
    val bmr: Int,
    val tdee: Int,
    val calorieTarget: Int,
    val proteinTarget: Int,
    val carbTarget: Int,
    val fatTarget: Int,
    /** The weekly rate actually used, after the 1%-of-body-weight cap. */
    val appliedWeeklyRateKg: Double,
    val warnings: List<String> = emptyList(),
)

object TargetCalculator {

    const val KCAL_PER_KG = 7700.0
    const val ABSOLUTE_FLOOR_KCAL = 1200
    const val PROTEIN_G_PER_KG = 1.6
    const val MIN_FAT_SHARE_OF_KCAL = 0.25

    /** Mifflin-St Jeor. */
    fun bmr(weightKg: Double, heightCm: Double, age: Int, sex: Sex): Double {
        val base = 10 * weightKg + 6.25 * heightCm - 5 * age
        return if (sex == Sex.MALE) base + 5 else base - 161
    }

    fun tdee(bmr: Double, activityMultiplier: Double): Double = bmr * activityMultiplier

    fun calculate(profile: UserProfile, currentWeightKg: Double = profile.currentWeightKg): TargetCalculation {
        val warnings = mutableListOf<String>()
        val weight = currentWeightKg.coerceAtLeast(1.0)

        val bmr = bmr(weight, profile.heightCm, profile.age, profile.sex)
        val tdee = tdee(bmr, profile.activityLevel.multiplier)

        // Losing faster than 1% of body weight per week is not sustainable.
        val maxWeeklyRate = weight * 0.01
        var appliedRate = profile.weeklyRateKg.coerceAtLeast(0.0)
        if (profile.goal == Goal.LOSE && appliedRate > maxWeeklyRate) {
            warnings += "Weekly loss capped at ${format1dp(maxWeeklyRate)} kg, which is 1% of your body weight."
            appliedRate = maxWeeklyRate
        }

        val dailyAdjustment = appliedRate * KCAL_PER_KG / 7
        val rawTarget = when (profile.goal) {
            Goal.LOSE -> tdee - dailyAdjustment
            Goal.GAIN -> tdee + dailyAdjustment
            Goal.MAINTAIN -> tdee
        }

        val floor = maxOf(bmr, ABSOLUTE_FLOOR_KCAL.toDouble())
        val calorieTarget = if (rawTarget < floor) {
            warnings += "Target raised to ${floor.roundToInt()} kcal, which is your floor of " +
                "BMR or $ABSOLUTE_FLOOR_KCAL kcal, whichever is higher."
            floor
        } else {
            rawTarget
        }

        val proteinG = PROTEIN_G_PER_KG * weight
        val fatG = MIN_FAT_SHARE_OF_KCAL * calorieTarget / 9.0
        val carbsKcal = calorieTarget - (proteinG * 4) - (fatG * 9)
        val carbsG = (carbsKcal / 4.0).coerceAtLeast(0.0)

        if (carbsKcal < 0) {
            warnings += "Protein and fat alone reach your calorie target, so carbs are set to zero."
        }

        return TargetCalculation(
            bmr = bmr.roundToInt(),
            tdee = tdee.roundToInt(),
            calorieTarget = calorieTarget.roundToInt(),
            proteinTarget = proteinG.roundToInt(),
            carbTarget = carbsG.roundToInt(),
            fatTarget = fatG.roundToInt(),
            appliedWeeklyRateKg = appliedRate,
            warnings = warnings,
        )
    }

    /** The lowest calorie target that is acceptable for this profile, used to vet AI suggestions. */
    fun calorieFloor(profile: UserProfile, currentWeightKg: Double = profile.currentWeightKg): Int {
        val weight = currentWeightKg.coerceAtLeast(1.0)
        val bmr = bmr(weight, profile.heightCm, profile.age, profile.sex)
        return maxOf(bmr, ABSOLUTE_FLOOR_KCAL.toDouble()).roundToInt()
    }

    private fun format1dp(value: Double): String = ((value * 10).roundToInt() / 10.0).toString()
}
