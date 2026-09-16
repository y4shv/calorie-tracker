package com.personal.calorietracker.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.calorietracker.ai.WeeklyReviewAnalyzer
import com.personal.calorietracker.ai.dto.WeeklyReviewDto
import com.personal.calorietracker.data.datastore.Targets
import com.personal.calorietracker.data.local.entity.AiReview
import com.personal.calorietracker.data.local.entity.WeightEntry
import com.personal.calorietracker.data.repository.AiReviewRepository
import com.personal.calorietracker.data.repository.MealRepository
import com.personal.calorietracker.data.repository.SettingsRepository
import com.personal.calorietracker.data.repository.WeightRepository
import com.personal.calorietracker.domain.TargetCalculator
import com.personal.calorietracker.domain.TrendPoint
import com.personal.calorietracker.domain.WeighIn
import com.personal.calorietracker.domain.WeightStats
import com.personal.calorietracker.health.HealthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.roundToInt

data class WeeklyStats(
    val averageKcal: Int = 0,
    val averageProteinG: Int = 0,
    val daysLogged: Int = 0,
    val averageSteps: Long = 0,
    val trendChangeKg: Double? = null,
    val proteinStreak: Int = 0,
)

data class ProgressUiState(
    val weighIns: List<WeighIn> = emptyList(),
    val trend: List<TrendPoint> = emptyList(),
    val stats: WeeklyStats = WeeklyStats(),
    val targets: Targets = Targets(),
    val quickAddWeight: String = "",
    val isReviewing: Boolean = false,
    val latestReview: WeeklyReviewDto? = null,
    val pastReviews: List<AiReview> = emptyList(),
    val selectedReview: WeeklyReviewDto? = null,
    val message: String? = null,
)

@HiltViewModel
class ProgressViewModel @Inject constructor(
    private val weightRepository: WeightRepository,
    private val mealRepository: MealRepository,
    private val healthRepository: HealthRepository,
    private val settingsRepository: SettingsRepository,
    private val aiReviewRepository: AiReviewRepository,
    private val weeklyReviewAnalyzer: WeeklyReviewAnalyzer,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProgressUiState())
    val uiState: StateFlow<ProgressUiState> = _uiState.asStateFlow()

    init {
        observeWeights()
        observeReviews()
        refreshStats()
    }

    fun onQuickAddWeightChange(value: String) {
        _uiState.value = _uiState.value.copy(quickAddWeight = value)
    }

    fun addWeight() {
        val kg = _uiState.value.quickAddWeight.toDoubleOrNull()
        if (kg == null || kg <= 0) {
            _uiState.value = _uiState.value.copy(message = "Enter a valid weight")
            return
        }
        viewModelScope.launch {
            weightRepository.logWeight(LocalDate.now(), kg)
            _uiState.value = _uiState.value.copy(quickAddWeight = "", message = "Weight logged")
            recalculateTargetsForNewWeight(kg)
            refreshStats()
        }
    }

    fun reviewMyWeek() {
        _uiState.value = _uiState.value.copy(isReviewing = true, message = null)
        viewModelScope.launch {
            try {
                val review = weeklyReviewAnalyzer.runReview()
                _uiState.value = _uiState.value.copy(
                    isReviewing = false,
                    latestReview = weeklyReviewAnalyzer.parse(review),
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isReviewing = false,
                    message = e.message ?: "Review failed",
                )
            }
        }
    }

    fun openReview(review: AiReview) {
        _uiState.value = _uiState.value.copy(selectedReview = weeklyReviewAnalyzer.parse(review))
    }

    fun closeReview() {
        _uiState.value = _uiState.value.copy(selectedReview = null)
    }

    /** Applies an AI target suggestion, but never below the calorie floor. */
    fun applySuggestedTargets(calorieTarget: Int, proteinTarget: Int) {
        viewModelScope.launch {
            val profile = settingsRepository.profile.first()
            val floor = TargetCalculator.calorieFloor(profile)
            val safeCalories = calorieTarget.coerceAtLeast(floor)
            val current = settingsRepository.targets.first()

            settingsRepository.updateTargets(
                current.copy(
                    calorieTarget = safeCalories,
                    proteinTarget = proteinTarget,
                    targetsManuallyOverridden = true,
                ),
            )
            _uiState.value = _uiState.value.copy(
                message = if (safeCalories > calorieTarget) {
                    "Applied, but raised to your $floor kcal floor"
                } else {
                    "Targets updated"
                },
            )
        }
    }

    fun consumeMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    private fun observeWeights() {
        viewModelScope.launch {
            weightRepository.observeAll().collect { entries ->
                val weighIns = entries.toWeighIns()
                _uiState.value = _uiState.value.copy(
                    weighIns = weighIns,
                    trend = WeightStats.movingAverage(weighIns),
                )
            }
        }
    }

    private fun observeReviews() {
        viewModelScope.launch {
            aiReviewRepository.observeAll().collect { reviews ->
                _uiState.value = _uiState.value.copy(
                    pastReviews = reviews,
                    latestReview = _uiState.value.latestReview
                        ?: reviews.firstOrNull()?.let { weeklyReviewAnalyzer.parse(it) },
                )
            }
        }
    }

    private fun refreshStats() {
        viewModelScope.launch {
            val targets = settingsRepository.targets.first()
            val today = LocalDate.now()
            val start = today.minusDays(6)

            var kcalSum = 0
            var proteinSum = 0
            var stepsSum = 0L
            var daysLogged = 0
            val proteinByDay = mutableMapOf<LocalDate, Int>()

            var date = start
            while (!date.isAfter(today)) {
                val items = mealRepository.getMealsForDay(date).flatMap { it.items }
                if (items.isNotEmpty()) {
                    daysLogged++
                    kcalSum += items.sumOf { it.kcal }.roundToInt()
                    proteinSum += items.sumOf { it.proteinG }.roundToInt()
                }
                proteinByDay[date] = items.sumOf { it.proteinG }.roundToInt()
                stepsSum += healthRepository.dailyActivity(date).steps
                date = date.plusDays(1)
            }

            val weighIns = weightRepository.observeAll().first().toWeighIns()

            _uiState.value = _uiState.value.copy(
                targets = targets,
                stats = WeeklyStats(
                    averageKcal = if (daysLogged > 0) kcalSum / daysLogged else 0,
                    averageProteinG = if (daysLogged > 0) proteinSum / daysLogged else 0,
                    daysLogged = daysLogged,
                    averageSteps = stepsSum / 7,
                    trendChangeKg = WeightStats.trendChangeKg(weighIns),
                    proteinStreak = WeightStats.proteinStreak(proteinByDay, targets.proteinTarget, today),
                ),
            )
        }
    }

    /** A new weigh-in changes BMR, so recalculate unless the user set targets by hand. */
    private suspend fun recalculateTargetsForNewWeight(kg: Double) {
        val profile = settingsRepository.profile.first()
        if (!profile.isSet) return
        val targets = settingsRepository.targets.first()
        if (targets.targetsManuallyOverridden) return

        settingsRepository.updateProfile(profile.copy(currentWeightKg = kg))
        val calculation = TargetCalculator.calculate(profile, kg)
        settingsRepository.updateTargets(
            Targets(
                calorieTarget = calculation.calorieTarget,
                proteinTarget = calculation.proteinTarget,
                carbTarget = calculation.carbTarget,
                fatTarget = calculation.fatTarget,
                targetsManuallyOverridden = false,
            ),
        )
    }

    private fun List<WeightEntry>.toWeighIns(): List<WeighIn> =
        map { WeighIn(LocalDate.ofEpochDay(it.date), it.kg) }.sortedBy { it.date }
}
