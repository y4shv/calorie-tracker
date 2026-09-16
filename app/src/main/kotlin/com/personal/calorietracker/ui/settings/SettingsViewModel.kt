package com.personal.calorietracker.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.calorietracker.ai.GeminiClient
import com.personal.calorietracker.data.backup.BackupRepository
import com.personal.calorietracker.data.datastore.Reminder
import com.personal.calorietracker.data.repository.SettingsRepository
import com.personal.calorietracker.work.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    val backupMessage: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val settingsRepository: SettingsRepository,
    private val geminiClient: GeminiClient,
    private val reminderScheduler: ReminderScheduler,
    private val backupRepository: BackupRepository,
) : ViewModel() {

    private val contentResolver = context.contentResolver

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(apiKey = settingsRepository.getApiKey().orEmpty())
        }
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

    fun exportJson(uri: Uri) {
        viewModelScope.launch {
            val result = runCatching {
                val content = backupRepository.exportJson()
                writeToUri(uri, content)
            }
            _uiState.value = _uiState.value.copy(
                backupMessage = if (result.isSuccess) "Backup exported" else "Export failed",
            )
        }
    }

    fun exportCsv(uri: Uri) {
        viewModelScope.launch {
            val result = runCatching {
                val content = backupRepository.exportMealsCsv()
                writeToUri(uri, content)
            }
            _uiState.value = _uiState.value.copy(
                backupMessage = if (result.isSuccess) "Meals exported" else "Export failed",
            )
        }
    }

    fun importJson(uri: Uri) {
        viewModelScope.launch {
            val result = runCatching {
                val content = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                } ?: error("Could not read the file")
                backupRepository.importJson(content)
            }
            _uiState.value = _uiState.value.copy(
                backupMessage = result.fold(
                    onSuccess = { "Imported ${it.meals} meals and ${it.weights} weigh-ins" },
                    onFailure = { "Import failed: could not read that backup" },
                ),
            )
        }
    }

    fun consumeBackupMessage() {
        _uiState.value = _uiState.value.copy(backupMessage = null)
    }

    private suspend fun writeToUri(uri: Uri, content: String) {
        withContext(Dispatchers.IO) {
            contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(content.toByteArray())
            } ?: error("Could not open that location")
        }
    }

    fun onApiKeyChange(value: String) {
        _uiState.value = _uiState.value.copy(apiKey = value, testStatus = TestKeyStatus.IDLE)
        viewModelScope.launch { settingsRepository.setApiKey(value) }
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
