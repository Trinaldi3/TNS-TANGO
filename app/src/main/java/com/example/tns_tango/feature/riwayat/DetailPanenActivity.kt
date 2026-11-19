package com.example.tns_tango.feature.riwayat

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.tns_tango.R
import com.example.tns_tango.core.session.SessionManager
import com.example.tns_tango.core.ui.enableSipekaEdgeToEdge
import com.example.tns_tango.core.ui.setupSipekaToolbar
import com.example.tns_tango.databinding.ActivityDetailPanenBinding
import com.example.tns_tango.feature.panen.BuktiPanenPdf
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * Detail satu catatan panen.
 * Owner dapat langsung di sini: mengirim bukti pembayaran, mengubah status
 * (Belum Dibayar / Pending / Sudah Dibayar / Ditolak), dan menghapus bukti.
 * Petani hanya dapat melihat status dan bukti.
 */
class DetailPanenActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDetailPanenBinding
    private var selectedItem: RiwayatItem? = null
    private var isOwner = false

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
        isOwner = SessionManager(this).isOwner()

        val id = intent.getStringExtra(EXTRA_RIWAYAT_ID)
        val item = id?.let { RiwayatPanenStore.getById(this, it) }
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
        binding.btnKirimBukti.setOnClickListener { proofPicker.launch("image/*") }
        binding.btnUbahStatus.setOnClickListener { showStatusDialog() }
        binding.btnHapusBukti.setOnClickListener { confirmRemoveProof() }
    }

    /** Muat ulang item dari penyimpanan lalu tampilkan lagi. */
    private fun reload() {
        val id = selectedItem?.id ?: return
        RiwayatPanenStore.getById(this, id)?.let {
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

        // Hanya Owner yang melihat tombol ubah; Petani hanya membaca.
        binding.layoutOwnerActions.visibility = if (isOwner) View.VISIBLE else View.GONE
        binding.tvPayReadOnly.visibility = if (isOwner) View.GONE else View.VISIBLE
        binding.btnHapusBukti.visibility = if (isOwner && proofFile != null) View.VISIBLE else View.GONE
        binding.btnKirimBukti.text = if (proofFile != null) "Ganti bukti pembayaran" else "Kirim bukti pembayaran"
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

    /** Setelah owner memilih gambar: pilih status akhir + catatan, baru disimpan. */
    private fun confirmSendProof(uri: Uri) {
        val item = selectedItem ?: return
        if (!isOwner) return
        val options = listOf(RiwayatItem.STATUS_SUDAH_DIBAYAR, RiwayatItem.STATUS_PENDING)
        val form = StatusForm(options, 0, "Catatan (opsional), mis. no. referensi transfer", "")
        MaterialAlertDialogBuilder(this)
            .setTitle("Kirim bukti pembayaran")
            .setView(form.root)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan") { _, _ ->
                val status = form.selectedStatus()
                try {
                    val saved = copyProof(uri, item)
                    val ok = RiwayatPanenStore.updatePayment(
                        this, item.id, saved.absolutePath, status, form.note()
                    )
                    if (!ok) throw IllegalStateException("Transaksi tidak ditemukan")
                    Toast.makeText(this, "Bukti tersimpan. Status: $status", Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    Toast.makeText(this, "Gagal menyimpan bukti: ${e.message}", Toast.LENGTH_LONG).show()
                }
                reload()
            }
            .show()
    }

    private fun copyProof(uri: Uri, item: RiwayatItem): File {
        val target = File(filesDir, "bukti_pembayaran/${item.id}_${System.currentTimeMillis()}.jpg")
        target.parentFile?.mkdirs()
        contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("File bukti tidak dapat dibaca")
        // Bukti lama dihapus setelah bukti baru berhasil disalin.
        item.buktiPembayaranPath?.let { old -> runCatching { File(old).delete() } }
        return target
    }

    private fun showStatusDialog() {
        val item = selectedItem ?: return
        if (!isOwner) return
        val options = RiwayatItem.ALL_STATUS
        val form = StatusForm(
            options,
            options.indexOf(item.status).coerceAtLeast(0),
            "Catatan (opsional), mis. alasan ditolak",
            item.catatanPembayaran.orEmpty()
        )
        MaterialAlertDialogBuilder(this)
            .setTitle("Ubah status pembayaran")
            .setView(form.root)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan") { _, _ ->
                val newStatus = form.selectedStatus()
                val ok = RiwayatPanenStore.updateStatus(this, item.id, newStatus, form.note())
                if (ok) {
                    Toast.makeText(this, "Status diubah menjadi $newStatus", Toast.LENGTH_SHORT).show()
                    if (newStatus == RiwayatItem.STATUS_SUDAH_DIBAYAR && item.buktiPembayaranPath.isNullOrBlank()) {
                        Toast.makeText(this, "Tip: lampirkan bukti pembayaran lewat tombol Kirim bukti.", Toast.LENGTH_LONG).show()
                    }
                } else {
                    Toast.makeText(this, "Gagal mengubah status", Toast.LENGTH_SHORT).show()
                }
                reload()
            }
            .show()
    }

    private fun confirmRemoveProof() {
        val item = selectedItem ?: return
        if (!isOwner) return
        MaterialAlertDialogBuilder(this)
            .setTitle("Hapus bukti pembayaran?")
            .setMessage("Bukti akan dihapus dan status kembali menjadi Belum Dibayar.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                RiwayatPanenStore.removePaymentProof(this, item.id)
                reload()
            }
            .show()
    }

    // ------------------------------------------------------------------ util

    /** Isi dialog: pilihan status (radio) + kolom catatan, dalam satu view. */
    private inner class StatusForm(
        private val options: List<String>,
        selectedIndex: Int,
        noteHint: String,
        initialNote: String
    ) {
        private val group = RadioGroup(this@DetailPanenActivity).apply { orientation = RadioGroup.VERTICAL }
        private val noteInput = EditText(this@DetailPanenActivity).apply {
            hint = noteHint
            textSize = 14f
            maxLines = 3
            setText(initialNote)
        }
        val root = LinearLayout(this@DetailPanenActivity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(8), dp(22), dp(4))
        }

        init {
            options.forEachIndexed { index, label ->
                group.addView(
                    RadioButton(this@DetailPanenActivity).apply {
                        id = View.generateViewId()
                        text = label
                        textSize = 15f
                        isChecked = index == selectedIndex
                        setPadding(dp(6), dp(8), 0, dp(8))
                    },
                    RadioGroup.LayoutParams(-1, -2)
                )
            }
            root.addView(group, LinearLayout.LayoutParams(-1, -2))
            root.addView(noteInput, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }

        fun selectedStatus(): String {
            val checkedId = group.checkedRadioButtonId
            val index = (0 until group.childCount).indexOfFirst { group.getChildAt(it).id == checkedId }
            return options[index.coerceAtLeast(0)]
        }

        fun note(): String = noteInput.text?.toString().orEmpty().trim()
    }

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
