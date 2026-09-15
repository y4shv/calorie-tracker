package com.personal.calorietracker.data.repository

import com.personal.calorietracker.data.local.dao.FoodItemDao
import com.personal.calorietracker.data.local.dao.MealDao
import com.personal.calorietracker.data.local.entity.FoodItem
import com.personal.calorietracker.data.local.entity.MealEntry
import com.personal.calorietracker.data.local.entity.MealWithItems
import com.personal.calorietracker.util.DateUtils
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MealRepository @Inject constructor(
    private val mealDao: MealDao,
    private val foodItemDao: FoodItemDao,
) {
    fun observeMealsForDay(date: LocalDate): Flow<List<MealWithItems>> =
        mealDao.observeMealsForRange(DateUtils.startOfDayMillis(date), DateUtils.endOfDayMillis(date))

    fun observeMeal(mealEntryId: Long): Flow<MealWithItems?> = mealDao.observeMealWithItems(mealEntryId)

    suspend fun saveMeal(meal: MealEntry, items: List<FoodItem>): Long {
        val mealId = mealDao.insertMeal(meal)
        if (items.isNotEmpty()) {
            foodItemDao.insertItems(items.map { it.copy(mealEntryId = mealId) })
        }
        return mealId
    }

    suspend fun deleteMeal(meal: MealEntry) = mealDao.deleteMeal(meal)

    suspend fun addItem(item: FoodItem): Long = foodItemDao.insertItem(item)

    suspend fun updateItem(item: FoodItem) = foodItemDao.updateItem(item)

    suspend fun deleteItem(item: FoodItem) = foodItemDao.deleteItem(item)

    suspend fun getMealWithItems(mealEntryId: Long): MealWithItems? = mealDao.getMealWithItems(mealEntryId)
}
