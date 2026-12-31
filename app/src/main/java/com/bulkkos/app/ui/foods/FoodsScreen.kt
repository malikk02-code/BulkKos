package com.bulkkos.app.ui.foods

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.text.style.TextOverflow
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
    val subTabTitles = listOf("Bahan", "Resep", "Belanja")

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = subTab) {
            subTabTitles.forEachIndexed { index, title ->
                Tab(
                    selected = subTab == index,
                    onClick = { subTab = index },
                    text = { Text(title, fontWeight = if (subTab == index) FontWeight.Bold else FontWeight.Normal) }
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
    var expandedId by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val categories = listOf("semua" to "Semua", "protein" to "Protein", "karbo" to "Karbo", "lemak_kalori" to "Lemak", "minuman" to "Minuman", "sayur" to "Sayur")
    val filtered = remember(foods, search, selectedCategory) {
        foods.filter { f ->
            (selectedCategory == "semua" || f.category == selectedCategory) &&
                (search.isBlank() || f.name.contains(search, ignoreCase = true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    placeholder = { Text("Cari bahan...") },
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
                items(categories) { (key, label) ->
                    FilterChip(
                        selected = selectedCategory == key,
                        onClick = { selectedCategory = key },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { food ->
            val isExpanded = expandedId == food.id
            val analysis = LabelAnalyzer.analyze(food.grams, food.proteinG, food.sugarG, food.estPriceIdr)

            Card(
                onClick = { expandedId = if (isExpanded) null else food.id },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = food.name.substringBefore(" ("),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${food.calories} kkal • ${food.proteinG.roundToInt()}g P • Rp${CalorieCalculator.formatRupiah(food.estPriceIdr)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (analysis.isHighSugar) {
                            Icon(Icons.Default.Warning, contentDescription = "Gula tinggi", tint = CoralAlert, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        FilledTonalIconButton(
                            onClick = { viewModel.logFood(food, 1.0, "Siang") },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Catat", modifier = Modifier.size(18.dp))
                        }
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(
                            modifier = Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            Text("${food.unitLabel} • K:${food.carbsG.roundToInt()}g L:${food.fatG.roundToInt()}g Gula:${food.sugarG}g", style = MaterialTheme.typography.labelSmall)
                            analysis.pricePer10gProteinIdr?.let { p10 ->
                                Text("Rp${CalorieCalculator.formatRupiah(p10)} / 10g protein", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary, fontWeight = FontWeight.SemiBold)
                            }
                            Text("Simpan tanpa kulkas: ${food.shelfLife}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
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

    val grams = gramsText.toDoubleOrNull() ?: 100.0
    val prot = protText.toDoubleOrNull() ?: 0.0
    val sugar = sugarText.toDoubleOrNull() ?: 0.0
    val price = priceText.toIntOrNull() ?: 0
    val analysis = remember(grams, prot, sugar, price) {
        LabelAnalyzer.analyze(grams, prot, sugar, price)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Bahan + Cek Gula") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Makanan") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = gramsText, onValueChange = { gramsText = it }, label = { Text("Gram") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text("Harga Rp") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = calText, onValueChange = { calText = it }, label = { Text("Kalori") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = protText, onValueChange = { protText = it }, label = { Text("Protein g") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = carbsText, onValueChange = { carbsText = it }, label = { Text("Karbo g") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = fatText, onValueChange = { fatText = it }, label = { Text("Lemak g") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sugarText, onValueChange = { sugarText = it }, label = { Text("Gula g") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = unitLabel, onValueChange = { unitLabel = it }, label = { Text("Satuan") }, modifier = Modifier.weight(1f), singleLine = true)
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (analysis.isHighSugar) CoralAlert.copy(alpha = 0.2f)
                        else MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Gula: ${"%.0f".format(analysis.sugarPercent)}% saji", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        analysis.sugarWarning?.let {
                            Text(it, color = if (analysis.isHighSugar) CoralAlert else AmberAccent, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        analysis.pricePer10gProteinIdr?.let {
                            Text("Rp${CalorieCalculator.formatRupiah(it)} / 10g protein", fontSize = 11.sp)
                        }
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
                            shelfLife = "Suhu ruang",
                            isCustom = true
                        )
                    )
                }
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun RecipesSubTab(
    viewModel: BulkKosViewModel,
    foods: List<FoodItemEntity>,
    presets: List<MealPresetEntity>
) {
    val foodMap = remember(foods) { foods.associateBy { it.id } }
    var expandedId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(presets, key = { it.id }) { preset ->
            val refs = viewModel.parsePresetItems(preset.itemsJson)
            val totalCal = refs.sumOf { ((foodMap[it.food_id]?.calories ?: 0) * it.qty).roundToInt() }
            val totalProt = refs.sumOf { (foodMap[it.food_id]?.proteinG ?: 0.0) * it.qty }
            val totalPrice = refs.sumOf { ((foodMap[it.food_id]?.estPriceIdr ?: 0) * it.qty).roundToInt() }
            val isExpanded = expandedId == preset.id

            Card(
                onClick = { expandedId = if (isExpanded) null else preset.id },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(preset.name.substringBefore(" ("), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                text = "$totalCal kkal • ${totalProt.roundToInt()}g P • Rp${CalorieCalculator.formatRupiah(totalPrice)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        FilledTonalButton(
                            onClick = { viewModel.logPreset(preset, "Siang") },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("Catat", fontSize = 12.sp)
                        }
                    }

                    AnimatedVisibility(visible = isExpanded && preset.steps.isNotBlank()) {
                        Column(modifier = Modifier.padding(top = 8.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(preset.steps, style = MaterialTheme.typography.bodySmall)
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

    val estWeeklyTotal = weekly.sumOf { it.estPriceIdr } + daily.sumOf { it.estPriceIdr } * 4

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Belanja Tanpa Kulkas", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Est. mingguan ~Rp${CalorieCalculator.formatRupiah(estWeeklyTotal)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                FilledIconButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah belanja")
                }
            }
        }

        val sections = listOf(
            "Stok Bulanan" to monthly,
            "Stok Mingguan" to weekly,
            "Beli Harian" to daily
        )

        sections.forEach { (header, groupItems) ->
            item(key = "shop_hdr_$header") {
                Text(
                    text = header,
                    style = MaterialTheme.typography.labelLarge,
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
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = item.isChecked,
                            onCheckedChange = { viewModel.toggleShoppingItem(item) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name.substringBefore(" ("), fontWeight = FontWeight.Medium, fontSize = 14.sp)
                            Text(
                                text = "Rp${CalorieCalculator.formatRupiah(item.estPriceIdr)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.deleteShoppingItem(item) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Hapus", modifier = Modifier.size(16.dp))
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
        var group by remember { mutableStateOf("daily_fresh") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Tambah Belanja") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Barang") }, singleLine = true)
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Harga (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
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
                        viewModel.addShoppingItem(name.trim(), group, priceText.toIntOrNull() ?: 0, "")
                        showAddDialog = false
                    }
                ) { Text("Tambah") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Batal") } }
        )
    }
}
