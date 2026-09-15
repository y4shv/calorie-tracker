package com.personal.calorietracker.ui.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.calorietracker.data.repository.SettingsRepository
import com.personal.calorietracker.health.DailyActivity
import com.personal.calorietracker.health.HealthConnectAvailability
import com.personal.calorietracker.health.HealthRepository
import com.personal.calorietracker.health.StepsByDay
import com.personal.calorietracker.health.WorkoutSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

data class ActivityUiState(
    val availability: HealthConnectAvailability = HealthConnectAvailability.NOT_INSTALLED,
    val hasPermissions: Boolean = false,
    val today: DailyActivity = DailyActivity(),
    val workouts: List<WorkoutSession> = emptyList(),
    val weekSteps: List<StepsByDay> = emptyList(),
    val stepGoal: Int = 8000,
    val isRefreshing: Boolean = false,
    val lastUpdated: LocalTime? = null,
    val message: String? = null,
)

@HiltViewModel
class ActivityViewModel @Inject constructor(
    private val healthRepository: HealthRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ActivityUiState())
    val uiState: StateFlow<ActivityUiState> = _uiState.asStateFlow()

    val permissions: Set<String> = healthRepository.permissions

    init {
        refresh()
    }

    fun refresh() {
        _uiState.value = _uiState.value.copy(isRefreshing = true)
        viewModelScope.launch {
            val availability = healthRepository.availability()
            if (availability != HealthConnectAvailability.AVAILABLE) {
                _uiState.value = _uiState.value.copy(
                    availability = availability,
                    isRefreshing = false,
                )
                return@launch
            }

            val hasPermissions = healthRepository.hasAllPermissions()
            if (!hasPermissions) {
                _uiState.value = _uiState.value.copy(
                    availability = availability,
                    hasPermissions = false,
                    isRefreshing = false,
                )
                return@launch
            }

            val today = LocalDate.now()
            _uiState.value = _uiState.value.copy(
                availability = availability,
                hasPermissions = true,
                today = healthRepository.dailyActivity(today),
                workouts = healthRepository.workouts(today),
                weekSteps = healthRepository.stepsForLastDays(7, today),
                stepGoal = settingsRepository.settings.first().stepGoal,
                isRefreshing = false,
                lastUpdated = LocalTime.now(),
            )

            // Weigh-ins recorded elsewhere should show up in the weight trend too.
            healthRepository.importWeights()
        }
    }

    fun onPermissionsResult(granted: Set<String>) {
        if (granted.containsAll(permissions)) {
            refresh()
        } else {
            _uiState.value = _uiState.value.copy(
                hasPermissions = false,
                message = "Some permissions were not granted",
            )
        }
    }

    fun consumeMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }
}
