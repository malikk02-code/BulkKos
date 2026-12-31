package com.bulkkos.app.domain

import com.bulkkos.app.data.local.entity.WorkoutExerciseEntity
import com.bulkkos.app.data.local.entity.WorkoutSetLogEntity
import kotlinx.serialization.json.Json

data class OverloadAdvice(
    val readyToProgress: Boolean,
    val canLevelUp: Boolean,
    val nextLevelLabel: String?,
    val message: String
)

object OverloadEngine {

    private val json = Json { ignoreUnknownKeys = true }

    fun parseLevels(levelsJson: String): List<String> = runCatching {
        json.decodeFromString<List<String>>(levelsJson)
    }.getOrDefault(emptyList())

    fun parseMuscles(musclesJson: String): List<String> = runCatching {
        json.decodeFromString<List<String>>(musclesJson)
    }.getOrDefault(emptyList())

    fun parseWorkoutDays(daysJson: String): Set<String> = runCatching {
        json.decodeFromString<List<String>>(daysJson).toSet()
    }.getOrDefault(setOf("MONDAY", "WEDNESDAY", "FRIDAY"))

    fun evaluateOverload(
        exercise: WorkoutExerciseEntity,
        todayCompletedSets: List<WorkoutSetLogEntity>
    ): OverloadAdvice {
        val levels = parseLevels(exercise.levelsJson)
        val hasNextLevel = exercise.levelIndex + 1 < levels.size
        val nextLevel = if (hasNextLevel) levels[exercise.levelIndex + 1] else null

        val allHitMax = todayCompletedSets.size >= exercise.targetSets &&
            todayCompletedSets.all { it.actualValue >= exercise.targetMax }

        if (!allHitMax) {
            return OverloadAdvice(
                readyToProgress = false,
                canLevelUp = false,
                nextLevelLabel = null,
                message = ""
            )
        }

        val unit = if (exercise.metricType == "duration_seconds") "detik" else "rep"
        val inc = if (exercise.metricType == "duration_seconds") "+5 detik" else "+2 rep"
        val msg = if (hasNextLevel) {
            "Mantap! Semua ${exercise.targetSets} set tembus ${exercise.targetMax} $unit! Siap naik level ke \"$nextLevel\" atau tambah target $inc."
        } else {
            "Mantap! Semua ${exercise.targetSets} set tembus ${exercise.targetMax} $unit! Naikkan target $inc (atau tambah beban ransel) untuk sesi berikutnya."
        }

        return OverloadAdvice(
            readyToProgress = true,
            canLevelUp = hasNextLevel,
            nextLevelLabel = nextLevel,
            message = msg
        )
    }

    fun applyIncreaseTarget(exercise: WorkoutExerciseEntity): WorkoutExerciseEntity {
        val delta = if (exercise.metricType == "duration_seconds") 5 else 2
        return exercise.copy(
            targetMin = exercise.targetMin + delta,
            targetMax = exercise.targetMax + delta
        )
    }

    fun applyLevelUp(exercise: WorkoutExerciseEntity): WorkoutExerciseEntity {
        val levels = parseLevels(exercise.levelsJson)
        val nextIdx = (exercise.levelIndex + 1).coerceAtMost((levels.size - 1).coerceAtLeast(0))
        val nextLabel = levels.getOrNull(nextIdx) ?: exercise.levelLabel
        return exercise.copy(
            levelIndex = nextIdx,
            levelLabel = nextLabel
        )
    }

    fun formatPreviousSessionHint(
        previousSets: List<WorkoutSetLogEntity>,
        exercise: WorkoutExerciseEntity
    ): String {
        if (previousSets.isEmpty()) {
            val unit = if (exercise.metricType == "duration_seconds") "detik" else "rep"
            return "Sesi perdana — target ${exercise.targetSets}x${exercise.targetMin}-${exercise.targetMax} $unit"
        }
        val prevText = previousSets.joinToString(", ") { it.actualValue.toString() }
        val suggested = previousSets.mapIndexed { idx, s ->
            val boost = if (idx == 0) (if (exercise.metricType == "duration_seconds") 5 else 1) else 0
            (s.actualValue + boost).coerceAtMost(exercise.targetMax)
        }.joinToString(", ")
        val unit = if (exercise.metricType == "duration_seconds") "dtk" else "rep"
        return "Sesi lalu: $prevText $unit → target hari ini: $suggested $unit"
    }
}
