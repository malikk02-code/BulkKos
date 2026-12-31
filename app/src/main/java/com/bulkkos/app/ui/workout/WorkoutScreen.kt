package com.bulkkos.app.ui.workout

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
    val todayDayName = remember { LocalDate.now().dayOfWeek.name }
    val workoutDays = remember(profile.workoutDaysJson) {
        OverloadEngine.parseWorkoutDays(profile.workoutDaysJson)
    }
    val isWorkoutDay = todayDayName in workoutDays

    val todaySession = remember(sessions, todayIso) {
        sessions.firstOrNull { it.dateIso == todayIso }
    }
    val todaySets = remember(allSetLogs, todaySession) {
        if (todaySession == null) emptyList() else allSetLogs.filter { it.sessionId == todaySession.id }
    }

    // Rest timer state
    var restRemaining by remember { mutableIntStateOf(0) }
    var restRunning by remember { mutableStateOf(false) }

    // Plank countdown timer state
    var plankTargetSec by remember { mutableIntStateOf(30) }
    var plankRemaining by remember { mutableIntStateOf(0) }
    var plankRunning by remember { mutableStateOf(false) }

    // Active workout duration counter
    var sessionStartMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Schedule Status Banner
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Latihan Kosan",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { showEditDaysDialog = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Jadwal", fontSize = 12.sp)
                    }
                    FilledTonalButton(
                        onClick = { showAddExerciseDialog = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Gerakan", fontSize = 12.sp)
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isWorkoutDay) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isWorkoutDay) Icons.Default.FitnessCenter else Icons.Default.SelfImprovement,
                        contentDescription = null,
                        tint = if (isWorkoutDay) MaterialTheme.colorScheme.onPrimaryContainer else AmberAccent,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (isWorkoutDay) "HARI LATIHAN! (~25 Menit)" else "HARI ISTIRAHAT (Rest Day)",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (isWorkoutDay) "Centang tiap set selesai — Rest Timer otomatis jalan! Tanpa latihan, kalori cuma jadi lemak."
                            else "Fokus penuhi target kalori & tidur 7–9 jam hari ini. Kamu tetap bisa latihan di bawah jika mau tukar hari.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // Rest Timer & Plank Timer Bar
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Rest Timer Otomatis", fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = if (restRemaining > 0) formatSeconds(restRemaining) else "${defaultRestSeconds} dtk",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = if (restRunning) AmberAccent else MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(60, 90, 120).forEach { sec ->
                            FilterChip(
                                selected = defaultRestSeconds == sec,
                                onClick = { viewModel.setRestSeconds(sec) },
                                label = { Text("${sec}d") }
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        if (restRunning) {
                            OutlinedButton(onClick = { restRunning = false; restRemaining = 0 }) {
                                Text("Stop", fontSize = 12.sp)
                            }
                        } else {
                            FilledTonalButton(onClick = { restRemaining = defaultRestSeconds; restRunning = true }) {
                                Text("Mulai", fontSize = 12.sp)
                            }
                        }
                    }

                    HorizontalDivider()

                    // Dedicated Plank Countdown Timer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Timer Khusus Plank", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(
                                text = if (plankRunning) "Tahan! Sisa ${plankRemaining} detik" else "Target: $plankTargetSec detik",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (plankRunning) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { plankTargetSec = (plankTargetSec - 5).coerceAtLeast(15) }) {
                                Icon(Icons.Default.Remove, contentDescription = "Kurangi plank", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { plankTargetSec = (plankTargetSec + 5).coerceAtMost(120) }) {
                                Icon(Icons.Default.Add, contentDescription = "Tambah plank", modifier = Modifier.size(18.dp))
                            }
                            FilledTonalButton(
                                onClick = {
                                    if (plankRunning) {
                                        plankRunning = false
                                        plankRemaining = 0
                                    } else {
                                        plankRemaining = plankTargetSec
                                        plankRunning = true
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(if (plankRunning) "Stop" else "Start Plank", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Exercises List with Progression Ladder + Set Checklists + Overload Detection
        items(exercises, key = { it.id }) { exercise ->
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

            val exerciseTodaySets = todaySets.filter { it.exerciseId == exercise.id && it.completed }

            ExerciseWorkoutCard(
                exercise = exercise,
                previousSets = previousSessionSets,
                todaySets = exerciseTodaySets,
                onSelectLevel = { newIdx, newLabel ->
                    viewModel.saveExercise(exercise.copy(levelIndex = newIdx, levelLabel = newLabel))
                },
                onUpdateLoadKg = { newLoad ->
                    viewModel.saveExercise(exercise.copy(loadKg = newLoad))
                },
                onToggleSet = { setNumber, actualValue, completed ->
                    viewModel.toggleWorkoutSet(exercise, setNumber, actualValue, exercise.loadKg, completed)
                    if (completed) {
                        restRemaining = defaultRestSeconds
                        restRunning = true
                    }
                },
                onUpgradeTarget = { viewModel.upgradeExerciseTarget(exercise) },
                onLevelUp = { viewModel.levelUpExercise(exercise) }
            )
        }

        // Finish Session CTA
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
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (todaySession?.completed == true) "Sesi Hari Ini Tersimpan ($completedCount set)"
                    else "Selesaikan Sesi Latihan ($completedCount set selesai)",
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
private fun ExerciseWorkoutCard(
    exercise: WorkoutExerciseEntity,
    previousSets: List<WorkoutSetLogEntity>,
    todaySets: List<WorkoutSetLogEntity>,
    onSelectLevel: (Int, String) -> Unit,
    onUpdateLoadKg: (Double) -> Unit,
    onToggleSet: (Int, Int, Boolean) -> Unit,
    onUpgradeTarget: () -> Unit,
    onLevelUp: () -> Unit
) {
    val levels = remember(exercise.levelsJson) { OverloadEngine.parseLevels(exercise.levelsJson) }
    val muscles = remember(exercise.targetMusclesJson) { OverloadEngine.parseMuscles(exercise.targetMusclesJson) }
    val prevHint = remember(previousSets, exercise) { OverloadEngine.formatPreviousSessionHint(previousSets, exercise) }
    val overloadAdvice = remember(exercise, todaySets) { OverloadEngine.evaluateOverload(exercise, todaySets) }
    val unit = if (exercise.metricType == "duration_seconds") "dtk" else "rep"

    var levelExpanded by remember { mutableStateOf(false) }
    var loadText by remember(exercise.loadKg) { mutableStateOf(if (exercise.loadKg > 0) exercise.loadKg.toString() else "") }

    // Local editable value per set
    val setValues = remember(exercise.id, exercise.targetSets, exercise.targetMin, todaySets) {
        mutableStateMapOf<Int, String>().apply {
            for (s in 1..exercise.targetSets) {
                val existing = todaySets.firstOrNull { it.setNumber == s }
                val prev = previousSets.firstOrNull { it.setNumber == s }
                this[s] = (existing?.actualValue ?: prev?.actualValue ?: exercise.targetMin).toString()
            }
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(exercise.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    if (muscles.isNotEmpty()) {
                        Text(
                            text = muscles.joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Text(
                    text = "${exercise.targetSets}x${exercise.targetMin}-${exercise.targetMax} $unit",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            // Progression Ladder Selector
            if (levels.isNotEmpty()) {
                Box {
                    OutlinedButton(
                        onClick = { levelExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Lv.${exercise.levelIndex + 1}: ${exercise.levelLabel.ifBlank { levels.getOrNull(exercise.levelIndex) ?: "" }}",
                            modifier = Modifier.weight(1f),
                            fontSize = 12.sp
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(expanded = levelExpanded, onDismissRequest = { levelExpanded = false }) {
                        levels.forEachIndexed { idx, lvl ->
                            DropdownMenuItem(
                                text = { Text("Lv.${idx + 1}: $lvl", fontSize = 13.sp) },
                                onClick = {
                                    levelExpanded = false
                                    onSelectLevel(idx, lvl)
                                }
                            )
                        }
                    }
                }
            }

            // Previous Session Comparison Hint
            Text(
                text = prevHint,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Optional Backpack Load (kg)
            if (exercise.id == "backpack_row" || exercise.levelLabel.contains("Backpack", ignoreCase = true)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Beban ransel (kg):", style = MaterialTheme.typography.labelMedium)
                    OutlinedTextField(
                        value = loadText,
                        onValueChange = {
                            loadText = it
                            it.toDoubleOrNull()?.let(onUpdateLoadKg)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.width(90.dp)
                    )
                }
            }

            // Set Checklist Rows
            for (setNum in 1..exercise.targetSets) {
                val isDone = todaySets.any { it.setNumber == setNum && it.completed }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(
                        checked = isDone,
                        onCheckedChange = { checked ->
                            val valInt = setValues[setNum]?.toIntOrNull() ?: exercise.targetMin
                            onToggleSet(setNum, valInt, checked)
                        }
                    )
                    Text("Set $setNum", fontWeight = FontWeight.Medium, modifier = Modifier.width(48.dp))
                    OutlinedTextField(
                        value = setValues[setNum] ?: exercise.targetMin.toString(),
                        onValueChange = { newVal ->
                            setValues[setNum] = newVal
                            if (isDone) {
                                newVal.toIntOrNull()?.let { v -> onToggleSet(setNum, v, true) }
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        suffix = { Text(unit, fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Automatic Progressive Overload Suggestion Banner
            if (overloadAdvice.readyToProgress) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = EmeraldPrimary.copy(alpha = 0.18f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Progressive Overload Siap!",
                            fontWeight = FontWeight.Bold,
                            color = EmeraldPrimary,
                            fontSize = 13.sp
                        )
                        Text(overloadAdvice.message, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = onUpgradeTarget) {
                                Text(if (exercise.metricType == "duration_seconds") "+5 Detik" else "+2 Rep", fontSize = 12.sp)
                            }
                            if (overloadAdvice.canLevelUp) {
                                Button(onClick = onLevelUp) {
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
        title = { Text("Atur Hari Latihan (Rekomendasi 3x/mgg)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                allDays.forEach { (key, label) ->
                    val checked = key in selected
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                if (checked) selected.remove(key) else selected.add(key)
                            }
                        )
                        Text(label)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selected.isNotEmpty(),
                onClick = { onSave(selected.toSet()) }
            ) { Text("Simpan") }
        },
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
        title = { Text("Tambah Gerakan Custom") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Gerakan (mis. Dumbbell Curl)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = setsText, onValueChange = { setsText = it },
                        label = { Text("Set") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                    OutlinedTextField(
                        value = minText, onValueChange = { minText = it },
                        label = { Text("Min") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                    OutlinedTextField(
                        value = maxText, onValueChange = { maxText = it },
                        label = { Text("Max") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !isDuration, onClick = { isDuration = false }, label = { Text("Repetisi") })
                    FilterChip(selected = isDuration, onClick = { isDuration = true }, label = { Text("Durasi (Detik)") })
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

private fun formatSeconds(totalSec: Int): String {
    val m = totalSec / 60
    val s = totalSec % 60
    return "%d:%02d".format(m, s)
}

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
