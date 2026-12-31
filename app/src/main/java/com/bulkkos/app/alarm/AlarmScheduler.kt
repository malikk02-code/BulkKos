package com.bulkkos.app.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import com.bulkkos.app.data.local.entity.AlarmScheduleEntity
import java.time.DayOfWeek
import java.time.ZonedDateTime

object AlarmScheduler {

    const val CHANNEL_EXTREME = "bulkkos_alarm_extreme_v1"
    const val CHANNEL_LOUD = "bulkkos_alarm_loud_v1"
    const val CHANNEL_STANDARD = "bulkkos_notif_standard_v1"

    const val ACTION_ALARM_TRIGGER = "com.bulkkos.app.ACTION_ALARM_TRIGGER"
    const val ACTION_SNOOZE_TRIGGER = "com.bulkkos.app.ACTION_SNOOZE_TRIGGER"

    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_ALARM_TITLE = "extra_alarm_title"
    const val EXTRA_ALARM_MESSAGE = "extra_alarm_message"
    const val EXTRA_ALARM_TYPE = "extra_alarm_type"
    const val EXTRA_STRENGTH_MODE = "extra_strength_mode"
    const val EXTRA_SNOOZE_COUNT = "extra_snooze_count"
    const val EXTRA_MAX_SNOOZE = "extra_max_snooze"
    const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"

    fun createNotificationChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

        val alarmAudioAttr = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val extremeChannel = NotificationChannel(
            CHANNEL_EXTREME,
            "Alarm Anti-Skip (Layar Penuh)",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alarm keras layar penuh untuk latihan & smart deficit alert"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 700, 300, 700, 300, 700)
            setSound(null, null) // Sound handled directly by AlarmSoundService on USAGE_ALARM
            setBypassDnd(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        val loudChannel = NotificationChannel(
            CHANNEL_LOUD,
            "Alarm Makan & Timbang Kuat",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Pengingat makan bulking dengan suara alarm & getar kuat"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 250, 500)
            setSound(alarmSound, alarmAudioAttr)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        val standardChannel = NotificationChannel(
            CHANNEL_STANDARD,
            "Pengingat Ringan (Snack & Tidur)",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifikasi standar untuk snack sore dan jam tidur"
            enableVibration(true)
        }

        nm.createNotificationChannel(extremeChannel)
        nm.createNotificationChannel(loudChannel)
        nm.createNotificationChannel(standardChannel)
    }

    fun scheduleAll(context: Context, alarms: List<AlarmScheduleEntity>) {
        alarms.forEach { alarm ->
            if (alarm.isEnabled) {
                scheduleAlarm(context, alarm)
            } else {
                cancelAlarm(context, alarm.id)
            }
        }
    }

    fun scheduleAlarm(context: Context, alarm: AlarmScheduleEntity) {
        if (!alarm.isEnabled || alarm.daysMask == 0) {
            cancelAlarm(context, alarm.id)
            return
        }
        val triggerMillis = computeNextTriggerMillis(alarm.hour, alarm.minute, alarm.daysMask) ?: return
        val pi = buildAlarmPendingIntent(context, alarm, snoozeCount = 0, isSnooze = false)
        setExactAlarmSafe(context, triggerMillis, pi)
    }

    fun scheduleSnooze(
        context: Context,
        alarmId: Int,
        title: String,
        message: String,
        alarmType: String,
        strengthMode: String,
        nextSnoozeCount: Int,
        maxSnooze: Int,
        snoozeMinutes: Int
    ) {
        val triggerMillis = System.currentTimeMillis() + snoozeMinutes * 60_000L
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_SNOOZE_TRIGGER
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_ALARM_TITLE, title)
            putExtra(EXTRA_ALARM_MESSAGE, message)
            putExtra(EXTRA_ALARM_TYPE, alarmType)
            putExtra(EXTRA_STRENGTH_MODE, strengthMode)
            putExtra(EXTRA_SNOOZE_COUNT, nextSnoozeCount)
            putExtra(EXTRA_MAX_SNOOZE, maxSnooze)
            putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            alarmId + 50_000,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setExactAlarmSafe(context, triggerMillis, pi)
    }

    fun cancelAlarm(context: Context, alarmId: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_ALARM_TRIGGER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            alarmId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }

    fun triggerImmediateTest(context: Context, alarm: AlarmScheduleEntity) {
        val serviceIntent = Intent(context, AlarmSoundService::class.java).apply {
            action = AlarmSoundService.ACTION_START_ALARM
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra(EXTRA_ALARM_TITLE, "[TES] ${alarm.title}")
            putExtra(EXTRA_ALARM_MESSAGE, alarm.message)
            putExtra(EXTRA_ALARM_TYPE, alarm.alarmType)
            putExtra(EXTRA_STRENGTH_MODE, alarm.strengthMode)
            putExtra(EXTRA_SNOOZE_COUNT, 0)
            putExtra(EXTRA_MAX_SNOOZE, alarm.maxSnooze)
            putExtra(EXTRA_SNOOZE_MINUTES, alarm.snoozeMinutes)
        }
        context.startForegroundService(serviceIntent)
    }

    private fun buildAlarmPendingIntent(
        context: Context,
        alarm: AlarmScheduleEntity,
        snoozeCount: Int,
        isSnooze: Boolean
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = if (isSnooze) ACTION_SNOOZE_TRIGGER else ACTION_ALARM_TRIGGER
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra(EXTRA_ALARM_TITLE, alarm.title)
            putExtra(EXTRA_ALARM_MESSAGE, alarm.message)
            putExtra(EXTRA_ALARM_TYPE, alarm.alarmType)
            putExtra(EXTRA_STRENGTH_MODE, alarm.strengthMode)
            putExtra(EXTRA_SNOOZE_COUNT, snoozeCount)
            putExtra(EXTRA_MAX_SNOOZE, alarm.maxSnooze)
            putExtra(EXTRA_SNOOZE_MINUTES, alarm.snoozeMinutes)
        }
        return PendingIntent.getBroadcast(
            context,
            alarm.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun setExactAlarmSafe(context: Context, triggerAtMillis: Long, pi: PendingIntent) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else true

        if (canExact) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    fun computeNextTriggerMillis(hour: Int, minute: Int, daysMask: Int): Long? {
        if (daysMask == 0) return null
        val now = ZonedDateTime.now()
        for (offset in 0..7) {
            val candidate = now.plusDays(offset.toLong())
                .withHour(hour)
                .withMinute(minute)
                .withSecond(0)
                .withNano(0)
            if (!candidate.isAfter(now)) continue
            if (isDayEnabled(candidate.dayOfWeek, daysMask)) {
                return candidate.toInstant().toEpochMilli()
            }
        }
        return null
    }

    fun isDayEnabled(dayOfWeek: DayOfWeek, daysMask: Int): Boolean {
        val bit = when (dayOfWeek) {
            DayOfWeek.MONDAY -> 1 shl 0
            DayOfWeek.TUESDAY -> 1 shl 1
            DayOfWeek.WEDNESDAY -> 1 shl 2
            DayOfWeek.THURSDAY -> 1 shl 3
            DayOfWeek.FRIDAY -> 1 shl 4
            DayOfWeek.SATURDAY -> 1 shl 5
            DayOfWeek.SUNDAY -> 1 shl 6
        }
        return (daysMask and bit) != 0
    }

    fun formatDaysMask(daysMask: Int): String {
        if (daysMask == 127) return "Setiap hari"
        if (daysMask == 21) return "Sen, Rab, Jum"
        val labels = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
        val selected = labels.filterIndexed { i, _ -> (daysMask and (1 shl i)) != 0 }
        return if (selected.isEmpty()) "Nonaktif" else selected.joinToString(", ")
    }
}
