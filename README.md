# BulkKos — Aplikasi Android Bulking Anak Kos (Offline-First)

Aplikasi Android native (**Kotlin + Jetpack Compose + Material 3 + Room Database + AlarmManager**) yang berjalan **100% offline** tanpa iklan untuk membantu program bulking anak kos dengan budget hemat dan sistem **Alarm Pengingat Kuat ("Anti-Skip")**.

## Fitur Utama
- **Onboarding & Kalkulator Bulking Otomatis:** Rumus Mifflin-St Jeor (BMR, TDEE, surplus kalori, protein harian) + Wizard Pengecekan 4 Izin Alarm Android (Notifikasi, Exact Alarm, Full-Screen Intent, Ignore Battery Optimization).
- **Tab Beranda:** Progress kalori, protein, karbo/lemak, pengeluaran harian vs budget, tracker air minum (`+250 ml` / `+600 ml`), streak konsistensi, countdown jadwal berikutnya, kartu **"Sisa Kurang Hari Ini"** dengan saran bahan termurah (1 klik catat), Quick-Add Preset, dan log makan per waktu makan.
- **Tab Makanan & Kos:** Database 13 bahan anak kos tanpa kulkas, form makanan custom + **Label Checker** (peringatan gula > 35% & hitung Rp per 10g protein), resep cepat rice cooker/kompor, dan daftar belanja tanpa kulkas (Bulanan, Mingguan Suhu Ruang, Harian).
- **Tab Latihan:** Jadwal 3x seminggu (Senin/Rabu/Jumat, dapat diedit), tangga level pemula, perbandingan hasil sesi sebelumnya, checklist set, **Rest Timer otomatis** (60/90/120 detik) & **Timer Plank** berbunyi + bergetar, serta deteksi **Progressive Overload** otomatis.
- **Tab Progres, Alarm Kuat & Backup:** Grafik berat badan + zona target + IMT, **Smart Coach** evaluasi surplus otomatis (`+200 kkal` / `-150 kkal`), laporan budget 7 & 30 hari, foto progres lokal privat, **8 Alarm Kuat** (`setExactAndAllowWhileIdle`, `USAGE_ALARM`, `BootReceiver`, layar penuh tahan 3 detik, dan **Smart Deficit Alert 20:45**), Mode Gelap/Terang, dan **Backup/Restore JSON offline**.

## Build Lokal
```bash
./gradlew assembleDebug
```
APK hasil build tersedia di `app/build/outputs/apk/debug/app-debug.apk` (atau langsung unduh dari tab **Releases** di repositori ini).
