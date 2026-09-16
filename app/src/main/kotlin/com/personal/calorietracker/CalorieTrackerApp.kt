package com.personal.calorietracker

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.personal.calorietracker.work.Notifications
import com.personal.calorietracker.work.ReminderScheduler
import com.personal.calorietracker.work.WeeklyReviewWorker
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class CalorieTrackerApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory

    @Inject lateinit var reminderScheduler: ReminderScheduler

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannel(this)
        WeeklyReviewWorker.schedule(this)
        CoroutineScope(Dispatchers.Default).launch {
            reminderScheduler.rescheduleAll()
        }
    }
}
