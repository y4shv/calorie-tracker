package com.personal.calorietracker.ai

import com.personal.calorietracker.ai.dto.PhotoMealParseResponseDto
import com.personal.calorietracker.ai.model.ClarifyingQuestion
import com.personal.calorietracker.ai.model.FoodItemEstimate
import com.personal.calorietracker.ai.model.MealParseResult
import com.personal.calorietracker.data.repository.SavedFoodRepository
import com.personal.calorietracker.util.MealPhotoStore
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Holds the raw step A response so step B can send it back to Gemini verbatim. */
data class PhotoAnalysisResult(
    val parsed: MealParseResult,
    val rawJson: String,
)

@Singleton
class PhotoMealAnalyzer @Inject constructor(
    private val geminiClient: GeminiClient,
    private val savedFoodRepository: SavedFoodRepository,
    private val mealPhotoStore: MealPhotoStore,
    private val json: Json,
) {
    /** Step A: identify foods and estimate portions from the photos. */
    suspend fun analyzePhotos(photoPaths: List<String>, note: String): PhotoAnalysisResult {
        val savedFoods = savedFoodRepository.getAllOnce()
        val prompt = Prompts.buildPhotoStepAPrompt(note, savedFoods)

        val raw = geminiClient.generateContent(
            parts = imageParts(photoPaths) + GeminiInputPart.Text(prompt),
            responseSchema = Prompts.PHOTO_SCHEMA,
            systemInstruction = Prompts.PHOTO_STEP_A_SYSTEM_INSTRUCTION,
        )
        return PhotoAnalysisResult(parsed = raw.toParseResult(), rawJson = raw)
    }

    /** Step B: refine the step A estimate using the user's answers. */
    suspend fun refineWithAnswers(
        photoPaths: List<String>,
        stepAJson: String,
        answers: List<Pair<String, String>>,
        note: String,
    ): PhotoAnalysisResult {
        val prompt = Prompts.buildPhotoStepBPrompt(stepAJson, answers, note)

        val raw = geminiClient.generateContent(
            parts = imageParts(photoPaths) + GeminiInputPart.Text(prompt),
            responseSchema = Prompts.PHOTO_SCHEMA,
            systemInstruction = Prompts.PHOTO_STEP_B_SYSTEM_INSTRUCTION,
        )
        return PhotoAnalysisResult(parsed = raw.toParseResult(), rawJson = raw)
    }

    private suspend fun imageParts(photoPaths: List<String>): List<GeminiInputPart> =
        photoPaths.mapNotNull { path ->
            mealPhotoStore.toBase64Jpeg(path)?.let { GeminiInputPart.ImageJpegBase64(it) }
        }

    private fun String.toParseResult(): MealParseResult {
        val dto = try {
            json.decodeFromString<PhotoMealParseResponseDto>(this)
        } catch (e: Exception) {
            throw GeminiException.MalformedJson(e.message ?: "could not parse response")
        }

        return MealParseResult(
            items = dto.items.map { item ->
                FoodItemEstimate(
                    id = UUID.randomUUID().toString(),
                    name = item.name,
                    grams = item.estimatedGrams,
                    kcal = item.kcal,
                    proteinG = item.proteinG,
                    carbsG = item.carbsG,
                    fatG = item.fatG,
                    fiberG = item.fiberG,
                    gramsRangeLow = item.gramsRangeLow.takeIf { it > 0 },
                    gramsRangeHigh = item.gramsRangeHigh.takeIf { it > 0 },
                )
            },
            confidence = dto.confidence,
            clarifyingQuestions = dto.clarifyingQuestions.map {
                ClarifyingQuestion(id = it.id, question = it.question, options = it.options)
            },
            needMorePhotos = dto.needMorePhotos,
            morePhotosReason = dto.morePhotosReason,
        )
    }
}
