package com.personal.calorietracker.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Mass
import com.personal.calorietracker.data.local.entity.MealType
import com.personal.calorietracker.data.local.entity.WeightSource
import com.personal.calorietracker.data.repository.WeightRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

enum class HealthConnectAvailability { AVAILABLE, UPDATE_REQUIRED, NOT_INSTALLED }

data class DailyActivity(
    val steps: Long = 0,
    val activeKcal: Double = 0.0,
    val totalKcal: Double = 0.0,
    val distanceMeters: Double = 0.0,
)

data class WorkoutSession(
    val title: String,
    val startTime: java.time.Instant,
    val durationMinutes: Long,
)

data class StepsByDay(val date: LocalDate, val steps: Long)

/** One raw steps record, for the debug screen: which app wrote it, and how many steps. */
data class RawStepsRecord(
    val count: Long,
    val startTime: java.time.Instant,
    val dataOriginPackage: String,
)

@Singleton
class HealthRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val weightRepository: WeightRepository,
) {
    val permissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getWritePermission(NutritionRecord::class),
    )

    fun availability(): HealthConnectAvailability =
        when (HealthConnectClient.getSdkStatus(context)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.UPDATE_REQUIRED
            else -> HealthConnectAvailability.NOT_INSTALLED
        }

    private fun clientOrNull(): HealthConnectClient? =
        if (availability() == HealthConnectAvailability.AVAILABLE) {
            runCatching { HealthConnectClient.getOrCreate(context) }.getOrNull()
        } else {
            null
        }

    suspend fun grantedPermissions(): Set<String> =
        clientOrNull()?.permissionController?.getGrantedPermissions().orEmpty()

    suspend fun hasAllPermissions(): Boolean = grantedPermissions().containsAll(permissions)

    /**
     * Samsung Health writes steps as daily totals, so the aggregate API is the only reliable way to
     * get a day's number — summing raw records double counts.
     */
    suspend fun dailyActivity(date: LocalDate): DailyActivity {
        val client = clientOrNull() ?: return DailyActivity()
        val range = dayRange(date)

        return runCatching {
            val result = client.aggregate(
                AggregateRequest(
                    metrics = setOf(
                        StepsRecord.COUNT_TOTAL,
                        ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL,
                        TotalCaloriesBurnedRecord.ENERGY_TOTAL,
                        DistanceRecord.DISTANCE_TOTAL,
                    ),
                    timeRangeFilter = range,
                ),
            )
            DailyActivity(
                steps = result[StepsRecord.COUNT_TOTAL] ?: 0,
                activeKcal = result[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories ?: 0.0,
                totalKcal = result[TotalCaloriesBurnedRecord.ENERGY_TOTAL]?.inKilocalories ?: 0.0,
                distanceMeters = result[DistanceRecord.DISTANCE_TOTAL]?.inMeters ?: 0.0,
            )
        }.getOrDefault(DailyActivity())
    }

    suspend fun stepsForLastDays(days: Int, endDate: LocalDate = LocalDate.now()): List<StepsByDay> {
        val client = clientOrNull() ?: return emptyList()
        val startDate = endDate.minusDays((days - 1).toLong())

        return runCatching {
            val buckets = client.aggregateGroupByPeriod(
                AggregateGroupByPeriodRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(
                        startDate.atStartOfDay(),
                        endDate.plusDays(1).atStartOfDay(),
                    ),
                    timeRangeSlicer = Period.ofDays(1),
                ),
            )
            val byDate = buckets.associate { bucket ->
                bucket.startTime.toLocalDate() to (bucket.result[StepsRecord.COUNT_TOTAL] ?: 0L)
            }
            (0 until days).map { offset ->
                val date = startDate.plusDays(offset.toLong())
                StepsByDay(date, byDate[date] ?: 0L)
            }
        }.getOrDefault(emptyList())
    }

    suspend fun workouts(date: LocalDate): List<WorkoutSession> {
        val client = clientOrNull() ?: return emptyList()

        return runCatching {
            client.readRecords(
                ReadRecordsRequest(
                    recordType = ExerciseSessionRecord::class,
                    timeRangeFilter = dayRange(date),
                ),
            ).records.map { record ->
                WorkoutSession(
                    title = record.title?.takeIf { it.isNotBlank() } ?: "Workout",
                    startTime = record.startTime,
                    durationMinutes = java.time.Duration.between(record.startTime, record.endTime).toMinutes(),
                )
            }
        }.getOrDefault(emptyList())
    }

    /** Raw steps records with the app that wrote each one, for the debug screen. */
    suspend fun rawStepsRecords(date: LocalDate): List<RawStepsRecord> {
        val client = clientOrNull() ?: return emptyList()

        return runCatching {
            client.readRecords(
                ReadRecordsRequest(
                    recordType = StepsRecord::class,
                    timeRangeFilter = dayRange(date),
                ),
            ).records.map { record ->
                RawStepsRecord(
                    count = record.count,
                    startTime = record.startTime,
                    dataOriginPackage = record.metadata.dataOrigin.packageName,
                )
            }
        }.getOrDefault(emptyList())
    }

    /** Pulls weigh-ins from Health Connect, leaving any date that already has an entry alone. */
    suspend fun importWeights(sinceDays: Long = 90): Int {
        val client = clientOrNull() ?: return 0
        val zone = ZoneId.systemDefault()
        val start = LocalDate.now().minusDays(sinceDays).atStartOfDay(zone).toInstant()

        return runCatching {
            val records = client.readRecords(
                ReadRecordsRequest(
                    recordType = WeightRecord::class,
                    timeRangeFilter = TimeRangeFilter.after(start),
                ),
            ).records

            var imported = 0
            records.forEach { record ->
                val date = record.time.atZone(zone).toLocalDate()
                if (!weightRepository.hasEntryForDate(date)) {
                    weightRepository.logWeight(date, record.weight.inKilograms, WeightSource.HEALTH_CONNECT)
                    imported++
                }
            }
            imported
        }.getOrDefault(0)
    }

    /** Writes a saved meal into Health Connect. Only called when the Settings toggle is on. */
    suspend fun writeNutrition(
        timestamp: java.time.Instant,
        mealType: MealType,
        name: String,
        kcal: Double,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        fiberG: Double,
    ): Boolean {
        val client = clientOrNull() ?: return false
        if (!grantedPermissions().contains(HealthPermission.getWritePermission(NutritionRecord::class))) return false
        val zone = ZoneId.systemDefault()
        val offset = zone.rules.getOffset(timestamp)

        return runCatching {
            client.insertRecords(
                listOf(
                    NutritionRecord(
                        startTime = timestamp,
                        startZoneOffset = offset,
                        endTime = timestamp.plusSeconds(1),
                        endZoneOffset = offset,
                        metadata = Metadata.manualEntry(),
                        energy = Energy.kilocalories(kcal),
                        protein = Mass.grams(proteinG),
                        totalCarbohydrate = Mass.grams(carbsG),
                        totalFat = Mass.grams(fatG),
                        dietaryFiber = Mass.grams(fiberG),
                        name = name,
                        mealType = mealType.toHealthConnectMealType(),
                    ),
                ),
            )
            true
        }.getOrDefault(false)
    }

    private fun dayRange(date: LocalDate): TimeRangeFilter = TimeRangeFilter.between(
        date.atStartOfDay(),
        date.plusDays(1).atStartOfDay(),
    )

    private fun MealType.toHealthConnectMealType(): Int = when (this) {
        MealType.BREAKFAST -> androidx.health.connect.client.records.MealType.MEAL_TYPE_BREAKFAST
        MealType.LUNCH -> androidx.health.connect.client.records.MealType.MEAL_TYPE_LUNCH
        MealType.DINNER -> androidx.health.connect.client.records.MealType.MEAL_TYPE_DINNER
        MealType.SNACK -> androidx.health.connect.client.records.MealType.MEAL_TYPE_SNACK
    }
}
