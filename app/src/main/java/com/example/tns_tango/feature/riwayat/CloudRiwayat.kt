package com.example.tns_tango.feature.riwayat

import android.content.Context
import com.example.tns_tango.core.util.formatRupiah
import com.example.tns_tango.data.remote.SipekaSupabaseClient.PanenRow
import com.example.tns_tango.data.remote.SipekaSupabaseClient.PaymentRow
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Jembatan data Supabase -> RiwayatItem. Cache menyimpan baris panen + pembayaran
 * supaya DetailPanenActivity dapat memakai id (uuid) yang sama dengan daftar Riwayat.
 */
object CloudRiwayat {
    data class Entry(val panen: PanenRow, val payment: PaymentRow?, val item: RiwayatItem)

    private val cache = LinkedHashMap<String, Entry>()

    @Synchronized fun entry(id: String): Entry? = cache[id]
    @Synchronized fun item(id: String): RiwayatItem? = cache[id]?.item

    @Synchronized
    fun build(context: Context, panen: List<PanenRow>, payments: List<PaymentRow>): List<RiwayatItem> {
        cache.clear()
        val byPanen = payments.associateBy { it.panenId }
        panen.forEach { row ->
            val pay = byPanen[row.id]
            cache[row.id] = Entry(row, pay, toItem(context, row, pay))
        }
        return cache.values.map { it.item }
    }

    private fun money(value: String): String = formatRupiah(value.toBigDecimalOrNull()?.toLong() ?: 0L)

    private fun toItem(context: Context, row: PanenRow, pay: PaymentRow?): RiwayatItem {
        // Foto & tanda tangan hanya ada di perangkat pembuat; cocokkan lewat local_id.
        val local = row.localId.takeIf { it.isNotBlank() }?.let { RiwayatPanenStore.getById(context, it) }
        val tanggal = local?.tanggal ?: runCatching {
            LocalDate.parse(row.tanggal).format(DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale("id", "ID")))
        }.getOrDefault(row.tanggal)
        val proof = File(context.filesDir, "bukti_pembayaran/${row.id}.jpg").takeIf { it.exists() }?.absolutePath
        val note = pay?.let {
            buildString {
                append("${money(it.jumlah)} • ${it.metode.ifBlank { "Tunai" }}")
                if (it.catatan.isNotBlank()) append("\n${it.catatan}")
            }
        }
        return RiwayatItem(
            id = row.id,
            namaPemanen = row.namaPemanen,
            tanggal = tanggal,
            beratKg = row.beratKg.toBigDecimalOrNull()?.setScale(2)?.toPlainString() ?: row.beratKg,
            jenisLahan = row.jenisLahan,
            koefisienLahan = row.koefisien.toBigDecimalOrNull()?.stripTrailingZeros()?.toPlainString() ?: row.koefisien,
            jumlahJanjangMentah = row.janjangMentah,
            tarifPerKg = money(row.tarifPerKg),
            dendaPerJanjang = money(row.dendaPerJanjang),
            upahKotor = money(row.upahKotor),
            totalDenda = money(row.totalDenda),
            upahBersih = money(row.upahBersih),
            fotoPath = local?.fotoPath,
            tandaTanganPath = local?.tandaTanganPath.orEmpty(),
            status = pay?.status ?: row.status,
            buktiPembayaranPath = proof,
            tanggalStatus = pay?.updatedAt?.takeIf { it.isNotBlank() }?.take(16)?.replace('T', ' '),
            catatanPembayaran = note
        )
    }
}
