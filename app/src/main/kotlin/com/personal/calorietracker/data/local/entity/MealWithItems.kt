package com.personal.calorietracker.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class MealWithItems(
    @Embedded val meal: MealEntry,
    @Relation(parentColumn = "id", entityColumn = "mealEntryId")
    val items: List<FoodItem>,
)
