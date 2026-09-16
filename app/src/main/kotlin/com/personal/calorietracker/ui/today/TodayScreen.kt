package com.personal.calorietracker.ui.today

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.personal.calorietracker.ui.common.AnimatedCounter
import com.personal.calorietracker.ui.common.CalorieRing
import java.io.File
import com.personal.calorietracker.data.local.entity.FoodItem
import com.personal.calorietracker.data.local.entity.MealEntry
import com.personal.calorietracker.data.local.entity.MealType
import com.personal.calorietracker.data.local.entity.MealWithItems
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    onAddFood: () -> Unit = {},
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val message by viewModel.message.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var copyTargetMealId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    copyTargetMealId?.let { mealId ->
        CopyToDateDialog(
            onDismiss = { copyTargetMealId = null },
            onConfirm = { date ->
                viewModel.copyMealToDate(mealId, date)
                copyTargetMealId = null
            },
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddFood,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Add food") },
            )
        },
    ) { padding ->
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            DateSelector(
                date = state.date,
                onPrevious = { viewModel.selectDate(state.date.minusDays(1)) },
                onNext = { viewModel.selectDate(state.date.plusDays(1)) },
            )
        }
        item {
            CalorieRingCard(
                eatenKcal = state.eatenKcal,
                targetKcal = state.targets.calorieTarget,
                remainingKcal = state.remainingKcal,
            )
        }
        if (state.activeKcal > 0) {
            item {
                ExerciseRow(
                    activeKcal = state.activeKcal,
                    addedBackKcal = state.addedBackKcal,
                    percent = state.exerciseAddBackPercent,
                )
            }
        }
        item {
            MacroBarsCard(
                proteinEaten = state.eatenProteinG, proteinTarget = state.targets.proteinTarget,
                carbsEaten = state.eatenCarbsG, carbsTarget = state.targets.carbTarget,
                fatEaten = state.eatenFatG, fatTarget = state.targets.fatTarget,
            )
        }
        val grouped = state.meals.groupBy { it.meal.mealType }
        for (mealType in MealType.entries) {
            val mealsForType = grouped[mealType].orEmpty()
            if (mealsForType.isNotEmpty()) {
                item {
                    Text(
                        text = mealType.name.lowercase().replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                items(mealsForType, key = { it.meal.id }) { mealWithItems ->
                    SwipeToDeleteMealCard(
                        mealWithItems = mealWithItems,
                        onDelete = { viewModel.deleteMeal(mealWithItems.meal) },
                        onRepeat = { viewModel.repeatMeal(mealWithItems.meal.id) },
                        onCopyToDate = { copyTargetMealId = mealWithItems.meal.id },
                    )
                }
            }
        }
        if (state.meals.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("No meals logged yet today.", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CopyToDateDialog(onDismiss: () -> Unit, onConfirm: (java.time.LocalDate) -> Unit) {
    val datePickerState = rememberDatePickerState()

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        onConfirm(
                            java.time.Instant.ofEpochMilli(millis)
                                .atZone(java.time.ZoneOffset.UTC)
                                .toLocalDate(),
                        )
                    } else {
                        onDismiss()
                    }
                },
            ) {
                Text("Copy")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) {
        DatePicker(state = datePickerState)
    }
}

@Composable
private fun DateSelector(date: java.time.LocalDate, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous day")
        }
        Text(
            text = date.format(DateTimeFormatter.ofPattern("EEE, MMM d")),
            style = MaterialTheme.typography.titleMedium,
        )
        IconButton(onClick = onNext) {
            Icon(Icons.Filled.ChevronRight, contentDescription = "Next day")
        }
    }
}

@Composable
private fun CalorieRingCard(eatenKcal: Int, targetKcal: Int, remainingKcal: Int) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val progress = if (targetKcal > 0) eatenKcal.toFloat() / targetKcal else 0f
            CalorieRing(progress = progress) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AnimatedCounter(
                        value = eatenKcal,
                        style = MaterialTheme.typography.displaySmall,
                    )
                    Text(text = "of $targetKcal kcal", style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (remainingKcal >= 0) "$remainingKcal kcal left" else "${-remainingKcal} kcal over",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (remainingKcal >= 0) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
        }
    }
}

@Composable
private fun ExerciseRow(activeKcal: Int, addedBackKcal: Int, percent: Int) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Exercise", style = MaterialTheme.typography.bodyLarge)
                Text("$activeKcal kcal burned", style = MaterialTheme.typography.bodySmall)
            }
            Text("+$addedBackKcal kcal ($percent%)", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun MacroBarsCard(
    proteinEaten: Int, proteinTarget: Int,
    carbsEaten: Int, carbsTarget: Int,
    fatEaten: Int, fatTarget: Int,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MacroBarRow("Protein", proteinEaten, proteinTarget, MaterialTheme.colorScheme.primary)
            MacroBarRow("Carbs", carbsEaten, carbsTarget, MaterialTheme.colorScheme.secondary)
            MacroBarRow("Fat", fatEaten, fatTarget, MaterialTheme.colorScheme.tertiary)
        }
    }
}

@Composable
private fun MacroBarRow(label: String, eaten: Int, target: Int, color: Color) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text("$eaten / $target g", style = MaterialTheme.typography.bodySmall)
        }
        Spacer(modifier = Modifier.height(6.dp))
        val target01 = if (target > 0) (eaten.toFloat() / target).coerceIn(0f, 1f) else 0f
        val animatedProgress by animateFloatAsState(
            targetValue = target01,
            animationSpec = tween(durationMillis = 800),
            label = "macroBar",
        )
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.15f),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteMealCard(
    mealWithItems: MealWithItems,
    onDelete: () -> Unit,
    onRepeat: () -> Unit,
    onCopyToDate: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else {
                false
            }
        },
    )
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onErrorContainer)
            }
        },
    ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp).animateContentSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            mealWithItems.meal.photoUris.firstOrNull()?.let { photoPath ->
                                AsyncImage(
                                    model = File(photoPath),
                                    contentDescription = "Meal photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                )
                                Spacer(modifier = Modifier.size(12.dp))
                            }
                            Column {
                                val totalKcal = mealWithItems.items.sumOf { it.kcal }.roundToInt()
                                Text("$totalKcal kcal", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${mealWithItems.items.size} item${if (mealWithItems.items.size == 1) "" else "s"}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                        Icon(
                            if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                        )
                    }
                    if (expanded) {
                        Spacer(modifier = Modifier.height(8.dp))
                        mealWithItems.items.forEach { item -> FoodItemRow(item) }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = onRepeat) { Text("Repeat meal") }
                            TextButton(onClick = onCopyToDate) { Text("Copy to date") }
                        }
                    }
                }
            }
    }
}

@Composable
private fun FoodItemRow(item: FoodItem) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("${item.name} (${item.grams.roundToInt()}g)", style = MaterialTheme.typography.bodyMedium)
        Text("${item.kcal.roundToInt()} kcal", style = MaterialTheme.typography.bodyMedium)
    }
}
