package com.personal.calorietracker.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.calorietracker.health.HealthConnectAvailability
import com.personal.calorietracker.health.HealthRepository
import com.personal.calorietracker.health.RawStepsRecord
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class HealthDebugUiState(
    val sdkStatus: String = "Checking…",
    val grantedPermissions: List<String> = emptyList(),
    val aggregatedSteps: Long = 0,
    val rawRecords: List<RawStepsRecord> = emptyList(),
)

@HiltViewModel
class HealthDebugViewModel @Inject constructor(
    private val healthRepository: HealthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HealthDebugUiState())
    val uiState: StateFlow<HealthDebugUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val availability = healthRepository.availability()
            val today = LocalDate.now()
            _uiState.value = HealthDebugUiState(
                sdkStatus = when (availability) {
                    HealthConnectAvailability.AVAILABLE -> "SDK_AVAILABLE"
                    HealthConnectAvailability.UPDATE_REQUIRED -> "SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED"
                    HealthConnectAvailability.NOT_INSTALLED -> "SDK_UNAVAILABLE"
                },
                grantedPermissions = healthRepository.grantedPermissions().sorted(),
                aggregatedSteps = healthRepository.dailyActivity(today).steps,
                rawRecords = healthRepository.rawStepsRecords(today),
            )
        }
    }
}
