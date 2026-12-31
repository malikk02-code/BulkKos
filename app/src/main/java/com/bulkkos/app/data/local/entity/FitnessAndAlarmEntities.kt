package com.bulkkos.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "workout_exercises")
data class WorkoutExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "target_muscles_json") val targetMusclesJson: String = "[]",
    @ColumnInfo(name = "levels_json") val levelsJson: String = "[]",
    @ColumnInfo(name = "level_index") val levelIndex: Int = 0,
    @ColumnInfo(name = "level_label") val levelLabel: String = "",
    @ColumnInfo(name = "target_sets") val targetSets: Int = 3,
    @ColumnInfo(name = "target_min") val targetMin: Int = 8,
    @ColumnInfo(name = "target_max") val targetMax: Int = 12,
    @ColumnInfo(name = "metric_type") val metricType: String = "reps", // "reps" or "duration_seconds"
    @ColumnInfo(name = "load_kg") val loadKg: Double = 0.0,
    val notes: String = "",
    @ColumnInfo(name = "is_active") val isActive: Boolean = true
)

@Serializable
@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "date_iso") val dateIso: String,
    val completed: Boolean = false,
    @ColumnInfo(name = "duration_sec") val durationSec: Int = 0,
    val notes: String = ""
)

@Serializable
@Entity(tableName = "workout_set_logs")
data class WorkoutSetLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "session_id") val sessionId: Long,
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    @ColumnInfo(name = "set_number") val setNumber: Int,
    @ColumnInfo(name = "actual_value") val actualValue: Int,
    @ColumnInfo(name = "load_kg") val loadKg: Double = 0.0,
    val completed: Boolean = true
)

@Serializable
@Entity(tableName = "weight_logs")
data class WeightLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "date_iso") val dateIso: String,
    @ColumnInfo(name = "weight_kg") val weightKg: Double,
    @ColumnInfo(name = "photo_uri") val photoUri: String? = null,
    val notes: String = ""
)

@Serializable
@Entity(tableName = "alarm_schedules")
data class AlarmScheduleEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val message: String,
    val hour: Int,
    val minute: Int,
    /**
     * Bitmask for days of week:
     * Bit 0 (1) = Monday, Bit 1 (2) = Tuesday, Bit 2 (4) = Wednesday,
     * Bit 3 (8) = Thursday, Bit 4 (16) = Friday, Bit 5 (32) = Saturday, Bit 6 (64) = Sunday.
     * 127 = EVERYDAY.
     */
    @ColumnInfo(name = "days_mask") val daysMask: Int = 127,
    @ColumnInfo(name = "alarm_type") val alarmType: String = "meal", // meal, snack, workout, smart_deficit_check, sleep, weigh_in
    @ColumnInfo(name = "strength_mode") val strengthMode: String = "loud_alarm", // standard_notification, loud_alarm, extreme_fullscreen
    @ColumnInfo(name = "max_snooze") val maxSnooze: Int = 2,
    @ColumnInfo(name = "snooze_minutes") val snoozeMinutes: Int = 10,
    @ColumnInfo(name = "is_enabled") val isEnabled: Boolean = true
)

@Serializable
@Entity(tableName = "shopping_items")
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "storage_group") val storageGroup: String, // monthly_dry, weekly_room_temp, daily_fresh
    @ColumnInfo(name = "est_price_idr") val estPriceIdr: Int,
    @ColumnInfo(name = "is_checked") val isChecked: Boolean = false,
    val notes: String = ""
)
