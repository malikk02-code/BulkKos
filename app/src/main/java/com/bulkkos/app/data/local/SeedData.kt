package com.bulkkos.app.data.local

import com.bulkkos.app.data.local.entity.*
import java.time.LocalDate

object SeedData {

    const val MASK_MON = 1 shl 0 // 1
    const val MASK_TUE = 1 shl 1 // 2
    const val MASK_WED = 1 shl 2 // 4
    const val MASK_THU = 1 shl 3 // 8
    const val MASK_FRI = 1 shl 4 // 16
    const val MASK_SAT = 1 shl 5 // 32
    const val MASK_SUN = 1 shl 6 // 64
    const val MASK_EVERYDAY = 127
    const val MASK_MWF = MASK_MON or MASK_WED or MASK_FRI // 21

    fun defaultProfile(): UserProfileEntity = UserProfileEntity(
        id = 1,
        gender = "male",
        age = 20,
        heightCm = 165,
        startWeightKg = 49.0,
        targetWeightMinKg = 55.0,
        targetWeightMaxKg = 58.0,
        dailyCalMin = 2100,
        dailyCalMax = 2300,
        dailyCalTarget = 2200,
        dailyProteinMin = 80,
        dailyProteinMax = 100,
        dailyProteinTarget = 90,
        dailyWaterMl = 2500,
        dailyBudgetIdr = 25000,
        wakeTime = "06:30",
        sleepTime = "22:30",
        workoutDaysJson = """["MONDAY","WEDNESDAY","FRIDAY"]""",
        onboardingCompleted = false
    )

    fun initialWeightLog(): WeightLogEntity = WeightLogEntity(
        dateIso = LocalDate.now().toString(),
        weightKg = 49.0,
        notes = "Berat awal mulai program BulkKos"
    )

    fun defaultFoods(): List<FoodItemEntity> = listOf(
        FoodItemEntity(
            id = "oatmeal_plain_60g",
            name = "Oatmeal Polos (Haverjoy / Quaker Instant / Quick Cook)",
            unitLabel = "1 porsi (6 sdm / 60g kering)",
            grams = 60.0,
            calories = 222,
            proteinG = 8.5,
            carbsG = 40.0,
            fatG = 4.2,
            fiberG = 6.0,
            sugarG = 0.6,
            estPriceIdr = 2800,
            category = "karbo",
            storageGroup = "monthly_dry",
            shelfLife = "2-3 bulan (wadah tertutup)"
        ),
        FoodItemEntity(
            id = "morin_peanut_butter_30g",
            name = "Selai Kacang Morin (92% Kacang Tanah)",
            unitLabel = "2 sdm (30g)",
            grams = 30.0,
            calories = 190,
            proteinG = 8.0,
            carbsG = 6.0,
            fatG = 13.0,
            fiberG = 1.0,
            sugarG = 3.0,
            estPriceIdr = 3000,
            category = "lemak_kalori",
            storageGroup = "monthly_dry",
            shelfLife = "1-2 bulan (tutup rapat)"
        ),
        FoodItemEntity(
            id = "telur_ayam_1",
            name = "Telur Ayam Utuh (Rebus / Orak-Arik / Ceplok)",
            unitLabel = "1 butir (~55g)",
            grams = 55.0,
            calories = 78,
            proteinG = 6.5,
            carbsG = 0.6,
            fatG = 5.3,
            fiberG = 0.0,
            sugarG = 0.0,
            estPriceIdr = 2200,
            category = "protein",
            storageGroup = "weekly_room_temp",
            shelfLife = "1-2 minggu (jangan dicuci sebelum masak)"
        ),
        FoodItemEntity(
            id = "tempe_100g",
            name = "Tempe (Orek / Tumis / Kukus / Panggang Teflon)",
            unitLabel = "1/2 papan (~100g)",
            grams = 100.0,
            calories = 195,
            proteinG = 19.0,
            carbsG = 9.0,
            fatG = 8.0,
            fiberG = 1.4,
            sugarG = 0.0,
            estPriceIdr = 2500,
            category = "protein",
            storageGroup = "daily_fresh",
            shelfLife = "1-2 hari mentah / 1 hari setelah diorek kering"
        ),
        FoodItemEntity(
            id = "tahu_100g",
            name = "Tahu Putih / Kuning",
            unitLabel = "2 potong sedang (~100g)",
            grams = 100.0,
            calories = 80,
            proteinG = 8.0,
            carbsG = 2.0,
            fatG = 4.5,
            fiberG = 0.3,
            sugarG = 0.0,
            estPriceIdr = 2000,
            category = "protein",
            storageGroup = "daily_fresh",
            shelfLife = "1 hari"
        ),
        FoodItemEntity(
            id = "nasi_putih_200g",
            name = "Nasi Putih (Masak Rice Cooker)",
            unitLabel = "1 porsi besar (~200g / 2 centong penuh)",
            grams = 200.0,
            calories = 260,
            proteinG = 5.0,
            carbsG = 56.0,
            fatG = 0.6,
            fiberG = 0.8,
            sugarG = 0.0,
            estPriceIdr = 2000,
            category = "karbo",
            storageGroup = "monthly_dry",
            shelfLife = "Beras tahan berbulan-bulan"
        ),
        FoodItemEntity(
            id = "pisang_1",
            name = "Pisang (Ambon / Cavendish / Kepok)",
            unitLabel = "1 buah sedang (~100g)",
            grams = 100.0,
            calories = 95,
            proteinG = 1.1,
            carbsG = 24.0,
            fatG = 0.3,
            fiberG = 2.6,
            sugarG = 12.0,
            estPriceIdr = 2000,
            category = "karbo",
            storageGroup = "daily_fresh",
            shelfLife = "3-4 hari (beli agak mengkal)"
        ),
        FoodItemEntity(
            id = "susu_fullcream_sachet",
            name = "Susu Bubuk Full Cream Sachet (Frisian Flag / Dancow)",
            unitLabel = "1 sachet (~27g)",
            grams = 27.0,
            calories = 135,
            proteinG = 6.5,
            carbsG = 11.0,
            fatG = 7.0,
            fiberG = 0.0,
            sugarG = 10.0,
            estPriceIdr = 4000,
            category = "minuman",
            storageGroup = "daily_fresh",
            shelfLife = "Berbulan-bulan (sachet segel)"
        ),
        FoodItemEntity(
            id = "kacang_panggang_30g",
            name = "Kacang Tanah Panggang / Sangrai Kupas",
            unitLabel = "1 genggam (~30g)",
            grams = 30.0,
            calories = 175,
            proteinG = 7.5,
            carbsG = 5.0,
            fatG = 15.0,
            fiberG = 2.5,
            sugarG = 1.2,
            estPriceIdr = 2000,
            category = "lemak_kalori",
            storageGroup = "monthly_dry",
            shelfLife = "1-2 bulan (toples kedap udara)"
        ),
        FoodItemEntity(
            id = "ayam_warteg_100g",
            name = "Ayam Dada / Paha (Warteg / Masak Sendiri)",
            unitLabel = "1 potong (~100g)",
            grams = 100.0,
            calories = 185,
            proteinG = 25.0,
            carbsG = 0.0,
            fatG = 9.0,
            fiberG = 0.0,
            sugarG = 0.0,
            estPriceIdr = 8000,
            category = "protein",
            storageGroup = "daily_fresh",
            shelfLife = "Langsung konsumsi"
        ),
        FoodItemEntity(
            id = "ikan_tongkol_lele_100g",
            name = "Ikan Tongkol / Kembung / Lele (Warteg)",
            unitLabel = "1 potong / ekor (~100g)",
            grams = 100.0,
            calories = 165,
            proteinG = 22.0,
            carbsG = 0.0,
            fatG = 8.0,
            fiberG = 0.0,
            sugarG = 0.0,
            estPriceIdr = 7000,
            category = "protein",
            storageGroup = "daily_fresh",
            shelfLife = "Langsung konsumsi"
        ),
        FoodItemEntity(
            id = "sayur_tumis_1porsi",
            name = "Sayur Tumis Murah (Kangkung / Tauge / Sawi / Kol)",
            unitLabel = "1 mangkuk kecil (~100g)",
            grams = 100.0,
            calories = 45,
            proteinG = 2.0,
            carbsG = 5.0,
            fatG = 2.0,
            fiberG = 2.5,
            sugarG = 1.0,
            estPriceIdr = 2000,
            category = "sayur",
            storageGroup = "daily_fresh",
            shelfLife = "1 hari"
        ),
        FoodItemEntity(
            id = "minyak_masak_1sdm",
            name = "Minyak Goreng (Untuk Tumis / Goreng)",
            unitLabel = "1 sdm (~10g)",
            grams = 10.0,
            calories = 88,
            proteinG = 0.0,
            carbsG = 0.0,
            fatG = 10.0,
            fiberG = 0.0,
            sugarG = 0.0,
            estPriceIdr = 300,
            category = "lemak_kalori",
            storageGroup = "monthly_dry",
            shelfLife = "Berbulan-bulan"
        )
    )

    fun defaultPresets(): List<MealPresetEntity> = listOf(
        MealPresetEntity(
            id = "preset_oatmeal_manis",
            name = "Oatmeal Creamy Tanpa Susu (Pagi)",
            steps = "Seduh 6 sdm oatmeal dengan air panas, lumatkan 1 pisang, aduk rata dengan 2 sdm selai kacang Morin sampai kental. Waktu: 5 menit (tanpa kompor!).",
            itemsJson = """[{"food_id":"oatmeal_plain_60g","qty":1},{"food_id":"morin_peanut_butter_30g","qty":1},{"food_id":"pisang_1","qty":1}]"""
        ),
        MealPresetEntity(
            id = "preset_oatmeal_telur_gurih",
            name = "Bubur Oatmeal Telur Gurih (Pagi)",
            steps = "Masak 6 sdm oatmeal di panci/teflon dengan air + sedikit garam/kaldu, masukkan 2 telur, aduk matang lalu beri kecap/saus. Jangan api terlalu besar.",
            itemsJson = """[{"food_id":"oatmeal_plain_60g","qty":1},{"food_id":"telur_ayam_1","qty":2}]"""
        ),
        MealPresetEntity(
            id = "preset_nasi_tempe_telur",
            name = "Nasi + Oseng Tempe + 2 Telur (Siang/Malam)",
            steps = "Tumis 1/2 papan tempe potong dadu dengan sedikit minyak & kecap, orak-arik 2 telur di wajan yang sama. Tips aman: jangan sampai gosong & hindari minyak jelantah!",
            itemsJson = """[{"food_id":"nasi_putih_200g","qty":1},{"food_id":"tempe_100g","qty":1},{"food_id":"telur_ayam_1","qty":2},{"food_id":"minyak_masak_1sdm","qty":1}]"""
        ),
        MealPresetEntity(
            id = "preset_snack_malas",
            name = "Snack Cepat (Susu Sachet + Pisang + Kacang)",
            steps = "Seduh 1 sachet susu full cream dengan air hangat, santap bareng 1 pisang & 1 genggam kacang panggang. Cocok 1 jam sebelum latihan!",
            itemsJson = """[{"food_id":"susu_fullcream_sachet","qty":1},{"food_id":"pisang_1","qty":1},{"food_id":"kacang_panggang_30g","qty":1}]"""
        ),
        MealPresetEntity(
            id = "preset_tempe_orek_kering",
            name = "Tempe Orek Kering Tahan 2 Hari + Nasi",
            steps = "Potong tipis 1 papan tempe, tumis dengan 1 sdm minyak baru + bawang + kecap sampai agak kering agar awet 1-2 hari di suhu ruang tanpa kulkas. Makan setengahnya sekarang!",
            itemsJson = """[{"food_id":"nasi_putih_200g","qty":1},{"food_id":"tempe_100g","qty":1},{"food_id":"minyak_masak_1sdm","qty":1},{"food_id":"sayur_tumis_1porsi","qty":1}]"""
        ),
        MealPresetEntity(
            id = "preset_tempe_kukus_rice_cooker",
            name = "Tempe & Telur Kukus Rice Cooker + Nasi",
            steps = "Saat menanak nasi di rice cooker, letakkan potongan tempe + 2 telur utuh di wadah kukusan atasnya. Hemat gas, 0 minyak, protein super bersih!",
            itemsJson = """[{"food_id":"nasi_putih_200g","qty":1},{"food_id":"tempe_100g","qty":1},{"food_id":"telur_ayam_1","qty":2}]"""
        )
    )

    fun defaultExercises(): List<WorkoutExerciseEntity> = listOf(
        WorkoutExerciseEntity(
            id = "push_up",
            name = "Push-Up",
            targetMusclesJson = """["Dada","Bahu Depan","Trisep"]""",
            levelsJson = """["Wall Push-Up (di tembok)","Incline Push-Up (tangan di meja/kasur)","Knee Push-Up (lutut di lantai)","Regular Push-Up","Backpack Push-Up (pakai tas isi beban)"]""",
            levelIndex = 1,
            levelLabel = "Incline Push-Up (tangan di meja/kasur)",
            targetSets = 3,
            targetMin = 6,
            targetMax = 12,
            metricType = "reps",
            loadKg = 0.0,
            notes = "Jaga badan lurus, turun pelan 2 detik, dorong kuat ke atas."
        ),
        WorkoutExerciseEntity(
            id = "squat",
            name = "Squat",
            targetMusclesJson = """["Paha Depan","Bokong","Core"]""",
            levelsJson = """["Assisted Squat (pegangan kursi/meja)","Bodyweight Squat","Backpack Squat (ransel isi 3-5 kg)","Bulgarian Split Squat (satu kaki di kasur)"]""",
            levelIndex = 1,
            levelLabel = "Bodyweight Squat",
            targetSets = 3,
            targetMin = 12,
            targetMax = 15,
            metricType = "reps",
            loadKg = 0.0,
            notes = "Turun sampai paha sejajar lantai, punggung tegak, dorong lewat tumit."
        ),
        WorkoutExerciseEntity(
            id = "backpack_row",
            name = "Backpack Row",
            targetMusclesJson = """["Punggung","Bisep"]""",
            levelsJson = """["Backpack Row 3 kg (2 botol air 1.5L)","Backpack Row 5 kg","Backpack Row 8 kg (buku + botol air)","One-Arm Backpack Row"]""",
            levelIndex = 0,
            levelLabel = "Backpack Row 3 kg (2 botol air 1.5L)",
            targetSets = 3,
            targetMin = 10,
            targetMax = 12,
            metricType = "reps",
            loadKg = 3.0,
            notes = "Bungkukkan badan 45 derajat, punggung lurus, tarik tas ke arah perut & kencangkan punggung."
        ),
        WorkoutExerciseEntity(
            id = "plank",
            name = "Plank",
            targetMusclesJson = """["Perut / Core"]""",
            levelsJson = """["Knee Plank (20-30 detik)","Forearm Plank (20-45 detik)","Forearm Plank (45-60 detik)","Backpack Plank"]""",
            levelIndex = 1,
            levelLabel = "Forearm Plank (20-45 detik)",
            targetSets = 3,
            targetMin = 20,
            targetMax = 45,
            metricType = "duration_seconds",
            loadKg = 0.0,
            notes = "Tahan badan lurus dari kepala sampai tumit, jangan biarkan pinggul turun."
        )
    )

    fun defaultAlarms(): List<AlarmScheduleEntity> = listOf(
        AlarmScheduleEntity(
            id = 101,
            title = "Waktunya Sarapan Bulking!",
            message = "Jangan skip sarapan! Masak oatmeal + selai kacang/telur biar target 2.200 kkal tercapai.",
            hour = 7,
            minute = 0,
            daysMask = MASK_EVERYDAY,
            alarmType = "meal",
            strengthMode = "loud_alarm",
            maxSnooze = 2,
            snoozeMinutes = 10,
            isEnabled = true
        ),
        AlarmScheduleEntity(
            id = 102,
            title = "Makan Siang Tinggi Protein!",
            message = "Nasi + 1/2 papan tempe + 2 telur. Ingat target 90g protein hari ini!",
            hour = 12,
            minute = 30,
            daysMask = MASK_EVERYDAY,
            alarmType = "meal",
            strengthMode = "loud_alarm",
            maxSnooze = 2,
            snoozeMinutes = 10,
            isEnabled = true
        ),
        AlarmScheduleEntity(
            id = 103,
            title = "Snack Sore & Isi Energi",
            message = "Makan pisang / kacang panggang / susu sachet sebelum mulai latihan.",
            hour = 16,
            minute = 0,
            daysMask = MASK_EVERYDAY,
            alarmType = "snack",
            strengthMode = "standard_notification",
            maxSnooze = 2,
            snoozeMinutes = 10,
            isEnabled = true
        ),
        AlarmScheduleEntity(
            id = 104,
            title = "JADWAL LATIHAN KOSAN!",
            message = "25 menit aja: Push-up, Squat, Backpack Row, Plank. Tanpa latihan, kalori cuma jadi lemak!",
            hour = 17,
            minute = 0,
            daysMask = MASK_MWF,
            alarmType = "workout",
            strengthMode = "extreme_fullscreen",
            maxSnooze = 2,
            snoozeMinutes = 15,
            isEnabled = true
        ),
        AlarmScheduleEntity(
            id = 105,
            title = "Makan Malam Bulking!",
            message = "Habiskan sisa 1/2 papan tempe + telur + nasi biar otot pulih maksimal saat tidur.",
            hour = 19,
            minute = 30,
            daysMask = MASK_EVERYDAY,
            alarmType = "meal",
            strengthMode = "loud_alarm",
            maxSnooze = 2,
            snoozeMinutes = 10,
            isEnabled = true
        ),
        AlarmScheduleEntity(
            id = 106,
            title = "CEK TARGET HARIAN (MASIH KURANG!)",
            message = "Smart Alert: Hanya berbunyi jika kalori < target min atau protein < target min.",
            hour = 20,
            minute = 45,
            daysMask = MASK_EVERYDAY,
            alarmType = "smart_deficit_check",
            strengthMode = "extreme_fullscreen",
            maxSnooze = 1,
            snoozeMinutes = 15,
            isEnabled = true
        ),
        AlarmScheduleEntity(
            id = 107,
            title = "Waktunya Tidur (Recovery Otot)",
            message = "Otot tumbuh saat tidur! Target tidur minimal 7-8 jam malam ini.",
            hour = 22,
            minute = 30,
            daysMask = MASK_EVERYDAY,
            alarmType = "sleep",
            strengthMode = "standard_notification",
            maxSnooze = 1,
            snoozeMinutes = 15,
            isEnabled = true
        ),
        AlarmScheduleEntity(
            id = 108,
            title = "Timbang Berat Badan Mingguan",
            message = "Timbang pagi ini setelah buang air sebelum makan. Catat progresmu dari 49 kg!",
            hour = 6,
            minute = 30,
            daysMask = MASK_SUN,
            alarmType = "weigh_in",
            strengthMode = "loud_alarm",
            maxSnooze = 2,
            snoozeMinutes = 15,
            isEnabled = true
        )
    )

    fun defaultShoppingItems(): List<ShoppingItemEntity> = listOf(
        // Stok Bulanan / Online
        ShoppingItemEntity(name = "Oatmeal Polos 1 kg (Haverjoy/Quaker)", storageGroup = "monthly_dry", estPriceIdr = 45000, notes = "Simpan wadah tertutup rapat, tahan 2-3 bulan"),
        ShoppingItemEntity(name = "Selai Kacang Morin 300g (92% kacang)", storageGroup = "monthly_dry", estPriceIdr = 30000, notes = "Tutup rapat di suhu ruang"),
        ShoppingItemEntity(name = "Beras 5 kg", storageGroup = "monthly_dry", estPriceIdr = 75000, notes = "Stok 1 bulan masak rice cooker"),
        ShoppingItemEntity(name = "Kacang Tanah Panggang Kupas 500g", storageGroup = "monthly_dry", estPriceIdr = 32000, notes = "Toples kedap udara biar tetap renyah"),
        ShoppingItemEntity(name = "Minyak Goreng 1 Liter + Kecap Manis", storageGroup = "monthly_dry", estPriceIdr = 28000, notes = "Hindari pakai minyak jelantah berulang"),
        // Stok Mingguan Suhu Ruang (1-2 Minggu)
        ShoppingItemEntity(name = "Telur Ayam 1 kg (~16 butir)", storageGroup = "weekly_room_temp", estPriceIdr = 30000, notes = "Jangan dicuci sebelum dimasak! Tahan 1-2 minggu suhu ruang"),
        ShoppingItemEntity(name = "Susu Bubuk Full Cream Sachet (1 renceng / 7-10 pcs)", storageGroup = "weekly_room_temp", estPriceIdr = 35000, notes = "Praktis tanpa kulkas, seduh sekali habis"),
        // Beli Harian / 2 Hari Sekali
        ShoppingItemEntity(name = "Tempe 1 papan (~200g)", storageGroup = "daily_fresh", estPriceIdr = 5000, notes = "Tahan 1-2 hari mentah atau diorek kering"),
        ShoppingItemEntity(name = "Pisang 1 sisir kecil (agak mengkal)", storageGroup = "daily_fresh", estPriceIdr = 14000, notes = "Beli agak mengkal supaya awet 3-4 hari"),
        ShoppingItemEntity(name = "Tahu Putih/Kuning 1 bungkus", storageGroup = "daily_fresh", estPriceIdr = 4000, notes = "Masak di hari yang sama"),
        ShoppingItemEntity(name = "Sayur Murah (Kangkung / Tauge / Kol)", storageGroup = "daily_fresh", estPriceIdr = 4000, notes = "Untuk serat & vitamin harian")
    )
}
