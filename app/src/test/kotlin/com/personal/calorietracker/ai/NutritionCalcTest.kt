package com.personal.calorietracker.ai

import com.personal.calorietracker.ai.model.FoodItemEstimate
import org.junit.Assert.assertEquals
import org.junit.Test

class NutritionCalcTest {

    private fun item(grams: Double, kcal: Double = 200.0) = FoodItemEstimate(
        id = "1",
        name = "Rice",
        grams = grams,
        kcal = kcal,
        proteinG = 4.0,
        carbsG = 44.0,
        fatG = 0.5,
        fiberG = 1.0,
    )

    @Test
    fun `doubling grams doubles every macro`() {
        val rescaled = NutritionCalc.rescale(item(grams = 100.0), newGrams = 200.0)

        assertEquals(200.0, rescaled.grams, EPSILON)
        assertEquals(400.0, rescaled.kcal, EPSILON)
        assertEquals(8.0, rescaled.proteinG, EPSILON)
        assertEquals(88.0, rescaled.carbsG, EPSILON)
        assertEquals(1.0, rescaled.fatG, EPSILON)
        assertEquals(2.0, rescaled.fiberG, EPSILON)
    }

    @Test
    fun `halving grams halves every macro`() {
        val rescaled = NutritionCalc.rescale(item(grams = 100.0), newGrams = 50.0)

        assertEquals(50.0, rescaled.grams, EPSILON)
        assertEquals(100.0, rescaled.kcal, EPSILON)
        assertEquals(2.0, rescaled.proteinG, EPSILON)
        assertEquals(22.0, rescaled.carbsG, EPSILON)
    }

    @Test
    fun `rescaling to the same grams changes nothing`() {
        val original = item(grams = 150.0)
        val rescaled = NutritionCalc.rescale(original, newGrams = 150.0)

        assertEquals(original.kcal, rescaled.kcal, EPSILON)
        assertEquals(original.proteinG, rescaled.proteinG, EPSILON)
    }

    @Test
    fun `rescaling to zero grams zeroes the macros`() {
        val rescaled = NutritionCalc.rescale(item(grams = 100.0), newGrams = 0.0)

        assertEquals(0.0, rescaled.grams, EPSILON)
        assertEquals(0.0, rescaled.kcal, EPSILON)
        assertEquals(0.0, rescaled.proteinG, EPSILON)
    }

    @Test
    fun `negative grams are clamped to zero`() {
        val rescaled = NutritionCalc.rescale(item(grams = 100.0), newGrams = -50.0)

        assertEquals(0.0, rescaled.grams, EPSILON)
        assertEquals(0.0, rescaled.kcal, EPSILON)
    }

    @Test
    fun `an item with zero grams keeps its macros and only takes the new weight`() {
        val zeroGramItem = item(grams = 0.0)

        val rescaled = NutritionCalc.rescale(zeroGramItem, newGrams = 100.0)

        assertEquals(100.0, rescaled.grams, EPSILON)
        assertEquals(zeroGramItem.kcal, rescaled.kcal, EPSILON)
    }

    @Test
    fun `successive rescales compose linearly`() {
        val once = NutritionCalc.rescale(item(grams = 100.0), newGrams = 200.0)
        val twice = NutritionCalc.rescale(once, newGrams = 50.0)

        assertEquals(50.0, twice.grams, EPSILON)
        assertEquals(100.0, twice.kcal, EPSILON)
        assertEquals(2.0, twice.proteinG, EPSILON)
    }

    @Test
    fun `per100g converts a partial portion up to a full 100 grams`() {
        val per100g = NutritionCalc.per100g(item(grams = 50.0, kcal = 100.0))

        assertEquals(200.0, per100g.kcal, EPSILON)
        assertEquals(8.0, per100g.protein, EPSILON)
        assertEquals(88.0, per100g.carbs, EPSILON)
    }

    @Test
    fun `per100g of a zero gram item is all zeroes`() {
        val per100g = NutritionCalc.per100g(item(grams = 0.0))

        assertEquals(0.0, per100g.kcal, EPSILON)
        assertEquals(0.0, per100g.protein, EPSILON)
    }

    @Test
    fun `totals add up across items`() {
        val items = listOf(item(grams = 100.0), item(grams = 100.0, kcal = 300.0))

        assertEquals(500.0, NutritionCalc.totalKcal(items), EPSILON)
        assertEquals(8.0, NutritionCalc.totalProtein(items), EPSILON)
        assertEquals(88.0, NutritionCalc.totalCarbs(items), EPSILON)
        assertEquals(1.0, NutritionCalc.totalFat(items), EPSILON)
        assertEquals(2.0, NutritionCalc.totalFiber(items), EPSILON)
    }

    private companion object {
        const val EPSILON = 0.0001
    }
}
