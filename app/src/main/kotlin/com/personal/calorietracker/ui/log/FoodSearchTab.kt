package com.personal.calorietracker.ui.log

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.personal.calorietracker.data.local.entity.FoodDbItem
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodSearchTab(viewModel: FoodSearchViewModel, snackbarHostState: SnackbarHostState) {
    val state by viewModel.uiState.collectAsState()
    val results by viewModel.results.collectAsState()
    val sheetState = rememberModalBottomSheetState()

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                label = { Text("Search foods") },
                placeholder = { Text("roti, dal, paneer…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            MealTypeDropdown(selected = state.mealType, onSelected = viewModel::onMealTypeChange)
        }

        if (state.query.isBlank()) {
            Text(
                "Your most logged foods",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        if (results.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    if (state.query.isBlank()) {
                        "Search for a food to log it in a couple of taps."
                    } else {
                        "Nothing matches \"${state.query}\". Try the Describe tab to let AI work it out."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(results, key = { it.id }) { food ->
                    FoodResultRow(food = food, onClick = { viewModel.select(food) })
                }
            }
        }
    }

    state.selected?.let { food ->
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissSheet,
            sheetState = sheetState,
        ) {
            PortionSheet(
                food = food,
                grams = state.selectedGrams,
                onGramsChange = viewModel::onGramsChange,
                onServingPicked = viewModel::onServingPicked,
                onAdd = viewModel::confirmAdd,
            )
        }
    }
}

@Composable
private fun FoodResultRow(food: FoodDbItem, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(food.name, style = MaterialTheme.typography.bodyLarge)
                val firstServing = food.servings.firstOrNull()
                Text(
                    if (firstServing != null) {
                        val kcal = (food.kcalPer100g * firstServing.grams / 100).roundToInt()
                        "${firstServing.label} · $kcal kcal"
                    } else {
                        "${food.kcalPer100g.roundToInt()} kcal per 100 g"
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(
                food.category,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PortionSheet(
    food: FoodDbItem,
    grams: String,
    onGramsChange: (String) -> Unit,
    onServingPicked: (Double) -> Unit,
    onAdd: () -> Unit,
) {
    val parsedGrams = grams.toDoubleOrNull() ?: 0.0
    val factor = parsedGrams / 100.0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp)
            .animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(food.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        if (food.servings.isNotEmpty()) {
            Text("Portion", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(food.servings) { serving ->
                    FilterChip(
                        selected = parsedGrams == serving.grams,
                        onClick = { onServingPicked(serving.grams) },
                        label = { Text(serving.label) },
                    )
                }
            }
        }

        OutlinedTextField(
            value = grams,
            onValueChange = onGramsChange,
            label = { Text("Grams") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "${(food.kcalPer100g * factor).roundToInt()} kcal",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "P ${(food.proteinPer100g * factor).roundToInt()} g · " +
                        "C ${(food.carbsPer100g * factor).roundToInt()} g · " +
                        "F ${(food.fatPer100g * factor).roundToInt()} g · " +
                        "Fiber ${(food.fiberPer100g * factor).roundToInt()} g",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) {
            Text("Add to log")
        }
        Spacer(Modifier.height(8.dp))
    }
}
