# Geldburn

Fondasi aplikasi Android native untuk pencatatan keuangan pribadi dengan periode fleksibel.

## Status

Prototipe UI Kotlin/Jetpack Compose bergaya Joy: beranda, kartu arus masuk/keluar, laporan, riwayat, dan form transaksi dengan pemilihan tanggal serta pengisian dari riwayat contoh. Seluruh nominal masih data contoh; tombol Simpan belum menyimpan transaksi.

Belum ada database, perhitungan keuangan nyata, perekaman suara, atau tutorial. Tidak meminta izin mikrofon atau internet.

## Dokumentasi produk

Dokumen perencanaan (`docs/`) dan eksplorasi desain (`UIUX/`) disimpan lokal dan tidak disertakan dalam repository publik. Aturan keuangan masih perlu ditinjau sebelum implementasi.

## Struktur dan arsitektur

Entry point: `MainActivity.kt` → `ui/GeldburnApp.kt` → `ui/overview/OverviewScreen.kt`. Satu modul `app`; UI dikelompokkan per fitur. Repository dan logika murni ditambahkan bersama fitur, tanpa framework DI atau lapisan kosong.

## Toolchain

- JDK 17 untuk Gradle (terpisah dari runtime Android Studio).
- Gradle Wrapper 8.13; Android Gradle Plugin 8.13.2.
- Kotlin dan Compose compiler plugin 2.2.21.
- Compose BOM 2025.10.01; Material 3.
- Compile/target SDK 36, Build-Tools 36.0.0; minimum Android 8 / API 26.
- Application ID sementara: `com.geldburn.app`. Pastikan identitas final sebelum publikasi.

Versi dipin sebagai baseline kompatibel, bukan klaim versi terbaru. Lint dapat menampilkan saran pembaruan dependency/target SDK. Evaluasi upgrade dan persyaratan Play sebelum rilis.

## Setup Windows / VS Code

1. Pasang JDK 17 dan Android SDK Platform 36, Build-Tools 36.0.0, Platform-Tools.
2. Atur `JAVA_HOME` ke JDK 17 dan `ANDROID_HOME` ke lokasi SDK.
3. Restart VS Code setelah mengubah environment Windows.
4. Buat `local.properties` berisi lokasi SDK masing-masing mesin (file ini tidak masuk Git), contoh:

```properties
sdk.dir=C\:/Users/NAMA/AppData/Local/Android/Sdk
```

Di mesin pengembangan awal, JDK 17 dan SDK sudah dipasang serta environment pengguna sudah diatur. Jika membuka lewat Android Studio, pilih **Gradle JDK 17** di Settings > Build, Execution, Deployment > Build Tools > Gradle. Jangan menggunakan runtime JDK 25 bawaan Studio untuk Gradle 8.13.

## Build dan pemeriksaan

Jalankan dari root proyek di PowerShell:

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat lintDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.
Laporan lint: `app/build/reports/lint-results-debug.html`.
Belum ada unit test: fondasi ini belum memiliki logika bisnis. Tambahkan pengujian bersama logika uang, periode, dan parser, bukan menganggap build sebagai tes fungsional.

Konfigurasi task VS Code bersifat lokal dan tidak disertakan dalam repository. Perintah Gradle di atas dapat dijalankan langsung dari terminal.

## Menjalankan di HP

Aktifkan USB debugging, hubungkan kabel data, dan setujui dialog otorisasi di HP. Gunakan satu perangkat saat menjalankan instalasi.

```powershell
& "$env:ANDROID_HOME\platform-tools\adb.exe" devices -l
.\gradlew.bat installDebug
& "$env:ANDROID_HOME\platform-tools\adb.exe" shell am start -n com.geldburn.app/.MainActivity
```

Status `unauthorized` berarti izin perlu disetujui pada HP. Daftar kosong berarti perangkat belum terhubung/terdeteksi. Instalasi tidak otomatis membuka aplikasi. Tidak perlu emulator, Node.js, npm, Expo, Flutter, NDK, atau CMake.

Jika terminal lama belum membaca environment baru:

```powershell
$env:JAVA_HOME = [Environment]::GetEnvironmentVariable('JAVA_HOME', 'User')
$env:ANDROID_HOME = [Environment]::GetEnvironmentVariable('ANDROID_HOME', 'User')
```

Compose Preview tersedia di Android Studio; workflow VS Code menggunakan build/deploy, bukan hot reload. Untuk melepas Gradle daemon setelah selesai: `.\gradlew.bat --stop`.

## Arah pengembangan yang disepakati

1. CRUD manual, Rupiah integer, dan penyimpanan Room.
2. Periode kalender/siklus gajian; saldo tidak direset dan carry-over bukan pemasukan baru.
3. Saldo Utama dan Tabungan; perpindahan merupakan transfer, bukan pengeluaran.
4. Ketuk kategori untuk manual, tekan lama untuk suara. Jenis/kategori mengikuti kartu.
5. Satu ucapan menjadi satu draft; nominal ambigu wajib dikoreksi; simpan selalu melalui konfirmasi.
6. Tutorial interaktif opsional, dapat dilewati/diulang, latihan tidak masuk ledger.

Room, parser suara, dependency tambahan, dan arsitektur berlapis belum ditambahkan sampai fiturnya dikerjakan. Pengujian HP diperlukan sebelum menyatakan aplikasi berjalan dengan benar. APK debug bukan artefak rilis produksi.
