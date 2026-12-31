package com.bulkkos.app.ui.workout

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bulkkos.app.data.local.entity.UserProfileEntity
import com.bulkkos.app.data.local.entity.WorkoutExerciseEntity
import com.bulkkos.app.data.local.entity.WorkoutSessionEntity
import com.bulkkos.app.data.local.entity.WorkoutSetLogEntity
import com.bulkkos.app.domain.OverloadEngine
import com.bulkkos.app.ui.BulkKosViewModel
import com.bulkkos.app.ui.theme.AmberAccent
import com.bulkkos.app.ui.theme.EmeraldPrimary
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.UUID

@Composable
fun WorkoutScreen(
    viewModel: BulkKosViewModel,
    profile: UserProfileEntity,
    exercises: List<WorkoutExerciseEntity>,
    sessions: List<WorkoutSessionEntity>,
    allSetLogs: List<WorkoutSetLogEntity>,
    defaultRestSeconds: Int
) {
    val context = LocalContext.current
    val todayIso = remember { LocalDate.now().toString() }
    val workoutDays = remember(profile.workoutDaysJson) {
        OverloadEngine.parseWorkoutDays(profile.workoutDaysJson)
    }
    val isWorkoutDay = LocalDate.now().dayOfWeek.name in workoutDays

    val todaySession = remember(sessions, todayIso) {
        sessions.firstOrNull { it.dateIso == todayIso }
    }
    val todaySets = remember(allSetLogs, todaySession) {
        if (todaySession == null) emptyList() else allSetLogs.filter { it.sessionId == todaySession.id }
    }

    // Default expanded exercise: first unfinished exercise (focus 1 at a time!)
    var expandedExerciseId by remember(exercises) {
        mutableStateOf(exercises.firstOrNull()?.id)
    }

    // Rest timer state (only prominent when running!)
    var restRemaining by remember { mutableIntStateOf(0) }
    var restRunning by remember { mutableStateOf(false) }

    // Plank countdown timer state
    var plankTargetSec by remember { mutableIntStateOf(30) }
    var plankRemaining by remember { mutableIntStateOf(0) }
    var plankRunning by remember { mutableStateOf(false) }

    val sessionStartMillis = remember { System.currentTimeMillis() }
    var showEditDaysDialog by remember { mutableStateOf(false) }
    var showAddExerciseDialog by remember { mutableStateOf(false) }

    LaunchedEffect(restRunning, restRemaining) {
        if (restRunning && restRemaining > 0) {
            delay(1000L)
            restRemaining -= 1
            if (restRemaining == 0) {
                restRunning = false
                playTimerFinishedBeepAndVibrate(context)
            }
        }
    }

    LaunchedEffect(plankRunning, plankRemaining) {
        if (plankRunning && plankRemaining > 0) {
            delay(1000L)
            plankRemaining -= 1
            if (plankRemaining == 0) {
                plankRunning = false
                playTimerFinishedBeepAndVibrate(context)
            }
        }
    }

    val doneExercises = exercises.count { ex ->
        todaySets.count { it.exerciseId == ex.id && it.completed } >= ex.targetSets
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Clean Compact Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isWorkoutDay) "Hari Latihan" else "Hari Istirahat",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isWorkoutDay) MaterialTheme.colorScheme.primary else AmberAccent
                    )
                    Text(
                        text = "$doneExercises / ${exercises.size} gerakan selesai • Rest ${defaultRestSeconds}d",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { showEditDaysDialog = true }) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = "Atur jadwal")
                    }
                    IconButton(onClick = { showAddExerciseDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Tambah gerakan")
                    }
                }
            }
        }

        // Active Rest Timer Banner (only shows when resting!)
        if (restRunning) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = AmberAccent.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Timer, contentDescription = null, tint = AmberAccent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Istirahat", fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = formatSeconds(restRemaining),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AmberAccent
                        )
                        TextButton(onClick = { restRunning = false; restRemaining = 0 }) {
                            Text("Lewati")
                        }
                    }
                }
            }
        }

        // Accordion Exercises (1 expanded at a time = super clean!)
        itemsIndexed(exercises, key = { _, ex -> ex.id }) { index, exercise ->
            val isExpanded = expandedExerciseId == exercise.id
            val exerciseTodaySets = todaySets.filter { it.exerciseId == exercise.id && it.completed }
            val previousSessionSets = remember(sessions, allSetLogs, exercise.id, todayIso) {
                val prevSessions = sessions.filter { it.dateIso < todayIso }.sortedByDescending { it.dateIso }
                val latestPrevSession = prevSessions.firstOrNull { sess ->
                    allSetLogs.any { it.sessionId == sess.id && it.exerciseId == exercise.id && it.completed }
                }
                if (latestPrevSession != null) {
                    allSetLogs.filter { it.sessionId == latestPrevSession.id && it.exerciseId == exercise.id && it.completed }
                        .sortedBy { it.setNumber }
                } else emptyList()
            }

            AccordionExerciseCard(
                orderNumber = index + 1,
                exercise = exercise,
                isExpanded = isExpanded,
                onToggleExpand = {
                    expandedExerciseId = if (isExpanded) null else exercise.id
                },
                previousSets = previousSessionSets,
                todaySets = exerciseTodaySets,
                plankTargetSec = plankTargetSec,
                plankRemaining = plankRemaining,
                plankRunning = plankRunning,
                onPlankTargetChange = { plankTargetSec = it },
                onTogglePlankTimer = {
                    if (plankRunning) {
                        plankRunning = false
                        plankRemaining = 0
                    } else {
                        plankRemaining = plankTargetSec
                        plankRunning = true
                    }
                },
                onSelectLevel = { idx, lbl ->
                    viewModel.saveExercise(exercise.copy(levelIndex = idx, levelLabel = lbl))
                },
                onToggleSet = { setNum, valInt, checked ->
                    viewModel.toggleWorkoutSet(exercise, setNum, valInt, exercise.loadKg, checked)
                    if (checked) {
                        restRemaining = defaultRestSeconds
                        restRunning = true
                    }
                },
                onUpgradeTarget = { viewModel.upgradeExerciseTarget(exercise) },
                onLevelUp = { viewModel.levelUpExercise(exercise) }
            )
        }

        // Compact Rest Duration Chips + Finish Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Rest:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                listOf(60, 90, 120).forEach { sec ->
                    FilterChip(
                        selected = defaultRestSeconds == sec,
                        onClick = { viewModel.setRestSeconds(sec) },
                        label = { Text("${sec}d", fontSize = 12.sp) }
                    )
                }
            }
        }

        item {
            val completedCount = todaySets.count { it.completed }
            Button(
                onClick = {
                    val durSec = ((System.currentTimeMillis() - sessionStartMillis) / 1000L).toInt().coerceAtLeast(60)
                    viewModel.markTodayWorkoutCompleted(durSec)
                },
                enabled = completedCount > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = if (todaySession?.completed == true) "Sesi Tersimpan ($completedCount set)"
                    else "Selesai Latihan ($completedCount set)",
                    fontWeight = FontWeight.Bold
                )
            }
        }

        item { Spacer(modifier = Modifier.height(64.dp)) }
    }

    if (showEditDaysDialog) {
        EditWorkoutDaysDialog(
            currentDays = workoutDays,
            onDismiss = { showEditDaysDialog = false },
            onSave = {
                viewModel.updateWorkoutDays(it)
                showEditDaysDialog = false
            }
        )
    }

    if (showAddExerciseDialog) {
        AddCustomExerciseDialog(
            onDismiss = { showAddExerciseDialog = false },
            onSave = {
                viewModel.saveExercise(it)
                showAddExerciseDialog = false
            }
        )
    }
}

@Composable
private fun AccordionExerciseCard(
    orderNumber: Int,
    exercise: WorkoutExerciseEntity,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    previousSets: List<WorkoutSetLogEntity>,
    todaySets: List<WorkoutSetLogEntity>,
    plankTargetSec: Int,
    plankRemaining: Int,
    plankRunning: Boolean,
    onPlankTargetChange: (Int) -> Unit,
    onTogglePlankTimer: () -> Unit,
    onSelectLevel: (Int, String) -> Unit,
    onToggleSet: (Int, Int, Boolean) -> Unit,
    onUpgradeTarget: () -> Unit,
    onLevelUp: () -> Unit
) {
    val levels = remember(exercise.levelsJson) { OverloadEngine.parseLevels(exercise.levelsJson) }
    val overloadAdvice = remember(exercise, todaySets) { OverloadEngine.evaluateOverload(exercise, todaySets) }
    val unit = if (exercise.metricType == "duration_seconds") "dtk" else "rep"
    val stepDelta = if (exercise.metricType == "duration_seconds") 5 else 1
    val allDone = todaySets.size >= exercise.targetSets

    var levelMenuOpen by remember { mutableStateOf(false) }

    val setValues = remember(exercise.id, exercise.targetSets, exercise.targetMin, todaySets) {
        mutableStateMapOf<Int, Int>().apply {
            for (s in 1..exercise.targetSets) {
                val existing = todaySets.firstOrNull { it.setNumber == s }
                val prev = previousSets.firstOrNull { it.setNumber == s }
                this[s] = existing?.actualValue ?: prev?.actualValue ?: exercise.targetMin
            }
        }
    }

    Card(
        onClick = onToggleExpand,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (allDone) EmeraldPrimary.copy(alpha = 0.14f)
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Compact Header Row (always visible)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (allDone) Icons.Default.CheckCircle else Icons.Default.PlayCircleOutline,
                        contentDescription = null,
                        tint = if (allDone) EmeraldPrimary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("$orderNumber. ${exercise.name}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            text = "${todaySets.size}/${exercise.targetSets} set • Target ${exercise.targetMin}–${exercise.targetMax} $unit",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null
                )
            }

            // Expanded Body (clean stepper controls!)
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    // Level selector chip
                    if (levels.isNotEmpty()) {
                        Box {
                            AssistChip(
                                onClick = { levelMenuOpen = true },
                                label = { Text("Lv.${exercise.levelIndex + 1}: ${exercise.levelLabel}", fontSize = 12.sp) },
                                trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                            DropdownMenu(expanded = levelMenuOpen, onDismissRequest = { levelMenuOpen = false }) {
                                levels.forEachIndexed { idx, lvl ->
                                    DropdownMenuItem(
                                        text = { Text("Lv.${idx + 1}: $lvl", fontSize = 13.sp) },
                                        onClick = {
                                            levelMenuOpen = false
                                            onSelectLevel(idx, lvl)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Built-in Plank Countdown right inside the Plank card
                    if (exercise.metricType == "duration_seconds") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (plankRunning) "Tahan: ${plankRemaining} dtk" else "Timer Plank: ${plankTargetSec} dtk",
                                fontWeight = FontWeight.Bold,
                                color = if (plankRunning) EmeraldPrimary else MaterialTheme.colorScheme.primary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onPlankTargetChange((plankTargetSec - 5).coerceAtLeast(15)) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { onPlankTargetChange((plankTargetSec + 5).coerceAtMost(120)) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                FilledTonalButton(
                                    onClick = onTogglePlankTimer,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text(if (plankRunning) "Stop" else "Mulai", fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    // Clean Set Rows with [-] 10 [+] Steppers
                    for (setNum in 1..exercise.targetSets) {
                        val isDone = todaySets.any { it.setNumber == setNum && it.completed }
                        val currentVal = setValues[setNum] ?: exercise.targetMin
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = isDone,
                                    onCheckedChange = { checked -> onToggleSet(setNum, currentVal, checked) }
                                )
                                Text("Set $setNum", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FilledTonalIconButton(
                                    onClick = {
                                        val next = (currentVal - stepDelta).coerceAtLeast(1)
                                        setValues[setNum] = next
                                        if (isDone) onToggleSet(setNum, next, true)
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = "$currentVal $unit",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    modifier = Modifier.width(56.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                FilledTonalIconButton(
                                    onClick = {
                                        val next = currentVal + stepDelta
                                        setValues[setNum] = next
                                        if (isDone) onToggleSet(setNum, next, true)
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    // Overload Ready Compact CTA
                    if (overloadAdvice.readyToProgress) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(onClick = onUpgradeTarget, modifier = Modifier.weight(1f)) {
                                Text("Target +$stepDelta $unit", fontSize = 12.sp)
                            }
                            if (overloadAdvice.canLevelUp) {
                                Button(onClick = onLevelUp, modifier = Modifier.weight(1f)) {
                                    Text("Naik Level!", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditWorkoutDaysDialog(
    currentDays: Set<String>,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit
) {
    val selected = remember { mutableStateListOf<String>().apply { addAll(currentDays) } }
    val allDays = listOf(
        DayOfWeek.MONDAY.name to "Senin",
        DayOfWeek.TUESDAY.name to "Selasa",
        DayOfWeek.WEDNESDAY.name to "Rabu",
        DayOfWeek.THURSDAY.name to "Kamis",
        DayOfWeek.FRIDAY.name to "Jumat",
        DayOfWeek.SATURDAY.name to "Sabtu",
        DayOfWeek.SUNDAY.name to "Minggu"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hari Latihan") },
        text = {
            Column {
                allDays.forEach { (key, label) ->
                    val checked = key in selected
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { if (checked) selected.remove(key) else selected.add(key) }
                        )
                        Text(label)
                    }
                }
            }
        },
        confirmButton = { Button(enabled = selected.isNotEmpty(), onClick = { onSave(selected.toSet()) }) { Text("Simpan") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun AddCustomExerciseDialog(
    onDismiss: () -> Unit,
    onSave: (WorkoutExerciseEntity) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var setsText by remember { mutableStateOf("3") }
    var minText by remember { mutableStateOf("8") }
    var maxText by remember { mutableStateOf("12") }
    var isDuration by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Gerakan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Gerakan") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = setsText, onValueChange = { setsText = it }, label = { Text("Set") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = minText, onValueChange = { minText = it }, label = { Text("Min") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = maxText, onValueChange = { maxText = it }, label = { Text("Max") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !isDuration, onClick = { isDuration = false }, label = { Text("Repetisi") })
                    FilterChip(selected = isDuration, onClick = { isDuration = true }, label = { Text("Detik") })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        WorkoutExerciseEntity(
                            id = "custom_ex_${UUID.randomUUID().toString().take(8)}",
                            name = name.trim(),
                            targetMusclesJson = """["Custom"]""",
                            levelsJson = """["${name.trim()}"]""",
                            levelIndex = 0,
                            levelLabel = name.trim(),
                            targetSets = setsText.toIntOrNull()?.coerceIn(1, 8) ?: 3,
                            targetMin = minText.toIntOrNull() ?: 8,
                            targetMax = maxText.toIntOrNull() ?: 12,
                            metricType = if (isDuration) "duration_seconds" else "reps"
                        )
                    )
                }
            ) { Text("Tambah") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

private fun formatSeconds(totalSec: Int): String = "%d:%02d".format(totalSec / 60, totalSec % 60)

private fun playTimerFinishedBeepAndVibrate(context: Context) {
    runCatching {
        val tone = ToneGenerator(AudioManager.STREAM_ALARM, 100)
        tone.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 600)
    }
    runCatching {
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vib.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 350, 150, 350), -1))
    }
}
