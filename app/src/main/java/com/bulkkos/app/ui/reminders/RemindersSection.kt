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
import androidx.compose.ui.text.style.TextOverflow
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
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Jadwal Alarm", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = { viewModel.rescheduleAllAlarms() }) {
                        Icon(Icons.Default.Sync, contentDescription = "Sync alarm")
                    }
                    FilledTonalButton(
                        onClick = { showNewAlarmDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.AddAlarm, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tambah", fontSize = 12.sp)
                    }
                }
            }
        }

        // Clean Clock-App Style Rows (tap row to edit or test!)
        items(alarms, key = { it.id }) { alarm ->
            val modeBadge = when (alarm.strengthMode) {
                "extreme_fullscreen" -> "Anti-Skip" to CoralAlert
                "loud_alarm" -> "Kuat" to AmberAccent
                else -> "Ringan" to EmeraldPrimary
            }

            Card(
                onClick = { editingAlarm = alarm },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "%02d:%02d".format(alarm.hour, alarm.minute),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (alarm.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(74.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = alarm.title,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = AlarmScheduler.formatDaysMask(alarm.daysMask),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "• ${modeBadge.first}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = modeBadge.second
                            )
                        }
                    }
                    Switch(
                        checked = alarm.isEnabled,
                        onCheckedChange = { viewModel.toggleAlarm(alarm) }
                    )
                }
            }
        }

        item {
            Text(
                text = "Tap salah satu alarm untuk ubah jam, mode, atau tes bunyi.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        item { Spacer(modifier = Modifier.height(64.dp)) }
    }

    editingAlarm?.let { alarm ->
        AlarmEditDialog(
            initial = alarm,
            canDelete = alarm.id > 200,
            onDismiss = { editingAlarm = null },
            onTest = {
                viewModel.testAlarmNow(alarm)
                editingAlarm = null
            },
            onDelete = {
                viewModel.deleteAlarm(alarm)
                editingAlarm = null
            },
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
            canDelete = false,
            onDismiss = { showNewAlarmDialog = false },
            onTest = null,
            onDelete = null,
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
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onTest: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    onSave: (AlarmScheduleEntity) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var message by remember { mutableStateOf(initial.message) }
    var hourText by remember { mutableStateOf(initial.hour.toString()) }
    var minuteText by remember { mutableStateOf(initial.minute.toString()) }
    var daysMask by remember { mutableIntStateOf(initial.daysMask) }
    var strengthMode by remember { mutableStateOf(initial.strengthMode) }

    val dayLabels = listOf("S", "S", "R", "K", "J", "S", "M")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Atur Alarm") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hourText, onValueChange = { hourText = it },
                        label = { Text("Jam") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                    OutlinedTextField(
                        value = minuteText, onValueChange = { minuteText = it },
                        label = { Text("Menit") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    dayLabels.forEachIndexed { idx, lbl ->
                        val bit = 1 shl idx
                        FilterChip(
                            selected = (daysMask and bit) != 0,
                            onClick = { daysMask = daysMask xor bit },
                            label = { Text(lbl, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = strengthMode == "standard_notification", onClick = { strengthMode = "standard_notification" }, label = { Text("Ringan", fontSize = 11.sp) })
                    FilterChip(selected = strengthMode == "loud_alarm", onClick = { strengthMode = "loud_alarm" }, label = { Text("Kuat", fontSize = 11.sp) })
                    FilterChip(selected = strengthMode == "extreme_fullscreen", onClick = { strengthMode = "extreme_fullscreen" }, label = { Text("Anti-Skip", fontSize = 11.sp) })
                }

                OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Pesan") }, maxLines = 2)

                if (onTest != null || (canDelete && onDelete != null)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (onTest != null) {
                            OutlinedButton(onClick = onTest, modifier = Modifier.weight(1f)) {
                                Text("Tes Bunyi", fontSize = 12.sp)
                            }
                        }
                        if (canDelete && onDelete != null) {
                            OutlinedButton(
                                onClick = onDelete,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAlert),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Hapus", fontSize = 12.sp)
                            }
                        }
                    }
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
                            strengthMode = strengthMode
                        )
                    )
                }
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
