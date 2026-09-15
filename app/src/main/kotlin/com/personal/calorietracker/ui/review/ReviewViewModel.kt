package com.personal.calorietracker.ui.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.calorietracker.ai.NutritionCalc
import com.personal.calorietracker.ai.PhotoMealAnalyzer
import com.personal.calorietracker.ai.TextMealAnalyzer
import com.personal.calorietracker.ai.model.FoodItemEstimate
import com.personal.calorietracker.data.local.entity.FoodItem
import com.personal.calorietracker.data.local.entity.MealEntry
import com.personal.calorietracker.data.local.entity.MealSource
import com.personal.calorietracker.data.local.entity.MealType
import com.personal.calorietracker.data.local.entity.SavedFood
import com.personal.calorietracker.data.repository.MealRepository
import com.personal.calorietracker.data.repository.ReviewSessionStore
import com.personal.calorietracker.data.repository.SavedFoodRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class ReviewUiState(
    val items: List<FoodItemEstimate> = emptyList(),
    val mealType: MealType = MealType.SNACK,
    val source: MealSource = MealSource.TEXT,
    val confidence: String = "medium",
    val notes: String = "",
    val photoUris: List<String> = emptyList(),
    val isReanalyzing: Boolean = false,
    val isEmpty: Boolean = false,
    val saved: Boolean = false,
    val message: String? = null,
) {
    val totalKcal: Double get() = NutritionCalc.totalKcal(items)
    val totalProtein: Double get() = NutritionCalc.totalProtein(items)
    val totalCarbs: Double get() = NutritionCalc.totalCarbs(items)
    val totalFat: Double get() = NutritionCalc.totalFat(items)
    val totalFiber: Double get() = NutritionCalc.totalFiber(items)
}

@HiltViewModel
class ReviewViewModel @Inject constructor(
    private val reviewSessionStore: ReviewSessionStore,
    private val mealRepository: MealRepository,
    private val savedFoodRepository: SavedFoodRepository,
    private val textMealAnalyzer: TextMealAnalyzer,
    private val photoMealAnalyzer: PhotoMealAnalyzer,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewUiState())
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    private var originalDescription: String? = null
    private var note: String? = null

    init {
        val session = reviewSessionStore.session.value
        if (session == null) {
            _uiState.value = ReviewUiState(isEmpty = true)
        } else {
            originalDescription = session.originalDescription
            note = session.note
            _uiState.value = ReviewUiState(
                items = session.items,
                mealType = session.mealType,
                source = session.source,
                confidence = session.confidence,
                notes = session.notes,
                photoUris = session.photoUris,
            )
        }
    }

    fun onNameChange(itemId: String, name: String) {
        updateItem(itemId) { it.copy(name = name) }
    }

    /** Editing grams rescales that item's macros linearly. */
    fun onGramsChange(itemId: String, gramsText: String) {
        val newGrams = gramsText.toDoubleOrNull() ?: return
        updateItem(itemId) { NutritionCalc.rescale(it, newGrams) }
    }

    fun onMealTypeChange(mealType: MealType) {
        _uiState.value = _uiState.value.copy(mealType = mealType)
    }

    fun deleteItem(itemId: String) {
        _uiState.value = _uiState.value.copy(items = _uiState.value.items.filterNot { it.id == itemId })
    }

    fun addEmptyItem() {
        val newItem = FoodItemEstimate(
            id = UUID.randomUUID().toString(),
            name = "",
            grams = 100.0,
            kcal = 0.0,
            proteinG = 0.0,
            carbsG = 0.0,
            fatG = 0.0,
            fiberG = 0.0,
        )
        _uiState.value = _uiState.value.copy(items = _uiState.value.items + newItem)
    }

    /** Lets the user correct macros directly on an item, without touching its weight. */
    fun onMacroChange(itemId: String, macro: Macro, value: String) {
        val parsed = value.toDoubleOrNull() ?: return
        updateItem(itemId) { item ->
            when (macro) {
                Macro.KCAL -> item.copy(kcal = parsed)
                Macro.PROTEIN -> item.copy(proteinG = parsed)
                Macro.CARBS -> item.copy(carbsG = parsed)
                Macro.FAT -> item.copy(fatG = parsed)
                Macro.FIBER -> item.copy(fiberG = parsed)
            }
        }
    }

    fun saveToMyFoods(itemId: String) {
        val item = _uiState.value.items.find { it.id == itemId } ?: return
        if (item.name.isBlank()) {
            _uiState.value = _uiState.value.copy(message = "Give the item a name first")
            return
        }
        viewModelScope.launch {
            val per100g = NutritionCalc.per100g(item)
            savedFoodRepository.upsert(
                SavedFood(
                    name = item.name.trim(),
                    kcalPer100g = per100g.kcal,
                    proteinPer100g = per100g.protein,
                    carbsPer100g = per100g.carbs,
                    fatPer100g = per100g.fat,
                    fiberPer100g = per100g.fiber,
                    defaultGrams = item.grams,
                ),
            )
            _uiState.value = _uiState.value.copy(message = "Saved ${item.name} to My Foods")
        }
    }

    fun reanalyze() {
        val state = _uiState.value
        val isPhotoMeal = state.source == MealSource.PHOTO && state.photoUris.isNotEmpty()
        if (!isPhotoMeal && originalDescription.isNullOrBlank()) {
            _uiState.value = state.copy(message = "Nothing to re-analyze")
            return
        }
        _uiState.value = state.copy(isReanalyzing = true, message = null)
        viewModelScope.launch {
            try {
                val result = if (isPhotoMeal) {
                    photoMealAnalyzer.analyzePhotos(state.photoUris, note.orEmpty()).parsed
                } else {
                    textMealAnalyzer.analyze(originalDescription!!)
                }
                _uiState.value = _uiState.value.copy(
                    items = result.items,
                    confidence = result.confidence,
                    notes = result.notes,
                    isReanalyzing = false,
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isReanalyzing = false,
                    message = e.message ?: "Re-analysis failed",
                )
            }
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.items.isEmpty()) {
            _uiState.value = state.copy(message = "Add at least one item")
            return
        }
        viewModelScope.launch {
            val meal = MealEntry(
                timestamp = System.currentTimeMillis(),
                mealType = state.mealType,
                source = state.source,
                note = note,
                photoUris = state.photoUris,
            )
            val foodItems = state.items.map { item ->
                FoodItem(
                    mealEntryId = 0,
                    name = item.name.ifBlank { "Item" },
                    grams = item.grams,
                    kcal = item.kcal,
                    proteinG = item.proteinG,
                    carbsG = item.carbsG,
                    fatG = item.fatG,
                    fiberG = item.fiberG,
                    isEstimated = true,
                )
            }
            mealRepository.saveMeal(meal, foodItems)
            reviewSessionStore.clear()
            _uiState.value = _uiState.value.copy(saved = true)
        }
    }

    fun consumeMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    private fun updateItem(itemId: String, transform: (FoodItemEstimate) -> FoodItemEstimate) {
        _uiState.value = _uiState.value.copy(
            items = _uiState.value.items.map { if (it.id == itemId) transform(it) else it },
        )
    }

    enum class Macro { KCAL, PROTEIN, CARBS, FAT, FIBER }
}
