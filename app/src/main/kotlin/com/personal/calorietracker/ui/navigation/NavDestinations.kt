package com.personal.calorietracker.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.ui.graphics.vector.ImageVector

enum class TopLevelDestination(val route: String, val label: String, val icon: ImageVector) {
    TODAY("today", "Today", Icons.Filled.Home),
    LOG("log", "Log", Icons.Filled.Add),
    PROGRESS("progress", "Progress", Icons.Filled.ShowChart),
    ACTIVITY("activity", "Activity", Icons.Filled.DirectionsRun),
    SETTINGS("settings", "Settings", Icons.Filled.Settings),
}

object Routes {
    const val TODAY = "today"
    const val LOG = "log"
    const val PROGRESS = "progress"
    const val ACTIVITY = "activity"
    const val SETTINGS = "settings"
    const val REVIEW = "review"
    const val HEALTH_DEBUG = "health_debug"
    const val PROFILE = "profile"
}
