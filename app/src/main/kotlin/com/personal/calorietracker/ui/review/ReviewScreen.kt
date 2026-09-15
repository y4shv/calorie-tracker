package com.personal.calorietracker.ui.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.hilt.navigation.compose.hiltViewModel
import com.personal.calorietracker.ai.model.FoodItemEstimate
import kotlin.math.roundToInt

@Composable
fun ReviewScreen(
    onSaved: () -> Unit,
    onBack: () -> Unit,
    viewModel: ReviewViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    if (state.isEmpty) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Nothing to review.")
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onBack) { Text("Back") }
            }
        }
        return
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { TotalsCard(state) }

            if (state.notes.isNotBlank()) {
                item {
                    Text(state.notes, style = MaterialTheme.typography.bodySmall)
                }
            }

            items(state.items, key = { it.id }) { item ->
                ReviewItemCard(
                    item = item,
                    onNameChange = { viewModel.onNameChange(item.id, it) },
                    onGramsChange = { viewModel.onGramsChange(item.id, it) },
                    onMacroChange = { macro, value -> viewModel.onMacroChange(item.id, macro, value) },
                    onDelete = { viewModel.deleteItem(item.id) },
                    onSaveToMyFoods = { viewModel.saveToMyFoods(item.id) },
                )
            }

            item {
                OutlinedButton(onClick = viewModel::addEmptyItem, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Add item")
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = viewModel::reanalyze,
                        enabled = !state.isReanalyzing,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (state.isReanalyzing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Re-analyze")
                        }
                    }
                    Button(onClick = viewModel::save, modifier = Modifier.weight(1f)) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
private fun TotalsCard(state: ReviewUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${state.totalKcal.roundToInt()} kcal",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                AssistChip(
                    onClick = {},
                    label = { Text("${state.confidence} confidence") },
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "P ${state.totalProtein.roundToInt()} g · " +
                    "C ${state.totalCarbs.roundToInt()} g · " +
                    "F ${state.totalFat.roundToInt()} g · " +
                    "Fiber ${state.totalFiber.roundToInt()} g",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun ReviewItemCard(
    item: FoodItemEstimate,
    onNameChange: (String) -> Unit,
    onGramsChange: (String) -> Unit,
    onMacroChange: (ReviewViewModel.Macro, String) -> Unit,
    onDelete: () -> Unit,
    onSaveToMyFoods: () -> Unit,
) {
    var gramsText by remember(item.id) { mutableStateOf(item.grams.roundToInt().toString()) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = if (item.assumed) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
        } else {
            CardDefaults.cardColors()
        },
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = item.name,
                    onValueChange = onNameChange,
                    label = { Text("Item") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onSaveToMyFoods) {
                    Icon(Icons.Filled.BookmarkAdd, contentDescription = "Save to My Foods")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete item")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = {
                        gramsText = it
                        onGramsChange(it)
                    },
                    label = { Text("Grams") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = item.kcal.roundToInt().toString(),
                    onValueChange = { onMacroChange(ReviewViewModel.Macro.KCAL, it) },
                    label = { Text("kcal") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                "P ${item.proteinG.roundToInt()} g · C ${item.carbsG.roundToInt()} g · " +
                    "F ${item.fatG.roundToInt()} g · Fiber ${item.fiberG.roundToInt()} g",
                style = MaterialTheme.typography.bodySmall,
            )

            if (item.gramsRangeLow != null && item.gramsRangeHigh != null) {
                Text(
                    "Estimated range: ${item.gramsRangeLow.roundToInt()}–${item.gramsRangeHigh.roundToInt()} g",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            if (item.assumed && !item.assumptionNote.isNullOrBlank()) {
                Text(
                    "Assumed: ${item.assumptionNote}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}
