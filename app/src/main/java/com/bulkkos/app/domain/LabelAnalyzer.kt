package com.bulkkos.app.domain

import kotlin.math.roundToInt

data class LabelAnalysis(
    val sugarPercent: Double,
    val isHighSugar: Boolean,
    val sugarWarning: String?,
    val pricePer10gProteinIdr: Int?,
    val proteinEfficiencyLabel: String
)

object LabelAnalyzer {

    /**
     * Modul C.2 — Detektor Gula Tinggi (>35% berat sajian) & Harga per 10g Protein (Rp).
     */
    fun analyze(
        servingGrams: Double,
        proteinG: Double,
        sugarG: Double,
        priceIdr: Int
    ): LabelAnalysis {
        val sugarPct = if (servingGrams > 0.0) (sugarG / servingGrams) * 100.0 else 0.0
        val highSugar = sugarPct > 35.0
        val warning = when {
            highSugar -> "Hati-hati: tinggi gula (${"%.0f".format(sugarPct)}% berat sajian), kurang optimal untuk lean bulk!"
            sugarPct >= 20.0 -> "Gula cukup tinggi (${"%.0f".format(sugarPct)}%), konsumsi secukupnya."
            else -> null
        }

        val pricePer10g = if (proteinG > 0.0 && priceIdr > 0) {
            ((priceIdr / proteinG) * 10.0).roundToInt()
        } else null

        val efficiency = when {
            pricePer10g == null -> "Bukan sumber protein utama"
            pricePer10g <= 2500 -> "Super Hemat Protein (Top Anak Kos)"
            pricePer10g <= 4500 -> "Hemat & Worth It"
            pricePer10g <= 7500 -> "Sedang"
            else -> "Relatif Mahal per 10g Protein"
        }

        return LabelAnalysis(
            sugarPercent = sugarPct,
            isHighSugar = highSugar,
            sugarWarning = warning,
            pricePer10gProteinIdr = pricePer10g,
            proteinEfficiencyLabel = efficiency
        )
    }
}
