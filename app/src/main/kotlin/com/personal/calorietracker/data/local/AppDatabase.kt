package com.personal.calorietracker.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.personal.calorietracker.data.local.dao.AiReviewDao
import com.personal.calorietracker.data.local.dao.FoodItemDao
import com.personal.calorietracker.data.local.dao.MealDao
import com.personal.calorietracker.data.local.dao.SavedFoodDao
import com.personal.calorietracker.data.local.dao.WeightDao
import com.personal.calorietracker.data.local.entity.AiReview
import com.personal.calorietracker.data.local.entity.FoodItem
import com.personal.calorietracker.data.local.entity.MealEntry
import com.personal.calorietracker.data.local.entity.SavedFood
import com.personal.calorietracker.data.local.entity.WeightEntry

@Database(
    entities = [MealEntry::class, FoodItem::class, WeightEntry::class, SavedFood::class, AiReview::class],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun mealDao(): MealDao
    abstract fun foodItemDao(): FoodItemDao
    abstract fun weightDao(): WeightDao
    abstract fun savedFoodDao(): SavedFoodDao
    abstract fun aiReviewDao(): AiReviewDao
}
