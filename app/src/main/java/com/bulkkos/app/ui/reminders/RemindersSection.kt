package com.bulkkos.app.ui.reminders

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.bulkkos.app.alarm.AlarmScheduler
import com.bulkkos.app.data.local.entity.AlarmScheduleEntity
import com.bulkkos.app.ui.BulkKosViewModel
import com.bulkkos.app.ui.theme.AmberAccent
import com.bulkkos.app.ui.theme.CoralAlert
import com.bulkkos.app.ui.theme.EmeraldPrimary

@Composable
fun RemindersSubTab(
    viewModel: BulkKosViewModel,
    alarms: List<AlarmScheduleEntity>
) {
    var editingAlarm by remember { mutableStateOf<AlarmScheduleEntity?>(null) }
    var showNewAlarmDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Alarm Kuat (Anti-Skip)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pakai Exact Alarm + USAGE_ALARM + BootReceiver",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.rescheduleAllAlarms() },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Sync", fontSize = 12.sp)
                    }
                    FilledTonalButton(
                        onClick = { showNewAlarmDialog = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.AddAlarm, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Baru", fontSize = 12.sp)
                    }
                }
            }
        }

        items(alarms, key = { it.id }) { alarm ->
            val modeBadge = when (alarm.strengthMode) {
                "extreme_fullscreen" -> "EKSTREM (Layar Penuh)" to CoralAlert
                "loud_alarm" -> "KUAT (Suara Alarm)" to AmberAccent
                else -> "RINGAN (Notifikasi)" to EmeraldPrimary
            }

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
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "%02d:%02d".format(alarm.hour, alarm.minute),
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (alarm.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(alarm.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(
                            checked = alarm.isEnabled,
                            onCheckedChange = { viewModel.toggleAlarm(alarm) }
                        )
                    }

                    Text(
                        text = alarm.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = AlarmScheduler.formatDaysMask(alarm.daysMask),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = modeBadge.second.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = modeBadge.first,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = modeBadge.second,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { viewModel.testAlarmNow(alarm) }) {
                                Text("Tes", fontSize = 12.sp)
                            }
                            IconButton(onClick = { editingAlarm = alarm }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit alarm", modifier = Modifier.size(18.dp))
                            }
                            if (alarm.id > 200) {
                                IconButton(onClick = { viewModel.deleteAlarm(alarm) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Hapus alarm", tint = CoralAlert, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(64.dp)) }
    }

    editingAlarm?.let { alarm ->
        AlarmEditDialog(
            initial = alarm,
            onDismiss = { editingAlarm = null },
            onSave = { updated ->
                viewModel.saveAlarm(updated)
                editingAlarm = null
            }
        )
    }

    if (showNewAlarmDialog) {
        val nextId = (alarms.maxOfOrNull { it.id } ?: 200).coerceAtLeast(200) + 1
        AlarmEditDialog(
            initial = AlarmScheduleEntity(
                id = nextId,
                title = "Pengingat Bulking",
                message = "Ayo makan / minum biar target tercapai!",
                hour = 10,
                minute = 0,
                daysMask = 127,
                alarmType = "meal",
                strengthMode = "loud_alarm",
                maxSnooze = 2,
                snoozeMinutes = 10,
                isEnabled = true
            ),
            onDismiss = { showNewAlarmDialog = false },
            onSave = { created ->
                viewModel.saveAlarm(created)
                showNewAlarmDialog = false
            }
        )
    }
}

@Composable
private fun AlarmEditDialog(
    initial: AlarmScheduleEntity,
    onDismiss: () -> Unit,
    onSave: (AlarmScheduleEntity) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var message by remember { mutableStateOf(initial.message) }
    var hourText by remember { mutableStateOf(initial.hour.toString()) }
    var minuteText by remember { mutableStateOf(initial.minute.toString()) }
    var daysMask by remember { mutableIntStateOf(initial.daysMask) }
    var strengthMode by remember { mutableStateOf(initial.strengthMode) }
    var maxSnoozeText by remember { mutableStateOf(initial.maxSnooze.toString()) }
    var snoozeMinText by remember { mutableStateOf(initial.snoozeMinutes.toString()) }

    val dayLabels = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Atur Jadwal Alarm") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul Alarm") }, singleLine = true)
                OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Pesan Pengingat") }, maxLines = 3)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hourText, onValueChange = { hourText = it },
                        label = { Text("Jam (0-23)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                    OutlinedTextField(
                        value = minuteText, onValueChange = { minuteText = it },
                        label = { Text("Menit (0-59)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                }

                Text("Hari Aktif:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    dayLabels.forEachIndexed { idx, lbl ->
                        val bit = 1 shl idx
                        val active = (daysMask and bit) != 0
                        FilterChip(
                            selected = active,
                            onClick = { daysMask = daysMask xor bit },
                            label = { Text(lbl, fontSize = 10.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text("Tingkat Kekuatan Pengingat:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        "standard_notification" to "Ringan (Notifikasi Standar)",
                        "loud_alarm" to "Kuat (Suara Alarm + Getar)",
                        "extreme_fullscreen" to "Ekstrem Anti-Skip (Layar Penuh + Tahan 3 dtk)"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = strengthMode == key,
                            onClick = { strengthMode = key },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = maxSnoozeText, onValueChange = { maxSnoozeText = it },
                        label = { Text("Maks Tunda") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                    OutlinedTextField(
                        value = snoozeMinText, onValueChange = { snoozeMinText = it },
                        label = { Text("Durasi Tunda (m)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    onSave(
                        initial.copy(
                            title = title.trim(),
                            message = message.trim(),
                            hour = (hourText.toIntOrNull() ?: initial.hour).coerceIn(0, 23),
                            minute = (minuteText.toIntOrNull() ?: initial.minute).coerceIn(0, 59),
                            daysMask = if (daysMask == 0) 127 else daysMask,
                            strengthMode = strengthMode,
                            maxSnooze = (maxSnoozeText.toIntOrNull() ?: 2).coerceIn(0, 5),
                            snoozeMinutes = (snoozeMinText.toIntOrNull() ?: 10).coerceIn(5, 30)
                        )
                    )
                }
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
