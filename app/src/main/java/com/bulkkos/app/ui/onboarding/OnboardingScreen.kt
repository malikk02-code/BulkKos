package com.bulkkos.app.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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

@Composable
fun OnboardingScreen(
    initialProfile: UserProfileEntity,
    onComplete: (UserProfileEntity) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }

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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.FitnessCenter,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Selamat Datang di BulkKos",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (step == 0) "Langkah 1/2 — Kalkulator Target Bulking"
                        else "Langkah 2/2 — Wizard Izin Alarm Anti-Skip",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LinearProgressIndicator(
                progress = { if (step == 0) 0.5f else 1f },
                modifier = Modifier.fillMaxWidth()
            )

            if (step == 0) {
                // Step 1: Profile & Auto Bulking Calculator
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = gender == "male",
                        onClick = { gender = "male" },
                        label = { Text("Laki-laki") }
                    )
                    FilterChip(
                        selected = gender == "female",
                        onClick = { gender = "female" },
                        label = { Text("Perempuan") }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it },
                        label = { Text("Usia (th)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                        value = startWeightText,
                        onValueChange = { startWeightText = it },
                        label = { Text("Berat Awal (kg)") },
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
                        value = targetMaxText,
                        onValueChange = { targetMaxText = it },
                        label = { Text("Target Max (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = wakeTime,
                        onValueChange = { wakeTime = it },
                        label = { Text("Jam Bangun") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = sleepTime,
                        onValueChange = { sleepTime = it },
                        label = { Text("Jam Tidur") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                // Live Mifflin-St Jeor calculation card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Hasil Hitung Otomatis (Mifflin-St Jeor)",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "BMR: ${calc.bmr} kkal  •  TDEE: ${calc.tdee} kkal",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
                        Text(
                            text = "Target Surplus Bulking: ${calc.caloriesDefault} kkal/hari (${calc.caloriesMin}–${calc.caloriesMax})",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Target Protein Harian: ${calc.proteinDefault}g/hari (${calc.proteinMin}–${calc.proteinMax}g)",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Target Air Minum: 2.500 ml • Budget Rp${CalorieCalculator.formatRupiah(budget)}/hari",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Button(
                    onClick = { step = 1 },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Lanjut Setup Izin Alarm Kuat", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                // Step 2: 4 Critical Alarm Permissions Wizard
                AlarmPermissionDiagnosticsCard()

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { step = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Kembali")
                    }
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
                            .weight(1.6f)
                            .height(54.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Mulai Bulking!", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AlarmPermissionDiagnosticsCard() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var status by remember { mutableStateOf(PermissionHelper.checkPermissions(context)) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Diagnostik 4 Izin Alarm Kuat",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Aktifkan izin di bawah agar alarm makan, latihan, dan Smart Alert 20:45 tidak diblokir HP Android.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            PermissionItemRow(
                title = "1. Izin Notifikasi",
                subtitle = "Menampilkan pengingat jadwal makan & latihan",
                granted = status.postNotificationsGranted,
                onFix = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        PermissionHelper.openAppNotificationSettings(context)
                    }
                }
            )
            PermissionItemRow(
                title = "2. Izin Alarm Akurat (Exact Alarm)",
                subtitle = "Tepat waktu meski HP dalam Doze Mode",
                granted = status.exactAlarmGranted,
                onFix = { PermissionHelper.openExactAlarmSettings(context) }
            )
            PermissionItemRow(
                title = "3. Izin Layar Penuh saat Terkunci",
                subtitle = "Menyalakan layar otomatis saat mode Anti-Skip",
                granted = status.fullScreenIntentGranted,
                onFix = { PermissionHelper.openFullScreenIntentSettings(context) }
            )
            PermissionItemRow(
                title = "4. Matikan Hemat Baterai (Unrestricted)",
                subtitle = "Mencegah sistem mematikan alarm di latar belakang",
                granted = status.ignoringBatteryOptimizations,
                onFix = { PermissionHelper.openBatteryOptimizationSettings(context) }
            )

            HorizontalDivider()

            Text(
                text = "Tips Khusus Xiaomi / MIUI / HyperOS / Oppo / Vivo / Realme:",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                text = "• Buka Info Aplikasi BulkKos → aktifkan 'Mulai Otomatis (Autostart)'.\n" +
                    "• Setel Penghemat Baterai ke 'Tidak ada pembatasan (No Restrictions)'.\n" +
                    "• Aktifkan 'Tampilkan di Layar Kunci' & 'Buka jendela baru saat di latar belakang'.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PermissionItemRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onFix: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (granted) Color(0xFF10B981) else Color(0xFFF59E0B),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (!granted) {
            FilledTonalButton(onClick = onFix, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                Text("Atur", fontSize = 12.sp)
            }
        } else {
            Text("Aktif", color = Color(0xFF10B981), fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}
