package com.personal.calorietracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "weight_entries", indices = [androidx.room.Index(value = ["date"], unique = true)])
data class WeightEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Epoch day (days since 1970-01-01), local date, unique. */
    val date: Long,
    val kg: Double,
    val source: WeightSource,
)
