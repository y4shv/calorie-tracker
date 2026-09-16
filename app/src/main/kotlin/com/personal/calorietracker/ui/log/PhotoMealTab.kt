package com.personal.calorietracker.ui.log

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import java.io.File

@Composable
fun PhotoMealTab(
    viewModel: PhotoMealViewModel,
    snackbarHostState: SnackbarHostState,
    onNavigateToReview: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var pendingCapturePath by remember { mutableStateOf<String?>(null) }

    val pickPhotosLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(PhotoMealUiState.MAX_PHOTOS),
    ) { uris: List<Uri> -> viewModel.addPhotos(uris) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { success ->
        val path = pendingCapturePath
        if (success && path != null) {
            viewModel.addCapturedPhoto(path)
        } else if (path != null) {
            viewModel.discardCapture(path)
        }
        pendingCapturePath = null
    }

    LaunchedEffect(state.readyForReview) {
        if (state.readyForReview) {
            viewModel.consumeReadyForReview()
            onNavigateToReview()
        }
    }
    LaunchedEffect(state.error) {
        state.error?.let { error ->
            val action = snackbarHostState.showSnackbar(error, actionLabel = "Retry")
            viewModel.consumeError()
            if (action == SnackbarResult.ActionPerformed) viewModel.analyze()
        }
    }

    Column(
        modifier = Modifier
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Snap your meal", style = MaterialTheme.typography.titleLarge)

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Tips for a better estimate", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Include your hand or a spoon for scale, and take one photo from the top and one from the side.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        if (state.photoPaths.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.photoPaths, key = { it }) { path ->
                    Box {
                        AsyncImage(
                            model = File(path),
                            contentDescription = "Meal photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                        IconButton(
                            onClick = { viewModel.removePhoto(path) },
                            modifier = Modifier.align(Alignment.TopEnd),
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove photo")
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    pickPhotosLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                enabled = state.canAddMorePhotos,
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                Text(" Gallery")
            }
            OutlinedButton(
                onClick = {
                    val (file, uri) = viewModel.createCaptureTarget()
                    pendingCapturePath = file.absolutePath
                    takePictureLauncher.launch(uri)
                },
                enabled = state.canAddMorePhotos,
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                Text(" Camera")
            }
        }

        Text(
            "${state.photoPaths.size} of ${PhotoMealUiState.MAX_PHOTOS} photos",
            style = MaterialTheme.typography.bodySmall,
        )

        OutlinedTextField(
            value = state.note,
            onValueChange = viewModel::onNoteChange,
            label = { Text("Note (optional)") },
            modifier = Modifier.fillMaxWidth(),
        )

        MealTypeDropdown(selected = state.mealType, onSelected = viewModel::onMealTypeChange)

        if (state.needMorePhotos) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("More photos needed", style = MaterialTheme.typography.titleSmall)
                    Text(state.morePhotosReason, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (state.questions.isNotEmpty()) {
            Text("A few quick questions", style = MaterialTheme.typography.titleMedium)
            state.questions.forEach { question ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(question.question, style = MaterialTheme.typography.bodyMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(question.options) { option ->
                            FilterChip(
                                selected = state.answers[question.id] == option,
                                onClick = { viewModel.onAnswer(question.id, option) },
                                label = { Text(option) },
                            )
                        }
                    }
                }
            }
            Button(
                onClick = viewModel::submitAnswers,
                enabled = state.allQuestionsAnswered && !state.isAnalyzing,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (state.isAnalyzing) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text("Continue")
                }
            }
        } else {
            Button(
                onClick = viewModel::analyze,
                enabled = !state.isAnalyzing && state.photoPaths.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (state.isAnalyzing) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text(if (state.needMorePhotos) "Analyze again" else "Analyze")
                }
            }
        }

    }
}
