package com.example.tns_tango.feature.panen

/**
 * Hasil hitung upah satu kali panen (semua dalam rupiah).
 */
data class HasilUpah(val upahKotor: Long, val denda: Long, val upahBersih: Long)

/**
 * Logika hitung upah otomatis (F03).
 */
object UpahCalculator {

    const val TARIF_PER_KG = 3_500L
    const val DENDA_PER_JANJANG = 5_000L

    /**
     * Hitung upah kotor, denda, dan upah bersih.
     * [koefisien] diisi untuk memakai koefisien hasil pengaturan Owner;
     * jika null dipakai koefisien bawaan lahan.
     */
    fun hitung(
        beratKg: Double,
        lahan: JenisLahan,
        janjangMentah: Int,
        tarifPerKg: Long = TARIF_PER_KG,
        dendaPerJanjang: Long = DENDA_PER_JANJANG,
        koefisien: Double? = null
    ): HasilUpah {
        val berat = beratKg.coerceAtLeast(0.0)
        val upahKotor = Math.round(berat * tarifPerKg * (koefisien ?: lahan.koefisien))
        val denda = janjangMentah.coerceAtLeast(0) * dendaPerJanjang
        val upahBersih = (upahKotor - denda).coerceAtLeast(0L)
        return HasilUpah(upahKotor, denda, upahBersih)
    }
}
