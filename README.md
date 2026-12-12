# Geldburn

**Ruang kecil untuk uangmu.** Aplikasi pencatatan keuangan pribadi untuk Android, berbahasa Indonesia dan dibuat dengan Kotlin + Jetpack Compose. Transaksi disimpan di perangkat: tanpa akun, backend, atau sinkronisasi cloud.

<p align="center"><img src="screenshots/beranda.png" alt="Tampilan Beranda Geldburn dengan nominal disembunyikan dan nama disamarkan" width="320"></p>

> Tangkapan layar di atas diambil dari aplikasi dengan **privasi nominal aktif** dan nama panggilan disamarkan. Tidak ada transaksi, nominal, atau data keuangan pribadi yang dipublikasikan. Tanggal pada gambar mengikuti tanggal perangkat saat pemotretan.

## Unduh dan pasang

**[Unduh APK di GitHub Releases](https://github.com/mifzalf/Geldburn/releases)** — pilih rilis terbaru dan unduh aset `.apk`, lalu buka di Android 8.0 (API 26) atau yang lebih baru. Jika Android meminta izin memasang aplikasi dari sumber ini, berikan izin untuk aplikasi yang membuka file APK. Rilis ini tidak tersedia di Play Store. Periksa SHA-256 aset di catatan rilis sebelum memasang bila ingin memverifikasi unduhan.

**Penting untuk pengguna APK debug sebelumnya:** APK rilis memakai tanda tangan **berbeda**. Android tidak dapat memasangnya sebagai pembaruan langsung atas APK debug yang sudah terpasang. **Jangan uninstall atau hapus data sebelum mengekspor backup `.gbk` dan memastikan file backup tersimpan serta bisa ditemukan.** Untuk berpindah, buat backup dari Pengaturan → Backup data, simpan file di luar aplikasi, baru setelah yakin lakukan uninstall debug, pasang APK rilis, lalu Restore data. Restore **mengganti seluruh data**, bukan menggabungkan; periksa kembali data setelahnya. Jika belum siap memigrasikan data, tetap gunakan APK debug yang sudah terpasang. Simpan APK rilis dan kunci tanda tangannya agar pembaruan berikutnya memakai identitas yang sama.

## Apa yang bisa dilakukan

- **Catat pemasukan dan pengeluaran** dalam Rupiah, lengkap dengan kategori, tanggal, dan catatan; edit atau hapus transaksi dari laporan. Kategori pengeluaran memisahkan **Makan** (makanan harian), **Jajan** (makanan/minuman selingan), dan **Rumah Tangga** (misalnya kost dan listrik); pemasukan memiliki kategori **Pemberian**. Transaksi bertanggal mendatang baru memengaruhi saldo saat tanggalnya tiba. Pengeluaran biasa boleh menyebabkan saldo utama negatif.
- **Beranda dan Laporan:** lihat saldo, daftar transaksi, filter, grafik arus uang, serta rentang mingguan, bulanan, khusus, atau periode bernama yang berulang tiap bulan.
- **Tabungan:** buat tujuan dan target, setor/tarik antara saldo utama dan tabungan, lihat riwayat, dan arsipkan tujuan. Setor/tarik dibatasi saldo yang tersedia; perpindahan dana tidak dihitung sebagai pendapatan atau pengeluaran baru.
- **Ekspor XLSX** dengan sheet *Laporan Keuangan* dan *Simpanan*, termasuk ringkasan, transaksi, mutasi, dan formula Rupiah. Ekspor tetap berisi nominal asli meskipun tampilan nominal disembunyikan.
- **Backup dan restore `.gbk`:** data dapat disalin secara manual tanpa akun/cloud. Restore mengganti keseluruhan data Geldburn, termasuk data yang sudah ada. Buat backup data saat ini dahulu. Backup berformat JSON plaintext **tanpa password atau enkripsi**; siapa pun yang memegang file dapat membacanya. Format backup lama `GBK1` tidak didukung.
- **Input suara opsional:** pengenalan suara Android mengisi draft nominal dan catatan; hasilnya bisa diedit dan **tidak disimpan otomatis**. Pemrosesan oleh layanan pengenalan Android belum tentu offline. Tekan lama *Simpan transaksi* pada form kosong untuk memulai.
- **Pengaturan lokal:** nama panggilan, privasi tampilan nominal, periode pencatatan, dan penghapusan semua data dengan konfirmasi tepat `GeldBurnHAPUS`.

## Privasi dan batasan

Data keuangan utama tersimpan lokal di perangkat. Tidak ada akun, server Geldburn, atau backup otomatis. Hilangnya perangkat, penghapusan aplikasi, atau migrasi pemasangan tanpa backup dapat menghilangkan data. Simpan cadangan `.gbk` secara aman dan berkala; file XLSX juga berisi data pribadi. Pengaturan sembunyikan nominal hanya menyembunyikan angka **di layar**, bukan mengenkripsi penyimpanan atau file ekspor. Fitur suara menggunakan layanan Android yang tersedia di perangkat dan dapat membutuhkan koneksi jaringan. Aplikasi ini bukan layanan perbankan atau sinkronisasi antargawai.

## Build dari sumber

Persyaratan: JDK 17, Android SDK (compile SDK 36), dan Android Studio atau Gradle wrapper yang tersedia dalam repo.

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug
```

Di Windows gunakan `gradlew.bat`. APK debug berada di `app/build/outputs/apk/debug/app-debug.apk`. APK debug hanya untuk pengembangan dan ditandatangani kunci debug lokal; tanda tangannya berbeda dari APK GitHub Releases.

Untuk membuat APK release yang **ditandatangani dengan kunci milik sendiri**, buat `keystore.properties` lokal (diabaikan Git) berisi `storeFile`, `storePassword`, `keyAlias`, dan `keyPassword`, kemudian jalankan `./gradlew assembleRelease`. Jangan publikasikan keystore atau password; APK dengan kunci yang berbeda tidak dapat memperbarui instalasi yang ada. Pengujian: `./gradlew testDebugUnitTest lintDebug`. Pengujian interaksi di perangkat fisik tetap diperlukan sebelum menyimpulkan perilaku UI terverifikasi.

## Kode, kontribusi, dan atribusi

Struktur utama: `app/src/main/java/com/geldburn/app/data/` untuk data dan perhitungan, `app/src/main/java/com/geldburn/app/ui/` untuk antarmuka; keputusan produk dan arsitektur ada di `docs/`. Laporan masalah dan pull request dapat diajukan lewat GitHub tanpa menyertakan backup, ekspor, screenshot berisi data pribadi, atau kredensial.

Kode sumber tersedia secara publik. **Lisensi untuk kode proyek belum ditetapkan**; keberadaan repo publik bukan izin otomatis untuk menyalin, memodifikasi, atau mendistribusikannya kembali. Lisensi font dan atribusi aset pihak ketiga ada di `app/src/main/assets/licenses/`. Penetapan lisensi proyek menunggu keputusan pemilik.
