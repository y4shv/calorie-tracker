package com.personal.calorietracker.data.backup

import com.personal.calorietracker.data.datastore.ActivityLevel
import com.personal.calorietracker.data.datastore.Goal
import com.personal.calorietracker.data.datastore.Sex
import com.personal.calorietracker.data.datastore.Targets
import com.personal.calorietracker.data.datastore.UserProfile
import com.personal.calorietracker.data.local.dao.AiReviewDao
import com.personal.calorietracker.data.local.dao.MealDao
import com.personal.calorietracker.data.local.dao.SavedFoodDao
import com.personal.calorietracker.data.local.dao.WeightDao
import com.personal.calorietracker.data.local.entity.AiReview
import com.personal.calorietracker.data.local.entity.FoodItem
import com.personal.calorietracker.data.local.entity.MealEntry
import com.personal.calorietracker.data.local.entity.MealSource
import com.personal.calorietracker.data.local.entity.MealType
import com.personal.calorietracker.data.local.entity.SavedFood
import com.personal.calorietracker.data.local.entity.WeightEntry
import com.personal.calorietracker.data.local.entity.WeightSource
import com.personal.calorietracker.data.repository.MealRepository
import com.personal.calorietracker.data.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupRepository @Inject constructor(
    private val mealDao: MealDao,
    private val weightDao: WeightDao,
    private val savedFoodDao: SavedFoodDao,
    private val aiReviewDao: AiReviewDao,
    private val mealRepository: MealRepository,
    private val settingsRepository: SettingsRepository,
    private val json: Json,
) {
    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        val meals = mealDao.getMealsForRange(0, Long.MAX_VALUE)
        val profile = settingsRepository.profile.first()
        val targets = settingsRepository.targets.first()

        val backup = BackupData(
            exportedAt = System.currentTimeMillis(),
            meals = meals.map { mealWithItems ->
                BackupMeal(
                    timestamp = mealWithItems.meal.timestamp,
                    mealType = mealWithItems.meal.mealType.name,
                    source = mealWithItems.meal.source.name,
                    note = mealWithItems.meal.note,
                    photoUris = mealWithItems.meal.photoUris,
                    items = mealWithItems.items.map { item ->
                        BackupFoodItem(
                            name = item.name,
                            grams = item.grams,
                            kcal = item.kcal,
                            proteinG = item.proteinG,
                            carbsG = item.carbsG,
                            fatG = item.fatG,
                            fiberG = item.fiberG,
                            isEstimated = item.isEstimated,
                        )
                    },
                )
            },
            weights = weightDao.observeAll().first().map {
                BackupWeight(date = it.date, kg = it.kg, source = it.source.name)
            },
            savedFoods = savedFoodDao.getAllOnce().map {
                BackupSavedFood(
                    name = it.name,
                    kcalPer100g = it.kcalPer100g,
                    proteinPer100g = it.proteinPer100g,
                    carbsPer100g = it.carbsPer100g,
                    fatPer100g = it.fatPer100g,
                    fiberPer100g = it.fiberPer100g,
                    defaultGrams = it.defaultGrams,
                )
            },
            reviews = aiReviewDao.observeAll().first().map {
                BackupReview(
                    createdAt = it.createdAt,
                    periodStart = it.periodStart,
                    periodEnd = it.periodEnd,
                    json = it.json,
                )
            },
            profile = if (profile.isSet) {
                BackupProfile(
                    age = profile.age,
                    sex = profile.sex.name,
                    heightCm = profile.heightCm,
                    activityLevel = profile.activityLevel.name,
                    goal = profile.goal.name,
                    targetWeightKg = profile.targetWeightKg,
                    weeklyRateKg = profile.weeklyRateKg,
                    currentWeightKg = profile.currentWeightKg,
                )
            } else {
                null
            },
            targets = BackupTargets(
                calorieTarget = targets.calorieTarget,
                proteinTarget = targets.proteinTarget,
                carbTarget = targets.carbTarget,
                fatTarget = targets.fatTarget,
                targetsManuallyOverridden = targets.targetsManuallyOverridden,
            ),
        )
        json.encodeToString(BackupData.serializer(), backup)
    }

    /** Adds everything in the backup on top of what is already there; nothing is deleted. */
    suspend fun importJson(raw: String): ImportResult = withContext(Dispatchers.IO) {
        val backup = json.decodeFromString(BackupData.serializer(), raw)

        backup.meals.forEach { meal ->
            mealRepository.saveMeal(
                MealEntry(
                    timestamp = meal.timestamp,
                    mealType = runCatching { MealType.valueOf(meal.mealType) }.getOrDefault(MealType.SNACK),
                    source = runCatching { MealSource.valueOf(meal.source) }.getOrDefault(MealSource.MANUAL),
                    note = meal.note,
                    photoUris = meal.photoUris,
                ),
                meal.items.map { item ->
                    FoodItem(
                        mealEntryId = 0,
                        name = item.name,
                        grams = item.grams,
                        kcal = item.kcal,
                        proteinG = item.proteinG,
                        carbsG = item.carbsG,
                        fatG = item.fatG,
                        fiberG = item.fiberG,
                        isEstimated = item.isEstimated,
                    )
                },
            )
        }

        backup.weights.forEach { weight ->
            weightDao.upsert(
                WeightEntry(
                    date = weight.date,
                    kg = weight.kg,
                    source = runCatching { WeightSource.valueOf(weight.source) }
                        .getOrDefault(WeightSource.MANUAL),
                ),
            )
        }

        backup.savedFoods.forEach { food ->
            savedFoodDao.upsert(
                SavedFood(
                    name = food.name,
                    kcalPer100g = food.kcalPer100g,
                    proteinPer100g = food.proteinPer100g,
                    carbsPer100g = food.carbsPer100g,
                    fatPer100g = food.fatPer100g,
                    fiberPer100g = food.fiberPer100g,
                    defaultGrams = food.defaultGrams,
                ),
            )
        }

        backup.reviews.forEach { review ->
            aiReviewDao.insert(
                AiReview(
                    createdAt = review.createdAt,
                    periodStart = review.periodStart,
                    periodEnd = review.periodEnd,
                    json = review.json,
                ),
            )
        }

        backup.profile?.let { restored ->
            settingsRepository.updateProfile(
                UserProfile(
                    age = restored.age,
                    sex = runCatching { Sex.valueOf(restored.sex) }.getOrDefault(Sex.MALE),
                    heightCm = restored.heightCm,
                    activityLevel = runCatching { ActivityLevel.valueOf(restored.activityLevel) }
                        .getOrDefault(ActivityLevel.MODERATE),
                    goal = runCatching { Goal.valueOf(restored.goal) }.getOrDefault(Goal.MAINTAIN),
                    targetWeightKg = restored.targetWeightKg,
                    weeklyRateKg = restored.weeklyRateKg,
                    currentWeightKg = restored.currentWeightKg,
                    isSet = true,
                ),
            )
        }

        backup.targets?.let { restored ->
            settingsRepository.updateTargets(
                Targets(
                    calorieTarget = restored.calorieTarget,
                    proteinTarget = restored.proteinTarget,
                    carbTarget = restored.carbTarget,
                    fatTarget = restored.fatTarget,
                    targetsManuallyOverridden = restored.targetsManuallyOverridden,
                ),
            )
        }

        ImportResult(
            meals = backup.meals.size,
            weights = backup.weights.size,
            savedFoods = backup.savedFoods.size,
            reviews = backup.reviews.size,
        )
    }

    suspend fun exportMealsCsv(): String = withContext(Dispatchers.IO) {
        val meals = mealDao.getMealsForRange(0, Long.MAX_VALUE)
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        val zone = ZoneId.systemDefault()

        buildString {
            appendLine("date,meal_type,source,item,grams,kcal,protein_g,carbs_g,fat_g,fiber_g,estimated")
            meals.forEach { mealWithItems ->
                val timestamp = Instant.ofEpochMilli(mealWithItems.meal.timestamp).atZone(zone).format(formatter)
                mealWithItems.items.forEach { item ->
                    appendLine(
                        listOf(
                            timestamp,
                            mealWithItems.meal.mealType.name,
                            mealWithItems.meal.source.name,
                            item.name.csvEscape(),
                            item.grams.csv(),
                            item.kcal.csv(),
                            item.proteinG.csv(),
                            item.carbsG.csv(),
                            item.fatG.csv(),
                            item.fiberG.csv(),
                            item.isEstimated.toString(),
                        ).joinToString(","),
                    )
                }
            }
        }
    }

    private fun String.csvEscape(): String =
        if (contains(',') || contains('"') || contains('\n')) {
            "\"${replace("\"", "\"\"")}\""
        } else {
            this
        }

    private fun Double.csv(): String = String.format("%.1f", this)

    companion object {
        fun suggestedJsonName(): String = "calorie-tracker-backup-${LocalDate.now()}.json"
        fun suggestedCsvName(): String = "calorie-tracker-meals-${LocalDate.now()}.csv"
    }
}
