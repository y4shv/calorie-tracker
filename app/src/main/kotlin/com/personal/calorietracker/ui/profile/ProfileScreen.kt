package com.personal.calorietracker.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.personal.calorietracker.data.datastore.ActivityLevel
import com.personal.calorietracker.data.datastore.Goal
import com.personal.calorietracker.data.datastore.Sex

@Composable
fun ProfileScreen(
    isOnboarding: Boolean,
    onDone: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.saved) {
        if (state.saved) {
            viewModel.consumeSaved()
            onDone()
        }
    }
    LaunchedEffect(state.error) {
        state.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeError()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                if (isOnboarding) "Set up your profile" else "Your profile",
                style = MaterialTheme.typography.headlineSmall,
            )
            if (isOnboarding) {
                Text(
                    "This sets your calorie and macro targets. You can change any of it later in Settings.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(state.age, viewModel::onAgeChange, "Age", Modifier.weight(1f))
                NumberField(state.heightCm, viewModel::onHeightChange, "Height cm", Modifier.weight(1f))
            }

            Text("Sex", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Sex.entries.forEach { option ->
                    FilterChip(
                        selected = state.sex == option,
                        onClick = { viewModel.onSexChange(option) },
                        label = { Text(option.name.lowercase().replaceFirstChar { it.uppercase() }) },
                    )
                }
            }

            NumberField(state.currentWeightKg, viewModel::onWeightChange, "Current weight kg", Modifier.fillMaxWidth())

            EnumDropdown(
                label = "Activity level",
                selected = state.activityLevel,
                options = ActivityLevel.entries,
                display = { it.displayName() },
                onSelected = viewModel::onActivityLevelChange,
            )

            Text("Goal", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Goal.entries.forEach { option ->
                    FilterChip(
                        selected = state.goal == option,
                        onClick = { viewModel.onGoalChange(option) },
                        label = { Text(option.name.lowercase().replaceFirstChar { it.uppercase() }) },
                    )
                }
            }

            if (state.goal != Goal.MAINTAIN) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(
                        state.targetWeightKg,
                        viewModel::onTargetWeightChange,
                        "Target weight kg",
                        Modifier.weight(1f),
                    )
                    NumberField(
                        state.weeklyRateKg,
                        viewModel::onWeeklyRateChange,
                        "kg per week",
                        Modifier.weight(1f),
                    )
                }
            }

            HorizontalDivider()

            state.preview?.let { preview ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Your targets", style = MaterialTheme.typography.titleMedium)
                        Text("BMR ${preview.bmr} kcal · TDEE ${preview.tdee} kcal", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "${preview.calorieTarget} kcal per day",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            "Protein ${preview.proteinTarget} g · Carbs ${preview.carbTarget} g · " +
                                "Fat ${preview.fatTarget} g",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                preview.warnings.forEach { warning ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        ),
                    ) {
                        Text(warning, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Set targets manually", style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = state.targetsManuallyOverridden,
                    onCheckedChange = viewModel::onOverrideToggle,
                )
            }

            if (state.targetsManuallyOverridden) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(
                        state.manualCalorieTarget,
                        viewModel::onManualCalorieChange,
                        "kcal target",
                        Modifier.weight(1f),
                    )
                    NumberField(
                        state.manualProteinTarget,
                        viewModel::onManualProteinChange,
                        "Protein g target",
                        Modifier.weight(1f),
                    )
                }
            }

            Button(onClick = viewModel::save, modifier = Modifier.fillMaxWidth()) {
                Text(if (isOnboarding) "Get started" else "Save")
            }
        }
    }
}

@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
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
private fun <T> EnumDropdown(
    label: String,
    selected: T,
    options: List<T>,
    display: (T) -> String,
    onSelected: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = display(selected),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(display(option)) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

private fun ActivityLevel.displayName(): String = when (this) {
    ActivityLevel.SEDENTARY -> "Sedentary (little exercise)"
    ActivityLevel.LIGHT -> "Light (1-3 days a week)"
    ActivityLevel.MODERATE -> "Moderate (3-5 days a week)"
    ActivityLevel.ACTIVE -> "Active (6-7 days a week)"
    ActivityLevel.VERY_ACTIVE -> "Very active (hard daily training)"
}
