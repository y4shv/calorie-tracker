package com.personal.calorietracker.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.personal.calorietracker.data.local.dao.AiReviewDao
import com.personal.calorietracker.data.local.dao.FoodDbDao
import com.personal.calorietracker.data.local.dao.FoodItemDao
import com.personal.calorietracker.data.local.dao.MealDao
import com.personal.calorietracker.data.local.dao.SavedFoodDao
import com.personal.calorietracker.data.local.dao.WeightDao
import com.personal.calorietracker.data.local.entity.AiReview
import com.personal.calorietracker.data.local.entity.FoodDbItem
import com.personal.calorietracker.data.local.entity.FoodItem
import com.personal.calorietracker.data.local.entity.MealEntry
import com.personal.calorietracker.data.local.entity.SavedFood
import com.personal.calorietracker.data.local.entity.WeightEntry

@Database(
    entities = [
        MealEntry::class,
        FoodItem::class,
        WeightEntry::class,
        SavedFood::class,
        AiReview::class,
        FoodDbItem::class,
    ],
    version = 2,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun mealDao(): MealDao
    abstract fun foodItemDao(): FoodItemDao
    abstract fun weightDao(): WeightDao
    abstract fun savedFoodDao(): SavedFoodDao
    abstract fun aiReviewDao(): AiReviewDao
    abstract fun foodDbDao(): FoodDbDao

    companion object {
        /** Adds the bundled food database. Existing meals and weigh-ins are untouched. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS food_db (
                        id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        kcalPer100g REAL NOT NULL,
                        proteinPer100g REAL NOT NULL,
                        carbsPer100g REAL NOT NULL,
                        fatPer100g REAL NOT NULL,
                        fiberPer100g REAL NOT NULL,
                        servings TEXT NOT NULL,
                        useCount INTEGER NOT NULL DEFAULT 0,
                        lastUsedAt INTEGER
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_food_db_name ON food_db (name)")
            }
        }
    }
}
