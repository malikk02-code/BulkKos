package com.bulkkos.app.data.local.dao

import androidx.room.*
import com.bulkkos.app.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workout_exercises WHERE is_active = 1 ORDER BY rowid ASC")
    fun observeActiveExercises(): Flow<List<WorkoutExerciseEntity>>

    @Query("SELECT * FROM workout_exercises ORDER BY rowid ASC")
    suspend fun getAllExercises(): List<WorkoutExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(list: List<WorkoutExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExercise(exercise: WorkoutExerciseEntity)

    @Delete
    suspend fun deleteExercise(exercise: WorkoutExerciseEntity)

    @Query("DELETE FROM workout_exercises")
    suspend fun clearAllExercises()

    // Sessions
    @Query("SELECT * FROM workout_sessions ORDER BY date_iso DESC, id DESC")
    fun observeSessions(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions ORDER BY date_iso DESC, id DESC")
    suspend fun getAllSessions(): List<WorkoutSessionEntity>

    @Query("SELECT * FROM workout_sessions WHERE date_iso = :dateIso ORDER BY id DESC LIMIT 1")
    suspend fun getSessionForDate(dateIso: String): WorkoutSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<WorkoutSessionEntity>)

    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Query("DELETE FROM workout_sessions")
    suspend fun clearAllSessions()

    // Set Logs
    @Query("SELECT * FROM workout_set_logs WHERE session_id = :sessionId ORDER BY exercise_id, set_number ASC")
    fun observeSetsForSession(sessionId: Long): Flow<List<WorkoutSetLogEntity>>

    @Query("SELECT * FROM workout_set_logs ORDER BY id ASC")
    fun observeAllSetLogs(): Flow<List<WorkoutSetLogEntity>>

    @Query("SELECT * FROM workout_set_logs")
    suspend fun getAllSetLogs(): List<WorkoutSetLogEntity>

    @Query(
        """
        SELECT s.* FROM workout_set_logs s
        INNER JOIN workout_sessions ws ON s.session_id = ws.id
        WHERE s.exercise_id = :exerciseId AND ws.date_iso < :beforeDateIso AND s.completed = 1
        ORDER BY ws.date_iso DESC, ws.id DESC, s.set_number ASC
        """
    )
    suspend fun getPreviousSetsForExercise(exerciseId: String, beforeDateIso: String): List<WorkoutSetLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetLog(setLog: WorkoutSetLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSetLogs(logs: List<WorkoutSetLogEntity>)

    @Delete
    suspend fun deleteSetLog(setLog: WorkoutSetLogEntity)

    @Query("DELETE FROM workout_set_logs WHERE session_id = :sessionId AND exercise_id = :exerciseId AND set_number = :setNumber")
    suspend fun deleteSetByKey(sessionId: Long, exerciseId: String, setNumber: Int)

    @Query("DELETE FROM workout_set_logs")
    suspend fun clearAllSetLogs()
}

@Dao
interface WeightDao {
    @Query("SELECT * FROM weight_logs ORDER BY date_iso ASC, id ASC")
    fun observeAllWeights(): Flow<List<WeightLogEntity>>

    @Query("SELECT * FROM weight_logs ORDER BY date_iso ASC, id ASC")
    suspend fun getAllWeights(): List<WeightLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeight(log: WeightLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeights(logs: List<WeightLogEntity>)

    @Delete
    suspend fun deleteWeight(log: WeightLogEntity)

    @Query("DELETE FROM weight_logs")
    suspend fun clearAll()
}

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarm_schedules ORDER BY hour ASC, minute ASC, id ASC")
    fun observeAllAlarms(): Flow<List<AlarmScheduleEntity>>

    @Query("SELECT * FROM alarm_schedules ORDER BY hour ASC, minute ASC, id ASC")
    suspend fun getAllAlarms(): List<AlarmScheduleEntity>

    @Query("SELECT * FROM alarm_schedules WHERE id = :id")
    suspend fun getAlarmById(id: Int): AlarmScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarms(alarms: List<AlarmScheduleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlarm(alarm: AlarmScheduleEntity)

    @Delete
    suspend fun deleteAlarm(alarm: AlarmScheduleEntity)

    @Query("DELETE FROM alarm_schedules")
    suspend fun clearAll()
}
