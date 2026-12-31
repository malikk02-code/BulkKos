package com.bulkkos.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bulkkos.app.BulkKosApp
import com.bulkkos.app.alarm.AlarmScheduler
import com.bulkkos.app.data.local.dao.DailyNutritionTotals
import com.bulkkos.app.data.local.entity.*
import com.bulkkos.app.domain.DeficitRecommendation
import com.bulkkos.app.domain.OverloadEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.util.UUID

class BulkKosViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as BulkKosApp
    private val repo = app.repository
    private val backupRepo = app.backupRepository
    private val prefs = app.preferences

    val todayIso: String
        get() = LocalDate.now().toString()

    private val _selectedDate = MutableStateFlow(LocalDate.now().toString())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    val profile: StateFlow<UserProfileEntity?> = repo.observeProfile()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val foods: StateFlow<List<FoodItemEntity>> = repo.observeAllFoods()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val presets: StateFlow<List<MealPresetEntity>> = repo.observeAllPresets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val todayFoodLogs: StateFlow<List<DailyFoodLogEntity>> = _selectedDate
        .flatMapLatest { date -> repo.observeFoodLogs(date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val todayWaterMl: StateFlow<Int> = _selectedDate
        .flatMapLatest { date -> repo.observeWater(date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val dailyTotals: StateFlow<List<DailyNutritionTotals>> = repo.observeDailyTotals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shoppingItems: StateFlow<List<ShoppingItemEntity>> = repo.observeShoppingItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exercises: StateFlow<List<WorkoutExerciseEntity>> = repo.observeExercises()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<WorkoutSessionEntity>> = repo.observeSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSetLogs: StateFlow<List<WorkoutSetLogEntity>> = repo.observeAllSetLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weights: StateFlow<List<WeightLogEntity>> = repo.observeWeights()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alarms: StateFlow<List<AlarmScheduleEntity>> = repo.observeAlarms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val darkMode: StateFlow<Boolean> = prefs.darkModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val restSeconds: StateFlow<Int> = prefs.restSecondsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 90)

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    fun emitMessage(msg: String) {
        _snackbarMessage.tryEmit(msg)
    }

    fun selectDate(dateIso: String) {
        _selectedDate.value = dateIso
    }

    fun parsePresetItems(itemsJson: String): List<PresetFoodRef> = repo.parsePresetItems(itemsJson)

    // Profile & Onboarding
    fun saveProfile(updated: UserProfileEntity, notifyMsg: String? = null) {
        viewModelScope.launch {
            repo.saveProfile(updated)
            notifyMsg?.let { emitMessage(it) }
        }
    }

    fun applySmartCoachDelta(deltaKcal: Int) {
        viewModelScope.launch {
            val current = profile.value ?: return@launch
            val newDefault = (current.dailyCalTarget + deltaKcal).coerceIn(1600, 4500)
            val updated = current.copy(
                dailyCalTarget = newDefault,
                dailyCalMin = newDefault - 100,
                dailyCalMax = newDefault + 100
            )
            repo.saveProfile(updated)
            val sign = if (deltaKcal > 0) "+$deltaKcal" else "$deltaKcal"
            emitMessage("Target kalori diperbarui ($sign kkal) → $newDefault kkal/hari!")
        }
    }

    // Food Logging
    fun logFood(food: FoodItemEntity, qty: Double, mealSlot: String) {
        viewModelScope.launch {
            repo.logFood(food, qty, mealSlot, _selectedDate.value)
            emitMessage("Dicatat: ${food.name.substringBefore(" (")} (${qty}x)")
        }
    }

    fun logPreset(preset: MealPresetEntity, mealSlot: String) {
        viewModelScope.launch {
            repo.logPreset(preset, mealSlot, _selectedDate.value)
            emitMessage("Preset dicatat: ${preset.name}")
        }
    }

    fun logDeficitRecommendation(rec: DeficitRecommendation, mealSlot: String = "Malam") {
        viewModelScope.launch {
            rec.choices.forEach { choice ->
                repo.logFood(choice.food, choice.qty, mealSlot, _selectedDate.value)
            }
            emitMessage("Rekomendasi dicatat (+${rec.totalAddedKcal} kkal)!")
        }
    }

    fun updateFoodLogQty(log: DailyFoodLogEntity, newQty: Double) {
        viewModelScope.launch {
            if (newQty <= 0.0) {
                repo.deleteFoodLog(log)
            } else {
                repo.updateFoodLogQty(log, newQty)
            }
        }
    }

    fun deleteFoodLog(log: DailyFoodLogEntity) {
        viewModelScope.launch {
            repo.deleteFoodLog(log)
            emitMessage("Item dihapus dari catatan hari ini")
        }
    }

    // Water
    fun addWater(amountMl: Int) {
        viewModelScope.launch {
            repo.addWater(amountMl, _selectedDate.value)
        }
    }

    fun undoLastWater() {
        viewModelScope.launch {
            repo.undoLastWater(_selectedDate.value)
        }
    }

    // Custom Food & Presets
    fun saveFood(food: FoodItemEntity) {
        viewModelScope.launch {
            repo.saveFood(food)
            emitMessage("Bahan disimpan: ${food.name}")
        }
    }

    fun deleteFood(food: FoodItemEntity) {
        viewModelScope.launch {
            repo.deleteFood(food)
            emitMessage("Bahan dihapus")
        }
    }

    fun savePreset(preset: MealPresetEntity) {
        viewModelScope.launch {
            repo.savePreset(preset)
            emitMessage("Preset tersimpan: ${preset.name}")
        }
    }

    fun deletePreset(preset: MealPresetEntity) {
        viewModelScope.launch {
            repo.deletePreset(preset)
            emitMessage("Preset dihapus")
        }
    }

    // Shopping
    fun toggleShoppingItem(item: ShoppingItemEntity) {
        viewModelScope.launch {
            repo.saveShoppingItem(item.copy(isChecked = !item.isChecked))
        }
    }

    fun addShoppingItem(name: String, group: String, priceIdr: Int, notes: String) {
        viewModelScope.launch {
            repo.saveShoppingItem(
                ShoppingItemEntity(
                    name = name,
                    storageGroup = group,
                    estPriceIdr = priceIdr,
                    notes = notes
                )
            )
            emitMessage("Ditambahkan ke daftar belanja")
        }
    }

    fun deleteShoppingItem(item: ShoppingItemEntity) {
        viewModelScope.launch {
            repo.deleteShoppingItem(item)
        }
    }

    // Workouts
    fun toggleWorkoutSet(
        exercise: WorkoutExerciseEntity,
        setNumber: Int,
        actualValue: Int,
        loadKg: Double,
        completed: Boolean
    ) {
        viewModelScope.launch {
            val session = repo.getOrCreateSessionForDate(todayIso)
            repo.saveSetLog(
                sessionId = session.id,
                exerciseId = exercise.id,
                setNumber = setNumber,
                actualValue = actualValue,
                loadKg = loadKg,
                completed = completed
            )
        }
    }

    fun markTodayWorkoutCompleted(durationSec: Int) {
        viewModelScope.launch {
            val session = repo.getOrCreateSessionForDate(todayIso)
            repo.updateSession(session.copy(completed = true, durationSec = durationSec))
            emitMessage("Sesi latihan hari ini selesai! Otot siap berkembang!")
        }
    }

    fun saveExercise(exercise: WorkoutExerciseEntity) {
        viewModelScope.launch {
            repo.saveExercise(exercise)
            emitMessage("Gerakan disimpan: ${exercise.name}")
        }
    }

    fun deleteExercise(exercise: WorkoutExerciseEntity) {
        viewModelScope.launch {
            repo.deleteExercise(exercise)
            emitMessage("Gerakan dihapus")
        }
    }

    fun upgradeExerciseTarget(exercise: WorkoutExerciseEntity) {
        viewModelScope.launch {
            val upgraded = OverloadEngine.applyIncreaseTarget(exercise)
            repo.saveExercise(upgraded)
            emitMessage("Target ${exercise.name} dinaikkan jadi ${upgraded.targetMin}-${upgraded.targetMax}!")
        }
    }

    fun levelUpExercise(exercise: WorkoutExerciseEntity) {
        viewModelScope.launch {
            val leveled = OverloadEngine.applyLevelUp(exercise)
            repo.saveExercise(leveled)
            emitMessage("Naik level! ${exercise.name}: ${leveled.levelLabel}")
        }
    }

    fun updateWorkoutDays(days: Set<String>) {
        viewModelScope.launch {
            val current = profile.value ?: return@launch
            val encoded = days.joinToString(prefix = "[", postfix = "]") { "\"$it\"" }
            repo.saveProfile(current.copy(workoutDaysJson = encoded))
            emitMessage("Jadwal hari latihan diperbarui")
        }
    }

    // Weight & Local Private Progress Photo
    fun addWeightLog(weightKg: Double, dateIso: String, notes: String, sourcePhotoUri: Uri?) {
        viewModelScope.launch {
            val savedPhotoPath = if (sourcePhotoUri != null) {
                copyPhotoToPrivateStorage(sourcePhotoUri)
            } else null
            repo.addWeight(weightKg, dateIso, savedPhotoPath, notes)
            emitMessage("Timbangan $weightKg kg tercatat!")
        }
    }

    fun deleteWeightLog(log: WeightLogEntity) {
        viewModelScope.launch {
            log.photoUri?.let { path ->
                runCatching { File(path).delete() }
            }
            repo.deleteWeight(log)
            emitMessage("Catatan berat badan dihapus")
        }
    }

    private suspend fun copyPhotoToPrivateStorage(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(app.filesDir, "progress_photos").apply { mkdirs() }
            val dest = File(dir, "progress_${UUID.randomUUID()}.jpg")
            app.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
            dest.absolutePath
        }.getOrNull()
    }

    // Alarms
    fun saveAlarm(alarm: AlarmScheduleEntity) {
        viewModelScope.launch {
            repo.saveAlarm(alarm)
            if (alarm.isEnabled) {
                AlarmScheduler.scheduleAlarm(app, alarm)
            } else {
                AlarmScheduler.cancelAlarm(app, alarm.id)
            }
            emitMessage("Alarm disimpan: ${alarm.title}")
        }
    }

    fun toggleAlarm(alarm: AlarmScheduleEntity) {
        viewModelScope.launch {
            val updated = alarm.copy(isEnabled = !alarm.isEnabled)
            repo.saveAlarm(updated)
            if (updated.isEnabled) {
                AlarmScheduler.scheduleAlarm(app, updated)
                emitMessage("Alarm aktif: ${updated.title}")
            } else {
                AlarmScheduler.cancelAlarm(app, updated.id)
                emitMessage("Alarm dimatikan: ${updated.title}")
            }
        }
    }

    fun deleteAlarm(alarm: AlarmScheduleEntity) {
        viewModelScope.launch {
            AlarmScheduler.cancelAlarm(app, alarm.id)
            repo.deleteAlarm(alarm)
            emitMessage("Alarm dihapus")
        }
    }

    fun testAlarmNow(alarm: AlarmScheduleEntity) {
        AlarmScheduler.triggerImmediateTest(app, alarm)
        emitMessage("Menjalankan tes alarm...")
    }

    fun rescheduleAllAlarms() {
        viewModelScope.launch {
            val all = repo.getAllAlarms()
            AlarmScheduler.scheduleAll(app, all)
            emitMessage("Semua alarm dijadwalkan ulang (${all.count { it.isEnabled }} aktif)")
        }
    }

    // Preferences
    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefs.setDarkMode(enabled) }
    }

    fun setRestSeconds(seconds: Int) {
        viewModelScope.launch { prefs.setRestSeconds(seconds) }
    }

    // Offline JSON Backup & Restore
    suspend fun exportBackupJson(): String = backupRepo.exportToJson()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            val result = backupRepo.importFromJson(rawJson)
            result.onSuccess { count ->
                val all = repo.getAllAlarms()
                AlarmScheduler.scheduleAll(app, all)
                emitMessage("Restore berhasil! ($count data dipulihkan & alarm aktif)")
            }.onFailure { err ->
                emitMessage("Gagal restore JSON: ${err.localizedMessage ?: "format tidak valid"}")
            }
        }
    }
}
