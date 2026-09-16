package com.personal.calorietracker.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.calorietracker.ai.GeminiClient
import com.personal.calorietracker.data.datastore.Reminder
import com.personal.calorietracker.data.repository.SettingsRepository
import com.personal.calorietracker.work.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class TestKeyStatus { IDLE, TESTING, SUCCESS, FAILURE }

data class SettingsUiState(
    val apiKey: String = "",
    val model: String = "gemini-flash-latest",
    val testStatus: TestKeyStatus = TestKeyStatus.IDLE,
    val testMessage: String? = null,
    val exerciseAddBackPercent: Int = 50,
    val writeNutritionToHealthConnect: Boolean = false,
    val reminders: List<Reminder> = emptyList(),
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val geminiClient: GeminiClient,
    private val reminderScheduler: ReminderScheduler,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(apiKey = settingsRepository.getApiKey() ?: ""),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                _uiState.value = _uiState.value.copy(
                    model = settings.geminiModel,
                    exerciseAddBackPercent = settings.exerciseAddBackPercent,
                    writeNutritionToHealthConnect = settings.writeNutritionToHealthConnect,
                )
            }
        }
        viewModelScope.launch {
            settingsRepository.reminderSettings.collect { reminderSettings ->
                _uiState.value = _uiState.value.copy(reminders = reminderSettings.reminders)
            }
        }
    }

    fun onReminderChange(reminder: Reminder) {
        viewModelScope.launch {
            settingsRepository.updateReminder(reminder)
            reminderScheduler.schedule(reminder)
        }
    }

    fun onApiKeyChange(value: String) {
        _uiState.value = _uiState.value.copy(apiKey = value, testStatus = TestKeyStatus.IDLE)
        settingsRepository.setApiKey(value)
    }

    fun onModelChange(value: String) {
        _uiState.value = _uiState.value.copy(model = value)
        viewModelScope.launch { settingsRepository.updateGeminiModel(value) }
    }

    fun onExerciseAddBackChange(percent: Int) {
        _uiState.value = _uiState.value.copy(exerciseAddBackPercent = percent)
        viewModelScope.launch { settingsRepository.updateExerciseAddBackPercent(percent) }
    }

    fun onWriteNutritionToggle(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(writeNutritionToHealthConnect = enabled)
        viewModelScope.launch { settingsRepository.updateWriteNutritionToHealthConnect(enabled) }
    }

    fun testApiKey() {
        _uiState.value = _uiState.value.copy(testStatus = TestKeyStatus.TESTING, testMessage = null)
        viewModelScope.launch {
            val result = geminiClient.testConnection()
            _uiState.value = if (result.isSuccess) {
                _uiState.value.copy(testStatus = TestKeyStatus.SUCCESS, testMessage = "Key works")
            } else {
                _uiState.value.copy(
                    testStatus = TestKeyStatus.FAILURE,
                    testMessage = result.exceptionOrNull()?.message ?: "Test failed",
                )
            }
        }
    }
}
