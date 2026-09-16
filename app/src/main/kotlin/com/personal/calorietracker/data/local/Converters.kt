package com.personal.calorietracker.data.local

import androidx.room.TypeConverter
import com.personal.calorietracker.data.local.entity.MealSource
import com.personal.calorietracker.data.local.entity.MealType
import com.personal.calorietracker.data.local.entity.Serving
import com.personal.calorietracker.data.local.entity.WeightSource
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Converters {
    @TypeConverter
    fun fromMealType(value: MealType): String = value.name

    @TypeConverter
    fun toMealType(value: String): MealType = MealType.valueOf(value)

    @TypeConverter
    fun fromMealSource(value: MealSource): String = value.name

    @TypeConverter
    fun toMealSource(value: String): MealSource = MealSource.valueOf(value)

    @TypeConverter
    fun fromWeightSource(value: WeightSource): String = value.name

    @TypeConverter
    fun toWeightSource(value: String): WeightSource = WeightSource.valueOf(value)

    @TypeConverter
    fun fromStringList(value: List<String>): String = Json.encodeToString(value)

    @TypeConverter
    fun toStringList(value: String): List<String> =
        if (value.isBlank()) emptyList() else Json.decodeFromString(value)

    @TypeConverter
    fun fromServings(value: List<Serving>): String = Json.encodeToString(value)

    @TypeConverter
    fun toServings(value: String): List<Serving> =
        if (value.isBlank()) emptyList() else Json.decodeFromString(value)
}
