package com.bulkkos.app.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bulkkos.app.data.local.dao.DailyNutritionTotals
import com.bulkkos.app.data.local.entity.*
import com.bulkkos.app.domain.CalorieCalculator
import com.bulkkos.app.domain.OverloadEngine
import com.bulkkos.app.ui.BulkKosViewModel
import com.bulkkos.app.ui.theme.AmberAccent
import com.bulkkos.app.ui.theme.CoralAlert
import com.bulkkos.app.ui.theme.EmeraldPrimary
import com.bulkkos.app.ui.theme.SkyWater
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.roundToInt

private val MEAL_SLOTS = listOf("Pagi", "Siang", "Sore/Snack", "Malam")

@Composable
fun DashboardScreen(
    viewModel: BulkKosViewModel,
    profile: UserProfileEntity,
    foods: List<FoodItemEntity>,
    presets: List<MealPresetEntity>,
    todayLogs: List<DailyFoodLogEntity>,
    todayWaterMl: Int,
    dailyTotals: List<DailyNutritionTotals>,
    alarms: List<AlarmScheduleEntity>,
    onGoToWorkout: () -> Unit
) {
    val totalCal = todayLogs.sumOf { it.calories }
    val totalProt = todayLogs.sumOf { it.proteinG }
    val totalSpent = todayLogs.sumOf { it.priceIdr }

    val streak = remember(dailyTotals, profile) {
        CalorieCalculator.calculateStreak(dailyTotals, profile.dailyCalMin, profile.dailyProteinMin)
    }

    val deficitRec = remember(totalCal, totalProt, profile, foods) {
        CalorieCalculator.suggestDeficitFoods(
            currentKcal = totalCal,
            currentProtein = totalProt,
            targetKcal = profile.dailyCalTarget,
            targetProtein = profile.dailyProteinTarget,
            foods = foods
        )
    }

    val isWorkoutDay = remember(profile.workoutDaysJson) {
        LocalDate.now().dayOfWeek.name in OverloadEngine.parseWorkoutDays(profile.workoutDaysJson)
    }

    var selectedMealSlot by remember { mutableStateOf(defaultSlotForNow()) }
    var showAddFoodDialog by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<DailyFoodLogEntity?>(null) }

    val foodMap = remember(foods) { foods.associateBy { it.id } }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Minimal Header: Title + Streak
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Hari Ini",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = AmberAccent.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("$streak hari", fontWeight = FontWeight.Bold, color = AmberAccent, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Clean Visual Rings: Calories & Protein
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            CircularMetricRing(
                                value = "$totalCal",
                                target = "/ ${profile.dailyCalTarget} kkal",
                                label = "Kalori",
                                progress = (totalCal.toFloat() / profile.dailyCalTarget.coerceAtLeast(1)).coerceIn(0f, 1f),
                                color = if (totalCal >= profile.dailyCalMin) EmeraldPrimary else AmberAccent
                            )
                            CircularMetricRing(
                                value = "${totalProt.roundToInt()}g",
                                target = "/ ${profile.dailyProteinTarget}g",
                                label = "Protein",
                                progress = (totalProt.toFloat() / profile.dailyProteinTarget.coerceAtLeast(1)).coerceIn(0f, 1f),
                                color = if (totalProt >= profile.dailyProteinMin) EmeraldPrimary else MaterialTheme.colorScheme.primary
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                        // Compact Budget & Water single row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val overBudget = totalSpent > profile.dailyBudgetIdr
                            Column {
                                Text("Budget", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "Rp${CalorieCalculator.formatRupiah(totalSpent)} / ${profile.dailyBudgetIdr / 1000}rb",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (overBudget) CoralAlert else MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.WaterDrop, contentDescription = null, tint = SkyWater, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${"%.1f".format(todayWaterMl / 1000.0)}L",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = SkyWater
                                )
                                FilledTonalButton(
                                    onClick = { viewModel.addWater(250) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text("+250ml", fontSize = 11.sp)
                                }
                                if (todayWaterMl > 0) {
                                    IconButton(
                                        onClick = { viewModel.undoLastWater() },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo air", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // SINGLE CLEAR "NEXT STEP" CARD — Answers "Mulai dari mana?" immediately!
            item {
                NextStepActionCard(
                    totalCal = totalCal,
                    totalProt = totalProt,
                    profile = profile,
                    isWorkoutDay = isWorkoutDay,
                    presets = presets,
                    deficitRec = deficitRec,
                    onQuickPreset = { preset, slot -> viewModel.logPreset(preset, slot) },
                    onApplyDeficit = { rec -> viewModel.logDeficitRecommendation(rec, selectedMealSlot) },
                    onGoToWorkout = onGoToWorkout
                )
            }

            // Quick-Add Preset Strip (Compact & Scannable)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Catat Cepat", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(MEAL_SLOTS) { slot ->
                                FilterChip(
                                    selected = selectedMealSlot == slot,
                                    onClick = { selectedMealSlot = slot },
                                    label = { Text(slot.substringBefore("/"), fontSize = 11.sp) },
                                    modifier = Modifier.height(28.dp)
                                )
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(presets.take(4), key = { it.id }) { preset ->
                            val refs = viewModel.parsePresetItems(preset.itemsJson)
                            val pCal = refs.sumOf { ((foodMap[it.food_id]?.calories ?: 0) * it.qty).roundToInt() }
                            val pProt = refs.sumOf { (foodMap[it.food_id]?.proteinG ?: 0.0) * it.qty }
                            val shortTitle = preset.name.substringBefore(" (")

                            ElevatedCard(
                                onClick = { viewModel.logPreset(preset, selectedMealSlot) },
                                modifier = Modifier.width(168.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = shortTitle,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$pCal kkal • ${pProt.roundToInt()}g P",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Today's Logged Meals (Compact)
            if (todayLogs.isNotEmpty()) {
                item {
                    Text(
                        text = "Sudah Dimakan (${todayLogs.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(todayLogs, key = { it.id }) { log ->
                    Card(
                        onClick = { editingLog = log },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${log.foodNameSnapshot.substringBefore(" (")} (${log.qty}x)",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${log.mealSlot} • ${log.calories} kkal • ${log.proteinG.roundToInt()}g P",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { viewModel.deleteFoodLog(log) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Hapus", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Clear, unmistakable FAB to add any meal
        ExtendedFloatingActionButton(
            onClick = { showAddFoodDialog = true },
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("Catat Makan", fontWeight = FontWeight.Bold) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    if (showAddFoodDialog) {
        PickFoodDialog(
            foods = foods,
            mealSlot = selectedMealSlot,
            onDismiss = { showAddFoodDialog = false },
            onSelect = { food, qty ->
                viewModel.logFood(food, qty, selectedMealSlot)
                showAddFoodDialog = false
            }
        )
    }

    editingLog?.let { log ->
        EditPortionDialog(
            log = log,
            onDismiss = { editingLog = null },
            onSave = { newQty ->
                viewModel.updateFoodLogQty(log, newQty)
                editingLog = null
            }
        )
    }
}

@Composable
private fun CircularMetricRing(
    value: String,
    target: String,
    label: String,
    progress: Float,
    color: Color
) {
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier.size(104.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 10.dp.toPx()
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Text(target, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun NextStepActionCard(
    totalCal: Int,
    totalProt: Double,
    profile: UserProfileEntity,
    isWorkoutDay: Boolean,
    presets: List<MealPresetEntity>,
    deficitRec: com.bulkkos.app.domain.DeficitRecommendation?,
    onQuickPreset: (MealPresetEntity, String) -> Unit,
    onApplyDeficit: (com.bulkkos.app.domain.DeficitRecommendation) -> Unit,
    onGoToWorkout: () -> Unit
) {
    val hour = LocalTime.now().hour
    val targetHit = totalCal >= profile.dailyCalMin && totalProt >= profile.dailyProteinMin

    when {
        targetHit -> {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = EmeraldPrimary.copy(alpha = 0.16f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldPrimary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Target Hari Ini Tembus!", fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                            Text("Istirahat cukup biar otot tumbuh.", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (isWorkoutDay) {
                        FilledTonalButton(onClick = onGoToWorkout) { Text("Latihan", fontSize = 12.sp) }
                    }
                }
            }
        }

        totalCal == 0 && hour < 12 -> {
            val breakfast = presets.firstOrNull { it.id == "preset_oatmeal_manis" } ?: presets.firstOrNull()
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Langkah 1: Sarapan Pagi", fontWeight = FontWeight.Bold)
                        Text("Tap untuk catat Oatmeal Creamy.", style = MaterialTheme.typography.labelSmall)
                    }
                    if (breakfast != null) {
                        Button(onClick = { onQuickPreset(breakfast, "Pagi") }) {
                            Text("Catat", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        isWorkoutDay && hour in 16..18 -> {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Jadwal Latihan Hari Ini", fontWeight = FontWeight.Bold)
                        Text("25 menit di kosan (4 gerakan).", style = MaterialTheme.typography.labelSmall)
                    }
                    Button(onClick = onGoToWorkout) {
                        Text("Mulai", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        deficitRec != null -> {
            val shortCombo = deficitRec.choices.joinToString(" + ") { it.food.name.substringBefore(" (") }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kurang ${deficitRec.remainingKcal} kkal • ${deficitRec.remainingProteinG.roundToInt()}g P",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Saran: $shortCombo (~Rp${CalorieCalculator.formatRupiah(deficitRec.totalPriceIdr)})",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onApplyDeficit(deficitRec) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("+ Catat", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PickFoodDialog(
    foods: List<FoodItemEntity>,
    mealSlot: String,
    onDismiss: () -> Unit,
    onSelect: (FoodItemEntity, Double) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedQty by remember { mutableDoubleStateOf(1.0) }
    val filtered = remember(foods, query) {
        if (query.isBlank()) foods else foods.filter { it.name.contains(query, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat ke $mealSlot") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari makanan...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0.5, 1.0, 1.5, 2.0).forEach { q ->
                        FilterChip(
                            selected = selectedQty == q,
                            onClick = { selectedQty = q },
                            label = { Text("${q}x") }
                        )
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { it.id }) { food ->
                        Card(
                            onClick = { onSelect(food, selectedQty) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(food.name.substringBefore(" ("), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text(
                                        text = "${(food.calories * selectedQty).roundToInt()} kkal • ${(food.proteinG * selectedQty).roundToInt()}g P",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
private fun EditPortionDialog(
    log: DailyFoodLogEntity,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var qtyText by remember { mutableStateOf(log.qty.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ubah Porsi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(log.foodNameSnapshot.substringBefore(" ("), fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0.5, 1.0, 1.5, 2.0).forEach { q ->
                        FilterChip(
                            selected = qtyText.toDoubleOrNull() == q,
                            onClick = { qtyText = q.toString() },
                            label = { Text("${q}x") }
                        )
                    }
                }
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text("Porsi") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(qtyText.toDoubleOrNull() ?: log.qty) }) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

private fun defaultSlotForNow(): String {
    val hour = LocalTime.now().hour
    return when {
        hour < 11 -> "Pagi"
        hour < 15 -> "Siang"
        hour < 18 -> "Sore/Snack"
        else -> "Malam"
    }
}
