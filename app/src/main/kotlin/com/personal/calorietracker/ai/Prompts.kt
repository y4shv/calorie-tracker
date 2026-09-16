package com.personal.calorietracker.ai

import com.personal.calorietracker.data.local.entity.SavedFood
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.math.roundToInt

/**
 * Every Gemini prompt and response schema lives here so they can be tweaked without
 * touching the calling code. Schemas use the Gemini `responseSchema` dialect.
 */
object Prompts {

    // ---------------------------------------------------------------- 5.1 text meal parsing

    val TEXT_MEAL_SYSTEM_INSTRUCTION = """
        You are a nutrition estimation assistant. Split the meal into individual ingredients.
        Cooking fats (oil, ghee, butter) are separate items. 1 tbsp oil is about 13.5 g, 1 tsp is about 4.5 g.
        Use standard food composition values: USDA, plus the Indian Food Composition Tables (IFCT 2017) for Indian dishes.
        Assume cooked weights unless the user says raw.
        If a quantity is missing, assume a typical portion, set assumed=true, and explain the assumption in assumptionNote.
        If the user's saved foods are provided, use their values for matching foods.
    """.trimIndent()

    val TEXT_MEAL_SCHEMA: JsonElement = buildJsonObject {
        put("type", "OBJECT")
        put(
            "properties",
            buildJsonObject {
                put(
                    "items",
                    buildJsonObject {
                        put("type", "ARRAY")
                        put(
                            "items",
                            buildJsonObject {
                                put("type", "OBJECT")
                                put(
                                    "properties",
                                    buildJsonObject {
                                        put("name", stringSchema())
                                        put("grams", numberSchema())
                                        put("kcal", numberSchema())
                                        put("proteinG", numberSchema())
                                        put("carbsG", numberSchema())
                                        put("fatG", numberSchema())
                                        put("fiberG", numberSchema())
                                        put("assumed", booleanSchema())
                                        put("assumptionNote", stringSchema())
                                    },
                                )
                                put(
                                    "required",
                                    buildJsonArray {
                                        add("name"); add("grams"); add("kcal")
                                        add("proteinG"); add("carbsG"); add("fatG"); add("fiberG")
                                        add("assumed")
                                    },
                                )
                            },
                        )
                    },
                )
                put("totalKcal", numberSchema())
                put("confidence", enumSchema(listOf("high", "medium", "low")))
                put("notes", stringSchema())
            },
        )
        put("required", buildJsonArray { add("items"); add("totalKcal"); add("confidence") })
    }

    /** Builds the user-facing part of the text parse request, including any matching saved foods. */
    fun buildTextMealPrompt(description: String, savedFoods: List<SavedFood>): String = buildString {
        if (savedFoods.isNotEmpty()) {
            appendLine("The user's saved foods (values per 100 g). Use these values for matching foods:")
            savedFoods.forEach { food -> appendLine(food.asPromptLine()) }
            appendLine()
        }
        appendLine("Meal description:")
        append(description.trim())
    }

    // ---------------------------------------------------------------- 5.2 photo analysis, step A

    val PHOTO_STEP_A_SYSTEM_INSTRUCTION = """
        You are a nutrition estimation assistant looking at photos of a meal.
        Identify each food and estimate grams using visible scale references (hand, spoon, plate).
        Account for hidden oil and ghee in curries and sabzi.
        Give a grams range for each item via gramsRangeLow and gramsRangeHigh.
        Ask at most 3 clarifying questions, and only when the answer would change the total by more
        than 50 kcal. Each question gets 2 to 4 short options.
        Set needMorePhotos if portion size is impossible to judge, and say why in morePhotosReason.
    """.trimIndent()

    // ---------------------------------------------------------------- 5.3 photo analysis, step B

    val PHOTO_STEP_B_SYSTEM_INSTRUCTION = """
        You are a nutrition estimation assistant refining an earlier estimate of a meal photo.
        You are given your previous estimate and the user's answers to your clarifying questions.
        Apply the answers, correct the grams and macros accordingly, and return the refined result.
        Return an empty clarifyingQuestions list and set needMorePhotos to false.
        Account for hidden oil and ghee in curries and sabzi.
    """.trimIndent()

    val PHOTO_SCHEMA: JsonElement = buildJsonObject {
        put("type", "OBJECT")
        put(
            "properties",
            buildJsonObject {
                put(
                    "items",
                    buildJsonObject {
                        put("type", "ARRAY")
                        put(
                            "items",
                            buildJsonObject {
                                put("type", "OBJECT")
                                put(
                                    "properties",
                                    buildJsonObject {
                                        put("name", stringSchema())
                                        put("estimatedGrams", numberSchema())
                                        put("gramsRangeLow", numberSchema())
                                        put("gramsRangeHigh", numberSchema())
                                        put("kcal", numberSchema())
                                        put("proteinG", numberSchema())
                                        put("carbsG", numberSchema())
                                        put("fatG", numberSchema())
                                        put("fiberG", numberSchema())
                                    },
                                )
                                put(
                                    "required",
                                    buildJsonArray {
                                        add("name"); add("estimatedGrams")
                                        add("gramsRangeLow"); add("gramsRangeHigh"); add("kcal")
                                        add("proteinG"); add("carbsG"); add("fatG"); add("fiberG")
                                    },
                                )
                            },
                        )
                    },
                )
                put(
                    "clarifyingQuestions",
                    buildJsonObject {
                        put("type", "ARRAY")
                        put(
                            "items",
                            buildJsonObject {
                                put("type", "OBJECT")
                                put(
                                    "properties",
                                    buildJsonObject {
                                        put("id", stringSchema())
                                        put("question", stringSchema())
                                        put(
                                            "options",
                                            buildJsonObject {
                                                put("type", "ARRAY")
                                                put("items", stringSchema())
                                            },
                                        )
                                    },
                                )
                                put("required", buildJsonArray { add("id"); add("question"); add("options") })
                            },
                        )
                    },
                )
                put("needMorePhotos", booleanSchema())
                put("morePhotosReason", stringSchema())
                put("confidence", enumSchema(listOf("high", "medium", "low")))
            },
        )
        put("required", buildJsonArray { add("items"); add("needMorePhotos"); add("confidence") })
    }

    /** The text part sent alongside the images in step A. */
    fun buildPhotoStepAPrompt(note: String, savedFoods: List<SavedFood>): String = buildString {
        if (savedFoods.isNotEmpty()) {
            appendLine("The user's saved foods (values per 100 g). Use these values for matching foods:")
            savedFoods.forEach { food -> appendLine(food.asPromptLine()) }
            appendLine()
        }
        if (note.isBlank()) {
            append("Estimate the nutrition of the meal in these photos.")
        } else {
            appendLine("Estimate the nutrition of the meal in these photos.")
            appendLine("The user adds: ${note.trim()}")
        }
    }

    /** The text part sent alongside the images in step B: the step A result plus the user's answers. */
    fun buildPhotoStepBPrompt(stepAJson: String, answers: List<Pair<String, String>>, note: String): String =
        buildString {
            appendLine("Your previous estimate:")
            appendLine(stepAJson)
            appendLine()
            appendLine("The user's answers to your clarifying questions:")
            answers.forEach { (question, answer) -> appendLine("- $question -> $answer") }
            if (note.isNotBlank()) {
                appendLine()
                appendLine("The user also adds: ${note.trim()}")
            }
        }

    // ---------------------------------------------------------------- 5.4 weekly review

    fun weeklyReviewSystemInstruction(calorieFloor: Int): String = """
        You are a nutrition coach reviewing the user's last one to two weeks of logged data.
        Give at most 4 suggestions. Each must be specific and practical, and reference the user's
        actual foods where possible rather than generic advice.
        Set adjustTargets only if the data genuinely supports changing the targets, otherwise omit it.
        Never suggest a calorie target below $calorieFloor kcal, which is this user's floor of BMR or
        1200 kcal, whichever is higher.
        Be direct and concrete. Do not pad the summary with encouragement that says nothing.
    """.trimIndent()

    val WEEKLY_REVIEW_SCHEMA: JsonElement = buildJsonObject {
        put("type", "OBJECT")
        put(
            "properties",
            buildJsonObject {
                put("summary", stringSchema())
                put("wins", buildJsonObject { put("type", "ARRAY"); put("items", stringSchema()) })
                put("issues", buildJsonObject { put("type", "ARRAY"); put("items", stringSchema()) })
                put(
                    "suggestions",
                    buildJsonObject {
                        put("type", "ARRAY")
                        put(
                            "items",
                            buildJsonObject {
                                put("type", "OBJECT")
                                put(
                                    "properties",
                                    buildJsonObject {
                                        put("title", stringSchema())
                                        put("detail", stringSchema())
                                    },
                                )
                                put("required", buildJsonArray { add("title"); add("detail") })
                            },
                        )
                    },
                )
                put(
                    "adjustTargets",
                    buildJsonObject {
                        put("type", "OBJECT")
                        put("nullable", true)
                        put(
                            "properties",
                            buildJsonObject {
                                put("calorieTarget", numberSchema())
                                put("proteinTarget", numberSchema())
                                put("reason", stringSchema())
                            },
                        )
                    },
                )
            },
        )
        put("required", buildJsonArray { add("summary"); add("wins"); add("issues"); add("suggestions") })
    }

    fun buildWeeklyReviewPrompt(compactJson: String): String =
        "Here is the user's recent data as JSON:\n$compactJson"

    // ---------------------------------------------------------------- shared schema helpers

    private fun SavedFood.asPromptLine(): String =
        "- $name: ${kcalPer100g.roundToInt()} kcal, protein ${proteinPer100g.oneDp()} g, " +
            "carbs ${carbsPer100g.oneDp()} g, fat ${fatPer100g.oneDp()} g, fiber ${fiberPer100g.oneDp()} g"

    private fun stringSchema() = buildJsonObject { put("type", "STRING") }
    private fun numberSchema() = buildJsonObject { put("type", "NUMBER") }
    private fun booleanSchema() = buildJsonObject { put("type", "BOOLEAN") }
    private fun enumSchema(values: List<String>) = buildJsonObject {
        put("type", "STRING")
        put("enum", buildJsonArray { values.forEach { add(it) } })
    }

    private fun Double.oneDp(): String = ((this * 10).roundToInt() / 10.0).toString()
}
