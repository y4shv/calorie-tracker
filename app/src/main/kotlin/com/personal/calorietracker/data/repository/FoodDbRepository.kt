package com.personal.calorietracker.data.repository

import android.content.Context
import com.personal.calorietracker.data.local.dao.FoodDbDao
import com.personal.calorietracker.data.local.entity.FoodDbItem
import com.personal.calorietracker.data.local.entity.FoodItem
import com.personal.calorietracker.data.local.entity.MealEntry
import com.personal.calorietracker.data.local.entity.MealSource
import com.personal.calorietracker.data.local.entity.MealType
import com.personal.calorietracker.data.local.entity.Serving
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/** Shape of the bundled foods.json. Keys are short to keep the asset small. */
@Serializable
private data class BundledFood(
    val n: String,
    val c: String,
    val k: Double,
    val p: Double,
    val cb: Double,
    val f: Double,
    val fb: Double,
    val s: List<List<kotlinx.serialization.json.JsonPrimitive>> = emptyList(),
)

@Singleton
class FoodDbRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val foodDbDao: FoodDbDao,
    private val mealRepository: MealRepository,
    private val json: Json,
) {
    fun search(query: String): Flow<List<FoodDbItem>> = foodDbDao.search(query)

    fun observeFrequent(limit: Int = 20): Flow<List<FoodDbItem>> = foodDbDao.observeFrequent(limit)

    /** Loads the bundled foods the first time the app runs. Does nothing afterwards. */
    suspend fun seedIfEmpty() = withContext(Dispatchers.IO) {
        if (foodDbDao.count() > 0) return@withContext

        val raw = context.assets.open("foods.json").bufferedReader().use { it.readText() }
        val bundled = json.decodeFromString<List<BundledFood>>(raw)

        foodDbDao.insertAll(
            bundled.map { food ->
                FoodDbItem(
                    name = food.n,
                    category = food.c,
                    kcalPer100g = food.k,
                    proteinPer100g = food.p,
                    carbsPer100g = food.cb,
                    fatPer100g = food.f,
                    fiberPer100g = food.fb,
                    servings = food.s.mapNotNull { serving ->
                        val label = serving.getOrNull(0)?.content ?: return@mapNotNull null
                        val grams = serving.getOrNull(1)?.content?.toDoubleOrNull() ?: return@mapNotNull null
                        Serving(label, grams)
                    },
                )
            },
        )
    }

    /** Logs a food at the chosen weight, scaling its per-100g values. */
    suspend fun logFood(food: FoodDbItem, grams: Double, mealType: MealType): Long {
        val factor = grams / 100.0
        val mealId = mealRepository.saveMeal(
            MealEntry(
                timestamp = System.currentTimeMillis(),
                mealType = mealType,
                source = MealSource.MANUAL,
            ),
            listOf(
                FoodItem(
                    mealEntryId = 0,
                    name = food.name,
                    grams = grams,
                    kcal = food.kcalPer100g * factor,
                    proteinG = food.proteinPer100g * factor,
                    carbsG = food.carbsPer100g * factor,
                    fatG = food.fatPer100g * factor,
                    fiberG = food.fiberPer100g * factor,
                    isEstimated = false,
                ),
            ),
        )
        foodDbDao.markUsed(food.id)
        return mealId
    }
}
