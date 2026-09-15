package com.personal.calorietracker.ui.activity

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.platform.LocalContext
import androidx.health.connect.client.PermissionController
import com.personal.calorietracker.health.HealthConnectAvailability
import com.personal.calorietracker.health.StepsByDay
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityScreen(viewModel: ActivityViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { granted -> viewModel.onPermissionsResult(granted) }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = viewModel::refresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when {
                state.availability == HealthConnectAvailability.NOT_INSTALLED -> item {
                    SetupCard(
                        title = "Health Connect is not installed",
                        body = "Install Health Connect from the Play Store, then open Samsung Health and turn on " +
                            "Health Connect sharing.",
                        buttonLabel = "Open Play Store",
                        onClick = { context.openHealthConnectListing() },
                    )
                }

                state.availability == HealthConnectAvailability.UPDATE_REQUIRED -> item {
                    SetupCard(
                        title = "Health Connect needs an update",
                        body = "Update Health Connect from the Play Store to continue.",
                        buttonLabel = "Open Play Store",
                        onClick = { context.openHealthConnectListing() },
                    )
                }

                !state.hasPermissions -> item {
                    SetupCard(
                        title = "Permission needed",
                        body = "Allow this app to read your steps, calories, workouts and weight from " +
                            "Health Connect.",
                        buttonLabel = "Grant permissions",
                        onClick = { permissionLauncher.launch(viewModel.permissions) },
                    )
                }

                else -> {
                    item { StepsCard(steps = state.today.steps, goal = state.stepGoal) }
                    item { CaloriesCard(active = state.today.activeKcal, total = state.today.totalKcal) }
                    item { WorkoutsCard(state) }
                    item { WeekStepsChart(state.weekSteps) }
                    item {
                        Text(
                            "Samsung Health may sync with a delay. Open Samsung Health to force a sync.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    item {
                        state.lastUpdated?.let {
                            Text(
                                "Last updated ${it.format(DateTimeFormatter.ofPattern("HH:mm"))}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupCard(title: String, body: String, buttonLabel: String, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onClick) { Text(buttonLabel) }
        }
    }
}

@Composable
private fun StepsCard(steps: Long, goal: Int) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Steps", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text("$steps", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("of $goal", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            val progress = if (goal > 0) (steps.toFloat() / goal).coerceIn(0f, 1f) else 0f
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(8.dp),
            )
        }
    }
}

@Composable
private fun CaloriesCard(active: Double, total: Double) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("Active", style = MaterialTheme.typography.bodySmall)
                Text("${active.roundToInt()} kcal", style = MaterialTheme.typography.titleLarge)
            }
            Column {
                Text("Total burned", style = MaterialTheme.typography.bodySmall)
                Text("${total.roundToInt()} kcal", style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

@Composable
private fun WorkoutsCard(state: ActivityUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Today's workouts", style = MaterialTheme.typography.titleMedium)
            if (state.workouts.isEmpty()) {
                Text("No workouts recorded today.", style = MaterialTheme.typography.bodySmall)
            } else {
                state.workouts.forEach { workout ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(workout.title, style = MaterialTheme.typography.bodyMedium)
                        Text("${workout.durationMinutes} min", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekStepsChart(weekSteps: List<StepsByDay>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Last 7 days", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            val maxSteps = (weekSteps.maxOfOrNull { it.steps } ?: 0L).coerceAtLeast(1L)
            Row(
                modifier = Modifier.fillMaxWidth().height(120.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom,
            ) {
                weekSteps.forEach { day ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val fraction = (day.steps.toFloat() / maxSteps).coerceIn(0.02f, 1f)
                        Box(
                            modifier = Modifier
                                .width(24.dp)
                                .height((90 * fraction).dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.primary),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            day.date.format(DateTimeFormatter.ofPattern("EEE")).take(1),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
    }
}

private fun android.content.Context.openHealthConnectListing() {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        data = Uri.parse("market://details?id=com.google.android.apps.healthdata")
        setPackage("com.android.vending")
    }
    runCatching { startActivity(intent) }
}
