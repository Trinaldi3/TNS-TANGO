package com.example.tns_tango.feature.riwayat

import com.example.tns_tango.feature.panen.BuktiPanenData

/** Satu catatan panen yang disimpan secara lokal di perangkat. */
data class RiwayatItem(
    val id: String,
    val namaPemanen: String,
    val tanggal: String,
    val beratKg: String,
    val jenisLahan: String,
    val koefisienLahan: String,
    val jumlahJanjangMentah: Int,
    val tarifPerKg: String,
    val dendaPerJanjang: String,
    val upahKotor: String,
    val totalDenda: String,
    val upahBersih: String,
    val fotoPath: String?,
    val tandaTanganPath: String,
    val status: String = STATUS_BELUM_DIBAYAR,
    val buktiPembayaranPath: String? = null,
    /** Waktu terakhir status pembayaran diubah (teks), null jika belum pernah diubah. */
    val tanggalStatus: String? = null,
    /** Catatan singkat dari Owner (mis. alasan ditolak / nomor referensi transfer). */
    val catatanPembayaran: String? = null
) {
    fun toBuktiPanenData() = BuktiPanenData(
        namaPemanen = namaPemanen,
        tanggal = tanggal,
        beratKg = beratKg,
        jenisLahan = jenisLahan,
        koefisienLahan = koefisienLahan,
        jumlahJanjangMentah = jumlahJanjangMentah,
        tarifPerKg = tarifPerKg,
        dendaPerJanjang = dendaPerJanjang,
        upahKotor = upahKotor,
        totalDenda = totalDenda,
        upahBersih = upahBersih,
        fotoPath = fotoPath,
        tandaTanganPath = tandaTanganPath,
        status = status
    )

    companion object {
        const val STATUS_BELUM_DIBAYAR = "Belum Dibayar"
        const val STATUS_PENDING = "Pending"
        const val STATUS_SUDAH_DIBAYAR = "Sudah Dibayar"
        const val STATUS_DITOLAK = "Ditolak"

        /** Urutan pilihan status yang dapat dipilih Owner. */
        val ALL_STATUS = listOf(
            STATUS_BELUM_DIBAYAR,
            STATUS_PENDING,
            STATUS_SUDAH_DIBAYAR,
            STATUS_DITOLAK
        )
    }
}
