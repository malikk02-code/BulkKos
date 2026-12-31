package com.bulkkos.app.domain

import com.bulkkos.app.data.local.dao.DailyNutritionTotals
import com.bulkkos.app.data.local.entity.FoodItemEntity
import com.bulkkos.app.data.local.entity.UserProfileEntity
import com.bulkkos.app.data.local.entity.WeightLogEntity
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

data class CalculatedTargets(
    val bmr: Int,
    val tdee: Int,
    val caloriesMin: Int,
    val caloriesDefault: Int,
    val caloriesMax: Int,
    val proteinMin: Int,
    val proteinDefault: Int,
    val proteinMax: Int
)

enum class CoachStatus {
    NEED_MORE_DATA,
    IDEAL,
    STALLED,
    TOO_FAST,
    SLIGHTLY_SLOW
}

data class SmartCoachEvaluation(
    val status: CoachStatus,
    val headline: String,
    val explanation: String,
    val weeklyRateKg: Double?,
    val suggestedCalorieDelta: Int = 0
)

data class DeficitFoodChoice(
    val food: FoodItemEntity,
    val qty: Double
)

data class DeficitRecommendation(
    val remainingKcal: Int,
    val remainingProteinG: Double,
    val choices: List<DeficitFoodChoice>,
    val totalAddedKcal: Int,
    val totalAddedProteinG: Double,
    val totalPriceIdr: Int,
    val summaryText: String
)

object CalorieCalculator {

    /**
     * Mifflin-St Jeor BMR + Beginner 3x/week TDEE + Lean Bulk Surplus (+300 kcal).
     * Calibrated so Male, 20yo, 165cm, 49kg -> ~2200 kcal (2100-2300) and 90g protein (80-100g).
     */
    fun calculateTargets(
        gender: String,
        age: Int,
        heightCm: Int,
        weightKg: Double
    ): CalculatedTargets {
        val baseBmr = 10.0 * weightKg + 6.25 * heightCm - 5.0 * age
        val bmr = (if (gender == "female") baseBmr - 161.0 else baseBmr + 5.0).roundToInt()
        val tdee = (bmr * 1.35).roundToInt()
        val rawDefault = tdee + 300
        val defaultCal = ((rawDefault + 25) / 50) * 50 // round to nearest 50
        val minCal = max(1500, defaultCal - 100)
        val maxCal = defaultCal + 100

        val protMin = (((weightKg * 1.6) + 2.5) / 5.0).toInt() * 5
        val protDefault = (((weightKg * 1.85) + 2.5) / 5.0).toInt() * 5
        val protMax = (((weightKg * 2.05) + 2.5) / 5.0).toInt() * 5

        return CalculatedTargets(
            bmr = bmr,
            tdee = tdee,
            caloriesMin = minCal,
            caloriesDefault = defaultCal,
            caloriesMax = maxCal,
            proteinMin = max(60, protMin),
            proteinDefault = max(70, protDefault),
            proteinMax = max(80, protMax)
        )
    }

    fun calculateBmi(weightKg: Double, heightCm: Int): Double {
        if (heightCm <= 0) return 0.0
        val hM = heightCm / 100.0
        return weightKg / (hM * hM)
    }

    fun bmiCategory(bmi: Double): String = when {
        bmi < 18.5 -> "Kurus (Underweight)"
        bmi < 23.0 -> "Ideal (Normal Asia)"
        bmi < 25.0 -> "Berisi / Berotot"
        else -> "Overweight"
    }

    fun evaluateSmartCoach(
        weights: List<WeightLogEntity>,
        profile: UserProfileEntity
    ): SmartCoachEvaluation {
        val sorted = weights.sortedBy { it.dateIso }
        if (sorted.size < 2) {
            return SmartCoachEvaluation(
                status = CoachStatus.NEED_MORE_DATA,
                headline = "Kumpulkan Data Timbangan Mingguan",
                explanation = "Timbang berat badan minimal seminggu sekali setiap Minggu pagi setelah buang air (sebelum makan) agar Smart Coach bisa mengevaluasi surplus kalorimu.",
                weeklyRateKg = null
            )
        }

        val latest = sorted.last()
        val latestDate = runCatching { LocalDate.parse(latest.dateIso) }.getOrNull() ?: LocalDate.now()

        // Find reference point ~14 days ago (or earliest if < 14 days)
        val ref14 = sorted.firstOrNull {
            val d = runCatching { LocalDate.parse(it.dateIso) }.getOrNull() ?: latestDate
            ChronoUnit.DAYS.between(d, latestDate) >= 13
        } ?: sorted.first()

        val refDate = runCatching { LocalDate.parse(ref14.dateIso) }.getOrNull() ?: latestDate
        val daysBetween = max(1L, ChronoUnit.DAYS.between(refDate, latestDate))
        val weeksBetween = daysBetween / 7.0
        val diffKg = latest.weightKg - ref14.weightKg
        val weeklyRate = if (weeksBetween >= 0.5) diffKg / weeksBetween else diffKg

        return when {
            daysBetween >= 13 && diffKg <= 0.1 -> SmartCoachEvaluation(
                status = CoachStatus.STALLED,
                headline = "Berat Badan Stagnan 2 Minggu",
                explanation = "Dalam $daysBetween hari berat badan belum naik signifikan (${formatSigned(diffKg)} kg). Saatnya naikkan surplus +200 kkal/hari agar lean bulk kembali jalan.",
                weeklyRateKg = weeklyRate,
                suggestedCalorieDelta = +200
            )
            weeklyRate > 0.75 -> SmartCoachEvaluation(
                status = CoachStatus.TOO_FAST,
                headline = "Naik Terlalu Cepat (+${"%.2f".format(weeklyRate)} kg/mgg)",
                explanation = "Kenaikan di atas 0,75 kg/minggu berisiko menumpuk terlalu banyak lemak perut. Disarankan kurangi surplus -150 kkal/hari (tetap jaga protein ${profile.dailyProteinTarget}g).",
                weeklyRateKg = weeklyRate,
                suggestedCalorieDelta = -150
            )
            weeklyRate in 0.25..0.55 -> SmartCoachEvaluation(
                status = CoachStatus.IDEAL,
                headline = "Progres Lean Bulk Ideal!",
                explanation = "Rata-rata kenaikan +${"%.2f".format(weeklyRate)} kg/minggu (zona emas 0,25–0,50 kg/minggu). Pertahankan target ${profile.dailyCalTarget} kkal & latihan rutin!",
                weeklyRateKg = weeklyRate
            )
            weeklyRate > 0.55 -> SmartCoachEvaluation(
                status = CoachStatus.IDEAL,
                headline = "Progres Cukup Cepat (+${"%.2f".format(weeklyRate)} kg/mgg)",
                explanation = "Masih aman untuk pemula, tapi pantau lingkar perut. Jika minggu depan lewat 0,75 kg/minggu, turunkan kalori sedikit.",
                weeklyRateKg = weeklyRate
            )
            else -> SmartCoachEvaluation(
                status = CoachStatus.SLIGHTLY_SLOW,
                headline = "Kenaikan Masih Pelan (${formatSigned(weeklyRate)} kg/mgg)",
                explanation = "Jika sudah genap 2 minggu tanpa kenaikan minimal 0,25 kg/minggu, tambahkan +200 kkal (misal 2 sdm selai kacang atau 1 genggam kacang).",
                weeklyRateKg = weeklyRate,
                suggestedCalorieDelta = if (daysBetween >= 10 && diffKg <= 0.05) +200 else 0
            )
        }
    }

    fun calculateStreak(
        totals: List<DailyNutritionTotals>,
        calMin: Int,
        proteinMin: Int,
        today: LocalDate = LocalDate.now()
    ): Int {
        val map = totals.associateBy { it.dateIso }
        var streak = 0
        var cursor = today
        val todayHit = map[today.toString()]?.let { it.totalCalories >= calMin && it.totalProtein >= proteinMin } == true
        if (!todayHit) {
            cursor = today.minusDays(1)
        }
        while (true) {
            val row = map[cursor.toString()] ?: break
            if (row.totalCalories >= calMin && row.totalProtein >= proteinMin) {
                streak++
                cursor = cursor.minusDays(1)
            } else {
                break
            }
        }
        return streak
    }

    /**
     * Suggests the cheapest 1-2 food combination from local DB to close remaining calorie & protein gaps.
     */
    fun suggestDeficitFoods(
        currentKcal: Int,
        currentProtein: Double,
        targetKcal: Int,
        targetProtein: Int,
        foods: List<FoodItemEntity>
    ): DeficitRecommendation? {
        val remKcal = max(0, targetKcal - currentKcal)
        val remProt = max(0.0, targetProtein - currentProtein)
        if (remKcal == 0 && remProt <= 1.0) return null

        val candidates = foods.filter { it.calories >= 50 && it.id != "minyak_masak_1sdm" }
        if (candidates.isEmpty()) return null

        var bestChoices: List<DeficitFoodChoice> = emptyList()
        var bestScore = Double.MAX_VALUE

        // Single-item options (qty 1 or 2)
        for (f in candidates) {
            for (qty in listOf(1.0, 2.0)) {
                val cal = f.calories * qty
                val prot = f.proteinG * qty
                val price = f.estPriceIdr * qty
                val calGap = max(0.0, remKcal - cal)
                val protGap = max(0.0, remProt - prot)
                val overshot = max(0.0, cal - remKcal - 250.0)
                val score = calGap * 15.0 + protGap * 220.0 + price + overshot * 3.0
                if (score < bestScore) {
                    bestScore = score
                    bestChoices = listOf(DeficitFoodChoice(f, qty))
                }
            }
        }

        // Two-item combos (1x each)
        for (i in candidates.indices) {
            for (j in i + 1 until candidates.size) {
                val f1 = candidates[i]
                val f2 = candidates[j]
                val cal = (f1.calories + f2.calories).toDouble()
                val prot = f1.proteinG + f2.proteinG
                val price = (f1.estPriceIdr + f2.estPriceIdr).toDouble()
                val calGap = max(0.0, remKcal - cal)
                val protGap = max(0.0, remProt - prot)
                val overshot = max(0.0, cal - remKcal - 280.0)
                val score = calGap * 15.0 + protGap * 220.0 + price + overshot * 3.0
                if (score < bestScore) {
                    bestScore = score
                    bestChoices = listOf(DeficitFoodChoice(f1, 1.0), DeficitFoodChoice(f2, 1.0))
                }
            }
        }

        if (bestChoices.isEmpty()) return null
        val totalKcal = bestChoices.sumOf { (it.food.calories * it.qty).roundToInt() }
        val totalProt = bestChoices.sumOf { it.food.proteinG * it.qty }
        val totalPrice = bestChoices.sumOf { (it.food.estPriceIdr * it.qty).roundToInt() }
        val label = bestChoices.joinToString(" + ") { choice ->
            val shortName = choice.food.name.substringBefore(" (")
            if (choice.qty == 1.0) shortName else "${choice.qty.toInt()}x $shortName"
        }

        return DeficitRecommendation(
            remainingKcal = remKcal,
            remainingProteinG = remProt,
            choices = bestChoices,
            totalAddedKcal = totalKcal,
            totalAddedProteinG = totalProt,
            totalPriceIdr = totalPrice,
            summaryText = "Tambah $label (+${totalKcal} kkal, +${"%.1f".format(totalProt)}g protein, ~Rp${formatRupiah(totalPrice)})"
        )
    }

    fun formatRupiah(amount: Int): String {
        val absVal = abs(amount)
        val formatted = absVal.toString().reversed().chunked(3).joinToString(".").reversed()
        return if (amount < 0) "-$formatted" else formatted
    }

    private fun formatSigned(value: Double): String {
        return if (value >= 0) "+${"%.2f".format(value)}" else "%.2f".format(value)
    }
}
