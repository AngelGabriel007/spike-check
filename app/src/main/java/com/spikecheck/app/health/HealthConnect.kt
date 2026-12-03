package com.spikecheck.app.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.LocalDate
import java.time.ZoneId

data class ActivityToday(val activeKcal: Int, val workouts: Int)

/**
 * Reads gym calories from Health Connect. Google Fit syncs into Health Connect
 * when "Sync with Health Connect" is on in the Google Fit app.
 *
 * Calories burned are shown separately and are NOT added back to the budget,
 * because wearable estimates tend to run high (PRD assumption).
 */
class HealthConnect(private val context: Context) {

    val permissions = setOf(
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
    )

    val isAvailable: Boolean
        get() = HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE

    private val client by lazy { HealthConnectClient.getOrCreate(context) }

    suspend fun hasPermissions(): Boolean =
        isAvailable && client.permissionController.getGrantedPermissions().containsAll(permissions)

    suspend fun today(): ActivityToday? {
        if (!hasPermissions()) return null
        val zone = ZoneId.systemDefault()
        val start = LocalDate.now().atStartOfDay(zone).toInstant()
        val range = TimeRangeFilter.between(start, java.time.Instant.now())
        val aggregate = client.aggregate(
            AggregateRequest(setOf(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL), range)
        )
        val kcal = aggregate[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories ?: 0.0
        val sessions = client.readRecords(ReadRecordsRequest(ExerciseSessionRecord::class, range)).records.size
        return ActivityToday(kcal.toInt(), sessions)
    }
}
