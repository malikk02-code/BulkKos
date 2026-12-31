package com.bulkkos.app.ui.progress

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.bulkkos.app.data.local.dao.DailyNutritionTotals
import com.bulkkos.app.data.local.entity.AlarmScheduleEntity
import com.bulkkos.app.data.local.entity.UserProfileEntity
import com.bulkkos.app.data.local.entity.WeightLogEntity
import com.bulkkos.app.domain.CalorieCalculator
import com.bulkkos.app.domain.CoachStatus
import com.bulkkos.app.ui.BulkKosViewModel
import com.bulkkos.app.ui.onboarding.AlarmPermissionDiagnosticsCard
import com.bulkkos.app.ui.reminders.RemindersSubTab
import com.bulkkos.app.ui.theme.AmberAccent
import com.bulkkos.app.ui.theme.CoralAlert
import com.bulkkos.app.ui.theme.EmeraldPrimary
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min

@Composable
fun ProgressAndAlarmScreen(
    viewModel: BulkKosViewModel,
    profile: UserProfileEntity,
    weights: List<WeightLogEntity>,
    dailyTotals: List<DailyNutritionTotals>,
    alarms: List<AlarmScheduleEntity>,
    darkMode: Boolean
) {
    var subTab by remember { mutableIntStateOf(0) }
    val titles = listOf("Progres & Budget", "Alarm Kuat", "Pengaturan & Backup")

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = subTab) {
            titles.forEachIndexed { idx, title ->
                Tab(
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                    text = { Text(title, fontSize = 12.sp, maxLines = 1) }
                )
            }
        }

        when (subTab) {
            0 -> ProgressAndBudgetSubTab(
                viewModel = viewModel,
                profile = profile,
                weights = weights,
                dailyTotals = dailyTotals
            )
            1 -> RemindersSubTab(
                viewModel = viewModel,
                alarms = alarms
            )
            2 -> SettingsAndBackupSubTab(
                viewModel = viewModel,
                profile = profile,
                darkMode = darkMode
            )
        }
    }
}

@Composable
private fun ProgressAndBudgetSubTab(
    viewModel: BulkKosViewModel,
    profile: UserProfileEntity,
    weights: List<WeightLogEntity>,
    dailyTotals: List<DailyNutritionTotals>
) {
    var showAddWeightDialog by remember { mutableStateOf(false) }

    val latestWeight = weights.lastOrNull()?.weightKg ?: profile.startWeightKg
    val bmi = CalorieCalculator.calculateBmi(latestWeight, profile.heightCm)
    val bmiCat = CalorieCalculator.bmiCategory(bmi)
    val coachEval = remember(weights, profile) { CalorieCalculator.evaluateSmartCoach(weights, profile) }

    val today = LocalDate.now()
    val last7Days = dailyTotals.filter {
        runCatching { LocalDate.parse(it.dateIso) >= today.minusDays(6) }.getOrDefault(false)
    }
    val last30Days = dailyTotals.filter {
        runCatching { LocalDate.parse(it.dateIso) >= today.minusDays(29) }.getOrDefault(false)
    }
    val weeklySpent = last7Days.sumOf { it.totalPrice }
    val monthlySpent = last30Days.sumOf { it.totalPrice }
    val avgDailySpent = if (last30Days.isNotEmpty()) monthlySpent / last30Days.size else 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Weight Header + Add Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${"%.1f".format(latestWeight)} kg",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Target: ${profile.targetWeightMinKg}–${profile.targetWeightMaxKg} kg • IMT ${"%.1f".format(bmi)} ($bmiCat)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(onClick = { showAddWeightDialog = true }) {
                    Icon(Icons.Default.MonitorWeight, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Catat BB")
                }
            }
        }

        // Line Chart (49kg -> target 55-58kg zone)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Grafik Perjalanan Berat Badan", fontWeight = FontWeight.Bold)
                    WeightLineChart(
                        weights = weights,
                        targetMin = profile.targetWeightMinKg,
                        targetMax = profile.targetWeightMaxKg
                    )
                    Text(
                        text = "Zona hijau = target ideal ${profile.targetWeightMinKg}–${profile.targetWeightMaxKg} kg",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldPrimary
                    )
                }
            }
        }

        // Smart Coach Card
        item {
            val coachColor = when (coachEval.status) {
                CoachStatus.IDEAL -> EmeraldPrimary
                CoachStatus.STALLED, CoachStatus.SLIGHTLY_SLOW -> AmberAccent
                CoachStatus.TOO_FAST -> CoralAlert
                CoachStatus.NEED_MORE_DATA -> MaterialTheme.colorScheme.primary
            }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = coachColor.copy(alpha = 0.16f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = coachColor)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Smart Coach: ${coachEval.headline}", fontWeight = FontWeight.Bold, color = coachColor)
                    }
                    Text(coachEval.explanation, style = MaterialTheme.typography.bodySmall)
                    if (coachEval.suggestedCalorieDelta != 0) {
                        val delta = coachEval.suggestedCalorieDelta
                        val label = if (delta > 0) "Naikkan Target +$delta kkal/hari" else "Kurangi Surplus $delta kkal/hari"
                        Button(onClick = { viewModel.applySmartCoachDelta(delta) }) {
                            Text(label, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Budget Anak Kos Report
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Laporan Budget Anak Kos", fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BudgetStat("7 Hari Terakhir", "Rp${CalorieCalculator.formatRupiah(weeklySpent)}")
                        BudgetStat("30 Hari", "Rp${CalorieCalculator.formatRupiah(monthlySpent)}")
                        BudgetStat(
                            "Rata-rata/Hari",
                            "Rp${CalorieCalculator.formatRupiah(avgDailySpent)}",
                            highlight = if (avgDailySpent > profile.dailyBudgetIdr) CoralAlert else EmeraldPrimary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (avgDailySpent.toFloat() / profile.dailyBudgetIdr.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = if (avgDailySpent > profile.dailyBudgetIdr) CoralAlert else EmeraldPrimary
                    )
                    Text(
                        text = "Batas target budget: Rp${CalorieCalculator.formatRupiah(profile.dailyBudgetIdr)}/hari",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Weight History & Private Local Progress Photos
        item {
            Text("Riwayat Timbangan & Foto Privat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(weights.reversed(), key = { it.id }) { log ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!log.photoUri.isNullOrBlank()) {
                        AsyncImage(
                            model = File(log.photoUri),
                            contentDescription = "Foto progres privat",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${"%.1f".format(log.weightKg)} kg — ${log.dateIso}", fontWeight = FontWeight.Bold)
                        if (log.notes.isNotBlank()) {
                            Text(log.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (weights.size > 1) {
                        IconButton(onClick = { viewModel.deleteWeightLog(log) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = CoralAlert, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(64.dp)) }
    }

    if (showAddWeightDialog) {
        AddWeightDialog(
            defaultWeight = latestWeight,
            onDismiss = { showAddWeightDialog = false },
            onSave = { w, notes, photoUri ->
                viewModel.addWeightLog(w, LocalDate.now().toString(), notes, photoUri)
                showAddWeightDialog = false
            }
        )
    }
}

@Composable
private fun WeightLineChart(
    weights: List<WeightLogEntity>,
    targetMin: Double,
    targetMax: Double
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp)
    ) {
        val allValues = weights.map { it.weightKg } + listOf(targetMin, targetMax)
        val minY = (allValues.minOrNull() ?: 45.0) - 1.5
        val maxY = (allValues.maxOrNull() ?: 60.0) + 1.5
        val spanY = max(1.0, maxY - minY)

        fun mapY(v: Double): Float = size.height - (((v - minY) / spanY).toFloat() * size.height)

        // Shaded Target Zone (55-58 kg)
        val yTopTarget = mapY(targetMax)
        val yBottomTarget = mapY(targetMin)
        drawRect(
            color = EmeraldPrimary.copy(alpha = 0.2f),
            topLeft = Offset(0f, min(yTopTarget, yBottomTarget)),
            size = Size(size.width, kotlin.math.abs(yBottomTarget - yTopTarget))
        )

        // Horizontal reference lines
        for (i in 0..3) {
            val y = size.height * (i / 3f)
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }

        if (weights.isEmpty()) return@Canvas

        val pts = weights.mapIndexed { idx, w ->
            val x = if (weights.size == 1) size.width / 2f
            else (idx.toFloat() / (weights.size - 1)) * (size.width - 24f) + 12f
            Offset(x, mapY(w.weightKg))
        }

        if (pts.size > 1) {
            val path = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                pts.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(path, color = lineColor, style = Stroke(width = 6f))
        }

        pts.forEach { p ->
            drawCircle(color = lineColor, radius = 9f, center = p)
            drawCircle(color = Color.White, radius = 4f, center = p)
        }
    }
}

@Composable
private fun BudgetStat(label: String, value: String, highlight: Color? = null) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyMedium,
            color = highlight ?: MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun AddWeightDialog(
    defaultWeight: Double,
    onDismiss: () -> Unit,
    onSave: (Double, String, Uri?) -> Unit
) {
    var weightText by remember { mutableStateOf(defaultWeight.toString()) }
    var notes by remember { mutableStateOf("") }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        pickedPhotoUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat Timbangan Pagi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("Berat Badan (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan (opsional)") },
                    singleLine = true
                )
                OutlinedButton(
                    onClick = { photoPicker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (pickedPhotoUri != null) "Foto Privat Terpilih ✓" else "Tambah Foto Progres Privat (Lokal)")
                }
                Text(
                    text = "Foto disalin ke folder privat aplikasi (100% offline, tidak diunggah).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val w = weightText.toDoubleOrNull() ?: return@Button
                    onSave(w, notes.trim(), pickedPhotoUri)
                }
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun SettingsAndBackupSubTab(
    viewModel: BulkKosViewModel,
    profile: UserProfileEntity,
    darkMode: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var calTargetText by remember(profile.dailyCalTarget) { mutableStateOf(profile.dailyCalTarget.toString()) }
    var protTargetText by remember(profile.dailyProteinTarget) { mutableStateOf(profile.dailyProteinTarget.toString()) }
    var budgetText by remember(profile.dailyBudgetIdr) { mutableStateOf(profile.dailyBudgetIdr.toString()) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val jsonText = viewModel.exportBackupJson()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(jsonText.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    viewModel.emitMessage("Backup JSON berhasil disimpan!")
                }.onFailure {
                    viewModel.emitMessage("Gagal menulis file backup")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                if (raw != null) {
                    viewModel.importBackupJson(raw)
                } else {
                    viewModel.emitMessage("Gagal membaca file backup")
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AlarmPermissionDiagnosticsCard()
        }

        // Theme & Target Editor
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Mode Gelap (Ramah Mata Malam)", fontWeight = FontWeight.SemiBold)
                        Switch(checked = darkMode, onCheckedChange = { viewModel.setDarkMode(it) })
                    }

                    HorizontalDivider()

                    Text("Edit Target Harian", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = calTargetText, onValueChange = { calTargetText = it },
                            label = { Text("Kalori") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                        OutlinedTextField(
                            value = protTargetText, onValueChange = { protTargetText = it },
                            label = { Text("Protein (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = budgetText, onValueChange = { budgetText = it },
                        label = { Text("Budget Harian (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(), singleLine = true
                    )
                    Button(
                        onClick = {
                            val cal = calTargetText.toIntOrNull()?.coerceIn(1500, 5000) ?: profile.dailyCalTarget
                            val prot = protTargetText.toIntOrNull()?.coerceIn(50, 250) ?: profile.dailyProteinTarget
                            val bud = budgetText.toIntOrNull()?.coerceIn(5000, 500000) ?: profile.dailyBudgetIdr
                            viewModel.saveProfile(
                                profile.copy(
                                    dailyCalTarget = cal,
                                    dailyCalMin = cal - 100,
                                    dailyCalMax = cal + 100,
                                    dailyProteinTarget = prot,
                                    dailyProteinMin = (prot - 10).coerceAtLeast(40),
                                    dailyProteinMax = prot + 10,
                                    dailyBudgetIdr = bud
                                ),
                                notifyMsg = "Target harian diperbarui!"
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Simpan Target")
                    }
                }
            }
        }

        // Offline Backup & Restore JSON
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Backup & Restore Offline (JSON)", fontWeight = FontWeight.Bold)
                    Text(
                        text = "Ekspor seluruh riwayat makan, latihan, berat badan, dan alarm ke file .json agar aman saat ganti HP / install ulang APK.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { exportLauncher.launch("bulkkos_backup_${LocalDate.now()}.json") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import JSON")
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(64.dp)) }
    }
}
