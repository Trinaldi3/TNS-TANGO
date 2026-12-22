# SIPEKA Mobile (Smart Payroll Ecosystem)

Aplikasi Android untuk mencatat hasil panen sawit dan menghitung upah secara transparan, dengan dua role: **Petani** dan **Owner** (pengelola).

## Fitur
| Fitur | Petani | Owner |
|---|---|---|
| Input panen, foto, tanda tangan | Ya | - |
| Riwayat dan detail panen | Milik sendiri | Semua |
| QR bukti panen | Menampilkan | Memindai |
| Pembayaran | Melihat status | Membuat, mengubah, menghapus |
| Pengumuman | Membaca | Membuat, menghapus |
| Pengajuan potongan pupuk | Mengajukan | Menyetujui / menolak |
| Tarif, denda, koefisien lahan | - | Mengatur |

Fitur umum: splash, onboarding, login dan registrasi (Supabase Auth), edit profil, ubah kata sandi, pengaturan, bantuan, tentang, profil developer, website (WebView), dan bukti panen PDF.

## Navigasi
Beranda, Riwayat, Pengumuman, Profil.

## Perhitungan upah
- Upah kotor = berat (kg) x tarif per kg x koefisien lahan
- Total denda = janjang mentah x denda per janjang
- Upah bersih = upah kotor - total denda (minimal 0)

Nilai bawaan: tarif Rp3.500/kg, denda Rp5.000/janjang. Koefisien: Datar 1,0; Miring 1,2; Gambut 1,1; Rawa 1,3.

## Teknologi
Kotlin, XML Layout, ViewBinding, Material Components, CameraX, ZXing, ML Kit, PdfDocument, dan Supabase (Auth + REST API).

## Data
Akun, panen, pembayaran, pengumuman, dan pengajuan terhubung ke Supabase. Sesi, pengaturan, tarif, serta sebagian data panen disimpan di perangkat. Pengaturan tarif hanya berlaku di perangkat tempat diubah.

## Struktur kode (`app/src/main/java/com/example/tns_tango`)
- `core/` : sesi, konfigurasi, komponen UI, utilitas
- `data/` : repository dan klien Supabase
- `feature/` : satu folder per fitur
