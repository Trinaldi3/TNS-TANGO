package com.example.tns_tango.feature.riwayat

import android.content.Context
import com.example.tns_tango.feature.panen.BuktiPanenData
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/** Penyimpanan riwayat panen berbasis JSON di internal storage; tidak memakai database. */
object RiwayatPanenStore {
    private const val FILE_NAME = "riwayat_panen.json"
    private const val PHOTO_DIR = "riwayat_panen_files"

    @Synchronized
    fun save(context: Context, data: BuktiPanenData): RiwayatItem {
        val id = "${System.currentTimeMillis()}_${(0..9999).random()}"
        val mediaDir = File(context.filesDir, PHOTO_DIR).apply { mkdirs() }

        val savedPhoto = data.fotoPath?.let { sourcePath ->
            val source = File(sourcePath)
            if (source.exists()) {
                File(mediaDir, "${id}_foto${source.extension.takeIf { it.isNotBlank() }?.let { ".$it" } ?: ".jpg"}")
                    .also { source.copyTo(it, overwrite = true) }.absolutePath
            } else null
        }

        var savedSignaturePath = ""
        if (data.tandaTanganPath.isNotBlank()) {
            val sourceSignature = File(data.tandaTanganPath)
            if (sourceSignature.exists()) {
                val savedSignature = File(mediaDir, "${id}_tanda_tangan.png")
                sourceSignature.copyTo(savedSignature, overwrite = true)
                savedSignaturePath = savedSignature.absolutePath
            }
        }

        val item = RiwayatItem(
            id = id,
            namaPemanen = data.namaPemanen,
            tanggal = data.tanggal,
            beratKg = data.beratKg,
            jenisLahan = data.jenisLahan,
            koefisienLahan = data.koefisienLahan,
            jumlahJanjangMentah = data.jumlahJanjangMentah,
            tarifPerKg = data.tarifPerKg,
            dendaPerJanjang = data.dendaPerJanjang,
            upahKotor = data.upahKotor,
            totalDenda = data.totalDenda,
            upahBersih = data.upahBersih,
            fotoPath = savedPhoto,
            tandaTanganPath = savedSignaturePath,
            status = data.status.ifBlank { RiwayatItem.STATUS_BELUM_DIBAYAR }
        )

        try {
            val all = getAll(context).toMutableList()
            all.add(item)
            writeAll(context, all)
        } catch (error: Exception) {
            savedPhoto?.let { File(it).delete() }
            if (savedSignaturePath.isNotBlank()) File(savedSignaturePath).delete()
            throw error
        }
        return item
    }

    /** Ubah status saja (tanpa mengubah bukti yang sudah ada). */
    @Synchronized
    fun updateStatus(context: Context, id: String, newStatus: String, catatan: String? = null): Boolean {
        val items = getAll(context).toMutableList()
        val index = items.indexOfFirst { it.id == id }
        if (index == -1) return false
        items[index] = items[index].copy(
            status = newStatus,
            tanggalStatus = nowText(),
            catatanPembayaran = catatan?.takeIf { it.isNotBlank() } ?: items[index].catatanPembayaran
        )
        writeAll(context, items)
        return true
    }

    /**
     * Simpan bukti pembayaran. Status ikut diubah ke [newStatus]
     * (default Sudah Dibayar) dalam satu penulisan agar data tidak setengah-setengah.
     */
    @Synchronized
    fun updatePayment(
        context: Context,
        id: String,
        proofPath: String,
        newStatus: String = RiwayatItem.STATUS_SUDAH_DIBAYAR,
        catatan: String? = null
    ): Boolean {
        val items = getAll(context).toMutableList()
        val index = items.indexOfFirst { it.id == id }
        if (index == -1) return false
        items[index] = items[index].copy(
            status = newStatus,
            buktiPembayaranPath = proofPath,
            tanggalStatus = nowText(),
            catatanPembayaran = catatan?.takeIf { it.isNotBlank() } ?: items[index].catatanPembayaran
        )
        writeAll(context, items)
        return true
    }

    /** Hapus bukti pembayaran dari catatan (file ikut dihapus) dan kembalikan status ke [newStatus]. */
    @Synchronized
    fun removePaymentProof(context: Context, id: String, newStatus: String = RiwayatItem.STATUS_BELUM_DIBAYAR): Boolean {
        val items = getAll(context).toMutableList()
        val index = items.indexOfFirst { it.id == id }
        if (index == -1) return false
        items[index].buktiPembayaranPath?.let { runCatching { File(it).delete() } }
        items[index] = items[index].copy(
            status = newStatus,
            buktiPembayaranPath = null,
            tanggalStatus = nowText()
        )
        writeAll(context, items)
        return true
    }

    private fun nowText(): String =
        java.text.SimpleDateFormat("dd MMMM yyyy, HH:mm", java.util.Locale("id", "ID")).format(java.util.Date())

    @Synchronized
    fun getAll(context: Context): List<RiwayatItem> {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists() || file.length() <= 2L) {
            seedInitialDummyData(context)
        }
        if (!file.exists()) return emptyList()
        val json = JSONArray(file.readText(Charsets.UTF_8))
        val items = buildList {
            for (index in 0 until json.length()) {
                val obj = json.optJSONObject(index) ?: continue
                add(obj.toRiwayatItem())
            }
        }
        // Tambahkan data contoh ke instalasi lama tanpa menghapus transaksi pengguna.
        if (items.none { it.id == "1002" }) {
            val extraDemo = listOf(
                demoItem("1002", "Andi Saputra", "17 November 2026, 11:15", "410", "Datar", "1.0", 0, "1.435.000", "0", "1.435.000", RiwayatItem.STATUS_SUDAH_DIBAYAR),
                demoItem("1003", "Rahmat Hidayat", "16 November 2026, 09:45", "380", "Gambut", "1.1", 1, "1.463.000", "5.000", "1.458.000", RiwayatItem.STATUS_SUDAH_DIBAYAR),
                demoItem("1004", "Petani", "19 November 2026, 08:20", "610", "Rawa", "1.3", 3, "2.775.500", "15.000", "2.760.500", RiwayatItem.STATUS_BELUM_DIBAYAR),
                demoItem("1005", "Budi Santoso", "19 November 2026, 10:00", "465", "Datar", "1.0", 1, "1.627.500", "5.000", "1.622.500", RiwayatItem.STATUS_BELUM_DIBAYAR),
                demoItem("1006", "Andi Saputra", "19 November 2026, 13:40", "340", "Miring", "1.2", 0, "1.428.000", "0", "1.428.000", RiwayatItem.STATUS_BELUM_DIBAYAR),
                demoItem("1007", "Petani", "18 November 2026, 15:10", "295", "Datar", "1.0", 0, "1.032.500", "0", "1.032.500", RiwayatItem.STATUS_BELUM_DIBAYAR),
                demoItem("1008", "Budi Santoso", "18 November 2026, 13:25", "475", "Gambut", "1.1", 1, "1.828.750", "5.000", "1.823.750", RiwayatItem.STATUS_SUDAH_DIBAYAR),
                demoItem("1009", "Petani", "17 November 2026, 16:05", "390", "Miring", "1.2", 2, "1.638.000", "10.000", "1.628.000", RiwayatItem.STATUS_SUDAH_DIBAYAR)
            )
            val merged = items + extraDemo.filterNot { demo -> items.any { it.id == demo.id } }
            writeAll(context, merged)
            return merged.sortedByDescending { it.id }
        }
        return items.sortedByDescending { it.id }
    }

    fun getById(context: Context, id: String): RiwayatItem? =
        getAll(context).firstOrNull { it.id == id }

    private fun seedInitialDummyData(context: Context) {
        val demo = listOf(
            demoItem("1001", "Budi Santoso", "18 November 2026, 14:30", "520", "Miring", "1.2", 2, "2.184.000", "10.000", "2.174.000", RiwayatItem.STATUS_SUDAH_DIBAYAR),
            demoItem("1002", "Andi Saputra", "17 November 2026, 11:15", "410", "Datar", "1.0", 0, "1.435.000", "0", "1.435.000", RiwayatItem.STATUS_SUDAH_DIBAYAR),
            demoItem("1003", "Rahmat Hidayat", "16 November 2026, 09:45", "380", "Gambut", "1.1", 1, "1.463.000", "5.000", "1.458.000", RiwayatItem.STATUS_SUDAH_DIBAYAR),
            demoItem("1004", "Petani", "19 November 2026, 08:20", "610", "Rawa", "1.3", 3, "2.775.500", "15.000", "2.760.500", RiwayatItem.STATUS_BELUM_DIBAYAR),
            demoItem("1005", "Budi Santoso", "19 November 2026, 10:00", "465", "Datar", "1.0", 1, "1.627.500", "5.000", "1.622.500", RiwayatItem.STATUS_BELUM_DIBAYAR),
            demoItem("1006", "Andi Saputra", "19 November 2026, 13:40", "340", "Miring", "1.2", 0, "1.428.000", "0", "1.428.000", RiwayatItem.STATUS_BELUM_DIBAYAR),
            demoItem("1007", "Petani", "18 November 2026, 15:10", "295", "Datar", "1.0", 0, "1.032.500", "0", "1.032.500", RiwayatItem.STATUS_BELUM_DIBAYAR),
            demoItem("1008", "Budi Santoso", "18 November 2026, 13:25", "475", "Gambut", "1.1", 1, "1.828.750", "5.000", "1.823.750", RiwayatItem.STATUS_SUDAH_DIBAYAR),
            demoItem("1009", "Petani", "17 November 2026, 16:05", "390", "Miring", "1.2", 2, "1.638.000", "10.000", "1.628.000", RiwayatItem.STATUS_SUDAH_DIBAYAR)
        )
        writeAll(context, demo)
    }

    private fun demoItem(
        id: String, name: String, date: String, weight: String, land: String,
        coefficient: String, rawBunches: Int, gross: String, fine: String,
        net: String, status: String
    ) = RiwayatItem(
        id = id, namaPemanen = name, tanggal = date, beratKg = "$weight.00",
        jenisLahan = land, koefisienLahan = coefficient,
        jumlahJanjangMentah = rawBunches, tarifPerKg = "Rp 3.500",
        dendaPerJanjang = "Rp 5.000", upahKotor = "Rp $gross",
        totalDenda = "Rp $fine", upahBersih = "Rp $net",
        fotoPath = null, tandaTanganPath = "", status = status
    )

    private fun writeAll(context: Context, items: List<RiwayatItem>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(JSONObject().apply {
                put("id", item.id)
                put("namaPemanen", item.namaPemanen)
                put("tanggal", item.tanggal)
                put("beratKg", item.beratKg)
                put("jenisLahan", item.jenisLahan)
                put("koefisienLahan", item.koefisienLahan)
                put("jumlahJanjangMentah", item.jumlahJanjangMentah)
                put("tarifPerKg", item.tarifPerKg)
                put("dendaPerJanjang", item.dendaPerJanjang)
                put("upahKotor", item.upahKotor)
                put("totalDenda", item.totalDenda)
                put("upahBersih", item.upahBersih)
                put("fotoPath", item.fotoPath)
                put("tandaTanganPath", item.tandaTanganPath)
                put("status", item.status)
                put("buktiPembayaranPath", item.buktiPembayaranPath)
                put("tanggalStatus", item.tanggalStatus)
                put("catatanPembayaran", item.catatanPembayaran)
            })
        }
        val target = File(context.filesDir, FILE_NAME)
        val temporary = File(context.filesDir, "$FILE_NAME.tmp")
        FileOutputStream(temporary).use { it.write(array.toString().toByteArray(Charsets.UTF_8)) }
        if (target.exists() && !target.delete()) throw IllegalStateException("Tidak dapat memperbarui file riwayat")
        if (!temporary.renameTo(target)) {
            temporary.copyTo(target, overwrite = true)
            temporary.delete()
        }
    }

    private fun JSONObject.toRiwayatItem() = RiwayatItem(
        id = optString("id"),
        namaPemanen = optString("namaPemanen"),
        tanggal = optString("tanggal"),
        beratKg = optString("beratKg"),
        jenisLahan = optString("jenisLahan"),
        koefisienLahan = optString("koefisienLahan"),
        jumlahJanjangMentah = optInt("jumlahJanjangMentah"),
        tarifPerKg = optString("tarifPerKg"),
        dendaPerJanjang = optString("dendaPerJanjang"),
        upahKotor = optString("upahKotor"),
        totalDenda = optString("totalDenda"),
        upahBersih = optString("upahBersih"),
        fotoPath = if (isNull("fotoPath")) null else optString("fotoPath").takeIf { it.isNotBlank() },
        tandaTanganPath = optString("tandaTanganPath"),
        status = optString("status", RiwayatItem.STATUS_BELUM_DIBAYAR).ifBlank { RiwayatItem.STATUS_BELUM_DIBAYAR },
        buktiPembayaranPath = optString("buktiPembayaranPath").takeIf { it.isNotBlank() && it != "null" },
        tanggalStatus = optString("tanggalStatus").takeIf { it.isNotBlank() && it != "null" },
        catatanPembayaran = optString("catatanPembayaran").takeIf { it.isNotBlank() && it != "null" }
    )
}
