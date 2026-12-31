package com.bulkkos.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.bulkkos.app.data.local.dao.*
import com.bulkkos.app.data.local.entity.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserProfileEntity::class,
        FoodItemEntity::class,
        MealPresetEntity::class,
        DailyFoodLogEntity::class,
        WaterLogEntity::class,
        WorkoutExerciseEntity::class,
        WorkoutSessionEntity::class,
        WorkoutSetLogEntity::class,
        WeightLogEntity::class,
        AlarmScheduleEntity::class,
        ShoppingItemEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BulkKosDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun foodDao(): FoodDao
    abstract fun logDao(): LogDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun weightDao(): WeightDao
    abstract fun alarmDao(): AlarmDao

    companion object {
        @Volatile
        private var INSTANCE: BulkKosDatabase? = null

        fun getInstance(context: Context): BulkKosDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): BulkKosDatabase {
            val dbScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            return Room.databaseBuilder(
                appContext,
                BulkKosDatabase::class.java,
                "bulkkos.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        dbScope.launch {
                            seedIfNeeded(getInstance(appContext))
                        }
                    }
                })
                .build()
        }

        suspend fun seedIfNeeded(db: BulkKosDatabase) {
            if (db.profileDao().getProfile() == null) {
                db.profileDao().upsert(SeedData.defaultProfile())
            }
            if (db.foodDao().getAllFoods().isEmpty()) {
                db.foodDao().insertAll(SeedData.defaultFoods())
            }
            if (db.foodDao().getAllPresets().isEmpty()) {
                db.foodDao().insertAllPresets(SeedData.defaultPresets())
            }
            if (db.workoutDao().getAllExercises().isEmpty()) {
                db.workoutDao().insertExercises(SeedData.defaultExercises())
            }
            if (db.alarmDao().getAllAlarms().isEmpty()) {
                db.alarmDao().insertAlarms(SeedData.defaultAlarms())
            }
            if (db.foodDao().getAllShoppingItems().isEmpty()) {
                db.foodDao().insertShoppingItems(SeedData.defaultShoppingItems())
            }
            if (db.weightDao().getAllWeights().isEmpty()) {
                db.weightDao().insertWeight(SeedData.initialWeightLog())
            }
        }
    }
}
