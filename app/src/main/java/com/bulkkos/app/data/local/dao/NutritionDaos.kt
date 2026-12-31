package com.bulkkos.app.data.local.dao

import androidx.room.*
import com.bulkkos.app.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getProfile(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfileEntity)
}

@Dao
interface FoodDao {
    @Query("SELECT * FROM food_items ORDER BY is_custom DESC, name ASC")
    fun observeAllFoods(): Flow<List<FoodItemEntity>>

    @Query("SELECT * FROM food_items ORDER BY is_custom DESC, name ASC")
    suspend fun getAllFoods(): List<FoodItemEntity>

    @Query("SELECT * FROM food_items WHERE id = :id")
    suspend fun getById(id: String): FoodItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<FoodItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FoodItemEntity)

    @Delete
    suspend fun delete(item: FoodItemEntity)

    @Query("DELETE FROM food_items")
    suspend fun clearAll()

    // Presets
    @Query("SELECT * FROM meal_presets ORDER BY is_custom DESC, name ASC")
    fun observeAllPresets(): Flow<List<MealPresetEntity>>

    @Query("SELECT * FROM meal_presets")
    suspend fun getAllPresets(): List<MealPresetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllPresets(presets: List<MealPresetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreset(preset: MealPresetEntity)

    @Delete
    suspend fun deletePreset(preset: MealPresetEntity)

    @Query("DELETE FROM meal_presets")
    suspend fun clearAllPresets()

    // Shopping
    @Query("SELECT * FROM shopping_items ORDER BY storage_group ASC, is_checked ASC, name ASC")
    fun observeShoppingItems(): Flow<List<ShoppingItemEntity>>

    @Query("SELECT * FROM shopping_items")
    suspend fun getAllShoppingItems(): List<ShoppingItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShoppingItems(items: List<ShoppingItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShoppingItem(item: ShoppingItemEntity)

    @Delete
    suspend fun deleteShoppingItem(item: ShoppingItemEntity)

    @Query("DELETE FROM shopping_items")
    suspend fun clearAllShopping()
}

data class DailyNutritionTotals(
    val dateIso: String,
    val totalCalories: Int,
    val totalProtein: Double,
    val totalCarbs: Double,
    val totalFat: Double,
    val totalPrice: Int
)

@Dao
interface LogDao {
    @Query("SELECT * FROM daily_food_logs WHERE date_iso = :dateIso ORDER BY created_at DESC")
    fun observeLogsForDate(dateIso: String): Flow<List<DailyFoodLogEntity>>

    @Query("SELECT * FROM daily_food_logs WHERE date_iso = :dateIso")
    suspend fun getLogsForDate(dateIso: String): List<DailyFoodLogEntity>

    @Query("SELECT * FROM daily_food_logs ORDER BY date_iso DESC, created_at DESC")
    suspend fun getAllLogs(): List<DailyFoodLogEntity>

    @Query(
        """
        SELECT date_iso AS dateIso,
               SUM(calories) AS totalCalories,
               SUM(protein_g) AS totalProtein,
               SUM(carbs_g) AS totalCarbs,
               SUM(fat_g) AS totalFat,
               SUM(price_idr) AS totalPrice
        FROM daily_food_logs
        GROUP BY date_iso
        ORDER BY date_iso DESC
        """
    )
    fun observeDailyTotals(): Flow<List<DailyNutritionTotals>>

    @Query(
        """
        SELECT date_iso AS dateIso,
               SUM(calories) AS totalCalories,
               SUM(protein_g) AS totalProtein,
               SUM(carbs_g) AS totalCarbs,
               SUM(fat_g) AS totalFat,
               SUM(price_idr) AS totalPrice
        FROM daily_food_logs
        WHERE date_iso = :dateIso
        GROUP BY date_iso
        """
    )
    suspend fun getDailyTotal(dateIso: String): DailyNutritionTotals?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: DailyFoodLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<DailyFoodLogEntity>)

    @Update
    suspend fun updateLog(log: DailyFoodLogEntity)

    @Delete
    suspend fun deleteLog(log: DailyFoodLogEntity)

    @Query("DELETE FROM daily_food_logs")
    suspend fun clearAllLogs()

    // Water
    @Query("SELECT COALESCE(SUM(amount_ml), 0) FROM water_logs WHERE date_iso = :dateIso")
    fun observeWaterForDate(dateIso: String): Flow<Int>

    @Query("SELECT * FROM water_logs ORDER BY created_at DESC")
    suspend fun getAllWaterLogs(): List<WaterLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWater(log: WaterLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaterLogs(logs: List<WaterLogEntity>)

    @Query("DELETE FROM water_logs WHERE id = (SELECT id FROM water_logs WHERE date_iso = :dateIso ORDER BY created_at DESC LIMIT 1)")
    suspend fun undoLastWater(dateIso: String)

    @Query("DELETE FROM water_logs")
    suspend fun clearAllWater()
}
