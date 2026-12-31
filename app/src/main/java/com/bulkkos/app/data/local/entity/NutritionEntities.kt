package com.bulkkos.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val gender: String = "male", // "male" or "female"
    val age: Int = 20,
    @ColumnInfo(name = "height_cm") val heightCm: Int = 165,
    @ColumnInfo(name = "start_weight_kg") val startWeightKg: Double = 49.0,
    @ColumnInfo(name = "target_weight_min_kg") val targetWeightMinKg: Double = 55.0,
    @ColumnInfo(name = "target_weight_max_kg") val targetWeightMaxKg: Double = 58.0,
    @ColumnInfo(name = "daily_cal_min") val dailyCalMin: Int = 2100,
    @ColumnInfo(name = "daily_cal_max") val dailyCalMax: Int = 2300,
    @ColumnInfo(name = "daily_cal_target") val dailyCalTarget: Int = 2200,
    @ColumnInfo(name = "daily_protein_min") val dailyProteinMin: Int = 80,
    @ColumnInfo(name = "daily_protein_max") val dailyProteinMax: Int = 100,
    @ColumnInfo(name = "daily_protein_target") val dailyProteinTarget: Int = 90,
    @ColumnInfo(name = "daily_water_ml") val dailyWaterMl: Int = 2500,
    @ColumnInfo(name = "daily_budget_idr") val dailyBudgetIdr: Int = 25000,
    @ColumnInfo(name = "wake_time") val wakeTime: String = "06:30",
    @ColumnInfo(name = "sleep_time") val sleepTime: String = "22:30",
    @ColumnInfo(name = "workout_days_json") val workoutDaysJson: String = """["MONDAY","WEDNESDAY","FRIDAY"]""",
    @ColumnInfo(name = "onboarding_completed") val onboardingCompleted: Boolean = false
)

@Serializable
@Entity(tableName = "food_items")
data class FoodItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "unit_label") val unitLabel: String,
    val grams: Double,
    val calories: Int,
    @ColumnInfo(name = "protein_g") val proteinG: Double,
    @ColumnInfo(name = "carbs_g") val carbsG: Double,
    @ColumnInfo(name = "fat_g") val fatG: Double,
    @ColumnInfo(name = "fiber_g") val fiberG: Double = 0.0,
    @ColumnInfo(name = "sugar_g") val sugarG: Double = 0.0,
    @ColumnInfo(name = "est_price_idr") val estPriceIdr: Int,
    val category: String, // "karbo", "protein", "lemak_kalori", "minuman", "sayur"
    @ColumnInfo(name = "storage_group") val storageGroup: String = "daily_fresh", // "monthly_dry", "weekly_room_temp", "daily_fresh"
    @ColumnInfo(name = "shelf_life") val shelfLife: String = "1 hari",
    @ColumnInfo(name = "is_custom") val isCustom: Boolean = false
)

@Serializable
data class PresetFoodRef(
    val food_id: String,
    val qty: Double
)

@Serializable
@Entity(tableName = "meal_presets")
data class MealPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val steps: String = "",
    @ColumnInfo(name = "items_json") val itemsJson: String,
    @ColumnInfo(name = "is_custom") val isCustom: Boolean = false
)

@Serializable
@Entity(tableName = "daily_food_logs")
data class DailyFoodLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "date_iso") val dateIso: String, // yyyy-MM-dd
    @ColumnInfo(name = "meal_slot") val mealSlot: String, // "Pagi", "Siang", "Sore/Snack", "Malam"
    @ColumnInfo(name = "food_id") val foodId: String,
    @ColumnInfo(name = "food_name_snapshot") val foodNameSnapshot: String,
    val qty: Double,
    val calories: Int,
    @ColumnInfo(name = "protein_g") val proteinG: Double,
    @ColumnInfo(name = "carbs_g") val carbsG: Double,
    @ColumnInfo(name = "fat_g") val fatG: Double,
    @ColumnInfo(name = "price_idr") val priceIdr: Int,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "water_logs")
data class WaterLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "date_iso") val dateIso: String,
    @ColumnInfo(name = "amount_ml") val amountMl: Int,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)
