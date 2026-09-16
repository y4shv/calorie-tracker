package com.personal.calorietracker.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/** A household portion, e.g. "1 katori" = 150 g. */
@Serializable
data class Serving(val label: String, val grams: Double)

/** A food from the bundled database, with values per 100 g. */
@Entity(tableName = "food_db", indices = [Index("name")])
data class FoodDbItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val kcalPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val fatPer100g: Double,
    val fiberPer100g: Double,
    val servings: List<Serving>,
    /** Bumped every time the food is logged, so the search can float favourites to the top. */
    val useCount: Int = 0,
    val lastUsedAt: Long? = null,
)
