package com.bulkkos.app.ui.foods

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bulkkos.app.data.local.entity.FoodItemEntity
import com.bulkkos.app.data.local.entity.MealPresetEntity
import com.bulkkos.app.data.local.entity.ShoppingItemEntity
import com.bulkkos.app.domain.CalorieCalculator
import com.bulkkos.app.domain.LabelAnalyzer
import com.bulkkos.app.ui.BulkKosViewModel
import com.bulkkos.app.ui.theme.AmberAccent
import com.bulkkos.app.ui.theme.CoralAlert
import com.bulkkos.app.ui.theme.EmeraldPrimary
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun FoodsScreen(
    viewModel: BulkKosViewModel,
    foods: List<FoodItemEntity>,
    presets: List<MealPresetEntity>,
    shoppingItems: List<ShoppingItemEntity>
) {
    var subTab by remember { mutableIntStateOf(0) }
    val subTabTitles = listOf("Bahan & Label", "Resep Kosan", "Belanja Tanpa Kulkas")

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = subTab) {
            subTabTitles.forEachIndexed { index, title ->
                Tab(
                    selected = subTab == index,
                    onClick = { subTab = index },
                    text = { Text(title, fontSize = 12.sp, maxLines = 1) }
                )
            }
        }

        when (subTab) {
            0 -> FoodCatalogSubTab(viewModel = viewModel, foods = foods)
            1 -> RecipesSubTab(viewModel = viewModel, foods = foods, presets = presets)
            2 -> ShoppingListSubTab(viewModel = viewModel, items = shoppingItems)
        }
    }
}

@Composable
private fun FoodCatalogSubTab(
    viewModel: BulkKosViewModel,
    foods: List<FoodItemEntity>
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("semua") }
    var showAddDialog by remember { mutableStateOf(false) }

    val categories = listOf("semua", "protein", "karbo", "lemak_kalori", "minuman", "sayur")
    val filtered = remember(foods, search, selectedCategory) {
        foods.filter { f ->
            (selectedCategory == "semua" || f.category == selectedCategory) &&
                (search.isBlank() || f.name.contains(search, ignoreCase = true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Cari bahan anak kos...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                FilledIconButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah bahan custom")
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.replace("_", " ").replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { food ->
            val analysis = LabelAnalyzer.analyze(food.grams, food.proteinG, food.sugarG, food.estPriceIdr)
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(food.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "${food.unitLabel} • Est. Rp${CalorieCalculator.formatRupiah(food.estPriceIdr)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { viewModel.logFood(food, 1.0, "Siang") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("+ Catat", fontSize = 12.sp)
                        }
                    }

                    Text(
                        text = "${food.calories} kkal | P: ${food.proteinG}g | K: ${food.carbsG}g | L: ${food.fatG}g | Gula: ${food.sugarG}g",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        analysis.pricePer10gProteinIdr?.let { p10 ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = EmeraldPrimary.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "Rp${CalorieCalculator.formatRupiah(p10)} / 10g protein",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = EmeraldPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (analysis.isHighSugar) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CoralAlert.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "Gula Tinggi (${"%.0f".format(analysis.sugarPercent)}%)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CoralAlert,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "Tanpa kulkas: ${food.shelfLife}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(64.dp)) }
    }

    if (showAddDialog) {
        AddCustomFoodWithLabelCheckerDialog(
            onDismiss = { showAddDialog = false },
            onSave = { food ->
                viewModel.saveFood(food)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddCustomFoodWithLabelCheckerDialog(
    onDismiss: () -> Unit,
    onSave: (FoodItemEntity) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var unitLabel by remember { mutableStateOf("1 porsi") }
    var gramsText by remember { mutableStateOf("100") }
    var calText by remember { mutableStateOf("150") }
    var protText by remember { mutableStateOf("10") }
    var carbsText by remember { mutableStateOf("20") }
    var fatText by remember { mutableStateOf("5") }
    var sugarText by remember { mutableStateOf("2") }
    var priceText by remember { mutableStateOf("5000") }
    var shelfLife by remember { mutableStateOf("Suhu ruang") }

    val grams = gramsText.toDoubleOrNull() ?: 100.0
    val prot = protText.toDoubleOrNull() ?: 0.0
    val sugar = sugarText.toDoubleOrNull() ?: 0.0
    val price = priceText.toIntOrNull() ?: 0
    val analysis = remember(grams, prot, sugar, price) {
        LabelAnalyzer.analyze(grams, prot, sugar, price)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Makanan + Cek Label Gula") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Produk / Makanan") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gramsText, onValueChange = { gramsText = it },
                        label = { Text("Takaran (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                    OutlinedTextField(
                        value = priceText, onValueChange = { priceText = it },
                        label = { Text("Harga (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = calText, onValueChange = { calText = it },
                        label = { Text("Kalori") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                    OutlinedTextField(
                        value = protText, onValueChange = { protText = it },
                        label = { Text("Protein (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = carbsText, onValueChange = { carbsText = it },
                        label = { Text("Karbo (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                    OutlinedTextField(
                        value = fatText, onValueChange = { fatText = it },
                        label = { Text("Lemak (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sugarText, onValueChange = { sugarText = it },
                        label = { Text("Gula (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                    OutlinedTextField(
                        value = unitLabel, onValueChange = { unitLabel = it },
                        label = { Text("Satuan") }, modifier = Modifier.weight(1f), singleLine = true
                    )
                }
                OutlinedTextField(value = shelfLife, onValueChange = { shelfLife = it }, label = { Text("Daya Simpan Tanpa Kulkas") }, singleLine = true)

                // Live Smart Label Checker Card
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (analysis.isHighSugar) CoralAlert.copy(alpha = 0.2f)
                        else MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Hasil Pengecek Label Kemasan", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Persentase Gula: ${"%.1f".format(analysis.sugarPercent)}% dari takaran saji", fontSize = 12.sp)
                        analysis.sugarWarning?.let { warn ->
                            Text(warn, color = if (analysis.isHighSugar) CoralAlert else AmberAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        val p10Text = analysis.pricePer10gProteinIdr?.let { "Rp${CalorieCalculator.formatRupiah(it)} / 10g protein (${analysis.proteinEfficiencyLabel})" }
                            ?: analysis.proteinEfficiencyLabel
                        Text("Efisiensi Protein: $p10Text", fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        FoodItemEntity(
                            id = "custom_${UUID.randomUUID().toString().take(8)}",
                            name = name.trim(),
                            unitLabel = unitLabel.trim(),
                            grams = grams,
                            calories = calText.toIntOrNull() ?: 0,
                            proteinG = prot,
                            carbsG = carbsText.toDoubleOrNull() ?: 0.0,
                            fatG = fatText.toDoubleOrNull() ?: 0.0,
                            sugarG = sugar,
                            estPriceIdr = price,
                            category = if (prot >= 10.0) "protein" else "karbo",
                            storageGroup = "daily_fresh",
                            shelfLife = shelfLife.trim(),
                            isCustom = true
                        )
                    )
                }
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun RecipesSubTab(
    viewModel: BulkKosViewModel,
    foods: List<FoodItemEntity>,
    presets: List<MealPresetEntity>
) {
    val foodMap = remember(foods) { foods.associateBy { it.id } }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Resep Cepat 5–10 Menit (Rice Cooker & Kompor)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Tips aman: jangan goreng sampai gosong, hindari minyak jelantah berulang.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(presets, key = { it.id }) { preset ->
            val refs = viewModel.parsePresetItems(preset.itemsJson)
            val totalCal = refs.sumOf { ((foodMap[it.food_id]?.calories ?: 0) * it.qty).roundToInt() }
            val totalProt = refs.sumOf { (foodMap[it.food_id]?.proteinG ?: 0.0) * it.qty }
            val totalPrice = refs.sumOf { ((foodMap[it.food_id]?.estPriceIdr ?: 0) * it.qty).roundToInt() }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(preset.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "$totalCal kkal • ${"%.1f".format(totalProt)}g protein • ~Rp${CalorieCalculator.formatRupiah(totalPrice)}",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelMedium
                    )
                    if (preset.steps.isNotBlank()) {
                        Text(preset.steps, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        FilledTonalButton(onClick = { viewModel.logPreset(preset, "Siang") }) {
                            Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Catat ke Hari Ini")
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(64.dp)) }
    }
}

@Composable
private fun ShoppingListSubTab(
    viewModel: BulkKosViewModel,
    items: List<ShoppingItemEntity>
) {
    var showAddDialog by remember { mutableStateOf(false) }

    val monthly = items.filter { it.storageGroup == "monthly_dry" }
    val weekly = items.filter { it.storageGroup == "weekly_room_temp" }
    val daily = items.filter { it.storageGroup == "daily_fresh" }

    val estMonthlyTotal = monthly.sumOf { it.estPriceIdr } +
        weekly.sumOf { it.estPriceIdr } * 4 +
        daily.sumOf { it.estPriceIdr } * 15
    val estWeeklyTotal = weekly.sumOf { it.estPriceIdr } + daily.sumOf { it.estPriceIdr } * 4

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Estimasi Belanja Tanpa Kulkas", fontWeight = FontWeight.Bold)
                        Text(
                            text = "Mingguan: ~Rp${CalorieCalculator.formatRupiah(estWeeklyTotal)} • Bulanan: ~Rp${CalorieCalculator.formatRupiah(estMonthlyTotal)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    FilledIconButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Tambah belanja")
                    }
                }
            }
        }

        val sections = listOf(
            "Stok Bulanan / Online (Kering & Awet)" to monthly,
            "Stok Mingguan (1–2 Minggu Suhu Ruang)" to weekly,
            "Beli Harian / 2 Hari Sekali" to daily
        )

        sections.forEach { (header, groupItems) ->
            item(key = "shop_hdr_$header") {
                Text(
                    text = header,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(groupItems, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = item.isChecked,
                            onCheckedChange = { viewModel.toggleShoppingItem(item) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Rp${CalorieCalculator.formatRupiah(item.estPriceIdr)}" +
                                    if (item.notes.isNotBlank()) " • ${item.notes}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.deleteShoppingItem(item) }) {
                            Icon(Icons.Default.Close, contentDescription = "Hapus", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(64.dp)) }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var priceText by remember { mutableStateOf("10000") }
        var notes by remember { mutableStateOf("") }
        var group by remember { mutableStateOf("daily_fresh") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Tambah Daftar Belanja") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Barang") }, singleLine = true)
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Estimasi Harga (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Tips Simpan (opsional)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = group == "monthly_dry", onClick = { group = "monthly_dry" }, label = { Text("Bulanan") })
                        FilterChip(selected = group == "weekly_room_temp", onClick = { group = "weekly_room_temp" }, label = { Text("Mingguan") })
                        FilterChip(selected = group == "daily_fresh", onClick = { group = "daily_fresh" }, label = { Text("Harian") })
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        viewModel.addShoppingItem(name.trim(), group, priceText.toIntOrNull() ?: 0, notes.trim())
                        showAddDialog = false
                    }
                ) { Text("Tambah") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Batal") } }
        )
    }
}
