package com.bulkkos.app.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.bulkkos.app.alarm.PermissionHelper
import com.bulkkos.app.data.local.entity.UserProfileEntity
import com.bulkkos.app.domain.CalorieCalculator
import com.bulkkos.app.ui.theme.AmberAccent
import com.bulkkos.app.ui.theme.EmeraldPrimary

@Composable
fun OnboardingScreen(
    initialProfile: UserProfileEntity,
    onComplete: (UserProfileEntity) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var showAdvanced by remember { mutableStateOf(false) }

    var gender by remember { mutableStateOf(initialProfile.gender) }
    var ageText by remember { mutableStateOf(initialProfile.age.toString()) }
    var heightText by remember { mutableStateOf(initialProfile.heightCm.toString()) }
    var startWeightText by remember { mutableStateOf(initialProfile.startWeightKg.toString()) }
    var targetMinText by remember { mutableStateOf(initialProfile.targetWeightMinKg.toString()) }
    var targetMaxText by remember { mutableStateOf(initialProfile.targetWeightMaxKg.toString()) }
    var budgetText by remember { mutableStateOf(initialProfile.dailyBudgetIdr.toString()) }
    var wakeTime by remember { mutableStateOf(initialProfile.wakeTime) }
    var sleepTime by remember { mutableStateOf(initialProfile.sleepTime) }

    val age = ageText.toIntOrNull()?.coerceIn(13, 80) ?: 20
    val height = heightText.toIntOrNull()?.coerceIn(120, 220) ?: 165
    val weight = startWeightText.toDoubleOrNull()?.coerceIn(30.0, 150.0) ?: 49.0
    val targetMin = targetMinText.toDoubleOrNull() ?: 55.0
    val targetMax = targetMaxText.toDoubleOrNull() ?: 58.0
    val budget = budgetText.toIntOrNull() ?: 25000

    val calc = remember(gender, age, height, weight) {
        CalorieCalculator.calculateTargets(gender, age, height, weight)
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Simple Progress Dots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LinearProgressIndicator(
                    progress = { 1f },
                    modifier = Modifier.weight(1f).height(5.dp),
                    color = MaterialTheme.colorScheme.primary
                )
                LinearProgressIndicator(
                    progress = { if (step == 1) 1f else 0f },
                    modifier = Modifier.weight(1f).height(5.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (step == 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "BulkKos",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Target harianmu sudah disiapkan otomatis. Tinggal cek & mulai!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Big visual target summary (zero clutter)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BigTargetTile(
                        title = "Kalori / hari",
                        value = "${calc.caloriesDefault}",
                        unit = "kkal",
                        accent = EmeraldPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    BigTargetTile(
                        title = "Protein / hari",
                        value = "${calc.proteinDefault}",
                        unit = "gram",
                        accent = AmberAccent,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Compact essential inputs only
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = startWeightText,
                        onValueChange = { startWeightText = it },
                        label = { Text("Berat (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it },
                        label = { Text("Tinggi (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = targetMinText,
                        onValueChange = { targetMinText = it },
                        label = { Text("Target Min (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { budgetText = it },
                        label = { Text("Budget/Hari (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                // Optional advanced details collapsed by default
                TextButton(
                    onClick = { showAdvanced = !showAdvanced },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(if (showAdvanced) "Sembunyikan detail ▲" else "Ubah detail (usia, gender, jam tidur) ▼")
                }

                AnimatedVisibility(visible = showAdvanced) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = gender == "male", onClick = { gender = "male" }, label = { Text("Laki-laki") })
                            FilterChip(selected = gender == "female", onClick = { gender = "female" }, label = { Text("Perempuan") })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = ageText, onValueChange = { ageText = it },
                                label = { Text("Usia") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f), singleLine = true
                            )
                            OutlinedTextField(
                                value = targetMaxText, onValueChange = { targetMaxText = it },
                                label = { Text("Target Max (kg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f), singleLine = true
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(value = wakeTime, onValueChange = { wakeTime = it }, label = { Text("Bangun") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = sleepTime, onValueChange = { sleepTime = it }, label = { Text("Tidur") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = { step = 1 },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Lanjut", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Text(
                    text = "Aktifkan Pengingat",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Supaya alarm makan & latihan bunyi tepat waktu.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                AlarmPermissionDiagnosticsCard()

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = {
                        onComplete(
                            initialProfile.copy(
                                gender = gender,
                                age = age,
                                heightCm = height,
                                startWeightKg = weight,
                                targetWeightMinKg = targetMin,
                                targetWeightMaxKg = targetMax,
                                dailyCalMin = calc.caloriesMin,
                                dailyCalMax = calc.caloriesMax,
                                dailyCalTarget = calc.caloriesDefault,
                                dailyProteinMin = calc.proteinMin,
                                dailyProteinMax = calc.proteinMax,
                                dailyProteinTarget = calc.proteinDefault,
                                dailyBudgetIdr = budget,
                                wakeTime = wakeTime,
                                sleepTime = sleepTime,
                                onboardingCompleted = true
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Mulai Sekarang", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }

                TextButton(
                    onClick = { step = 0 },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Kembali")
                }
            }
        }
    }
}

@Composable
private fun BigTargetTile(
    title: String,
    value: String,
    unit: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = accent)
                Spacer(modifier = Modifier.width(4.dp))
                Text(unit, style = MaterialTheme.typography.labelMedium, color = accent, modifier = Modifier.padding(bottom = 4.dp))
            }
        }
    }
}

@Composable
fun AlarmPermissionDiagnosticsCard() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var status by remember { mutableStateOf(PermissionHelper.checkPermissions(context)) }
    var showBrandTips by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                status = PermissionHelper.checkPermissions(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        status = PermissionHelper.checkPermissions(context)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PermissionRowCompact(
                title = "Notifikasi",
                granted = status.postNotificationsGranted,
                onFix = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        PermissionHelper.openAppNotificationSettings(context)
                    }
                }
            )
            PermissionRowCompact(
                title = "Alarm Akurat",
                granted = status.exactAlarmGranted,
                onFix = { PermissionHelper.openExactAlarmSettings(context) }
            )
            PermissionRowCompact(
                title = "Alarm Layar Penuh",
                granted = status.fullScreenIntentGranted,
                onFix = { PermissionHelper.openFullScreenIntentSettings(context) }
            )
            PermissionRowCompact(
                title = "Bebas Hemat Baterai",
                granted = status.ignoringBatteryOptimizations,
                onFix = { PermissionHelper.openBatteryOptimizationSettings(context) }
            )

            TextButton(
                onClick = { showBrandTips = !showBrandTips },
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    text = if (showBrandTips) "Tutup panduan Xiaomi / Oppo / Vivo ▲"
                    else "Pakai HP Xiaomi / Oppo / Vivo? ▼",
                    fontSize = 12.sp
                )
            }

            AnimatedVisibility(visible = showBrandTips) {
                Text(
                    text = "• Info Aplikasi BulkKos → aktifkan 'Mulai Otomatis (Autostart)'.\n" +
                        "• Penghemat Baterai → pilih 'Tidak ada pembatasan'.\n" +
                        "• Aktifkan 'Tampilkan di Layar Kunci'.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PermissionRowCompact(
    title: String,
    granted: Boolean,
    onFix: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (granted) EmeraldPrimary else AmberAccent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(title, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyMedium)
        }
        if (!granted) {
            FilledTonalButton(
                onClick = onFix,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Text("Aktifkan", fontSize = 12.sp)
            }
        } else {
            Text("Aktif", color = EmeraldPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}
