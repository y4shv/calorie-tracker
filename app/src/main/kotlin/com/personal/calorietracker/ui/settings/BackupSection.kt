package com.personal.calorietracker.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.personal.calorietracker.data.backup.BackupRepository

@Composable
fun BackupSection(
    onExportJson: (android.net.Uri) -> Unit,
    onImportJson: (android.net.Uri) -> Unit,
    onExportCsv: (android.net.Uri) -> Unit,
) {
    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(onExportJson) }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(onImportJson) }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri -> uri?.let(onExportCsv) }

    Text("Backup", style = MaterialTheme.typography.titleLarge)
    Text(
        "Everything is stored on this device only, so keep your own backups.",
        style = MaterialTheme.typography.bodySmall,
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = { exportJsonLauncher.launch(BackupRepository.suggestedJsonName()) },
            modifier = Modifier.weight(1f),
        ) {
            Text("Export JSON")
        }
        OutlinedButton(
            onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
            modifier = Modifier.weight(1f),
        ) {
            Text("Import JSON")
        }
    }

    OutlinedButton(
        onClick = { exportCsvLauncher.launch(BackupRepository.suggestedCsvName()) },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text("Export meals as CSV")
    }
}
