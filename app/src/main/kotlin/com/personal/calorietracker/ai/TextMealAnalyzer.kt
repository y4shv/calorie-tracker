package com.personal.calorietracker.ai

import com.personal.calorietracker.ai.dto.TextMealParseResponseDto
import com.personal.calorietracker.ai.model.FoodItemEstimate
import com.personal.calorietracker.ai.model.MealParseResult
import com.personal.calorietracker.data.local.entity.SavedFood
import com.personal.calorietracker.data.repository.SavedFoodRepository
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TextMealAnalyzer @Inject constructor(
    private val geminiClient: GeminiClient,
    private val savedFoodRepository: SavedFoodRepository,
    private val json: Json,
) {
    suspend fun analyze(description: String): MealParseResult {
        val savedFoods = matchSavedFoods(description)
        val prompt = Prompts.buildTextMealPrompt(description, savedFoods)

        val raw = geminiClient.generateContent(
            parts = listOf(GeminiInputPart.Text(prompt)),
            responseSchema = Prompts.TEXT_MEAL_SCHEMA,
            systemInstruction = Prompts.TEXT_MEAL_SYSTEM_INSTRUCTION,
        )

        val dto = try {
            json.decodeFromString<TextMealParseResponseDto>(raw)
        } catch (e: Exception) {
            throw GeminiException.MalformedJson(e.message ?: "could not parse response")
        }

        return MealParseResult(
            items = dto.items.map { item ->
                FoodItemEstimate(
                    id = UUID.randomUUID().toString(),
                    name = item.name,
                    grams = item.grams,
                    kcal = item.kcal,
                    proteinG = item.proteinG,
                    carbsG = item.carbsG,
                    fatG = item.fatG,
                    fiberG = item.fiberG,
                    assumed = item.assumed,
                    assumptionNote = item.assumptionNote.takeIf { it.isNotBlank() },
                )
            },
            confidence = dto.confidence,
            notes = dto.notes,
        )
    }

    /** Finds saved foods whose name appears in the description, so their values can be reused. */
    private suspend fun matchSavedFoods(description: String): List<SavedFood> {
        val haystack = description.lowercase()
        return savedFoodRepository.getAllOnce().filter { food ->
            food.name.isNotBlank() && haystack.contains(food.name.lowercase())
        }
    }
}
