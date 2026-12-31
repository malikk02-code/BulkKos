package com.bulkkos.app

import android.app.Application
import com.bulkkos.app.alarm.AlarmScheduler
import com.bulkkos.app.data.local.AppPreferences
import com.bulkkos.app.data.local.BulkKosDatabase
import com.bulkkos.app.data.repository.BackupRepository
import com.bulkkos.app.data.repository.BulkRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BulkKosApp : Application() {

    lateinit var database: BulkKosDatabase
        private set
    lateinit var repository: BulkRepository
        private set
    lateinit var backupRepository: BackupRepository
        private set
    lateinit var preferences: AppPreferences
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        database = BulkKosDatabase.getInstance(this)
        repository = BulkRepository(database)
        backupRepository = BackupRepository(database)
        preferences = AppPreferences(this)

        AlarmScheduler.createNotificationChannels(this)

        appScope.launch {
            BulkKosDatabase.seedIfNeeded(database)
            val alarms = database.alarmDao().getAllAlarms()
            AlarmScheduler.scheduleAll(this@BulkKosApp, alarms)
        }
    }
}
