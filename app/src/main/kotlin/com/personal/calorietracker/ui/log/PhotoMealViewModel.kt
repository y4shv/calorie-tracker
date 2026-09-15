package com.personal.calorietracker.ui.log

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.calorietracker.ai.PhotoMealAnalyzer
import com.personal.calorietracker.ai.model.ClarifyingQuestion
import com.personal.calorietracker.ai.model.FoodItemEstimate
import com.personal.calorietracker.data.local.entity.MealSource
import com.personal.calorietracker.data.local.entity.MealType
import com.personal.calorietracker.data.repository.ReviewSession
import com.personal.calorietracker.data.repository.ReviewSessionStore
import com.personal.calorietracker.util.MealPhotoStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class PhotoMealUiState(
    val photoPaths: List<String> = emptyList(),
    val note: String = "",
    val mealType: MealType = mealTypeForNow(),
    val isAnalyzing: Boolean = false,
    val questions: List<ClarifyingQuestion> = emptyList(),
    val answers: Map<String, String> = emptyMap(),
    val needMorePhotos: Boolean = false,
    val morePhotosReason: String = "",
    val error: String? = null,
    val readyForReview: Boolean = false,
) {
    val canAddMorePhotos: Boolean get() = photoPaths.size < MAX_PHOTOS
    val allQuestionsAnswered: Boolean get() = questions.all { answers.containsKey(it.id) }

    companion object {
        const val MAX_PHOTOS = 4
    }
}

@HiltViewModel
class PhotoMealViewModel @Inject constructor(
    private val analyzer: PhotoMealAnalyzer,
    private val mealPhotoStore: MealPhotoStore,
    private val reviewSessionStore: ReviewSessionStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PhotoMealUiState())
    val uiState: StateFlow<PhotoMealUiState> = _uiState.asStateFlow()

    private var stepAJson: String? = null

    fun addPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val room = PhotoMealUiState.MAX_PHOTOS - _uiState.value.photoPaths.size
            val imported = uris.take(room).mapNotNull { mealPhotoStore.importPhoto(it) }
            if (imported.isEmpty()) {
                _uiState.value = _uiState.value.copy(error = "Could not read those photos")
                return@launch
            }
            _uiState.value = _uiState.value.copy(photoPaths = _uiState.value.photoPaths + imported)
        }
    }

    /** The camera writes straight into app-private storage, so its file is already in place. */
    fun addCapturedPhoto(path: String) {
        if (!_uiState.value.canAddMorePhotos) return
        _uiState.value = _uiState.value.copy(photoPaths = _uiState.value.photoPaths + path)
    }

    /** Creates the file the camera will write into, and the Uri to hand it. */
    fun createCaptureTarget(): Pair<File, Uri> = mealPhotoStore.createCaptureTarget()

    fun discardCapture(path: String) = mealPhotoStore.delete(path)

    fun removePhoto(path: String) {
        mealPhotoStore.delete(path)
        _uiState.value = _uiState.value.copy(photoPaths = _uiState.value.photoPaths - path)
    }

    fun onNoteChange(value: String) {
        _uiState.value = _uiState.value.copy(note = value)
    }

    fun onMealTypeChange(value: MealType) {
        _uiState.value = _uiState.value.copy(mealType = value)
    }

    fun onAnswer(questionId: String, option: String) {
        _uiState.value = _uiState.value.copy(answers = _uiState.value.answers + (questionId to option))
    }

    /** Step A. Re-running it after adding photos is how "needs more photos" gets resolved. */
    fun analyze() {
        val state = _uiState.value
        if (state.photoPaths.isEmpty()) {
            _uiState.value = state.copy(error = "Add at least one photo")
            return
        }
        _uiState.value = state.copy(isAnalyzing = true, error = null, questions = emptyList(), answers = emptyMap())
        viewModelScope.launch {
            try {
                val result = analyzer.analyzePhotos(state.photoPaths, state.note)
                stepAJson = result.rawJson
                val parsed = result.parsed

                when {
                    parsed.needMorePhotos -> _uiState.value = _uiState.value.copy(
                        isAnalyzing = false,
                        needMorePhotos = true,
                        morePhotosReason = parsed.morePhotosReason,
                    )

                    parsed.clarifyingQuestions.isNotEmpty() -> _uiState.value = _uiState.value.copy(
                        isAnalyzing = false,
                        needMorePhotos = false,
                        questions = parsed.clarifyingQuestions,
                    )

                    else -> {
                        handOffToReview(parsed.items, parsed.confidence)
                        _uiState.value = _uiState.value.copy(isAnalyzing = false, readyForReview = true)
                    }
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isAnalyzing = false, error = e.message ?: "Analysis failed")
            }
        }
    }

    /** Step B: send the answers back and take the refined result to the review screen. */
    fun submitAnswers() {
        val state = _uiState.value
        val rawStepA = stepAJson ?: return
        val answers = state.questions.mapNotNull { question ->
            state.answers[question.id]?.let { question.question to it }
        }
        _uiState.value = state.copy(isAnalyzing = true, error = null)
        viewModelScope.launch {
            try {
                val result = analyzer.refineWithAnswers(state.photoPaths, rawStepA, answers, state.note)
                handOffToReview(result.parsed.items, result.parsed.confidence)
                _uiState.value = _uiState.value.copy(
                    isAnalyzing = false,
                    questions = emptyList(),
                    readyForReview = true,
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isAnalyzing = false, error = e.message ?: "Refinement failed")
            }
        }
    }

    fun consumeReadyForReview() {
        _uiState.value = _uiState.value.copy(readyForReview = false)
    }

    fun consumeError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun reset() {
        stepAJson = null
        _uiState.value = PhotoMealUiState()
    }

    private fun handOffToReview(items: List<FoodItemEstimate>, confidence: String) {
        val state = _uiState.value
        reviewSessionStore.set(
            ReviewSession(
                mealType = state.mealType,
                source = MealSource.PHOTO,
                items = items,
                confidence = confidence,
                note = state.note.takeIf { it.isNotBlank() },
                photoUris = state.photoPaths,
            ),
        )
    }
}
