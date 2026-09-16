package com.personal.calorietracker.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.personal.calorietracker.data.datastore.ReminderType
import com.personal.calorietracker.data.local.entity.MealType
import com.personal.calorietracker.data.repository.MealRepository
import com.personal.calorietracker.data.repository.SettingsRepository
import com.personal.calorietracker.data.repository.WeightRepository
import com.personal.calorietracker.ui.navigation.Routes
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import kotlin.math.roundToInt

@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted params: WorkerParameters,
    private val mealRepository: MealRepository,
    private val weightRepository: WeightRepository,
    private val settingsRepository: SettingsRepository,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val type = inputData.getString(KEY_TYPE)?.let { runCatching { ReminderType.valueOf(it) }.getOrNull() }
            ?: return Result.failure()

        // The user may have switched it off since this run was scheduled.
        if (!settingsRepository.reminderSettings.first().of(type).enabled) return Result.success()

        when (type) {
            ReminderType.BREAKFAST -> remindMeal(type, MealType.BREAKFAST, "breakfast")
            ReminderType.LUNCH -> remindMeal(type, MealType.LUNCH, "lunch")
            ReminderType.DINNER -> remindMeal(type, MealType.DINNER, "dinner")
            ReminderType.WEIGH_IN -> remindWeighIn(type)
            ReminderType.EVENING_SUMMARY -> sendEveningSummary(type)
            ReminderType.PROTEIN_NUDGE -> sendProteinNudge(type)
        }
        return Result.success()
    }

    /** Skipped entirely if that meal is already logged today. */
    private suspend fun remindMeal(type: ReminderType, mealType: MealType, label: String) {
        val alreadyLogged = mealRepository.getMealsForDay(LocalDate.now())
            .any { it.meal.mealType == mealType }
        if (alreadyLogged) return

        Notifications.show(
            context = context,
            type = type,
            title = "Log your $label",
            body = "You have not logged $label yet today.",
            route = Routes.LOG,
        )
    }

    private suspend fun remindWeighIn(type: ReminderType) {
        if (weightRepository.hasEntryForDate(LocalDate.now())) return

        Notifications.show(
            context = context,
            type = type,
            title = "Time to weigh in",
            body = "Log today's weight while it is still first thing.",
            route = Routes.PROGRESS,
        )
    }

    private suspend fun sendEveningSummary(type: ReminderType) {
        val items = mealRepository.getMealsForDay(LocalDate.now()).flatMap { it.items }
        val targets = settingsRepository.targets.first()
        val kcal = items.sumOf { it.kcal }.roundToInt()
        val protein = items.sumOf { it.proteinG }.roundToInt()
        val proteinToGo = (targets.proteinTarget - protein).coerceAtLeast(0)

        Notifications.show(
            context = context,
            type = type,
            title = "Today so far",
            body = "$kcal kcal eaten, $protein g protein, $proteinToGo g protein to go.",
            route = Routes.TODAY,
        )
    }

    /** Only fires when protein is still under half the target. */
    private suspend fun sendProteinNudge(type: ReminderType) {
        val items = mealRepository.getMealsForDay(LocalDate.now()).flatMap { it.items }
        val targets = settingsRepository.targets.first()
        val protein = items.sumOf { it.proteinG }.roundToInt()
        if (targets.proteinTarget <= 0) return
        if (protein >= targets.proteinTarget * 0.5) return

        Notifications.show(
            context = context,
            type = type,
            title = "Protein is lagging",
            body = "$protein g of ${targets.proteinTarget} g so far. A protein-heavy meal would help.",
            route = Routes.LOG,
        )
    }

    companion object {
        const val KEY_TYPE = "reminder_type"
    }
}
