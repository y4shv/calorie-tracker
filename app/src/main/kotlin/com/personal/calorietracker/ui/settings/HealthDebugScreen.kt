package com.personal.calorietracker.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HealthDebugScreen(
    onBack: () -> Unit,
    viewModel: HealthDebugViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Health Connect debug", style = MaterialTheme.typography.titleLarge)

        Text("SDK status", style = MaterialTheme.typography.titleSmall)
        Text(state.sdkStatus, style = MaterialTheme.typography.bodyMedium)

        HorizontalDivider()

        Text("Granted permissions (${state.grantedPermissions.size})", style = MaterialTheme.typography.titleSmall)
        if (state.grantedPermissions.isEmpty()) {
            Text("None", style = MaterialTheme.typography.bodySmall)
        } else {
            state.grantedPermissions.forEach { permission ->
                Text(permission.substringAfterLast('.'), style = MaterialTheme.typography.bodySmall)
            }
        }

        HorizontalDivider()

        Text("Today's steps", style = MaterialTheme.typography.titleSmall)
        Text("Aggregated: ${state.aggregatedSteps}", style = MaterialTheme.typography.bodyMedium)
        Text("Raw records: ${state.rawRecords.size}", style = MaterialTheme.typography.bodySmall)
        state.rawRecords.forEach { record ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "${record.startTime.atZone(ZoneId.systemDefault()).toLocalTime().format(timeFormatter)} " +
                        record.dataOriginPackage,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text("${record.count}", style = MaterialTheme.typography.bodySmall)
            }
        }

        Button(onClick = viewModel::refresh, modifier = Modifier.fillMaxWidth()) { Text("Refresh") }
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back") }
    }
}
