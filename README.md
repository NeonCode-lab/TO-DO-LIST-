# Todo

Aplikasi to do list Android dengan Kotlin dan Jetpack Compose.

- Tambah, edit, centang, dan hapus tugas (geser ke kiri)
- Kategori: Pribadi, Kerja, Belanja, Belajar
- Tenggat tanggal, tugas yang lewat tenggat ditandai merah
- Filter status dan kategori, progress harian
- Dinding: tempel quote dan harapan sebagai kertas yang dipaku di dinding
- Ucapan ulang tahun: confetti, kata-kata manis, dan doa di hari ulang tahunmu (isi nama dan tanggal lahir di tab Aku)
- Tersimpan permanen (DataStore), mode terang dan gelap otomatis

## Unduh APK

Setiap push ke `main` membangun APK lewat GitHub Actions. Ambil file `TodoApp.apk`
dari halaman **Releases** (rilis `latest`), lalu pasang di HP. Izinkan "Install dari
sumber tidak dikenal" jika diminta.

APK ditandatangani dengan kunci tetap dan nomor versinya naik otomatis, jadi update
bisa dipasang menimpa versi lama tanpa menghapus data.

## Build lokal

Buka folder ini di Android Studio, lalu Run. Atau: `gradle assembleDebug`
(butuh JDK 17 dan Gradle 8.9+).
