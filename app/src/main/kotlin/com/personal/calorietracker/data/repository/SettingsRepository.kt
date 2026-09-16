package com.personal.calorietracker.data.repository

import com.personal.calorietracker.data.datastore.AppSettings
import com.personal.calorietracker.data.datastore.Reminder
import com.personal.calorietracker.data.datastore.ReminderSettings
import com.personal.calorietracker.data.datastore.SecureKeyStore
import com.personal.calorietracker.data.datastore.Targets
import com.personal.calorietracker.data.datastore.UserPreferencesDataStore
import com.personal.calorietracker.data.datastore.UserProfile
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: UserPreferencesDataStore,
    private val secureKeyStore: SecureKeyStore,
) {
    val profile: Flow<UserProfile> = dataStore.profile
    val targets: Flow<Targets> = dataStore.targets
    val settings: Flow<AppSettings> = dataStore.settings
    val reminderSettings: Flow<ReminderSettings> = dataStore.reminderSettings

    suspend fun updateReminder(reminder: Reminder) = dataStore.updateReminder(reminder)

    suspend fun updateProfile(profile: UserProfile) = dataStore.updateProfile(profile)
    suspend fun updateTargets(targets: Targets) = dataStore.updateTargets(targets)
    suspend fun updateGeminiModel(model: String) = dataStore.updateGeminiModel(model)
    suspend fun updateExerciseAddBackPercent(percent: Int) = dataStore.updateExerciseAddBackPercent(percent)
    suspend fun updateWriteNutritionToHealthConnect(enabled: Boolean) =
        dataStore.updateWriteNutritionToHealthConnect(enabled)
    suspend fun updateStepGoal(goal: Int) = dataStore.updateStepGoal(goal)

    suspend fun getApiKey(): String? = secureKeyStore.getApiKey()
    suspend fun setApiKey(apiKey: String) = secureKeyStore.setApiKey(apiKey)
    suspend fun clearApiKey() = secureKeyStore.clearApiKey()
}
