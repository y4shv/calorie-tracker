package com.personal.calorietracker.data.repository

import com.personal.calorietracker.data.local.dao.FoodItemDao
import com.personal.calorietracker.data.local.dao.MealDao
import com.personal.calorietracker.data.local.entity.FoodItem
import com.personal.calorietracker.data.local.entity.MealEntry
import com.personal.calorietracker.data.local.entity.MealWithItems
import com.personal.calorietracker.health.HealthRepository
import com.personal.calorietracker.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

@Singleton
class MealRepository @Inject constructor(
    private val mealDao: MealDao,
    private val foodItemDao: FoodItemDao,
    private val settingsRepository: SettingsRepository,
    private val healthRepository: Provider<HealthRepository>,
) {
    fun observeMealsForDay(date: LocalDate): Flow<List<MealWithItems>> =
        mealDao.observeMealsForRange(DateUtils.startOfDayMillis(date), DateUtils.endOfDayMillis(date))

    fun observeMeal(mealEntryId: Long): Flow<MealWithItems?> = mealDao.observeMealWithItems(mealEntryId)

    suspend fun getMealsForDay(date: LocalDate): List<MealWithItems> =
        mealDao.getMealsForRange(DateUtils.startOfDayMillis(date), DateUtils.endOfDayMillis(date))

    suspend fun saveMeal(meal: MealEntry, items: List<FoodItem>): Long {
        val mealId = mealDao.insertMeal(meal)
        if (items.isNotEmpty()) {
            foodItemDao.insertItems(items.map { it.copy(mealEntryId = mealId) })
        }
        writeToHealthConnectIfEnabled(meal, items)
        return mealId
    }

    private suspend fun writeToHealthConnectIfEnabled(meal: MealEntry, items: List<FoodItem>) {
        if (items.isEmpty()) return
        if (!settingsRepository.settings.first().writeNutritionToHealthConnect) return

        healthRepository.get().writeNutrition(
            timestamp = Instant.ofEpochMilli(meal.timestamp),
            mealType = meal.mealType,
            name = items.firstOrNull()?.name.orEmpty(),
            kcal = items.sumOf { it.kcal },
            proteinG = items.sumOf { it.proteinG },
            carbsG = items.sumOf { it.carbsG },
            fatG = items.sumOf { it.fatG },
            fiberG = items.sumOf { it.fiberG },
        )
    }

    suspend fun deleteMeal(meal: MealEntry) = mealDao.deleteMeal(meal)

    /** Copies a meal and its items to [date], keeping the original's time of day. */
    suspend fun copyMealToDate(mealEntryId: Long, date: LocalDate): Long? {
        val original = mealDao.getMealWithItems(mealEntryId) ?: return null
        val originalTime = Instant.ofEpochMilli(original.meal.timestamp)
            .atZone(ZoneId.systemDefault())
            .toLocalTime()
        val timestamp = date.atTime(originalTime).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        return saveMeal(
            original.meal.copy(id = 0, timestamp = timestamp),
            original.items.map { it.copy(id = 0, mealEntryId = 0) },
        )
    }

    suspend fun addItem(item: FoodItem): Long = foodItemDao.insertItem(item)

    suspend fun updateItem(item: FoodItem) = foodItemDao.updateItem(item)

    suspend fun deleteItem(item: FoodItem) = foodItemDao.deleteItem(item)

    suspend fun getMealWithItems(mealEntryId: Long): MealWithItems? = mealDao.getMealWithItems(mealEntryId)
}
