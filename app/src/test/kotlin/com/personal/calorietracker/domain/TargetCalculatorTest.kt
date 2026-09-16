package com.personal.calorietracker.domain

import com.personal.calorietracker.data.datastore.ActivityLevel
import com.personal.calorietracker.data.datastore.Goal
import com.personal.calorietracker.data.datastore.Sex
import com.personal.calorietracker.data.datastore.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class TargetCalculatorTest {

    private fun profile(
        age: Int = 30,
        sex: Sex = Sex.MALE,
        heightCm: Double = 175.0,
        weightKg: Double = 80.0,
        activityLevel: ActivityLevel = ActivityLevel.MODERATE,
        goal: Goal = Goal.MAINTAIN,
        weeklyRateKg: Double = 0.0,
    ) = UserProfile(
        age = age,
        sex = sex,
        heightCm = heightCm,
        activityLevel = activityLevel,
        goal = goal,
        targetWeightKg = 70.0,
        weeklyRateKg = weeklyRateKg,
        currentWeightKg = weightKg,
        isSet = true,
    )

    @Test
    fun `male BMR follows Mifflin-St Jeor`() {
        // 10*80 + 6.25*175 - 5*30 + 5 = 800 + 1093.75 - 150 + 5
        assertEquals(1748.75, TargetCalculator.bmr(80.0, 175.0, 30, Sex.MALE), EPSILON)
    }

    @Test
    fun `female BMR subtracts 161 instead of adding 5`() {
        // 10*65 + 6.25*165 - 5*30 - 161 = 650 + 1031.25 - 150 - 161
        assertEquals(1370.25, TargetCalculator.bmr(65.0, 165.0, 30, Sex.FEMALE), EPSILON)
    }

    @Test
    fun `TDEE multiplies BMR by the activity multiplier`() {
        assertEquals(2000.0, TargetCalculator.tdee(1000.0, 2.0), EPSILON)
        assertEquals(1748.75 * 1.55, TargetCalculator.tdee(1748.75, ActivityLevel.MODERATE.multiplier), EPSILON)
    }

    @Test
    fun `maintain target equals TDEE`() {
        val result = TargetCalculator.calculate(profile(goal = Goal.MAINTAIN))

        assertEquals(result.tdee, result.calorieTarget)
        assertTrue(result.warnings.isEmpty())
    }

    @Test
    fun `losing subtracts the weekly rate converted to a daily deficit`() {
        val result = TargetCalculator.calculate(profile(goal = Goal.LOSE, weeklyRateKg = 0.5))

        val expectedDeficit = 0.5 * 7700.0 / 7
        assertEquals((result.tdee - expectedDeficit).roundToInt(), result.calorieTarget)
    }

    @Test
    fun `gaining adds the weekly rate converted to a daily surplus`() {
        val result = TargetCalculator.calculate(profile(goal = Goal.GAIN, weeklyRateKg = 0.25))

        val expectedSurplus = 0.25 * 7700.0 / 7
        assertEquals((result.tdee + expectedSurplus).roundToInt(), result.calorieTarget)
    }

    @Test
    fun `weekly loss is capped at one percent of body weight and warns`() {
        val result = TargetCalculator.calculate(profile(goal = Goal.LOSE, weeklyRateKg = 2.0, weightKg = 80.0))

        assertEquals(0.8, result.appliedWeeklyRateKg, EPSILON)
        assertTrue(result.warnings.any { it.contains("capped") })
    }

    @Test
    fun `a rate under the cap is left alone`() {
        val result = TargetCalculator.calculate(profile(goal = Goal.LOSE, weeklyRateKg = 0.5, weightKg = 80.0))

        assertEquals(0.5, result.appliedWeeklyRateKg, EPSILON)
        assertTrue(result.warnings.none { it.contains("capped") })
    }

    @Test
    fun `the cap only applies to losing, not gaining`() {
        val result = TargetCalculator.calculate(profile(goal = Goal.GAIN, weeklyRateKg = 2.0, weightKg = 80.0))

        assertEquals(2.0, result.appliedWeeklyRateKg, EPSILON)
    }

    @Test
    fun `target never falls below BMR and warns when it is raised`() {
        // A small, sedentary person losing at their cap would otherwise land under BMR.
        val result = TargetCalculator.calculate(
            profile(
                sex = Sex.FEMALE,
                heightCm = 150.0,
                weightKg = 45.0,
                activityLevel = ActivityLevel.SEDENTARY,
                goal = Goal.LOSE,
                weeklyRateKg = 0.45,
            ),
        )

        assertTrue(result.calorieTarget >= result.bmr)
        assertTrue(result.warnings.any { it.contains("floor") })
    }

    @Test
    fun `target never falls below 1200 kcal even when BMR is lower`() {
        val lowBmrProfile = profile(sex = Sex.FEMALE, heightCm = 140.0, weightKg = 35.0, age = 70)
        val floor = TargetCalculator.calorieFloor(lowBmrProfile)

        assertTrue(floor >= TargetCalculator.ABSOLUTE_FLOOR_KCAL)
    }

    @Test
    fun `protein defaults to 1_6 grams per kilogram`() {
        val result = TargetCalculator.calculate(profile(weightKg = 80.0))

        assertEquals((1.6 * 80.0).roundToInt(), result.proteinTarget)
    }

    @Test
    fun `fat covers at least 25 percent of calories`() {
        val result = TargetCalculator.calculate(profile())

        val fatKcal = result.fatTarget * 9.0
        assertTrue(fatKcal >= result.calorieTarget * 0.25 - TOLERANCE_KCAL)
    }

    @Test
    fun `carbs take the calories protein and fat leave behind`() {
        val result = TargetCalculator.calculate(profile())

        val macroKcal = result.proteinTarget * 4.0 + result.carbTarget * 4.0 + result.fatTarget * 9.0
        assertEquals(result.calorieTarget.toDouble(), macroKcal, ROUNDING_SLACK_KCAL)
    }

    @Test
    fun `carbs never go negative when protein and fat already fill the target`() {
        // A heavy person on a hard cut: 1.6 g/kg protein plus 25% fat can exceed the floor target.
        val result = TargetCalculator.calculate(
            profile(weightKg = 200.0, heightCm = 160.0, age = 60, activityLevel = ActivityLevel.SEDENTARY),
        )

        assertTrue(result.carbTarget >= 0)
    }

    private companion object {
        const val EPSILON = 0.0001
        const val TOLERANCE_KCAL = 9.0
        const val ROUNDING_SLACK_KCAL = 12.0
    }
}
