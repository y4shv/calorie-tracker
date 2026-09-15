package com.personal.calorietracker.ai

import com.personal.calorietracker.ai.model.FoodItemEstimate

object NutritionCalc {

    /**
     * Rescales an item's nutrition linearly to [newGrams].
     *
     * An item whose current grams is zero has no ratio to scale by, so its macros stay put and
     * only the weight changes.
     */
    fun rescale(item: FoodItemEstimate, newGrams: Double): FoodItemEstimate {
        val safeGrams = newGrams.coerceAtLeast(0.0)
        if (item.grams <= 0.0) return item.copy(grams = safeGrams)
        val ratio = safeGrams / item.grams
        return item.copy(
            grams = safeGrams,
            kcal = item.kcal * ratio,
            proteinG = item.proteinG * ratio,
            carbsG = item.carbsG * ratio,
            fatG = item.fatG * ratio,
            fiberG = item.fiberG * ratio,
        )
    }

    fun totalKcal(items: List<FoodItemEstimate>): Double = items.sumOf { it.kcal }
    fun totalProtein(items: List<FoodItemEstimate>): Double = items.sumOf { it.proteinG }
    fun totalCarbs(items: List<FoodItemEstimate>): Double = items.sumOf { it.carbsG }
    fun totalFat(items: List<FoodItemEstimate>): Double = items.sumOf { it.fatG }
    fun totalFiber(items: List<FoodItemEstimate>): Double = items.sumOf { it.fiberG }

    /** Converts an item to per-100g values, for saving it to the My Foods library. */
    fun per100g(item: FoodItemEstimate): Per100g {
        if (item.grams <= 0.0) return Per100g(0.0, 0.0, 0.0, 0.0, 0.0)
        val factor = 100.0 / item.grams
        return Per100g(
            item.kcal * factor,
            item.proteinG * factor,
            item.carbsG * factor,
            item.fatG * factor,
            item.fiberG * factor,
        )
    }

    data class Per100g(
        val kcal: Double,
        val protein: Double,
        val carbs: Double,
        val fat: Double,
        val fiber: Double,
    )
}
