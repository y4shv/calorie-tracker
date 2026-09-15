package com.personal.calorietracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "meal_entries")
data class MealEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val mealType: MealType,
    val source: MealSource,
    val note: String? = null,
    val photoUris: List<String> = emptyList(),
)
