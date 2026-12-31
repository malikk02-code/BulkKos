package com.bulkkos.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bulkkos.app.data.local.BulkKosDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                AlarmScheduler.createNotificationChannels(context)
                val db = BulkKosDatabase.getInstance(context)
                BulkKosDatabase.seedIfNeeded(db)
                val alarms = db.alarmDao().getAllAlarms()
                AlarmScheduler.scheduleAll(context, alarms)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
