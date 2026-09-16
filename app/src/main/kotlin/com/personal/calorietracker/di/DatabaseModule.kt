package com.personal.calorietracker.di

import android.content.Context
import androidx.room.Room
import com.personal.calorietracker.data.local.AppDatabase
import com.personal.calorietracker.data.local.dao.AiReviewDao
import com.personal.calorietracker.data.local.dao.FoodDbDao
import com.personal.calorietracker.data.local.dao.FoodItemDao
import com.personal.calorietracker.data.local.dao.MealDao
import com.personal.calorietracker.data.local.dao.SavedFoodDao
import com.personal.calorietracker.data.local.dao.WeightDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "calorie_tracker.db")
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .build()

    @Provides
    fun provideMealDao(db: AppDatabase): MealDao = db.mealDao()

    @Provides
    fun provideFoodItemDao(db: AppDatabase): FoodItemDao = db.foodItemDao()

    @Provides
    fun provideWeightDao(db: AppDatabase): WeightDao = db.weightDao()

    @Provides
    fun provideSavedFoodDao(db: AppDatabase): SavedFoodDao = db.savedFoodDao()

    @Provides
    fun provideAiReviewDao(db: AppDatabase): AiReviewDao = db.aiReviewDao()

    @Provides
    fun provideFoodDbDao(db: AppDatabase): FoodDbDao = db.foodDbDao()
}
