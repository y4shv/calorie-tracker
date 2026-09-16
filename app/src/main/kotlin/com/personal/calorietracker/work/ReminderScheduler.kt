package com.personal.calorietracker.work

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.personal.calorietracker.data.datastore.Reminder
import com.personal.calorietracker.data.datastore.ReminderType
import com.personal.calorietracker.data.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
) {
    suspend fun rescheduleAll() {
        settingsRepository.reminderSettings.first().reminders.forEach { schedule(it) }
    }

    fun schedule(reminder: Reminder) {
        val workManager = WorkManager.getInstance(context)
        val workName = workName(reminder.type)

        if (!reminder.enabled) {
            workManager.cancelUniqueWork(workName)
            return
        }

        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delayUntilNext(reminder.time), TimeUnit.MILLISECONDS)
            .setInputData(Data.Builder().putString(ReminderWorker.KEY_TYPE, reminder.type.name).build())
            .build()

        // UPDATE rather than KEEP, so changing the time actually moves the reminder.
        workManager.enqueueUniquePeriodicWork(workName, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    private fun workName(type: ReminderType) = "reminder_${type.name}"

    companion object {
        internal fun delayUntilNext(target: LocalTime, now: LocalDateTime = LocalDateTime.now()): Long {
            var next = now.toLocalDate().atTime(target)
            if (!next.isAfter(now)) next = next.plusDays(1)
            return Duration.between(now, next).toMillis()
        }
    }
}
