package com.personal.calorietracker.ui.log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.calorietracker.data.local.entity.FoodDbItem
import com.personal.calorietracker.data.local.entity.MealType
import com.personal.calorietracker.data.repository.FoodDbRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FoodSearchUiState(
    val query: String = "",
    val mealType: MealType = mealTypeForNow(),
    val selected: FoodDbItem? = null,
    val selectedGrams: String = "",
    val message: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FoodSearchViewModel @Inject constructor(
    private val foodDbRepository: FoodDbRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FoodSearchUiState())
    val uiState: StateFlow<FoodSearchUiState> = _uiState.asStateFlow()

    private val query = MutableStateFlow("")

    /** With an empty box this shows what you log most, so repeat meals are one tap away. */
    val results: StateFlow<List<FoodDbItem>> = query
        .flatMapLatest { text ->
            if (text.isBlank()) {
                foodDbRepository.observeFrequent()
            } else {
                foodDbRepository.search(text.trim())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onQueryChange(value: String) {
        _uiState.value = _uiState.value.copy(query = value)
        query.value = value
    }

    fun onMealTypeChange(value: MealType) {
        _uiState.value = _uiState.value.copy(mealType = value)
    }

    /** Opens the portion sheet, defaulting to the food's first household serving. */
    fun select(food: FoodDbItem) {
        val defaultGrams = food.servings.firstOrNull()?.grams ?: 100.0
        _uiState.value = _uiState.value.copy(
            selected = food,
            selectedGrams = defaultGrams.trimmed(),
        )
    }

    fun dismissSheet() {
        _uiState.value = _uiState.value.copy(selected = null)
    }

    fun onGramsChange(value: String) {
        _uiState.value = _uiState.value.copy(selectedGrams = value)
    }

    fun onServingPicked(grams: Double) {
        _uiState.value = _uiState.value.copy(selectedGrams = grams.trimmed())
    }

    fun confirmAdd() {
        val state = _uiState.value
        val food = state.selected ?: return
        val grams = state.selectedGrams.toDoubleOrNull()
        if (grams == null || grams <= 0) {
            _uiState.value = state.copy(message = "Enter a valid weight")
            return
        }
        viewModelScope.launch {
            foodDbRepository.logFood(food, grams, state.mealType)
            _uiState.value = _uiState.value.copy(
                selected = null,
                query = "",
                message = "Added ${food.name}",
            )
            query.value = ""
        }
    }

    fun consumeMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    private fun Double.trimmed(): String =
        if (this % 1.0 == 0.0) toInt().toString() else toString()
}
