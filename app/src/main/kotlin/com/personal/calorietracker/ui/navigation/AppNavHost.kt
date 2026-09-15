package com.personal.calorietracker.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.personal.calorietracker.ui.activity.ActivityScreen
import com.personal.calorietracker.ui.log.LogScreen
import com.personal.calorietracker.ui.progress.ProgressScreen
import com.personal.calorietracker.ui.review.ReviewScreen
import com.personal.calorietracker.ui.settings.HealthDebugScreen
import com.personal.calorietracker.ui.settings.SettingsScreen
import com.personal.calorietracker.ui.today.TodayScreen

@Composable
fun AppNavHost() {
    val navController = rememberNavController()

    Scaffold(
        bottomBar = {
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = backStackEntry?.destination
            NavigationBar {
                TopLevelDestination.entries.forEach { destination ->
                    val selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { androidx.compose.material3.Icon(destination.icon, contentDescription = destination.label) },
                        label = { Text(destination.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.TODAY,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.TODAY) { TodayScreen() }
            composable(Routes.LOG) {
                LogScreen(onNavigateToReview = { navController.navigate(Routes.REVIEW) })
            }
            composable(Routes.PROGRESS) { ProgressScreen() }
            composable(Routes.ACTIVITY) { ActivityScreen() }
            composable(Routes.SETTINGS) {
                SettingsScreen(onOpenHealthDebug = { navController.navigate(Routes.HEALTH_DEBUG) })
            }
            composable(Routes.HEALTH_DEBUG) {
                HealthDebugScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.REVIEW) {
                ReviewScreen(
                    onSaved = {
                        navController.navigate(Routes.TODAY) {
                            popUpTo(navController.graph.findStartDestination().id) { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
