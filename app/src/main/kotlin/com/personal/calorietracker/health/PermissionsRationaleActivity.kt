package com.personal.calorietracker.health

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.personal.calorietracker.ui.theme.CalorieTrackerTheme

class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CalorieTrackerTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .padding(24.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("How this app uses your health data", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Steps, active calories, total calories, workouts and distance are read so your " +
                                "daily calorie budget can account for what you burned.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            "Weight is read so weigh-ins recorded elsewhere show up in your weight trend.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            "Nutrition is written only if you turn that on in Settings, so meals you log here " +
                                "appear in Health Connect.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            "All of it stays on this device. Nothing is uploaded anywhere, and the app has no " +
                                "account or server.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}
