package com.personal.calorietracker

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.personal.calorietracker.ui.navigation.AppNavHost
import com.personal.calorietracker.ui.theme.CalorieTrackerTheme
import com.personal.calorietracker.work.Notifications
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private var pendingRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingRoute = intent?.getStringExtra(Notifications.EXTRA_ROUTE)

        setContent {
            CalorieTrackerTheme {
                AppNavHost(
                    deepLinkRoute = pendingRoute,
                    onDeepLinkHandled = { pendingRoute = null },
                )
            }
        }
    }

    /** A notification tapped while the app is already open arrives here. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingRoute = intent.getStringExtra(Notifications.EXTRA_ROUTE)
    }
}
