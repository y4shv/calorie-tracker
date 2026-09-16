package com.personal.calorietracker.ui.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.personal.calorietracker.data.local.entity.MealType

private enum class LogTab(val label: String) {
    SEARCH("Search"),
    DESCRIBE("Describe"),
    PHOTO("Photo"),
    MANUAL("Manual"),
    MY_FOODS("My Foods"),
}

@Composable
fun LogScreen(
    onNavigateToReview: () -> Unit,
    manualViewModel: LogViewModel = hiltViewModel(),
    describeViewModel: DescribeMealViewModel = hiltViewModel(),
    photoViewModel: PhotoMealViewModel = hiltViewModel(),
    myFoodsViewModel: MyFoodsViewModel = hiltViewModel(),
    foodSearchViewModel: FoodSearchViewModel = hiltViewModel(),
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
                LogTab.entries.forEachIndexed { index, tab ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(tab.label) },
                    )
                }
            }
            when (LogTab.entries[selectedTab]) {
                LogTab.SEARCH -> FoodSearchTab(
                    viewModel = foodSearchViewModel,
                    snackbarHostState = snackbarHostState,
                )
                LogTab.DESCRIBE -> DescribeMealTab(
                    viewModel = describeViewModel,
                    snackbarHostState = snackbarHostState,
                    onNavigateToReview = onNavigateToReview,
                )
                LogTab.PHOTO -> PhotoMealTab(
                    viewModel = photoViewModel,
                    snackbarHostState = snackbarHostState,
                    onNavigateToReview = onNavigateToReview,
                )
                LogTab.MANUAL -> ManualAddTab(
                    viewModel = manualViewModel,
                    snackbarHostState = snackbarHostState,
                )
                LogTab.MY_FOODS -> MyFoodsTab(
                    viewModel = myFoodsViewModel,
                    snackbarHostState = snackbarHostState,
                )
            }
        }
    }
}

@Composable
private fun DescribeMealTab(
    viewModel: DescribeMealViewModel,
    snackbarHostState: SnackbarHostState,
    onNavigateToReview: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()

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
        Text("Describe your meal", style = MaterialTheme.typography.titleLarge)
        Text(
            "Include quantities where you can, e.g. \"200g rice, 150g dal with 1 tbsp oil, 2 rotis\".",
            style = MaterialTheme.typography.bodySmall,
        )

        OutlinedTextField(
            value = state.description,
            onValueChange = viewModel::onDescriptionChange,
            label = { Text("What did you eat?") },
            minLines = 4,
            modifier = Modifier.fillMaxWidth().height(140.dp),
        )

        MealTypeDropdown(selected = state.mealType, onSelected = viewModel::onMealTypeChange)

        Button(
            onClick = viewModel::analyze,
            enabled = !state.isAnalyzing,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (state.isAnalyzing) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text("Analyze")
            }
        }
    }
}

@Composable
private fun ManualAddTab(viewModel: LogViewModel, snackbarHostState: SnackbarHostState) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(state.saved) {
        if (state.saved) {
            snackbarHostState.showSnackbar("Meal saved")
            viewModel.consumeSavedFlag()
        }
    }
    LaunchedEffect(state.error) {
        state.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeError()
        }
    }

    Column(
        modifier = Modifier
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = state.name,
            onValueChange = viewModel::onNameChange,
            label = { Text("Name") },
            modifier = Modifier.fillMaxWidth(),
        )

        MealTypeDropdown(selected = state.mealType, onSelected = viewModel::onMealTypeChange)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(state.grams, viewModel::onGramsChange, "Grams", Modifier.weight(1f))
            NumberField(state.kcal, viewModel::onKcalChange, "kcal", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(state.proteinG, viewModel::onProteinChange, "Protein g", Modifier.weight(1f))
            NumberField(state.carbsG, viewModel::onCarbsChange, "Carbs g", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(state.fatG, viewModel::onFatChange, "Fat g", Modifier.weight(1f))
            NumberField(state.fiberG, viewModel::onFiberChange, "Fiber g", Modifier.weight(1f))
        }

        Button(onClick = viewModel::save, modifier = Modifier.fillMaxWidth()) {
            Text("Save")
        }
    }
}

@Composable
private fun NumberField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MealTypeDropdown(selected: MealType, onSelected: (MealType) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected.name.lowercase().replaceFirstChar { it.uppercase() },
            onValueChange = {},
            readOnly = true,
            label = { Text("Meal type") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            MealType.entries.forEach { type ->
                DropdownMenuItem(
                    text = { Text(type.name.lowercase().replaceFirstChar { it.uppercase() }) },
                    onClick = {
                        onSelected(type)
                        expanded = false
                    },
                )
            }
        }
    }
}
