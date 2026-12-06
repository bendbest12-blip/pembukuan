# Pembukuan Sederhana (Android, offline)

Fitur: catat pemasukan/pengeluaran, kategori, laporan harian & bulanan, ekspor CSV/PDF.
Data tersimpan di HP (SQLite), tidak butuh internet.

## Cara mendapatkan APK tanpa Android Studio
1. Buat akun di github.com (gratis).
2. Buat repository baru (New repository), nama bebas, set Public atau Private.
3. Upload SEMUA isi folder ini ke repository (tombol "uploading an existing file").
   - Pastikan folder `.github/workflows/build.yml` ikut ter-upload. Kalau tidak ikut
     (folder tersembunyi), pakai "Add file > Create new file", ketik nama
     `.github/workflows/build.yml`, lalu tempel isi file build.yml.
4. Buka tab **Actions**. Build jalan otomatis (sekitar 3-6 menit). Kalau tidak,
   pilih "Build APK" lalu "Run workflow".
5. Setelah hijau, klik run tersebut, scroll ke **Artifacts**, unduh `pembukuan-apk`.
6. Ekstrak zip-nya, kirim `app-debug.apk` ke HP, buka, izinkan "install dari sumber tidak dikenal".
