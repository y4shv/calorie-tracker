package com.personal.calorietracker.ui.log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.calorietracker.data.local.entity.FoodItem
import com.personal.calorietracker.data.local.entity.MealEntry
import com.personal.calorietracker.data.local.entity.MealSource
import com.personal.calorietracker.data.local.entity.MealType
import com.personal.calorietracker.data.repository.MealRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalTime
import javax.inject.Inject

data class ManualAddUiState(
    val name: String = "",
    val grams: String = "",
    val kcal: String = "",
    val proteinG: String = "",
    val carbsG: String = "",
    val fatG: String = "",
    val fiberG: String = "",
    val mealType: MealType = defaultMealTypeForNow(),
    val saved: Boolean = false,
    val error: String? = null,
)

private fun defaultMealTypeForNow(): MealType {
    val hour = LocalTime.now().hour
    return when {
        hour < 11 -> MealType.BREAKFAST
        hour < 16 -> MealType.LUNCH
        hour < 21 -> MealType.DINNER
        else -> MealType.SNACK
    }
}

@HiltViewModel
class LogViewModel @Inject constructor(
    private val mealRepository: MealRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ManualAddUiState())
    val uiState: StateFlow<ManualAddUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) { _uiState.value = _uiState.value.copy(name = value) }
    fun onGramsChange(value: String) { _uiState.value = _uiState.value.copy(grams = value) }
    fun onKcalChange(value: String) { _uiState.value = _uiState.value.copy(kcal = value) }
    fun onProteinChange(value: String) { _uiState.value = _uiState.value.copy(proteinG = value) }
    fun onCarbsChange(value: String) { _uiState.value = _uiState.value.copy(carbsG = value) }
    fun onFatChange(value: String) { _uiState.value = _uiState.value.copy(fatG = value) }
    fun onFiberChange(value: String) { _uiState.value = _uiState.value.copy(fiberG = value) }
    fun onMealTypeChange(value: MealType) { _uiState.value = _uiState.value.copy(mealType = value) }

    fun save() {
        val state = _uiState.value
        if (state.name.isBlank()) {
            _uiState.value = state.copy(error = "Name is required")
            return
        }
        val grams = state.grams.toDoubleOrNull()
        val kcal = state.kcal.toDoubleOrNull()
        if (grams == null || kcal == null) {
            _uiState.value = state.copy(error = "Grams and kcal must be numbers")
            return
        }
        viewModelScope.launch {
            val meal = MealEntry(
                timestamp = System.currentTimeMillis(),
                mealType = state.mealType,
                source = MealSource.MANUAL,
            )
            val item = FoodItem(
                mealEntryId = 0,
                name = state.name.trim(),
                grams = grams,
                kcal = kcal,
                proteinG = state.proteinG.toDoubleOrNull() ?: 0.0,
                carbsG = state.carbsG.toDoubleOrNull() ?: 0.0,
                fatG = state.fatG.toDoubleOrNull() ?: 0.0,
                fiberG = state.fiberG.toDoubleOrNull() ?: 0.0,
                isEstimated = false,
            )
            mealRepository.saveMeal(meal, listOf(item))
            _uiState.value = ManualAddUiState(saved = true)
        }
    }

    fun consumeSavedFlag() {
        _uiState.value = _uiState.value.copy(saved = false)
    }

    fun consumeError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}
