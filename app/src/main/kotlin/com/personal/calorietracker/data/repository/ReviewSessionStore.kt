package com.personal.calorietracker.data.repository

import com.personal.calorietracker.ai.model.FoodItemEstimate
import com.personal.calorietracker.data.local.entity.MealSource
import com.personal.calorietracker.data.local.entity.MealType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** An AI estimate waiting to be reviewed and edited before it is saved. */
data class ReviewSession(
    val mealType: MealType,
    val source: MealSource,
    val items: List<FoodItemEstimate>,
    val confidence: String,
    val notes: String = "",
    val note: String? = null,
    val photoUris: List<String> = emptyList(),
    /** The original text description or photo note, so Re-analyze can run the same request again. */
    val originalDescription: String? = null,
)

/**
 * Hands a parse result from the analyze step to the review screen. The payload is too large and
 * too short-lived for navigation arguments, so it lives here until the review screen consumes it.
 */
@Singleton
class ReviewSessionStore @Inject constructor() {
    private val _session = MutableStateFlow<ReviewSession?>(null)
    val session: StateFlow<ReviewSession?> = _session.asStateFlow()

    fun set(session: ReviewSession) {
        _session.value = session
    }

    fun clear() {
        _session.value = null
    }
}
