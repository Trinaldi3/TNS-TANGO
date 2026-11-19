package com.example.tns_tango.feature.dashboard

import com.example.tns_tango.feature.riwayat.RiwayatItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Menyusun data grafik "Tren berat panen" dari riwayat.
 * - Diurutkan dari yang paling lama ke yang paling baru (batang hijau muda = terbaru).
 * - Label dua baris: "19 Nov" lalu jam "13:40", supaya tidak menumpuk dan tetap unik.
 */
object HarvestChartData {
    private val idLocale = Locale("id", "ID")
    private val parser = SimpleDateFormat("dd MMMM yyyy, HH:mm", idLocale)
    private val shortDate = SimpleDateFormat("dd MMM", idLocale)
    private val timeOnly = SimpleDateFormat("HH:mm", idLocale)

    fun parseDate(text: String): Date? = runCatching { parser.parse(text) }.getOrNull()

    /** Urutkan kronologis. Item yang tanggalnya tidak terbaca dianggap paling lama. */
    fun sortChronological(items: List<RiwayatItem>): List<RiwayatItem> =
        items.sortedBy { parseDate(it.tanggal)?.time ?: 0L }

    fun entries(items: List<RiwayatItem>, limit: Int = 6): List<SipekaBarChartView.Entry> =
        sortChronological(items).takeLast(limit).mapIndexed { index, item ->
            val date = parseDate(item.tanggal)
            val label = if (date != null) "${shortDate.format(date)}\n${timeOnly.format(date)}" else "P${index + 1}"
            SipekaBarChartView.Entry(label, item.beratKg.replace(",", ".").toFloatOrNull() ?: 0f)
        }
}
