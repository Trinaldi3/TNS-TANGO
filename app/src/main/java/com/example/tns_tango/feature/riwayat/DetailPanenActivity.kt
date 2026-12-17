package com.example.tns_tango.feature.riwayat

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.tns_tango.R
import com.example.tns_tango.core.session.SessionManager
import com.example.tns_tango.core.ui.enableSipekaEdgeToEdge
import com.example.tns_tango.core.ui.setupSipekaToolbar
import com.example.tns_tango.databinding.ActivityDetailPanenBinding
import com.example.tns_tango.core.config.PremiConfig
import com.example.tns_tango.data.remote.SipekaSupabaseClient
import com.example.tns_tango.feature.panen.BuktiPanenPdf
import com.example.tns_tango.feature.panen.JenisLahan
import com.example.tns_tango.feature.panen.UpahCalculator
import com.example.tns_tango.feature.qr.QrPanen
import java.util.concurrent.Executors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * Detail satu catatan panen.
 * PETANI (CRUD 1): edit / hapus data panen miliknya selama belum dibayar.
 * OWNER  (CRUD 2): buat / edit / hapus pembayaran dari panen ini (tabel pembayaran Supabase).
 */
class DetailPanenActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDetailPanenBinding
    private var selectedItem: RiwayatItem? = null
    private var isOwner = false
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var session: SessionManager

    private val pdfLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val item = selectedItem ?: return@registerForActivityResult
        if (uri == null) return@registerForActivityResult
        try {
            val output = contentResolver.openOutputStream(uri)
                ?: throw IOException("Tidak dapat membuka file tujuan")
            output.use { BuktiPanenPdf.write(it, item.toBuktiPanenData()) }
            Toast.makeText(this, R.string.riwayat_pdf_success, Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(this, R.string.riwayat_pdf_failed, Toast.LENGTH_LONG).show()
        }
    }

    private val proofPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) confirmSendProof(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableSipekaEdgeToEdge()
        binding = ActivityDetailPanenBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupSipekaToolbar(getString(R.string.riwayat_detail_title))
        session = SessionManager(this)
        isOwner = session.isOwner()

        val id = intent.getStringExtra(EXTRA_RIWAYAT_ID)
        val item = id?.let { CloudRiwayat.item(it) ?: RiwayatPanenStore.getById(this, it) }
        if (item == null) {
            Toast.makeText(this, R.string.riwayat_detail_missing, Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        selectedItem = item
        showDetail(item)
        if (intent.getBooleanExtra(EXTRA_SHOW_SAVED_NOTICE, false)) {
            Toast.makeText(this, "Pratinjau bukti panen siap dilihat. Data tersimpan di perangkat.", Toast.LENGTH_LONG).show()
        }
        binding.btnUnduhPdf.setOnClickListener {
            val current = selectedItem ?: return@setOnClickListener
            pdfLauncher.launch("Bukti_Panen_${current.id}.pdf")
        }
        // QR hanya untuk Petani; Owner yang memindai.
        binding.btnTampilQr.visibility = if (isOwner) View.GONE else View.VISIBLE
        binding.btnTampilQr.setOnClickListener { showQrDialog() }
        binding.btnKirimBukti.setOnClickListener { proofPicker.launch("image/*") }
        binding.btnUbahStatus.setOnClickListener { showPaymentDialog() }
        binding.btnHapusBukti.setOnClickListener { confirmDeletePayment() }
        binding.btnEditPanen.setOnClickListener { showEditPanenDialog() }
        binding.btnHapusPanen.setOnClickListener { confirmDeletePanen() }
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }

    private fun showQrDialog() {
        val id = selectedItem?.id ?: return
        val gambar = ImageView(this).apply {
            setImageBitmap(QrPanen.buatBitmap(QrPanen.isi(id)))
            adjustViewBounds = true
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.qr_judul)
            .setMessage(R.string.qr_pesan)
            .setView(gambar)
            .setPositiveButton(R.string.qr_tutup, null)
            .setNeutralButton(R.string.qr_unduh) { _, _ ->
                val pesan = if (QrPanen.simpanKeGaleri(this, id)) R.string.qr_tersimpan
                else R.string.qr_gagal_simpan
                Toast.makeText(this, pesan, Toast.LENGTH_LONG).show()
            }
            .show()
    }

    private fun isCloud(): Boolean = selectedItem?.id?.let { CloudRiwayat.entry(it) } != null

    /** Jalankan aksi Supabase di background, lalu muat ulang data dari cloud. */
    private fun cloudAction(message: String, finishAfter: Boolean = false, action: () -> Unit) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        executor.execute {
            val result = runCatching(action)
            val refreshed = if (result.isSuccess && !finishAfter) runCatching { refreshCache() } else null
            runOnUiThread {
                result.onSuccess {
                    Toast.makeText(this, "Berhasil disimpan di Supabase", Toast.LENGTH_SHORT).show()
                    if (finishAfter) finish() else { refreshed?.exceptionOrNull(); reload() }
                }.onFailure { Toast.makeText(this, "Gagal: ${it.message}", Toast.LENGTH_LONG).show() }
            }
        }
    }

    private fun refreshCache() {
        val token = session.getAccessToken()
        CloudRiwayat.build(
            applicationContext,
            SipekaSupabaseClient.listPanen(token),
            SipekaSupabaseClient.listPayments(token)
        )
    }

    /** Muat ulang item dari penyimpanan lalu tampilkan lagi. */
    private fun reload() {
        val id = selectedItem?.id ?: return
        (CloudRiwayat.item(id) ?: RiwayatPanenStore.getById(this, id))?.let {
            selectedItem = it
            showDetail(it)
        }
    }

    private fun showDetail(item: RiwayatItem) {
        binding.tvStatus.applyPaymentStatus(item.status)
        binding.tvNamaPemanen.text = item.namaPemanen
        binding.tvTanggal.text = item.tanggal
        binding.tvBerat.text = "${item.beratKg} kg"
        binding.tvJenisLahan.text = "${item.jenisLahan} (koefisien ${item.koefisienLahan})"
        binding.tvJanjang.text = "${item.jumlahJanjangMentah} janjang"
        binding.tvTarif.text = "${item.tarifPerKg} / kg"
        binding.tvUpahKotor.text = item.upahKotor
        binding.tvDenda.text = "${item.totalDenda} (${item.dendaPerJanjang} / janjang)"
        binding.tvUpahBersih.text = getString(R.string.riwayat_upah_bersih_format, item.upahBersih)

        showPayment(item)

        if (!item.fotoPath.isNullOrBlank()) {
            binding.ivFotoPanen.setImageURI(Uri.fromFile(File(item.fotoPath)))
            binding.ivFotoPanen.visibility = View.VISIBLE
            binding.tvFotoKosong.visibility = View.GONE
        } else {
            binding.ivFotoPanen.visibility = View.GONE
            binding.tvFotoKosong.visibility = View.VISIBLE
        }

        val signatureFile = File(item.tandaTanganPath)
        if (signatureFile.exists()) {
            binding.ivTandaTangan.setImageURI(Uri.fromFile(signatureFile))
        }
    }

    // ------------------------------------------------------------------ pembayaran

    private fun showPayment(item: RiwayatItem) {
        binding.tvPayStatus.applyPaymentStatus(item.status)

        binding.tvPayMeta.apply {
            val meta = item.tanggalStatus
            visibility = if (meta.isNullOrBlank()) View.GONE else View.VISIBLE
            text = "Diperbarui: $meta"
        }
        binding.tvPayNote.apply {
            val note = item.catatanPembayaran
            visibility = if (note.isNullOrBlank()) View.GONE else View.VISIBLE
            text = "Catatan: $note"
        }

        val proofFile = item.buktiPembayaranPath?.let { File(it) }?.takeIf { it.exists() }
        if (proofFile != null) {
            binding.ivBukti.setImageBitmap(decodeSampled(proofFile.absolutePath, 900))
            binding.ivBukti.visibility = View.VISIBLE
            binding.tvBuktiKosong.visibility = View.GONE
            binding.btnLihatBukti.visibility = View.VISIBLE
            binding.btnLihatBukti.setOnClickListener { previewProof(proofFile) }
            binding.ivBukti.setOnClickListener { previewProof(proofFile) }
        } else {
            binding.ivBukti.visibility = View.GONE
            binding.btnLihatBukti.visibility = View.GONE
            binding.tvBuktiKosong.visibility = View.VISIBLE
            binding.tvBuktiKosong.text =
                if (item.status == RiwayatItem.STATUS_SUDAH_DIBAYAR) "Sudah dibayar (tanpa lampiran bukti)."
                else "Belum ada bukti pembayaran."
        }

        val entry = CloudRiwayat.entry(item.id)
        val hasPayment = entry?.payment != null
        // Owner: CRUD pembayaran. Petani: hanya membaca status.
        val ownerCloud = isOwner && entry != null
        binding.layoutOwnerActions.visibility = if (ownerCloud) View.VISIBLE else View.GONE
        binding.tvPayReadOnly.visibility = if (ownerCloud) View.GONE else View.VISIBLE
        binding.btnUbahStatus.text = if (hasPayment) "Edit pembayaran" else "Buat pembayaran"
        binding.btnHapusBukti.text = "Hapus pembayaran"
        binding.btnHapusBukti.visibility = if (ownerCloud && hasPayment) View.VISIBLE else View.GONE
        binding.btnKirimBukti.visibility = if (ownerCloud && hasPayment) View.VISIBLE else View.GONE
        binding.btnKirimBukti.text = if (proofFile != null) "Ganti bukti pembayaran" else "Lampirkan bukti pembayaran"

        // Petani: edit/hapus panen sendiri selama belum dibayar (CRUD 1).
        val editable = !isOwner && entry != null &&
            (item.status == RiwayatItem.STATUS_BELUM_DIBAYAR || item.status == RiwayatItem.STATUS_DITOLAK)
        binding.layoutPetaniActions.visibility = if (!isOwner && entry != null) View.VISIBLE else View.GONE
        binding.btnEditPanen.isEnabled = editable
        binding.btnHapusPanen.isEnabled = editable
        binding.tvPetaniHint.text =
            if (editable) "Anda dapat mengubah atau menghapus data panen ini."
            else "Data panen yang sedang diproses / sudah dibayar tidak dapat diubah."
    }

    private fun previewProof(file: File) {
        val preview = ImageView(this).apply {
            setImageBitmap(decodeSampled(file.absolutePath, 1600))
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("Bukti Pembayaran")
            .setView(preview)
            .setPositiveButton("Tutup", null)
            .show()
    }

    /** Owner melampirkan foto bukti (disimpan lokal di perangkat Owner, per id panen). */
    private fun confirmSendProof(uri: Uri) {
        val item = selectedItem ?: return
        if (!isOwner || !isCloud()) return
        try {
            val target = File(filesDir, "bukti_pembayaran/${item.id}.jpg")
            target.parentFile?.mkdirs()
            contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(target).use { output -> input.copyTo(output) }
            } ?: throw IllegalStateException("File bukti tidak dapat dibaca")
            Toast.makeText(this, "Bukti pembayaran tersimpan.", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal menyimpan bukti: ${e.message}", Toast.LENGTH_LONG).show()
        }
        refreshCacheThenReload()
    }

    private fun refreshCacheThenReload() {
        executor.execute {
            runCatching { refreshCache() }
            runOnUiThread { reload() }
        }
    }

    // ---------------------------------------------------------------- CRUD 2 (OWNER)

    /** Buat pembayaran baru, atau edit pembayaran yang sudah ada. */
    private fun showPaymentDialog() {
        val entry = selectedItem?.id?.let { CloudRiwayat.entry(it) } ?: return
        if (!isOwner) return
        val old = entry.payment
        val statuses = listOf(RiwayatItem.STATUS_PENDING, RiwayatItem.STATUS_SUDAH_DIBAYAR, RiwayatItem.STATUS_DITOLAK)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(22), dp(8), dp(22), 0) }
        val amount = EditText(this).apply {
            hint = "Jumlah dibayar (angka Rupiah)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(old?.jumlah?.toBigDecimalOrNull()?.toLong()?.toString()
                ?: entry.panen.upahBersih.toBigDecimalOrNull()?.toLong()?.toString().orEmpty())
        }
        val status = Spinner(this).apply {
            adapter = ArrayAdapter(this@DetailPanenActivity, android.R.layout.simple_spinner_dropdown_item, statuses)
            setSelection(statuses.indexOf(old?.status ?: RiwayatItem.STATUS_PENDING).coerceAtLeast(0))
        }
        val method = EditText(this).apply { hint = "Metode (Transfer/Tunai)"; setText(old?.metode ?: "Tunai") }
        val note = EditText(this).apply { hint = "Catatan pembayaran"; setText(old?.catatan.orEmpty()) }
        box.addView(amount)
        box.addView(TextView(this).apply { text = "Status"; setPadding(0, dp(10), 0, 0) })
        box.addView(status); box.addView(method); box.addView(note)

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(if (old == null) "Buat pembayaran" else "Edit pembayaran")
            .setView(box).setNegativeButton("Batal", null).setPositiveButton("Simpan", null).create()
        dialog.setOnShowListener {
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val value = amount.text.toString().replace(",", "").replace(".", "")
                if (value.toBigDecimalOrNull() == null || value.toBigDecimal() <= java.math.BigDecimal.ZERO) {
                    amount.error = "Jumlah harus lebih dari 0"; return@setOnClickListener
                }
                dialog.dismiss()
                val token = session.getAccessToken()
                val st = status.selectedItem.toString()
                cloudAction("Menyimpan pembayaran…") {
                    if (old == null) SipekaSupabaseClient.createPayment(token, entry.panen, value, st, method.text.toString().trim(), note.text.toString().trim())
                    else SipekaSupabaseClient.updatePayment(token, old.id, value, st, method.text.toString().trim(), note.text.toString().trim())
                }
            }
        }
        dialog.show()
    }

    private fun confirmDeletePayment() {
        val entry = selectedItem?.id?.let { CloudRiwayat.entry(it) } ?: return
        val pay = entry.payment ?: return
        if (!isOwner) return
        MaterialAlertDialogBuilder(this)
            .setTitle("Hapus pembayaran?")
            .setMessage("Transaksi pembayaran dihapus dan status panen kembali menjadi Belum Dibayar.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                runCatching { File(filesDir, "bukti_pembayaran/${entry.panen.id}.jpg").delete() }
                cloudAction("Menghapus pembayaran…") { SipekaSupabaseClient.deletePayment(session.getAccessToken(), pay.id) }
            }.show()
    }

    // ---------------------------------------------------------------- CRUD 1 (PETANI)

    private fun showEditPanenDialog() {
        val entry = selectedItem?.id?.let { CloudRiwayat.entry(it) } ?: return
        if (isOwner) return
        val row = entry.panen
        val lands = JenisLahan.values().toList()
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(22), dp(8), dp(22), 0) }
        val weight = EditText(this).apply {
            hint = "Berat panen (kg)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(row.beratKg.toBigDecimalOrNull()?.stripTrailingZeros()?.toPlainString() ?: row.beratKg)
        }
        val bunches = EditText(this).apply {
            hint = "Janjang mentah"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(row.janjangMentah.toString())
        }
        val land = Spinner(this).apply {
            adapter = ArrayAdapter(this@DetailPanenActivity, android.R.layout.simple_spinner_dropdown_item, lands.map { it.label })
            setSelection(lands.indexOfFirst { it.label == row.jenisLahan }.coerceAtLeast(0))
        }
        box.addView(weight)
        box.addView(TextView(this).apply { text = "Jenis lahan"; setPadding(0, dp(10), 0, 0) })
        box.addView(land); box.addView(bunches)

        val dialog = MaterialAlertDialogBuilder(this).setTitle("Edit data panen")
            .setView(box).setNegativeButton("Batal", null).setPositiveButton("Simpan", null).create()
        dialog.setOnShowListener {
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val kg = weight.text.toString().replace(',', '.')
                if (kg.toBigDecimalOrNull() == null || kg.toBigDecimal() <= java.math.BigDecimal.ZERO) {
                    weight.error = "Masukkan berat lebih dari 0"; return@setOnClickListener
                }
                val janjang = bunches.text.toString().toIntOrNull() ?: 0
                val lahan = lands[land.selectedItemPosition]
                val coef = PremiConfig.koefisien(this, lahan)
                val tarif = row.tarifPerKg.toBigDecimalOrNull()?.toLong() ?: UpahCalculator.TARIF_PER_KG
                val denda = row.dendaPerJanjang.toBigDecimalOrNull()?.toLong() ?: UpahCalculator.DENDA_PER_JANJANG
                val hasil = UpahCalculator.hitung(kg.toDouble(), lahan, janjang, tarif, denda, coef)
                dialog.dismiss()
                cloudAction("Menyimpan perubahan panen…") {
                    SipekaSupabaseClient.updatePanen(
                        session.getAccessToken(), row.id, kg, lahan.label, coef, janjang,
                        hasil.upahKotor, hasil.denda, hasil.upahBersih
                    )
                }
            }
        }
        dialog.show()
    }

    private fun confirmDeletePanen() {
        val entry = selectedItem?.id?.let { CloudRiwayat.entry(it) } ?: return
        if (isOwner) return
        MaterialAlertDialogBuilder(this)
            .setTitle("Hapus data panen?")
            .setMessage("Catatan panen ini akan dihapus dari Supabase.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                cloudAction("Menghapus data panen…", finishAfter = true) {
                    SipekaSupabaseClient.deletePanen(session.getAccessToken(), entry.panen.id)
                }
            }.show()
    }

    // ------------------------------------------------------------------ util

    /** Decode gambar dengan ukuran terbatas supaya hemat memori. */
    private fun decodeSampled(path: String, maxSide: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) sample *= 2
        return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_RIWAYAT_ID = "extra_riwayat_panen_id"
        const val EXTRA_SHOW_SAVED_NOTICE = "extra_show_saved_notice"
    }
}
