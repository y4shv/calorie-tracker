package com.personal.calorietracker.ai

import com.personal.calorietracker.data.remote.model.GeminiContent
import com.personal.calorietracker.data.remote.model.GeminiPart
import com.personal.calorietracker.data.remote.model.GenerateContentRequest
import com.personal.calorietracker.data.remote.model.GenerateContentResponse
import com.personal.calorietracker.data.remote.model.GenerationConfig
import com.personal.calorietracker.data.remote.model.InlineData
import com.personal.calorietracker.data.repository.SettingsRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.utils.io.errors.IOException
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

/** One part of a Gemini request: plain text, or a base64 JPEG image. */
sealed class GeminiInputPart {
    data class Text(val text: String) : GeminiInputPart()
    data class ImageJpegBase64(val base64: String) : GeminiInputPart()
}

@Singleton
class GeminiClient @Inject constructor(
    private val httpClient: HttpClient,
    private val settingsRepository: SettingsRepository,
    private val json: Json,
) {
    /** Sends one generateContent call and returns the raw JSON text from the first candidate. */
    suspend fun generateContent(
        parts: List<GeminiInputPart>,
        responseSchema: JsonElement,
        systemInstruction: String? = null,
        temperature: Double? = null,
    ): String {
        val apiKey = settingsRepository.getApiKey()?.takeIf { it.isNotBlank() } ?: throw GeminiException.MissingApiKey
        val model = settingsRepository.settings.first().geminiModel

        val request = GenerateContentRequest(
            contents = listOf(
                GeminiContent(
                    parts = parts.map {
                        when (it) {
                            is GeminiInputPart.Text -> GeminiPart(text = it.text)
                            is GeminiInputPart.ImageJpegBase64 ->
                                GeminiPart(inlineData = InlineData(mimeType = "image/jpeg", data = it.base64))
                        }
                    },
                ),
            ),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                responseSchema = responseSchema,
                temperature = temperature,
            ),
            systemInstruction = systemInstruction?.let { GeminiContent(parts = listOf(GeminiPart(text = it))) },
        )

        val response = try {
            httpClient.post {
                // The key goes in a header, not the query string, so it stays out of any URL logging.
                url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
                header("x-goog-api-key", apiKey)
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        } catch (e: IOException) {
            throw GeminiException.NoNetwork
        } catch (e: Exception) {
            throw GeminiException.NoNetwork
        }

        when (response.status) {
            HttpStatusCode.TooManyRequests -> throw GeminiException.QuotaExceeded
            HttpStatusCode.BadRequest, HttpStatusCode.Forbidden, HttpStatusCode.Unauthorized -> {
                val bodyText = runCatching { response.body<String>() }.getOrDefault("")
                throw GeminiException.InvalidKeyOrModel(bodyText.take(200))
            }
            else -> {}
        }

        val parsed = try {
            response.body<GenerateContentResponse>()
        } catch (e: Exception) {
            throw GeminiException.MalformedJson(e.message ?: "unknown parse error")
        }

        if (!response.status.isSuccess()) {
            val msg = parsed.error?.message ?: "HTTP ${response.status.value}"
            throw GeminiException.Unknown(msg)
        }

        val text = parsed.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            ?: throw GeminiException.MalformedJson("No content in response")
        return text
    }

    /** Makes a tiny request to verify the API key and model are valid. */
    suspend fun testConnection(): Result<Unit> = runCatching {
        val schema = buildJsonObject {
            put("type", "OBJECT")
            put(
                "properties",
                buildJsonObject {
                    put("ok", buildJsonObject { put("type", "BOOLEAN") })
                },
            )
        }
        generateContent(
            parts = listOf(GeminiInputPart.Text("Reply with {\"ok\": true}")),
            responseSchema = schema,
        )
    }
}
