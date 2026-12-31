package com.bulkkos.app.alarm

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.bulkkos.app.MainActivity
import com.bulkkos.app.R

class AlarmSoundService : Service() {

    companion object {
        const val ACTION_START_ALARM = "com.bulkkos.app.ACTION_START_ALARM"
        const val ACTION_STOP_ALARM = "com.bulkkos.app.ACTION_STOP_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.bulkkos.app.ACTION_SNOOZE_ALARM"
        private const val FOREGROUND_ID = 9901
    }

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_ALARM -> {
                stopAlarmAndSelf()
                return START_NOT_STICKY
            }
            ACTION_SNOOZE_ALARM -> {
                val alarmId = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, 101)
                val title = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_TITLE) ?: "BulkKos"
                val message = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_MESSAGE) ?: ""
                val alarmType = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_TYPE) ?: "meal"
                val strengthMode = intent.getStringExtra(AlarmScheduler.EXTRA_STRENGTH_MODE) ?: "loud_alarm"
                val snoozeCount = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, 0)
                val maxSnooze = intent.getIntExtra(AlarmScheduler.EXTRA_MAX_SNOOZE, 2)
                val snoozeMinutes = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 10)
                if (snoozeCount < maxSnooze) {
                    AlarmScheduler.scheduleSnooze(
                        context = this,
                        alarmId = alarmId,
                        title = title,
                        message = message,
                        alarmType = alarmType,
                        strengthMode = strengthMode,
                        nextSnoozeCount = snoozeCount + 1,
                        maxSnooze = maxSnooze,
                        snoozeMinutes = snoozeMinutes
                    )
                }
                stopAlarmAndSelf()
                return START_NOT_STICKY
            }
            else -> {
                val alarmId = intent?.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, 101) ?: 101
                val title = intent?.getStringExtra(AlarmScheduler.EXTRA_ALARM_TITLE) ?: "Pengingat BulkKos!"
                val message = intent?.getStringExtra(AlarmScheduler.EXTRA_ALARM_MESSAGE) ?: "Waktunya capai target bulking!"
                val alarmType = intent?.getStringExtra(AlarmScheduler.EXTRA_ALARM_TYPE) ?: "meal"
                val strengthMode = intent?.getStringExtra(AlarmScheduler.EXTRA_STRENGTH_MODE) ?: "loud_alarm"
                val snoozeCount = intent?.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, 0) ?: 0
                val maxSnooze = intent?.getIntExtra(AlarmScheduler.EXTRA_MAX_SNOOZE, 2) ?: 2
                val snoozeMinutes = intent?.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 10) ?: 10

                AlarmScheduler.createNotificationChannels(this)
                acquireWakeLock()

                val notification = buildAlarmNotification(
                    alarmId, title, message, alarmType, strengthMode, snoozeCount, maxSnooze, snoozeMinutes
                )
                startForeground(FOREGROUND_ID, notification)

                startAlarmAudioAndVibration()

                // Launch full-screen ring activity immediately for extreme & loud alarms
                if (strengthMode == "extreme_fullscreen") {
                    val ringIntent = buildRingActivityIntent(
                        alarmId, title, message, alarmType, strengthMode, snoozeCount, maxSnooze, snoozeMinutes
                    )
                    runCatching { startActivity(ringIntent) }
                }
                return START_NOT_STICKY
            }
        }
    }

    private fun buildRingActivityIntent(
        alarmId: Int,
        title: String,
        message: String,
        alarmType: String,
        strengthMode: String,
        snoozeCount: Int,
        maxSnooze: Int,
        snoozeMinutes: Int
    ): Intent {
        return Intent(this, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_ALARM_TITLE, title)
            putExtra(AlarmScheduler.EXTRA_ALARM_MESSAGE, message)
            putExtra(AlarmScheduler.EXTRA_ALARM_TYPE, alarmType)
            putExtra(AlarmScheduler.EXTRA_STRENGTH_MODE, strengthMode)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, snoozeCount)
            putExtra(AlarmScheduler.EXTRA_MAX_SNOOZE, maxSnooze)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
        }
    }

    private fun buildAlarmNotification(
        alarmId: Int,
        title: String,
        message: String,
        alarmType: String,
        strengthMode: String,
        snoozeCount: Int,
        maxSnooze: Int,
        snoozeMinutes: Int
    ): Notification {
        val ringIntent = buildRingActivityIntent(
            alarmId, title, message, alarmType, strengthMode, snoozeCount, maxSnooze, snoozeMinutes
        )
        val fullScreenPi = PendingIntent.getActivity(
            this,
            alarmId + 10_000,
            ringIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AlarmSoundService::class.java).apply {
            action = ACTION_STOP_ALARM
        }
        val stopPi = PendingIntent.getService(
            this,
            alarmId + 20_000,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, AlarmReceiver.tabForAlarmType(alarmType))
            putExtra(MainActivity.EXTRA_STOP_ALARM_SERVICE, true)
        }
        val openAppPi = PendingIntent.getActivity(
            this,
            alarmId + 30_000,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, AlarmScheduler.CHANNEL_EXTREME)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(if (strengthMode == "extreme_fullscreen") fullScreenPi else openAppPi)
            .addAction(0, "Buka & Catat", openAppPi)
            .addAction(0, "Matikan", stopPi)

        if (snoozeCount < maxSnooze) {
            val snoozeIntent = Intent(this, AlarmSoundService::class.java).apply {
                action = ACTION_SNOOZE_ALARM
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmScheduler.EXTRA_ALARM_TITLE, title)
                putExtra(AlarmScheduler.EXTRA_ALARM_MESSAGE, message)
                putExtra(AlarmScheduler.EXTRA_ALARM_TYPE, alarmType)
                putExtra(AlarmScheduler.EXTRA_STRENGTH_MODE, strengthMode)
                putExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, snoozeCount)
                putExtra(AlarmScheduler.EXTRA_MAX_SNOOZE, maxSnooze)
                putExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            }
            val snoozePi = PendingIntent.getService(
                this,
                alarmId + 40_000,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Tunda ${snoozeMinutes}m", snoozePi)
        }

        if (strengthMode == "extreme_fullscreen") {
            builder.setFullScreenIntent(fullScreenPi, true)
        }

        return builder.build()
    }

    private fun startAlarmAudioAndVibration() {
        stopAudioAndVibration()

        // Audio on USAGE_ALARM stream so it rings loudly even when media volume is 0
        runCatching {
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmSoundService, alarmUri)
                isLooping = true
                prepare()
                start()
            }
            mediaPlayer = mp
        }

        // Strong repeating vibration
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator = vib
            val pattern = longArrayOf(0, 700, 350, 700, 350)
            vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
        }
    }

    private fun acquireWakeLock() {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "BulkKos::AlarmSoundWakeLock"
            ).apply {
                acquire(3 * 60 * 1000L) // max 3 minutes
            }
        }
    }

    private fun stopAudioAndVibration() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        runCatching { vibrator?.cancel() }
        vibrator = null
    }

    private fun stopAlarmAndSelf() {
        stopAudioAndVibration()
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopAudioAndVibration()
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        super.onDestroy()
    }
}
