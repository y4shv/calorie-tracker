package com.personal.calorietracker.ui.log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.calorietracker.data.local.entity.FoodItem
import com.personal.calorietracker.data.local.entity.MealEntry
import com.personal.calorietracker.data.local.entity.MealSource
import com.personal.calorietracker.data.local.entity.MealType
import com.personal.calorietracker.data.local.entity.SavedFood
import com.personal.calorietracker.data.repository.MealRepository
import com.personal.calorietracker.data.repository.SavedFoodRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MyFoodsUiState(
    val query: String = "",
    val foods: List<SavedFood> = emptyList(),
    val mealType: MealType = mealTypeForNow(),
    val message: String? = null,
) {
    val filtered: List<SavedFood>
        get() = if (query.isBlank()) foods else foods.filter { it.name.contains(query, ignoreCase = true) }
}

@HiltViewModel
class MyFoodsViewModel @Inject constructor(
    private val savedFoodRepository: SavedFoodRepository,
    private val mealRepository: MealRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MyFoodsUiState())
    val uiState: StateFlow<MyFoodsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            savedFoodRepository.observeAll().collect { foods ->
                _uiState.value = _uiState.value.copy(foods = foods)
            }
        }
    }

    fun onQueryChange(value: String) {
        _uiState.value = _uiState.value.copy(query = value)
    }

    fun onMealTypeChange(value: MealType) {
        _uiState.value = _uiState.value.copy(mealType = value)
    }

    /** Logs a saved food: the user only supplies grams, and the per-100g values scale to it. */
    fun quickAdd(food: SavedFood, gramsText: String) {
        val grams = gramsText.toDoubleOrNull()
        if (grams == null || grams <= 0) {
            _uiState.value = _uiState.value.copy(message = "Enter grams first")
            return
        }
        val factor = grams / 100.0

        viewModelScope.launch {
            mealRepository.saveMeal(
                MealEntry(
                    timestamp = System.currentTimeMillis(),
                    mealType = _uiState.value.mealType,
                    source = MealSource.MANUAL,
                ),
                listOf(
                    FoodItem(
                        mealEntryId = 0,
                        name = food.name,
                        grams = grams,
                        kcal = food.kcalPer100g * factor,
                        proteinG = food.proteinPer100g * factor,
                        carbsG = food.carbsPer100g * factor,
                        fatG = food.fatPer100g * factor,
                        fiberG = food.fiberPer100g * factor,
                        isEstimated = false,
                    ),
                ),
            )
            _uiState.value = _uiState.value.copy(message = "Added ${food.name}")
        }
    }

    fun delete(food: SavedFood) {
        viewModelScope.launch {
            savedFoodRepository.delete(food)
            _uiState.value = _uiState.value.copy(message = "Removed ${food.name}")
        }
    }

    fun consumeMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }
}
