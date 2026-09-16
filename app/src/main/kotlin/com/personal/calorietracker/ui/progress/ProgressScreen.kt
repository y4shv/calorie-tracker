package com.personal.calorietracker.ui.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.personal.calorietracker.ai.dto.WeeklyReviewDto
import com.personal.calorietracker.domain.TrendPoint
import com.personal.calorietracker.domain.WeighIn
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun ProgressScreen(viewModel: ProgressViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                QuickAddWeightCard(
                    value = state.quickAddWeight,
                    onValueChange = viewModel::onQuickAddWeightChange,
                    onAdd = viewModel::addWeight,
                )
            }

            item { WeightChartCard(weighIns = state.weighIns, trend = state.trend) }

            item { WeeklyStatsCard(state) }

            item {
                Button(
                    onClick = viewModel::reviewMyWeek,
                    enabled = !state.isReviewing,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (state.isReviewing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Review my week")
                    }
                }
            }

            val review = state.selectedReview ?: state.latestReview
            if (review != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Your review", style = MaterialTheme.typography.titleMedium)
                        if (state.selectedReview != null) {
                            OutlinedButton(onClick = viewModel::closeReview) { Text("Latest") }
                        }
                    }
                }
                reviewCards(review, viewModel)
            }

            if (state.pastReviews.size > 1) {
                item { Text("Past reviews", style = MaterialTheme.typography.titleMedium) }
                items(state.pastReviews) { pastReview ->
                    val created = Instant.ofEpochMilli(pastReview.createdAt)
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("d MMM yyyy"))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.openReview(pastReview) },
                    ) {
                        Text(created, modifier = Modifier.padding(12.dp))
                    }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.reviewCards(
    review: WeeklyReviewDto,
    viewModel: ProgressViewModel,
) {
    if (review.summary.isNotBlank()) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(review.summary, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }

    if (review.wins.isNotEmpty()) {
        item { BulletCard(title = "Wins", lines = review.wins) }
    }
    if (review.issues.isNotEmpty()) {
        item { BulletCard(title = "Issues", lines = review.issues) }
    }

    items(review.suggestions) { suggestion ->
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(suggestion.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(suggestion.detail, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }

    review.adjustTargets?.let { adjust ->
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Suggested targets", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${adjust.calorieTarget} kcal · ${adjust.proteinTarget} g protein",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(adjust.reason, style = MaterialTheme.typography.bodySmall)
                    Button(
                        onClick = {
                            viewModel.applySuggestedTargets(adjust.calorieTarget, adjust.proteinTarget)
                        },
                    ) {
                        Text("Apply")
                    }
                }
            }
        }
    }
}

@Composable
private fun BulletCard(title: String, lines: List<String>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            lines.forEach { line ->
                Text("• $line", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun QuickAddWeightCard(value: String, onValueChange: (String) -> Unit, onAdd: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text("Today's weight kg") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
            Button(onClick = onAdd) { Text("Add") }
        }
    }
}

@Composable
private fun WeeklyStatsCard(state: ProgressUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Last 7 days", style = MaterialTheme.typography.titleMedium)
            StatRow("Average calories", "${state.stats.averageKcal} kcal")
            StatRow("Average protein", "${state.stats.averageProteinG} g")
            StatRow("Days logged", "${state.stats.daysLogged} of 7")
            StatRow("Average steps", "${state.stats.averageSteps}")
            StatRow(
                "Weight trend",
                state.stats.trendChangeKg?.let { "${formatSigned(it)} kg" } ?: "Not enough data",
            )
            StatRow("Protein streak", "${state.stats.proteinStreak} days")
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

/** Raw weigh-ins as dots, with the moving average drawn through them as a line. */
@Composable
private fun WeightChartCard(weighIns: List<WeighIn>, trend: List<TrendPoint>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Weight", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))

            if (weighIns.size < 2) {
                Text(
                    "Log a few weigh-ins to see your trend.",
                    style = MaterialTheme.typography.bodySmall,
                )
                return@Column
            }

            val dotColor = MaterialTheme.colorScheme.primary
            val lineColor = MaterialTheme.colorScheme.tertiary
            val minKg = weighIns.minOf { it.kg }
            val maxKg = weighIns.maxOf { it.kg }
            val span = (maxKg - minKg).takeIf { it > 0.1 } ?: 1.0
            val firstDay = weighIns.first().date.toEpochDay()
            val lastDay = weighIns.last().date.toEpochDay()
            val daySpan = (lastDay - firstDay).takeIf { it > 0 } ?: 1

            Canvas(modifier = Modifier.fillMaxWidth().height(160.dp)) {
                fun xFor(epochDay: Long) = ((epochDay - firstDay).toFloat() / daySpan) * size.width
                fun yFor(kg: Double) = size.height - (((kg - minKg) / span).toFloat() * size.height)

                if (trend.size >= 2) {
                    val path = Path()
                    trend.forEachIndexed { index, point ->
                        val x = xFor(point.date.toEpochDay())
                        val y = yFor(point.kg)
                        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f),
                    )
                }

                weighIns.forEach { weighIn ->
                    drawCircle(
                        color = dotColor,
                        radius = 6f,
                        center = Offset(xFor(weighIn.date.toEpochDay()), yFor(weighIn.kg)),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    weighIns.first().date.format(DateTimeFormatter.ofPattern("d MMM")),
                    style = MaterialTheme.typography.labelSmall,
                )
                Text("${minKg.round1()}–${maxKg.round1()} kg", style = MaterialTheme.typography.labelSmall)
                Text(
                    weighIns.last().date.format(DateTimeFormatter.ofPattern("d MMM")),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

private fun Double.round1(): String = ((this * 10).roundToInt() / 10.0).toString()

private fun formatSigned(value: Double): String {
    val rounded = (value * 10).roundToInt() / 10.0
    return if (rounded >= 0) "+$rounded" else "$rounded"
}
