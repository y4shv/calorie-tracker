package com.personal.calorietracker.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.personal.calorietracker.ui.activity.ActivityScreen
import com.personal.calorietracker.ui.log.LogScreen
import com.personal.calorietracker.ui.profile.ProfileScreen
import com.personal.calorietracker.ui.progress.ProgressScreen
import com.personal.calorietracker.ui.review.ReviewScreen
import com.personal.calorietracker.ui.settings.HealthDebugScreen
import com.personal.calorietracker.ui.settings.SettingsScreen
import com.personal.calorietracker.ui.today.TodayScreen

@Composable
fun AppNavHost(
    deepLinkRoute: String? = null,
    onDeepLinkHandled: () -> Unit = {},
    gateViewModel: AppGateViewModel = hiltViewModel(),
) {
    val profileIsSet by gateViewModel.profileIsSet.collectAsState()
    var onboardingDone by rememberSaveable { mutableStateOf(false) }

    when (profileIsSet) {
        null -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        false -> if (!onboardingDone) {
            ProfileScreen(isOnboarding = true, onDone = { onboardingDone = true })
        } else {
            MainScaffold(deepLinkRoute, onDeepLinkHandled)
        }

        else -> MainScaffold(deepLinkRoute, onDeepLinkHandled)
    }
}

@Composable
private fun MainScaffold(deepLinkRoute: String?, onDeepLinkHandled: () -> Unit) {
    val navController = rememberNavController()

    LaunchedEffect(deepLinkRoute) {
        if (deepLinkRoute != null) {
            navController.navigate(deepLinkRoute) { launchSingleTop = true }
            onDeepLinkHandled()
        }
    }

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
            composable(Routes.TODAY) {
                TodayScreen(onAddFood = { navController.navigate(Routes.LOG) })
            }
            composable(Routes.LOG) {
                LogScreen(onNavigateToReview = { navController.navigate(Routes.REVIEW) })
            }
            composable(Routes.PROGRESS) { ProgressScreen() }
            composable(Routes.ACTIVITY) { ActivityScreen() }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onOpenHealthDebug = { navController.navigate(Routes.HEALTH_DEBUG) },
                    onOpenProfile = { navController.navigate(Routes.PROFILE) },
                )
            }
            composable(Routes.PROFILE) {
                ProfileScreen(isOnboarding = false, onDone = { navController.popBackStack() })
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
