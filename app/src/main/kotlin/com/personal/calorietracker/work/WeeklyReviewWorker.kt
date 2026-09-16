package com.personal.calorietracker.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.personal.calorietracker.ai.WeeklyReviewAnalyzer
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.Duration
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

@HiltWorker
class WeeklyReviewWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val analyzer: WeeklyReviewAnalyzer,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = try {
        analyzer.runReview()
        Result.success()
    } catch (e: Exception) {
        // A missing API key or no network is worth one retry, not an endless loop.
        if (runAttemptCount < 2) Result.retry() else Result.failure()
    }

    companion object {
        private const val WORK_NAME = "weekly_review"

        /** Runs every Sunday at 8pm. */
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<WeeklyReviewWorker>(7, TimeUnit.DAYS)
                .setInitialDelay(delayUntilNextSundayEvening(), TimeUnit.MILLISECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        internal fun delayUntilNextSundayEvening(now: LocalDateTime = LocalDateTime.now()): Long {
            val target = LocalTime.of(20, 0)
            var next = now.with(DayOfWeek.SUNDAY).with(target)
            if (!next.isAfter(now)) next = next.plusWeeks(1)
            return Duration.between(now, next).toMillis()
        }
    }
}
