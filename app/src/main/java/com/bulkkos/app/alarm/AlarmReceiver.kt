package com.bulkkos.app.alarm

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.bulkkos.app.MainActivity
import com.bulkkos.app.R
import com.bulkkos.app.data.local.BulkKosDatabase
import com.bulkkos.app.domain.CalorieCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.roundToInt

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, 101)
        val isSnooze = intent.action == AlarmScheduler.ACTION_SNOOZE_TRIGGER
        val snoozeCount = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, 0)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                AlarmScheduler.createNotificationChannels(context)
                val db = BulkKosDatabase.getInstance(context)
                val dbAlarm = db.alarmDao().getAlarmById(alarmId)

                // Reschedule recurring occurrence if not a snooze
                if (!isSnooze && dbAlarm != null && dbAlarm.isEnabled) {
                    AlarmScheduler.scheduleAlarm(context, dbAlarm)
                }

                val title = dbAlarm?.title ?: intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_TITLE) ?: "Pengingat BulkKos"
                var message = dbAlarm?.message ?: intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_MESSAGE) ?: "Waktunya capai target bulking!"
                val alarmType = dbAlarm?.alarmType ?: intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_TYPE) ?: "meal"
                val strengthMode = dbAlarm?.strengthMode ?: intent.getStringExtra(AlarmScheduler.EXTRA_STRENGTH_MODE) ?: "loud_alarm"
                val maxSnooze = dbAlarm?.maxSnooze ?: intent.getIntExtra(AlarmScheduler.EXTRA_MAX_SNOOZE, 2)
                val snoozeMinutes = dbAlarm?.snoozeMinutes ?: intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 10)

                // Smart Deficit Check (20:45): Check Room DB before ringing!
                if (alarmType == "smart_deficit_check") {
                    val profile = db.profileDao().getProfile()
                    val todayIso = LocalDate.now().toString()
                    val totals = db.logDao().getDailyTotal(todayIso)
                    val calMin = profile?.dailyCalMin ?: 2100
                    val protMin = profile?.dailyProteinMin ?: 80
                    val todayCal = totals?.totalCalories ?: 0
                    val todayProt = totals?.totalProtein ?: 0.0

                    if (todayCal >= calMin && todayProt >= protMin) {
                        // Target achieved! Cancel silently without disturbing the user.
                        return@launch
                    }

                    val remCal = max(0, calMin - todayCal)
                    val remProt = max(0.0, protMin - todayProt).roundToInt()
                    val foods = db.foodDao().getAllFoods()
                    val rec = CalorieCalculator.suggestDeficitFoods(
                        currentKcal = todayCal,
                        currentProtein = todayProt,
                        targetKcal = calMin,
                        targetProtein = protMin,
                        foods = foods
                    )
                    message = buildString {
                        append("Target hari ini belum tembus! ")
                        if (remCal > 0) append("Kurang $remCal kkal")
                        if (remCal > 0 && remProt > 0) append(" & ")
                        if (remProt > 0) append("${remProt}g protein")
                        append(".")
                        if (rec != null) {
                            append("\nSaran cepat: ${rec.summaryText}")
                        }
                    }
                }

                when (strengthMode) {
                    "extreme_fullscreen", "loud_alarm" -> {
                        val serviceIntent = Intent(context, AlarmSoundService::class.java).apply {
                            action = AlarmSoundService.ACTION_START_ALARM
                            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                            putExtra(AlarmScheduler.EXTRA_ALARM_TITLE, title)
                            putExtra(AlarmScheduler.EXTRA_ALARM_MESSAGE, message)
                            putExtra(AlarmScheduler.EXTRA_ALARM_TYPE, alarmType)
                            putExtra(AlarmScheduler.EXTRA_STRENGTH_MODE, strengthMode)
                            putExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, snoozeCount)
                            putExtra(AlarmScheduler.EXTRA_MAX_SNOOZE, maxSnooze)
                            putExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
                        }
                        context.startForegroundService(serviceIntent)
                    }
                    else -> {
                        postStandardNotification(context, alarmId, title, message, alarmType)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postStandardNotification(
        context: Context,
        alarmId: Int,
        title: String,
        message: String,
        alarmType: String
    ) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, tabForAlarmType(alarmType))
        }
        val pi = PendingIntent.getActivity(
            context,
            alarmId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, AlarmScheduler.CHANNEL_STANDARD)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(alarmId, notif)
    }

    companion object {
        fun tabForAlarmType(alarmType: String): Int = when (alarmType) {
            "workout" -> 2
            "weigh_in" -> 3
            else -> 0
        }
    }
}
