package com.bulkkos.app.data.repository

import androidx.room.withTransaction
import com.bulkkos.app.data.local.BulkKosDatabase
import com.bulkkos.app.data.local.entity.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BulkKosBackupPayload(
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val profile: UserProfileEntity? = null,
    val foods: List<FoodItemEntity> = emptyList(),
    val presets: List<MealPresetEntity> = emptyList(),
    val foodLogs: List<DailyFoodLogEntity> = emptyList(),
    val waterLogs: List<WaterLogEntity> = emptyList(),
    val exercises: List<WorkoutExerciseEntity> = emptyList(),
    val workoutSessions: List<WorkoutSessionEntity> = emptyList(),
    val workoutSetLogs: List<WorkoutSetLogEntity> = emptyList(),
    val weightLogs: List<WeightLogEntity> = emptyList(),
    val alarms: List<AlarmScheduleEntity> = emptyList(),
    val shoppingItems: List<ShoppingItemEntity> = emptyList()
)

class BackupRepository(private val db: BulkKosDatabase) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportToJson(): String {
        val payload = BulkKosBackupPayload(
            profile = db.profileDao().getProfile(),
            foods = db.foodDao().getAllFoods(),
            presets = db.foodDao().getAllPresets(),
            foodLogs = db.logDao().getAllLogs(),
            waterLogs = db.logDao().getAllWaterLogs(),
            exercises = db.workoutDao().getAllExercises(),
            workoutSessions = db.workoutDao().getAllSessions(),
            workoutSetLogs = db.workoutDao().getAllSetLogs(),
            weightLogs = db.weightDao().getAllWeights(),
            alarms = db.alarmDao().getAllAlarms(),
            shoppingItems = db.foodDao().getAllShoppingItems()
        )
        return json.encodeToString(payload)
    }

    suspend fun importFromJson(rawJson: String): Result<Int> {
        return try {
            val payload = json.decodeFromString<BulkKosBackupPayload>(rawJson)
            db.withTransaction {
                payload.profile?.let { db.profileDao().upsert(it) }
                if (payload.foods.isNotEmpty()) {
                    db.foodDao().clearAll()
                    db.foodDao().insertAll(payload.foods)
                }
                if (payload.presets.isNotEmpty()) {
                    db.foodDao().clearAllPresets()
                    db.foodDao().insertAllPresets(payload.presets)
                }
                db.logDao().clearAllLogs()
                if (payload.foodLogs.isNotEmpty()) db.logDao().insertLogs(payload.foodLogs)

                db.logDao().clearAllWater()
                if (payload.waterLogs.isNotEmpty()) db.logDao().insertWaterLogs(payload.waterLogs)

                if (payload.exercises.isNotEmpty()) {
                    db.workoutDao().clearAllExercises()
                    db.workoutDao().insertExercises(payload.exercises)
                }
                db.workoutDao().clearAllSessions()
                if (payload.workoutSessions.isNotEmpty()) db.workoutDao().insertSessions(payload.workoutSessions)

                db.workoutDao().clearAllSetLogs()
                if (payload.workoutSetLogs.isNotEmpty()) db.workoutDao().insertSetLogs(payload.workoutSetLogs)

                db.weightDao().clearAll()
                if (payload.weightLogs.isNotEmpty()) db.weightDao().insertWeights(payload.weightLogs)

                if (payload.alarms.isNotEmpty()) {
                    db.alarmDao().clearAll()
                    db.alarmDao().insertAlarms(payload.alarms)
                }

                db.foodDao().clearAllShopping()
                if (payload.shoppingItems.isNotEmpty()) db.foodDao().insertShoppingItems(payload.shoppingItems)
            }
            val totalRecords = payload.foodLogs.size + payload.weightLogs.size + payload.workoutSessions.size + payload.foods.size
            Result.success(totalRecords)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
