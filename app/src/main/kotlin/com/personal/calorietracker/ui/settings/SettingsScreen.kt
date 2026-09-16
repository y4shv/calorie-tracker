package com.personal.calorietracker.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun SettingsScreen(
    onOpenHealthDebug: () -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    var keyVisible by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.backupMessage) {
        state.backupMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeBackupMessage()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(padding)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OutlinedButton(onClick = onOpenProfile, modifier = Modifier.fillMaxWidth()) {
            Text("Profile and targets")
        }

        HorizontalDivider()

        Text("Gemini", style = MaterialTheme.typography.titleLarge)

        OutlinedTextField(
            value = state.apiKey,
            onValueChange = viewModel::onApiKeyChange,
            label = { Text("API key") },
            singleLine = true,
            visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { keyVisible = !keyVisible }) {
                    Icon(
                        if (keyVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = "Toggle key visibility",
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = state.model,
            onValueChange = viewModel::onModelChange,
            label = { Text("Model") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Button(onClick = viewModel::testApiKey, enabled = state.testStatus != TestKeyStatus.TESTING) {
                Text("Test API key")
            }
            if (state.testStatus == TestKeyStatus.TESTING) {
                CircularProgressIndicator(modifier = Modifier.padding(start = 12.dp).size(20.dp))
            }
        }
        state.testMessage?.let { msg ->
            val color = if (state.testStatus == TestKeyStatus.SUCCESS) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.error
            }
            Text(msg, color = color, style = MaterialTheme.typography.bodySmall)
        }

        HorizontalDivider()

        Text("Exercise calories", style = MaterialTheme.typography.titleLarge)
        Text(
            "Add back ${state.exerciseAddBackPercent}% of active calories burned to today's budget",
            style = MaterialTheme.typography.bodyMedium,
        )
        Slider(
            value = state.exerciseAddBackPercent.toFloat(),
            onValueChange = { viewModel.onExerciseAddBackChange(it.toInt()) },
            valueRange = 0f..100f,
            steps = 9,
        )

        HorizontalDivider()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Write meals to Health Connect", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Saved meals are written as nutrition records",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Switch(
                checked = state.writeNutritionToHealthConnect,
                onCheckedChange = viewModel::onWriteNutritionToggle,
            )
        }

        OutlinedButton(onClick = onOpenHealthDebug, modifier = Modifier.fillMaxWidth()) {
            Text("Health Connect debug")
        }

        HorizontalDivider()

        RemindersSection(
            reminders = state.reminders,
            onReminderChange = viewModel::onReminderChange,
        )

        HorizontalDivider()

        BackupSection(
            onExportJson = viewModel::exportJson,
            onImportJson = viewModel::importJson,
            onExportCsv = viewModel::exportCsv,
        )
    }
    }
}
