package com.personal.calorietracker.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.personal.calorietracker.data.datastore.Reminder
import com.personal.calorietracker.data.datastore.ReminderType

@Composable
fun RemindersSection(
    reminders: List<Reminder>,
    onReminderChange: (Reminder) -> Unit,
) {
    val context = LocalContext.current
    var editing by remember { mutableStateOf<Reminder?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* Reminders simply stay silent if this is denied. */ }

    Text("Reminders", style = MaterialTheme.typography.titleLarge)

    reminders.forEach { reminder ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(reminder.type.label, style = MaterialTheme.typography.bodyLarge)
                Text(reminder.describe(), style = MaterialTheme.typography.bodySmall)
            }
            OutlinedButton(onClick = { editing = reminder }) {
                Text(String.format("%02d:%02d", reminder.hour, reminder.minute))
            }
            Switch(
                checked = reminder.enabled,
                onCheckedChange = { enabled ->
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    onReminderChange(reminder.copy(enabled = enabled))
                },
            )
        }
    }

    OutlinedButton(
        onClick = { context.openBatteryOptimizationSettings() },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text("Battery settings for reminders")
    }
    Text(
        "Samsung may block reminders unless battery usage is set to Unrestricted.",
        style = MaterialTheme.typography.bodySmall,
    )

    editing?.let { reminder ->
        TimePickerDialog(
            initialHour = reminder.hour,
            initialMinute = reminder.minute,
            onDismiss = { editing = null },
            onConfirm = { hour, minute ->
                onReminderChange(reminder.copy(hour = hour, minute = minute))
                editing = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit,
) {
    val state = rememberTimePickerState(initialHour = initialHour, initialMinute = initialMinute, is24Hour = true)

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour, state.minute) }) { Text("Set") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        text = { TimePicker(state = state) },
    )
}

private fun Reminder.describe(): String = when (type) {
    ReminderType.BREAKFAST, ReminderType.LUNCH, ReminderType.DINNER ->
        "Skipped if that meal is already logged"
    ReminderType.WEIGH_IN -> "Skipped if you already weighed in"
    ReminderType.EVENING_SUMMARY -> "Calories and protein so far today"
    ReminderType.PROTEIN_NUDGE -> "Only if protein is under half your target"
}

private fun Context.openBatteryOptimizationSettings() {
    runCatching {
        startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }.onFailure {
        runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }
    }
}
