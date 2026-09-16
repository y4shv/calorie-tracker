package com.personal.calorietracker.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.calorietracker.data.datastore.Targets
import com.personal.calorietracker.data.local.entity.MealEntry
import com.personal.calorietracker.data.local.entity.MealWithItems
import com.personal.calorietracker.data.repository.MealRepository
import com.personal.calorietracker.data.repository.SettingsRepository
import com.personal.calorietracker.health.HealthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlin.math.roundToInt

data class TodayUiState(
    val date: LocalDate = LocalDate.now(),
    val meals: List<MealWithItems> = emptyList(),
    val targets: Targets = Targets(),
    val eatenKcal: Int = 0,
    val eatenProteinG: Int = 0,
    val eatenCarbsG: Int = 0,
    val eatenFatG: Int = 0,
    val activeKcal: Int = 0,
    val exerciseAddBackPercent: Int = 50,
) {
    /** Exercise calories are only partly added back, per the Settings percentage. */
    val addedBackKcal: Int get() = (activeKcal * exerciseAddBackPercent / 100.0).roundToInt()
    val remainingKcal: Int get() = targets.calorieTarget - eatenKcal + addedBackKcal
}

@HiltViewModel
class TodayViewModel @Inject constructor(
    private val mealRepository: MealRepository,
    private val settingsRepository: SettingsRepository,
    private val healthRepository: HealthRepository,
) : ViewModel() {

    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val activeKcal = MutableStateFlow(0)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val uiState: StateFlow<TodayUiState> = combine(
        selectedDate.flatMapLatest { date -> mealRepository.observeMealsForDay(date) },
        selectedDate,
        settingsRepository.targets,
        settingsRepository.settings,
        activeKcal,
    ) { meals, date, targets, settings, active ->
        val allItems = meals.flatMap { it.items }
        TodayUiState(
            date = date,
            meals = meals,
            targets = targets,
            eatenKcal = allItems.sumOf { it.kcal }.toInt(),
            eatenProteinG = allItems.sumOf { it.proteinG }.toInt(),
            eatenCarbsG = allItems.sumOf { it.carbsG }.toInt(),
            eatenFatG = allItems.sumOf { it.fatG }.toInt(),
            activeKcal = active,
            exerciseAddBackPercent = settings.exerciseAddBackPercent,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TodayUiState())

    init {
        refreshActivity(LocalDate.now())
    }

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
        refreshActivity(date)
    }

    fun deleteMeal(meal: MealEntry) {
        viewModelScope.launch { mealRepository.deleteMeal(meal) }
    }

    fun repeatMeal(mealEntryId: Long) {
        copyMealToDate(mealEntryId, LocalDate.now())
    }

    fun copyMealToDate(mealEntryId: Long, date: LocalDate) {
        viewModelScope.launch {
            mealRepository.copyMealToDate(mealEntryId, date)
            _message.value = "Copied to ${date.format(DateTimeFormatter.ofPattern("d MMM"))}"
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    private fun refreshActivity(date: LocalDate) {
        viewModelScope.launch {
            activeKcal.value = healthRepository.dailyActivity(date).activeKcal.roundToInt()
        }
    }
}
