package com.bulkkos.app.ui.dashboard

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bulkkos.app.alarm.AlarmScheduler
import com.bulkkos.app.data.local.dao.DailyNutritionTotals
import com.bulkkos.app.data.local.entity.*
import com.bulkkos.app.domain.CalorieCalculator
import com.bulkkos.app.domain.DeficitRecommendation
import com.bulkkos.app.ui.BulkKosViewModel
import com.bulkkos.app.ui.theme.AmberAccent
import com.bulkkos.app.ui.theme.CoralAlert
import com.bulkkos.app.ui.theme.EmeraldPrimary
import com.bulkkos.app.ui.theme.SkyWater
import kotlinx.coroutines.delay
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
    alarms: List<AlarmScheduleEntity>
) {
    val totalCal = todayLogs.sumOf { it.calories }
    val totalProt = todayLogs.sumOf { it.proteinG }
    val totalCarbs = todayLogs.sumOf { it.carbsG }
    val totalFat = todayLogs.sumOf { it.fatG }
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

    // Live countdown to next enabled alarm
    var nextAlarmText by remember { mutableStateOf("Menghitung jadwal...") }
    LaunchedEffect(alarms) {
        while (true) {
            nextAlarmText = computeNextScheduleCountdown(alarms)
            delay(30_000L)
        }
    }

    var selectedMealSlot by remember { mutableStateOf(defaultSlotForNow()) }
    var showAddFoodDialog by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<DailyFoodLogEntity?>(null) }

    val foodMap = remember(foods) { foods.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Streak + Next Countdown
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Beranda BulkKos",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = nextAlarmText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = AmberAccent.copy(alpha = 0.18f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = AmberAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$streak hari",
                            fontWeight = FontWeight.Bold,
                            color = AmberAccent,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // Daily Summary Card: Calories, Protein, Carbs/Fat, Budget
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProgressMetricBar(
                        label = "Kalori Harian",
                        valueText = "$totalCal / ${profile.dailyCalTarget} kkal",
                        progress = (totalCal.toFloat() / profile.dailyCalTarget.coerceAtLeast(1)).coerceIn(0f, 1f),
                        color = if (totalCal >= profile.dailyCalMin) EmeraldPrimary else AmberAccent
                    )
                    ProgressMetricBar(
                        label = "Protein Harian",
                        valueText = "${"%.1f".format(totalProt)} / ${profile.dailyProteinTarget} g",
                        progress = (totalProt.toFloat() / profile.dailyProteinTarget.coerceAtLeast(1)).coerceIn(0f, 1f),
                        color = if (totalProt >= profile.dailyProteinMin) EmeraldPrimary else MaterialTheme.colorScheme.primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MacroChip("Karbo", "${totalCarbs.roundToInt()}g")
                        MacroChip("Lemak", "${totalFat.roundToInt()}g")
                        val overBudget = totalSpent > profile.dailyBudgetIdr
                        MacroChip(
                            label = "Budget",
                            value = "Rp${CalorieCalculator.formatRupiah(totalSpent)} / ${CalorieCalculator.formatRupiah(profile.dailyBudgetIdr)}",
                            highlightColor = if (overBudget) CoralAlert else EmeraldPrimary
                        )
                    }
                }
            }
        }

        // Water Tracker (+250ml & +600ml)
        item {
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
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.WaterDrop, contentDescription = null, tint = SkyWater)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Air Minum", fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            text = "$todayWaterMl / ${profile.dailyWaterMl} ml",
                            fontWeight = FontWeight.Bold,
                            color = SkyWater
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (todayWaterMl.toFloat() / profile.dailyWaterMl.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = SkyWater
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { viewModel.addWater(250) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+250 ml (Gelas)", fontSize = 12.sp)
                        }
                        FilledTonalButton(
                            onClick = { viewModel.addWater(600) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+600 ml (Botol)", fontSize = 12.sp)
                        }
                        IconButton(onClick = { viewModel.undoLastWater() }) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo air")
                        }
                    }
                }
            }
        }

        // Smart Deficit Card ("Sisa Kurang Hari Ini")
        if (deficitRec != null) {
            item {
                DeficitSuggestionCard(
                    rec = deficitRec,
                    onQuickApply = { viewModel.logDeficitRecommendation(deficitRec, selectedMealSlot) }
                )
            }
        } else {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EmeraldPrimary.copy(alpha = 0.16f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldPrimary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Target kalori & protein hari ini TEMBUS! Smart Alert 20:45 otomatis diam.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Active Meal Slot Selector + Quick Add Presets
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quick-Add Preset (1 Klik)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FilledTonalButton(
                        onClick = { showAddFoodDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tambah Makanan", fontSize = 12.sp)
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MEAL_SLOTS) { slot ->
                        FilterChip(
                            selected = selectedMealSlot == slot,
                            onClick = { selectedMealSlot = slot },
                            label = { Text(slot) }
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(presets, key = { it.id }) { preset ->
                        val refs = viewModel.parsePresetItems(preset.itemsJson)
                        val pCal = refs.sumOf { ((foodMap[it.food_id]?.calories ?: 0) * it.qty).roundToInt() }
                        val pProt = refs.sumOf { (foodMap[it.food_id]?.proteinG ?: 0.0) * it.qty }
                        val pPrice = refs.sumOf { ((foodMap[it.food_id]?.estPriceIdr ?: 0) * it.qty).roundToInt() }

                        ElevatedCard(
                            onClick = { viewModel.logPreset(preset, selectedMealSlot) },
                            modifier = Modifier.width(210.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = preset.name,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$pCal kkal • ${"%.1f".format(pProt)}g prot",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "~Rp${CalorieCalculator.formatRupiah(pPrice)} • Tap untuk catat ($selectedMealSlot)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Daily Food Log grouped by Meal Slot
        item {
            Text(
                text = "Log Makan Hari Ini",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (todayLogs.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "Belum ada makanan dicatat hari ini. Klik salah satu Preset di atas atau '+ Tambah Makanan' untuk mulai!",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            MEAL_SLOTS.forEach { slot ->
                val slotLogs = todayLogs.filter { it.mealSlot == slot }
                if (slotLogs.isNotEmpty()) {
                    item(key = "header_$slot") {
                        val slotCal = slotLogs.sumOf { it.calories }
                        val slotProt = slotLogs.sumOf { it.proteinG }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = slot,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "$slotCal kkal • ${"%.1f".format(slotProt)}g prot",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(slotLogs, key = { it.id }) { log ->
                        FoodLogRow(
                            log = log,
                            onEditPortion = { editingLog = log },
                            onDelete = { viewModel.deleteFoodLog(log) }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(64.dp)) }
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
private fun ProgressMetricBar(
    label: String,
    valueText: String,
    progress: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
            Text(valueText, fontWeight = FontWeight.Bold, color = color, style = MaterialTheme.typography.bodyMedium)
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp),
            color = color
        )
    }
}

@Composable
private fun MacroChip(label: String, value: String, highlightColor: Color? = null) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = highlightColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DeficitSuggestionCard(
    rec: DeficitRecommendation,
    onQuickApply: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Bolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Sisa Kurang Hari Ini: ${rec.remainingKcal} kkal & ${"%.0f".format(rec.remainingProteinG)}g protein",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text(
                text = "Saran termurah anak kos: ${rec.summaryText}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            TextButton(
                onClick = onQuickApply,
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("Catat Rekomendasi Ini (1 Klik) →", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FoodLogRow(
    log: DailyFoodLogEntity,
    onEditPortion: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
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
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "${log.calories} kkal • ${"%.1f".format(log.proteinG)}g prot • Rp${CalorieCalculator.formatRupiah(log.priceIdr)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onEditPortion) {
                Icon(Icons.Default.Edit, contentDescription = "Edit porsi", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = CoralAlert, modifier = Modifier.size(18.dp))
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
        title = { Text("Tambah ke $mealSlot") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari tempe, telur, nasi...") },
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
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(food.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${(food.calories * selectedQty).roundToInt()} kkal • ${"%.1f".format(food.proteinG * selectedQty)}g prot • Rp${CalorieCalculator.formatRupiah((food.estPriceIdr * selectedQty).roundToInt())}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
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
                Text(log.foodNameSnapshot, style = MaterialTheme.typography.bodySmall)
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
                    label = { Text("Porsi Custom (mis. 1.25)") },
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

private fun computeNextScheduleCountdown(alarms: List<AlarmScheduleEntity>): String {
    val nowMillis = System.currentTimeMillis()
    val next = alarms
        .filter { it.isEnabled }
        .mapNotNull { alarm ->
            val t = AlarmScheduler.computeNextTriggerMillis(alarm.hour, alarm.minute, alarm.daysMask)
            if (t != null) alarm to t else null
        }
        .minByOrNull { it.second } ?: return "Belum ada jadwal alarm aktif"

    val diffMin = ((next.second - nowMillis) / 60_000L).coerceAtLeast(1L)
    val hrs = diffMin / 60
    val mins = diffMin % 60
    val timeLabel = if (hrs > 0) "${hrs}j ${mins}m lagi" else "${mins} menit lagi"
    return "Berikutnya: ${next.first.title} ($timeLabel)"
}
