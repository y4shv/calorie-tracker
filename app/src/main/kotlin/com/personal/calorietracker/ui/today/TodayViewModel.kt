package com.personal.calorietracker.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.calorietracker.data.datastore.Targets
import com.personal.calorietracker.data.local.entity.MealEntry
import com.personal.calorietracker.data.local.entity.MealWithItems
import com.personal.calorietracker.data.repository.MealRepository
import com.personal.calorietracker.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class TodayUiState(
    val date: LocalDate = LocalDate.now(),
    val meals: List<MealWithItems> = emptyList(),
    val targets: Targets = Targets(),
    val eatenKcal: Int = 0,
    val eatenProteinG: Int = 0,
    val eatenCarbsG: Int = 0,
    val eatenFatG: Int = 0,
)

@HiltViewModel
class TodayViewModel @Inject constructor(
    private val mealRepository: MealRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val selectedDate = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<TodayUiState> = combine(
        selectedDate.flatMapLatest { date -> mealRepository.observeMealsForDay(date) },
        selectedDate,
        settingsRepository.targets,
    ) { meals, date, targets ->
        val allItems = meals.flatMap { it.items }
        TodayUiState(
            date = date,
            meals = meals,
            targets = targets,
            eatenKcal = allItems.sumOf { it.kcal }.toInt(),
            eatenProteinG = allItems.sumOf { it.proteinG }.toInt(),
            eatenCarbsG = allItems.sumOf { it.carbsG }.toInt(),
            eatenFatG = allItems.sumOf { it.fatG }.toInt(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TodayUiState())

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
    }

    fun deleteMeal(meal: MealEntry) {
        viewModelScope.launch { mealRepository.deleteMeal(meal) }
    }
}
