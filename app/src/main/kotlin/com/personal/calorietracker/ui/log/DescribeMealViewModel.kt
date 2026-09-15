package com.personal.calorietracker.ui.log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.calorietracker.ai.TextMealAnalyzer
import com.personal.calorietracker.data.local.entity.MealSource
import com.personal.calorietracker.data.local.entity.MealType
import com.personal.calorietracker.data.repository.ReviewSession
import com.personal.calorietracker.data.repository.ReviewSessionStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalTime
import javax.inject.Inject

data class DescribeMealUiState(
    val description: String = "",
    val mealType: MealType = mealTypeForNow(),
    val isAnalyzing: Boolean = false,
    val error: String? = null,
    val readyForReview: Boolean = false,
)

fun mealTypeForNow(now: LocalTime = LocalTime.now()): MealType = when {
    now.hour < 11 -> MealType.BREAKFAST
    now.hour < 16 -> MealType.LUNCH
    now.hour < 21 -> MealType.DINNER
    else -> MealType.SNACK
}

@HiltViewModel
class DescribeMealViewModel @Inject constructor(
    private val analyzer: TextMealAnalyzer,
    private val reviewSessionStore: ReviewSessionStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DescribeMealUiState())
    val uiState: StateFlow<DescribeMealUiState> = _uiState.asStateFlow()

    fun onDescriptionChange(value: String) {
        _uiState.value = _uiState.value.copy(description = value)
    }

    fun onMealTypeChange(value: MealType) {
        _uiState.value = _uiState.value.copy(mealType = value)
    }

    fun analyze() {
        val state = _uiState.value
        if (state.description.isBlank()) {
            _uiState.value = state.copy(error = "Describe what you ate first")
            return
        }
        _uiState.value = state.copy(isAnalyzing = true, error = null)
        viewModelScope.launch {
            try {
                val result = analyzer.analyze(state.description)
                reviewSessionStore.set(
                    ReviewSession(
                        mealType = state.mealType,
                        source = MealSource.TEXT,
                        items = result.items,
                        confidence = result.confidence,
                        notes = result.notes,
                        note = state.description,
                        originalDescription = state.description,
                    ),
                )
                _uiState.value = _uiState.value.copy(isAnalyzing = false, readyForReview = true)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isAnalyzing = false, error = e.message ?: "Analysis failed")
            }
        }
    }

    fun consumeReadyForReview() {
        _uiState.value = _uiState.value.copy(readyForReview = false)
    }

    fun consumeError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    /** Clears the input after a meal has been saved from the review screen. */
    fun reset() {
        _uiState.value = DescribeMealUiState()
    }
}
