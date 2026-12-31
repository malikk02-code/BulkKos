package com.bulkkos.app.data.repository

import com.bulkkos.app.data.local.BulkKosDatabase
import com.bulkkos.app.data.local.dao.DailyNutritionTotals
import com.bulkkos.app.data.local.entity.*
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import java.time.LocalDate
import kotlin.math.roundToInt

class BulkRepository(private val db: BulkKosDatabase) {

    private val json = Json { ignoreUnknownKeys = true }

    // Profile
    fun observeProfile(): Flow<UserProfileEntity?> = db.profileDao().observeProfile()
    suspend fun getProfile(): UserProfileEntity? = db.profileDao().getProfile()
    suspend fun saveProfile(profile: UserProfileEntity) = db.profileDao().upsert(profile)

    // Foods & Presets
    fun observeAllFoods(): Flow<List<FoodItemEntity>> = db.foodDao().observeAllFoods()
    suspend fun getAllFoods(): List<FoodItemEntity> = db.foodDao().getAllFoods()
    suspend fun saveFood(food: FoodItemEntity) = db.foodDao().upsert(food)
    suspend fun deleteFood(food: FoodItemEntity) = db.foodDao().delete(food)

    fun observeAllPresets(): Flow<List<MealPresetEntity>> = db.foodDao().observeAllPresets()
    suspend fun savePreset(preset: MealPresetEntity) = db.foodDao().upsertPreset(preset)
    suspend fun deletePreset(preset: MealPresetEntity) = db.foodDao().deletePreset(preset)

    fun parsePresetItems(itemsJson: String): List<PresetFoodRef> {
        return try {
            json.decodeFromString<List<PresetFoodRef>>(itemsJson)
        } catch (_: Exception) {
            emptyList()
        }
    }

    // Logs
    fun observeFoodLogs(dateIso: String): Flow<List<DailyFoodLogEntity>> = db.logDao().observeLogsForDate(dateIso)
    fun observeDailyTotals(): Flow<List<DailyNutritionTotals>> = db.logDao().observeDailyTotals()
    suspend fun getDailyTotal(dateIso: String): DailyNutritionTotals? = db.logDao().getDailyTotal(dateIso)

    suspend fun logFood(food: FoodItemEntity, qty: Double, mealSlot: String, dateIso: String = LocalDate.now().toString()) {
        val log = DailyFoodLogEntity(
            dateIso = dateIso,
            mealSlot = mealSlot,
            foodId = food.id,
            foodNameSnapshot = food.name,
            qty = qty,
            calories = (food.calories * qty).roundToInt(),
            proteinG = food.proteinG * qty,
            carbsG = food.carbsG * qty,
            fatG = food.fatG * qty,
            priceIdr = (food.estPriceIdr * qty).roundToInt()
        )
        db.logDao().insertLog(log)
    }

    suspend fun logPreset(preset: MealPresetEntity, mealSlot: String, dateIso: String = LocalDate.now().toString()) {
        val refs = parsePresetItems(preset.itemsJson)
        val foodMap = db.foodDao().getAllFoods().associateBy { it.id }
        val logs = refs.mapNotNull { ref ->
            val food = foodMap[ref.food_id] ?: return@mapNotNull null
            DailyFoodLogEntity(
                dateIso = dateIso,
                mealSlot = mealSlot,
                foodId = food.id,
                foodNameSnapshot = food.name,
                qty = ref.qty,
                calories = (food.calories * ref.qty).roundToInt(),
                proteinG = food.proteinG * ref.qty,
                carbsG = food.carbsG * ref.qty,
                fatG = food.fatG * ref.qty,
                priceIdr = (food.estPriceIdr * ref.qty).roundToInt()
            )
        }
        if (logs.isNotEmpty()) {
            db.logDao().insertLogs(logs)
        }
    }

    suspend fun updateFoodLogQty(log: DailyFoodLogEntity, newQty: Double) {
        val food = db.foodDao().getById(log.foodId)
        val ratio = if (log.qty > 0.0) newQty / log.qty else 1.0
        val updated = if (food != null) {
            log.copy(
                qty = newQty,
                calories = (food.calories * newQty).roundToInt(),
                proteinG = food.proteinG * newQty,
                carbsG = food.carbsG * newQty,
                fatG = food.fatG * newQty,
                priceIdr = (food.estPriceIdr * newQty).roundToInt()
            )
        } else {
            log.copy(
                qty = newQty,
                calories = (log.calories * ratio).roundToInt(),
                proteinG = log.proteinG * ratio,
                carbsG = log.carbsG * ratio,
                fatG = log.fatG * ratio,
                priceIdr = (log.priceIdr * ratio).roundToInt()
            )
        }
        db.logDao().updateLog(updated)
    }

    suspend fun deleteFoodLog(log: DailyFoodLogEntity) = db.logDao().deleteLog(log)

    // Water
    fun observeWater(dateIso: String): Flow<Int> = db.logDao().observeWaterForDate(dateIso)
    suspend fun addWater(amountMl: Int, dateIso: String = LocalDate.now().toString()) {
        db.logDao().insertWater(WaterLogEntity(dateIso = dateIso, amountMl = amountMl))
    }
    suspend fun undoLastWater(dateIso: String = LocalDate.now().toString()) {
        db.logDao().undoLastWater(dateIso)
    }

    // Shopping
    fun observeShoppingItems(): Flow<List<ShoppingItemEntity>> = db.foodDao().observeShoppingItems()
    suspend fun saveShoppingItem(item: ShoppingItemEntity) = db.foodDao().upsertShoppingItem(item)
    suspend fun deleteShoppingItem(item: ShoppingItemEntity) = db.foodDao().deleteShoppingItem(item)

    // Workouts
    fun observeExercises(): Flow<List<WorkoutExerciseEntity>> = db.workoutDao().observeActiveExercises()
    suspend fun saveExercise(exercise: WorkoutExerciseEntity) = db.workoutDao().upsertExercise(exercise)
    suspend fun deleteExercise(exercise: WorkoutExerciseEntity) = db.workoutDao().deleteExercise(exercise)

    fun observeSessions(): Flow<List<WorkoutSessionEntity>> = db.workoutDao().observeSessions()
    fun observeAllSetLogs(): Flow<List<WorkoutSetLogEntity>> = db.workoutDao().observeAllSetLogs()

    suspend fun getOrCreateSessionForDate(dateIso: String): WorkoutSessionEntity {
        val existing = db.workoutDao().getSessionForDate(dateIso)
        if (existing != null) return existing
        val id = db.workoutDao().insertSession(WorkoutSessionEntity(dateIso = dateIso))
        return WorkoutSessionEntity(id = id, dateIso = dateIso)
    }

    suspend fun updateSession(session: WorkoutSessionEntity) = db.workoutDao().updateSession(session)

    suspend fun saveSetLog(
        sessionId: Long,
        exerciseId: String,
        setNumber: Int,
        actualValue: Int,
        loadKg: Double,
        completed: Boolean
    ) {
        db.workoutDao().deleteSetByKey(sessionId, exerciseId, setNumber)
        if (completed) {
            db.workoutDao().upsertSetLog(
                WorkoutSetLogEntity(
                    sessionId = sessionId,
                    exerciseId = exerciseId,
                    setNumber = setNumber,
                    actualValue = actualValue,
                    loadKg = loadKg,
                    completed = true
                )
            )
        }
    }

    suspend fun getPreviousSessionSets(exerciseId: String, todayIso: String): List<WorkoutSetLogEntity> {
        val allPrev = db.workoutDao().getPreviousSetsForExercise(exerciseId, todayIso)
        if (allPrev.isEmpty()) return emptyList()
        val latestSessionId = allPrev.first().sessionId
        return allPrev.filter { it.sessionId == latestSessionId }.sortedBy { it.setNumber }
    }

    // Weight
    fun observeWeights(): Flow<List<WeightLogEntity>> = db.weightDao().observeAllWeights()
    suspend fun addWeight(weightKg: Double, dateIso: String = LocalDate.now().toString(), photoUri: String? = null, notes: String = "") {
        db.weightDao().insertWeight(
            WeightLogEntity(dateIso = dateIso, weightKg = weightKg, photoUri = photoUri, notes = notes)
        )
    }
    suspend fun deleteWeight(log: WeightLogEntity) = db.weightDao().deleteWeight(log)

    // Alarms
    fun observeAlarms(): Flow<List<AlarmScheduleEntity>> = db.alarmDao().observeAllAlarms()
    suspend fun getAllAlarms(): List<AlarmScheduleEntity> = db.alarmDao().getAllAlarms()
    suspend fun getAlarmById(id: Int): AlarmScheduleEntity? = db.alarmDao().getAlarmById(id)
    suspend fun saveAlarm(alarm: AlarmScheduleEntity) = db.alarmDao().upsertAlarm(alarm)
    suspend fun deleteAlarm(alarm: AlarmScheduleEntity) = db.alarmDao().deleteAlarm(alarm)
}
