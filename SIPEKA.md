# SIPEKA Mobile — Smart Payroll Ecosystem

## 1. Tentang aplikasi

SIPEKA Mobile adalah aplikasi Android pendamping sistem SIPEKA untuk membantu pencatatan hasil panen sawit dan perhitungan upah secara transparan. Aplikasi dirancang untuk digunakan di lingkungan kebun, dengan tampilan yang mudah dipahami dan alur kerja yang ringkas.

## 2. Tujuan

- Memudahkan pencatatan data panen.
- Menghitung upah berdasarkan berat panen, kondisi lahan, dan jumlah janjang mentah.
- Menyediakan riwayat panen yang dapat dibuka kembali.
- Menampilkan bukti data panen, dokumentasi foto, dan tanda tangan.
- Memisahkan akses Petani dan Owner/Pengelola sesuai peran.

## 3. Teknologi

- Android Native
- Kotlin
- XML Layout
- ViewBinding
- Material Components
- SharedPreferences untuk sesi, registrasi demo, dan konfigurasi tarif
- Penyimpanan lokal JSON untuk riwayat panen
- RecyclerView + ListAdapter + DiffUtil untuk daftar riwayat
- SimpleAdapter untuk action grid pada Home
- Android PdfDocument untuk membuat bukti panen PDF
- CameraX untuk dokumentasi foto panen (fitur kamera tersedia di project)
- WebView untuk halaman Website

## 4. Alur aplikasi

1. Splash Screen.
2. Onboarding saat pertama kali aplikasi dibuka.
3. Login.
4. Menu utama dengan Bottom Navigation.
5. Pengguna memilih Beranda, Riwayat, Website, Tentang, atau Profil.
6. Petani mengisi input panen, melihat perhitungan, dan menyimpan catatan.
7. Owner/Pengelola dapat mengakses panel pengelola untuk fungsi administrasi yang tersedia.

## 5. Fitur utama

### Login dan registrasi
- Validasi input Login.
- Login demo role Owner dan Petani.
- Registrasi pengguna disimpan lokal.
- Form registrasi memvalidasi email Gmail dan data pengguna.
- Halaman konfirmasi registrasi dan kembali ke Login.
- Sesi dan role disimpan melalui SessionManager.


### Onboarding dan Splash
- Splash screen sebelum masuk ke halaman selanjutnya.
- Onboarding pengenalan aplikasi pada pembukaan pertama.
- Status onboarding disimpan agar tidak ditampilkan berulang setelah selesai.
- Alur berikutnya menyesuaikan status login.


### Beranda / Dashboard
- Greeting menyesuaikan pengguna/role.
- Ringkasan KPI panen dan pendapatan.
- Grid aksi cepat menggunakan SimpleAdapter.
- Tombol Input Panen untuk Petani.
- Aksi menuju Riwayat, Panduan Panen, status sinkronisasi, dan Panel Pengelola sesuai role.
- Grafik/tren panen.
- Ringkasan dan rincian premi.

### Input panen dan kalkulasi upah
- Memilih nama pemanen.
- Memasukkan berat panen.
- Memilih kondisi lahan.
- Memasukkan jumlah janjang mentah.
- Perhitungan upah diperbarui saat input berubah.
- Dokumentasi foto panen.
- Tanda tangan digital pada layar.
- Validasi form sebelum data disimpan.

### Rumus kalkulasi

**Upah Kotor = Berat Panen × Tarif per kg × Koefisien Lahan**

**Total Denda = Jumlah Janjang Mentah × Denda per Janjang**

**Upah Bersih = Upah Kotor − Total Denda**

Koefisien lahan default pada implementasi:

| Kondisi lahan | Koefisien |
|---|---:|
| Datar | 1,0× |
| Miring | 1,2× |
| Gambut | 1,1× |
| Rawa | 1,3× |

Owner/Pengelola memiliki dialog pengaturan tarif dasar, denda, dan koefisien lahan. Nilai konfigurasi disimpan lokal.

### Riwayat panen
- Menampilkan catatan panen dalam RecyclerView.
- ListAdapter dengan DiffUtil untuk pembaruan item.
- Daftar dapat disaring berdasarkan role dan nama pengguna.
- Membuka halaman detail panen.
- Menampilkan foto dokumentasi dan tanda tangan yang tersimpan.
- Status pembayaran.
- Pengelolaan bukti pembayaran oleh Owner/Pengelola.
- Membuat/menyimpan bukti panen PDF.

### Panel Owner/Pengelola
- Pengelolaan daftar pekerja/pemanen.
- Ringkasan/grafik bulanan yang tersedia.
- Pengaturan tarif, denda, dan koefisien lahan.
- Validasi/pembaruan status pembayaran serta dokumentasi bukti pembayaran sesuai alur yang tersedia.

### Menu lainnya
- Website melalui WebView.
- Tentang SIPEKA.
- Profil dan sesi pengguna.
- Navigasi Bottom Navigation.

## 6. Penyimpanan dan batasan implementasi

Project ini menggunakan penyimpanan lokal pada implementasi saat ini. Sesi, data registrasi demo, dan konfigurasi disimpan dengan SharedPreferences; riwayat panen dikelola sebagai data lokal JSON; foto, tanda tangan, dan bukti pembayaran disimpan pada penyimpanan internal aplikasi.


Grand Design menggambarkan API Laravel, MySQL, WorkManager, dan proses sinkronisasi offline. Koneksi backend dan sinkronisasi server belum diverifikasi sebagai implementasi aktif pada source yang diaudit. Dialog status sinkronisasi yang tersedia tidak boleh dipresentasikan sebagai sinkronisasi server nyata tanpa pengujian integrasi.

## 7. Perbandingan dengan Grand Design

Grand Design SIPEKA Mobile menekankan:
- Palet hijau, lime, kuning, netral, merah, dan biru sekunder.
- Logo tunas dan koin Rupiah.
- Font Plus Jakarta Sans untuk judul dan Inter untuk teks.
- Alur utama Petani yang singkat, mulai dari login, beranda, transaksi, rincian, hingga tanda tangan.
- Beranda dengan informasi upah, ringkasan, dan akses fitur.
- Fitur offline-first, dokumentasi, transparansi perhitungan, dan role Petani/Owner.

Implementasi aplikasi mempertahankan arah visual dan palet warna SIPEKA, namun beberapa layout dan ukuran komponen dapat disesuaikan agar lebih nyaman di berbagai ukuran layar, mudah disentuh, dan lebih jelas secara hierarki. Penyesuaian responsif/interaktif merupakan penyempurnaan implementasi, bukan perubahan identitas visual.

## 8. Checklist tugas Pertemuan 11

| Persyaratan | Implementasi / bukti | Status audit source |
|---|---|---|
| SimpleAdapter atau CustomAdapter | `DashboardFragment.kt` — SimpleAdapter pada action grid Home | Terpenuhi |
| RecyclerView | `RiwayatFragment.kt`, `RiwayatAdapter.kt` | Terpenuhi |
| Home dengan Background Drawable dan Grid | `bg_home_header.xml`, GridLayout KPI, GridView action | Terpenuhi |
| On Board Screen | `OnboardingActivity.kt`, `activity_onboarding.xml` | Terpenuhi |
| Bandingkan Grand Design sebelumnya | PDF Grand Design dan tampilan aplikasi final perlu ditampilkan dalam video | Perlu bukti video |
| Tampilkan Git | Repository, branch, dan commit history | Ada; tampilkan saat rekaman |
| Video preview aplikasi minimal 5 menit | Rekam demo fitur aplikasi | Belum dilakukan / belum terverifikasi |
| Upload ke YouTube | Upload video dan siapkan link | Belum dilakukan / belum terverifikasi |

## 9. Build dan pengujian

Build Android belum berhasil diverifikasi dalam audit ini karena Gradle Wrapper perlu mengunduh Gradle 9.5.0 dari internet, sementara koneksi ke `services.gradle.org` tidak tersedia. Jalankan build pada komputer pengembang yang memiliki koneksi internet dan Android SDK:

```bash
./gradlew assembleDebug
```

Di Windows Command Prompt:

```bat
gradlew.bat assembleDebug
```

Setelah build berhasil, lakukan pengujian manual: onboarding pertama kali, login Petani, login Owner, input panen, validasi, tanda tangan, foto, penyimpanan riwayat, detail, PDF, status pembayaran, dan navigasi setiap tab.


## 10. Catatan keamanan demo

Login dan registrasi pada project ini merupakan implementasi demo lokal, bukan sistem autentikasi produksi. Jangan gunakan password atau data pribadi sungguhan. Untuk produksi, autentikasi dan data pembayaran perlu dipindahkan ke backend dengan pengamanan yang sesuai.
