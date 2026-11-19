package com.example.tns_tango.core.config

import android.content.Context
import com.example.tns_tango.feature.panen.JenisLahan
import com.example.tns_tango.feature.panen.UpahCalculator

/**
 * Pengaturan tarif, denda, dan koefisien lahan (rincian premi).
 * Disimpan di SharedPreferences "sipeka_owner_demo" (kunci "tariff" & "fine" tetap sama
 * seperti sebelumnya, jadi data lama tetap terbaca).
 * Hanya Owner yang boleh memanggil save()/resetDefault(); Petani hanya membaca.
 */
object PremiConfig {
    private const val PREF = "sipeka_owner_demo"
    private const val KEY_TARIFF = "tariff"
    private const val KEY_FINE = "fine"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun tarif(context: Context): Long =
        prefs(context).getLong(KEY_TARIFF, UpahCalculator.TARIF_PER_KG)

    fun denda(context: Context): Long =
        prefs(context).getLong(KEY_FINE, UpahCalculator.DENDA_PER_JANJANG)

    fun koefisien(context: Context, lahan: JenisLahan): Double =
        prefs(context).getFloat("coef_${lahan.name}", lahan.koefisien.toFloat()).toDouble()

    fun save(context: Context, tarif: Long, denda: Long, koefisien: Map<JenisLahan, Double>) {
        val editor = prefs(context).edit()
            .putLong(KEY_TARIFF, tarif)
            .putLong(KEY_FINE, denda)
        koefisien.forEach { (lahan, value) -> editor.putFloat("coef_${lahan.name}", value.toFloat()) }
        editor.apply()
    }

    fun resetDefault(context: Context) {
        val editor = prefs(context).edit()
            .putLong(KEY_TARIFF, UpahCalculator.TARIF_PER_KG)
            .putLong(KEY_FINE, UpahCalculator.DENDA_PER_JANJANG)
        JenisLahan.values().forEach { editor.remove("coef_${it.name}") }
        editor.apply()
    }

    /** Teks premi, mis. "+20% premi" atau "Standar". */
    fun premiLabel(koefisien: Double): String {
        val persen = Math.round((koefisien - 1.0) * 100).toInt()
        return when {
            persen == 0 -> "Standar"
            persen > 0 -> "+$persen% premi"
            else -> "$persen% potongan"
        }
    }
}
