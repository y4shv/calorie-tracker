package com.personal.calorietracker.ai

import com.personal.calorietracker.ai.dto.DailySummaryDto
import com.personal.calorietracker.ai.dto.WeeklyReviewDto
import com.personal.calorietracker.ai.dto.WeeklyReviewInputDto
import com.personal.calorietracker.data.local.entity.AiReview
import com.personal.calorietracker.data.repository.AiReviewRepository
import com.personal.calorietracker.data.repository.MealRepository
import com.personal.calorietracker.data.repository.SettingsRepository
import com.personal.calorietracker.data.repository.WeightRepository
import com.personal.calorietracker.domain.TargetCalculator
import com.personal.calorietracker.domain.WeighIn
import com.personal.calorietracker.domain.WeightStats
import com.personal.calorietracker.health.HealthRepository
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class WeeklyReviewAnalyzer @Inject constructor(
    private val geminiClient: GeminiClient,
    private val mealRepository: MealRepository,
    private val weightRepository: WeightRepository,
    private val healthRepository: HealthRepository,
    private val settingsRepository: SettingsRepository,
    private val aiReviewRepository: AiReviewRepository,
    private val json: Json,
) {
    /** Gathers the last [days] days, asks Gemini for a review, and stores the result. */
    suspend fun runReview(days: Int = 14): AiReview {
        val today = LocalDate.now()
        val periodStart = today.minusDays((days - 1).toLong())
        val input = gatherInput(periodStart, today)
        val profile = settingsRepository.profile.first()

        val raw = geminiClient.generateContent(
            parts = listOf(GeminiInputPart.Text(Prompts.buildWeeklyReviewPrompt(json.encodeToString(input)))),
            responseSchema = Prompts.WEEKLY_REVIEW_SCHEMA,
            systemInstruction = Prompts.weeklyReviewSystemInstruction(TargetCalculator.calorieFloor(profile)),
        )

        // Parse once here so a malformed response fails now rather than when the card is rendered.
        try {
            json.decodeFromString<WeeklyReviewDto>(raw)
        } catch (e: Exception) {
            throw GeminiException.MalformedJson(e.message ?: "could not parse review")
        }

        val review = AiReview(
            createdAt = System.currentTimeMillis(),
            periodStart = periodStart.toEpochDay(),
            periodEnd = today.toEpochDay(),
            json = raw,
        )
        val id = aiReviewRepository.insert(review)
        return review.copy(id = id)
    }

    fun parse(review: AiReview): WeeklyReviewDto? =
        runCatching { json.decodeFromString<WeeklyReviewDto>(review.json) }.getOrNull()

    private suspend fun gatherInput(start: LocalDate, end: LocalDate): WeeklyReviewInputDto {
        val targets = settingsRepository.targets.first()
        val profile = settingsRepository.profile.first()
        val weights = weightRepository.observeAll().first()
        val weightByDate = weights.associateBy { LocalDate.ofEpochDay(it.date) }

        val foodCounts = mutableMapOf<String, Int>()
        val days = mutableListOf<DailySummaryDto>()

        var date = start
        while (!date.isAfter(end)) {
            val meals = mealRepository.getMealsForDay(date)
            val items = meals.flatMap { it.items }
            items.forEach { item ->
                foodCounts[item.name] = (foodCounts[item.name] ?: 0) + 1
            }
            val activity = healthRepository.dailyActivity(date)

            days += DailySummaryDto(
                date = date.toString(),
                kcal = items.sumOf { it.kcal }.roundToInt(),
                proteinG = items.sumOf { it.proteinG }.roundToInt(),
                carbsG = items.sumOf { it.carbsG }.roundToInt(),
                fatG = items.sumOf { it.fatG }.roundToInt(),
                fiberG = items.sumOf { it.fiberG }.roundToInt(),
                steps = activity.steps,
                activeKcal = activity.activeKcal.roundToInt(),
                weightKg = weightByDate[date]?.kg,
            )
            date = date.plusDays(1)
        }

        val weighIns = weights
            .map { WeighIn(LocalDate.ofEpochDay(it.date), it.kg) }
            .filter { it.date >= start && it.date <= end }

        return WeeklyReviewInputDto(
            days = days,
            calorieTarget = targets.calorieTarget,
            proteinTarget = targets.proteinTarget,
            goal = profile.goal.name,
            weeklyRateKg = profile.weeklyRateKg,
            currentWeightKg = weighIns.lastOrNull()?.kg ?: profile.currentWeightKg,
            targetWeightKg = profile.targetWeightKg,
            movingAverageChangeKg = WeightStats.trendChangeKg(weighIns),
            topFoods = foodCounts.entries.sortedByDescending { it.value }.take(10).map { it.key },
        )
    }
}
