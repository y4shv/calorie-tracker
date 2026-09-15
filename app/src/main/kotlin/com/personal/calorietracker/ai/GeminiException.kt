package com.personal.calorietracker.ai

sealed class GeminiException(message: String) : Exception(message) {
    object MissingApiKey : GeminiException("No Gemini API key set. Add one in Settings.")
    object NoNetwork : GeminiException("No network connection. Check your connection and try again.")
    object QuotaExceeded : GeminiException("Gemini quota exceeded. Try again later.")
    data class InvalidKeyOrModel(val detail: String) : GeminiException("Invalid API key or model: $detail")
    data class MalformedJson(val detail: String) : GeminiException("Gemini returned malformed JSON: $detail")
    data class Unknown(val detail: String) : GeminiException("Something went wrong: $detail")
}
