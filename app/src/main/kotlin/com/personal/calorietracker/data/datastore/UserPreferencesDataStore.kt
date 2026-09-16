package com.personal.calorietracker.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "user_prefs")

@Singleton
class UserPreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val AGE = intPreferencesKey("profile_age")
        val SEX = stringPreferencesKey("profile_sex")
        val HEIGHT_CM = doublePreferencesKey("profile_height_cm")
        val ACTIVITY_LEVEL = stringPreferencesKey("profile_activity_level")
        val GOAL = stringPreferencesKey("profile_goal")
        val TARGET_WEIGHT_KG = doublePreferencesKey("profile_target_weight_kg")
        val WEEKLY_RATE_KG = doublePreferencesKey("profile_weekly_rate_kg")
        val CURRENT_WEIGHT_KG = doublePreferencesKey("profile_current_weight_kg")
        val PROFILE_IS_SET = booleanPreferencesKey("profile_is_set")

        val CALORIE_TARGET = intPreferencesKey("target_calorie")
        val PROTEIN_TARGET = intPreferencesKey("target_protein")
        val CARB_TARGET = intPreferencesKey("target_carb")
        val FAT_TARGET = intPreferencesKey("target_fat")
        val TARGETS_OVERRIDDEN = booleanPreferencesKey("targets_manually_overridden")

        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val EXERCISE_ADD_BACK_PERCENT = intPreferencesKey("exercise_add_back_percent")
        val WRITE_NUTRITION_TO_HC = booleanPreferencesKey("write_nutrition_to_health_connect")
        val STEP_GOAL = intPreferencesKey("step_goal")

        fun reminderEnabled(type: ReminderType) = booleanPreferencesKey("reminder_${type.name}_enabled")
        fun reminderHour(type: ReminderType) = intPreferencesKey("reminder_${type.name}_hour")
        fun reminderMinute(type: ReminderType) = intPreferencesKey("reminder_${type.name}_minute")
    }

    val reminderSettings: Flow<ReminderSettings> = context.dataStore.data.map { prefs ->
        ReminderSettings(
            reminders = ReminderType.entries.map { type ->
                Reminder(
                    type = type,
                    enabled = prefs[Keys.reminderEnabled(type)] ?: false,
                    hour = prefs[Keys.reminderHour(type)] ?: type.defaultHour,
                    minute = prefs[Keys.reminderMinute(type)] ?: type.defaultMinute,
                )
            },
        )
    }

    suspend fun updateReminder(reminder: Reminder) {
        context.dataStore.edit { prefs ->
            prefs[Keys.reminderEnabled(reminder.type)] = reminder.enabled
            prefs[Keys.reminderHour(reminder.type)] = reminder.hour
            prefs[Keys.reminderMinute(reminder.type)] = reminder.minute
        }
    }

    val profile: Flow<UserProfile> = context.dataStore.data.map { prefs ->
        UserProfile(
            age = prefs[Keys.AGE] ?: 30,
            sex = prefs[Keys.SEX]?.let { Sex.valueOf(it) } ?: Sex.MALE,
            heightCm = prefs[Keys.HEIGHT_CM] ?: 170.0,
            activityLevel = prefs[Keys.ACTIVITY_LEVEL]?.let { ActivityLevel.valueOf(it) } ?: ActivityLevel.MODERATE,
            goal = prefs[Keys.GOAL]?.let { Goal.valueOf(it) } ?: Goal.MAINTAIN,
            targetWeightKg = prefs[Keys.TARGET_WEIGHT_KG] ?: 70.0,
            weeklyRateKg = prefs[Keys.WEEKLY_RATE_KG] ?: 0.0,
            currentWeightKg = prefs[Keys.CURRENT_WEIGHT_KG] ?: 70.0,
            isSet = prefs[Keys.PROFILE_IS_SET] ?: false,
        )
    }

    val targets: Flow<Targets> = context.dataStore.data.map { prefs ->
        Targets(
            calorieTarget = prefs[Keys.CALORIE_TARGET] ?: 2000,
            proteinTarget = prefs[Keys.PROTEIN_TARGET] ?: 100,
            carbTarget = prefs[Keys.CARB_TARGET] ?: 225,
            fatTarget = prefs[Keys.FAT_TARGET] ?: 65,
            targetsManuallyOverridden = prefs[Keys.TARGETS_OVERRIDDEN] ?: false,
        )
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            geminiModel = prefs[Keys.GEMINI_MODEL] ?: "gemini-flash-latest",
            exerciseAddBackPercent = prefs[Keys.EXERCISE_ADD_BACK_PERCENT] ?: 50,
            writeNutritionToHealthConnect = prefs[Keys.WRITE_NUTRITION_TO_HC] ?: false,
            stepGoal = prefs[Keys.STEP_GOAL] ?: 8000,
        )
    }

    suspend fun updateProfile(profile: UserProfile) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AGE] = profile.age
            prefs[Keys.SEX] = profile.sex.name
            prefs[Keys.HEIGHT_CM] = profile.heightCm
            prefs[Keys.ACTIVITY_LEVEL] = profile.activityLevel.name
            prefs[Keys.GOAL] = profile.goal.name
            prefs[Keys.TARGET_WEIGHT_KG] = profile.targetWeightKg
            prefs[Keys.WEEKLY_RATE_KG] = profile.weeklyRateKg
            prefs[Keys.CURRENT_WEIGHT_KG] = profile.currentWeightKg
            prefs[Keys.PROFILE_IS_SET] = true
        }
    }

    suspend fun updateTargets(targets: Targets) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CALORIE_TARGET] = targets.calorieTarget
            prefs[Keys.PROTEIN_TARGET] = targets.proteinTarget
            prefs[Keys.CARB_TARGET] = targets.carbTarget
            prefs[Keys.FAT_TARGET] = targets.fatTarget
            prefs[Keys.TARGETS_OVERRIDDEN] = targets.targetsManuallyOverridden
        }
    }

    suspend fun updateGeminiModel(model: String) {
        context.dataStore.edit { prefs -> prefs[Keys.GEMINI_MODEL] = model }
    }

    suspend fun updateExerciseAddBackPercent(percent: Int) {
        context.dataStore.edit { prefs -> prefs[Keys.EXERCISE_ADD_BACK_PERCENT] = percent }
    }

    suspend fun updateWriteNutritionToHealthConnect(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.WRITE_NUTRITION_TO_HC] = enabled }
    }

    suspend fun updateStepGoal(goal: Int) {
        context.dataStore.edit { prefs -> prefs[Keys.STEP_GOAL] = goal }
    }
}
