package com.personal.calorietracker.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.calorietracker.data.datastore.ActivityLevel
import com.personal.calorietracker.data.datastore.Goal
import com.personal.calorietracker.data.datastore.Sex
import com.personal.calorietracker.data.datastore.Targets
import com.personal.calorietracker.data.datastore.UserProfile
import com.personal.calorietracker.data.repository.SettingsRepository
import com.personal.calorietracker.data.repository.WeightRepository
import com.personal.calorietracker.domain.TargetCalculation
import com.personal.calorietracker.domain.TargetCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class ProfileUiState(
    val age: String = "30",
    val sex: Sex = Sex.MALE,
    val heightCm: String = "170",
    val currentWeightKg: String = "70",
    val activityLevel: ActivityLevel = ActivityLevel.MODERATE,
    val goal: Goal = Goal.MAINTAIN,
    val targetWeightKg: String = "70",
    val weeklyRateKg: String = "0.5",
    val manualCalorieTarget: String = "",
    val manualProteinTarget: String = "",
    val targetsManuallyOverridden: Boolean = false,
    val preview: TargetCalculation? = null,
    val saved: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val weightRepository: WeightRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val profile = settingsRepository.profile.first()
            val targets = settingsRepository.targets.first()
            _uiState.value = _uiState.value.copy(
                age = profile.age.toString(),
                sex = profile.sex,
                heightCm = trimNumber(profile.heightCm),
                currentWeightKg = trimNumber(profile.currentWeightKg),
                activityLevel = profile.activityLevel,
                goal = profile.goal,
                targetWeightKg = trimNumber(profile.targetWeightKg),
                weeklyRateKg = trimNumber(profile.weeklyRateKg),
                manualCalorieTarget = targets.calorieTarget.toString(),
                manualProteinTarget = targets.proteinTarget.toString(),
                targetsManuallyOverridden = targets.targetsManuallyOverridden,
            )
            recalculatePreview()
        }
    }

    fun onAgeChange(value: String) = update { it.copy(age = value) }
    fun onSexChange(value: Sex) = update { it.copy(sex = value) }
    fun onHeightChange(value: String) = update { it.copy(heightCm = value) }
    fun onWeightChange(value: String) = update { it.copy(currentWeightKg = value) }
    fun onActivityLevelChange(value: ActivityLevel) = update { it.copy(activityLevel = value) }
    fun onGoalChange(value: Goal) = update { it.copy(goal = value) }
    fun onTargetWeightChange(value: String) = update { it.copy(targetWeightKg = value) }
    fun onWeeklyRateChange(value: String) = update { it.copy(weeklyRateKg = value) }

    fun onManualCalorieChange(value: String) {
        _uiState.value = _uiState.value.copy(manualCalorieTarget = value)
    }

    fun onManualProteinChange(value: String) {
        _uiState.value = _uiState.value.copy(manualProteinTarget = value)
    }

    fun onOverrideToggle(enabled: Boolean) {
        val state = _uiState.value
        _uiState.value = if (enabled) {
            state.copy(targetsManuallyOverridden = true)
        } else {
            // Falling back to calculated targets: show what they would be.
            state.copy(
                targetsManuallyOverridden = false,
                manualCalorieTarget = state.preview?.calorieTarget?.toString() ?: state.manualCalorieTarget,
                manualProteinTarget = state.preview?.proteinTarget?.toString() ?: state.manualProteinTarget,
            )
        }
    }

    fun save() {
        val state = _uiState.value
        val profile = state.toProfile()
        if (profile == null) {
            _uiState.value = state.copy(error = "Check that age, height and weight are numbers")
            return
        }

        viewModelScope.launch {
            settingsRepository.updateProfile(profile)

            // The profile's current weight is itself a weigh-in worth recording.
            if (!weightRepository.hasEntryForDate(LocalDate.now())) {
                weightRepository.logWeight(LocalDate.now(), profile.currentWeightKg)
            }

            val calculation = TargetCalculator.calculate(profile)
            val targets = if (state.targetsManuallyOverridden) {
                Targets(
                    calorieTarget = state.manualCalorieTarget.toIntOrNull() ?: calculation.calorieTarget,
                    proteinTarget = state.manualProteinTarget.toIntOrNull() ?: calculation.proteinTarget,
                    carbTarget = calculation.carbTarget,
                    fatTarget = calculation.fatTarget,
                    targetsManuallyOverridden = true,
                )
            } else {
                Targets(
                    calorieTarget = calculation.calorieTarget,
                    proteinTarget = calculation.proteinTarget,
                    carbTarget = calculation.carbTarget,
                    fatTarget = calculation.fatTarget,
                    targetsManuallyOverridden = false,
                )
            }
            settingsRepository.updateTargets(targets)
            _uiState.value = _uiState.value.copy(saved = true)
        }
    }

    fun consumeSaved() {
        _uiState.value = _uiState.value.copy(saved = false)
    }

    fun consumeError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    private fun update(transform: (ProfileUiState) -> ProfileUiState) {
        _uiState.value = transform(_uiState.value)
        recalculatePreview()
    }

    private fun recalculatePreview() {
        val profile = _uiState.value.toProfile() ?: return
        _uiState.value = _uiState.value.copy(preview = TargetCalculator.calculate(profile))
    }

    private fun ProfileUiState.toProfile(): UserProfile? {
        val parsedAge = age.toIntOrNull() ?: return null
        val parsedHeight = heightCm.toDoubleOrNull() ?: return null
        val parsedWeight = currentWeightKg.toDoubleOrNull() ?: return null
        if (parsedAge <= 0 || parsedHeight <= 0 || parsedWeight <= 0) return null

        return UserProfile(
            age = parsedAge,
            sex = sex,
            heightCm = parsedHeight,
            activityLevel = activityLevel,
            goal = goal,
            targetWeightKg = targetWeightKg.toDoubleOrNull() ?: parsedWeight,
            weeklyRateKg = weeklyRateKg.toDoubleOrNull() ?: 0.0,
            currentWeightKg = parsedWeight,
            isSet = true,
        )
    }

    private fun trimNumber(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
}
