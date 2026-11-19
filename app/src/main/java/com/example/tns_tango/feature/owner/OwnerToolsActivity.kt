package com.example.tns_tango.feature.owner

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.tns_tango.R
import com.example.tns_tango.core.ui.enableSipekaEdgeToEdge
import com.example.tns_tango.core.session.SessionManager
import com.example.tns_tango.core.ui.setupSipekaToolbar
import com.example.tns_tango.feature.panen.InputPanenActivity
import com.example.tns_tango.feature.panen.BuktiPanenPdf
import com.example.tns_tango.feature.panen.BuktiPanenData
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File
import java.io.FileOutputStream
import com.example.tns_tango.data.PanenRepositoryProvider
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

/**
 * Pusat fitur pengelola sesuai peta layar Grand Design. Penyimpanan konfigurasi memakai
 * SharedPreferences agar dapat diganti implementasi repository/API tanpa mengubah UI.
 */
class OwnerToolsActivity : AppCompatActivity() {
    private var pendingPdfData: BuktiPanenData? = null
    private var pendingPaymentId: String? = null
    private var paymentDialog: androidx.appcompat.app.AlertDialog? = null
    private val paymentProofPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        val recordId = pendingPaymentId
        pendingPaymentId = null
        if (uri == null || recordId == null) return@registerForActivityResult
        try {
            val target = File(filesDir, "bukti_pembayaran/$recordId.jpg")
            target.parentFile?.mkdirs()
            contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(target).use { output -> input.copyTo(output) }
            } ?: throw IllegalStateException("File bukti tidak dapat dibaca")
            val updated = com.example.tns_tango.feature.riwayat.RiwayatPanenStore
                .updatePayment(this, recordId, target.absolutePath)
            if (!updated) throw IllegalStateException("Transaksi tidak ditemukan")
            Toast.makeText(this, "Bukti pembayaran tersimpan. Status menjadi Sudah Dibayar.", Toast.LENGTH_LONG).show()
        } catch (error: Exception) {
            Toast.makeText(this, "Gagal menyimpan bukti: ${error.message}", Toast.LENGTH_LONG).show()
        }
        showPayments()
    }
    private val createPdf = registerForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri: Uri? ->
        val data = pendingPdfData
        if (uri != null && data != null) {
            runCatching { contentResolver.openOutputStream(uri)?.use { BuktiPanenPdf.write(it, data) } }
                .onSuccess { Toast.makeText(this, "PDF bukti berhasil disimpan", Toast.LENGTH_LONG).show() }
                .onFailure { Toast.makeText(this, "Gagal membuat PDF: ${it.message}", Toast.LENGTH_LONG).show() }
        }
        pendingPdfData = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!SessionManager(this).isOwner()) {
            Toast.makeText(this, "Panel ini hanya dapat diakses oleh akun Owner.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        enableSipekaEdgeToEdge()
        val outer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val appBar = LinearLayout(this).apply {
            id = R.id.appbarContainer
            setBackgroundColor(getColor(R.color.sipeka_green_700))
        }
        val toolbar = com.google.android.material.appbar.MaterialToolbar(this).apply {
            id = R.id.toolbar
            setTitleTextColor(getColor(R.color.sipeka_white))
            setNavigationIconTint(getColor(R.color.sipeka_white))
        }
        appBar.addView(toolbar, LinearLayout.LayoutParams(-1, dp(56)))
        outer.addView(appBar, LinearLayout.LayoutParams(-1, dp(56)))
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(28))
            setBackgroundColor(getColor(R.color.sipeka_surface))
        }
        val intro = TextView(this).apply {
            text = "Kelola operasional kebun dari satu tempat. Seluruh data pada versi ini masih berupa data lokal/dummy."
            textSize = 14f
            setTextColor(getColor(R.color.sipeka_neutral_600))
            setPadding(0, 0, 0, dp(16))
        }
        root.addView(intro)
        addOwnerOverview(root)
        val modules = listOf(
            Module("Daftar pemanen", "Lihat dan tambahkan anggota pemanen", "people", ::showWorkers),
            Module("Validasi pembayaran", "Tinjau transaksi dan status pembayaran", "check", ::showPayments),
            Module("Laporan bulanan", "Ringkasan berat panen dan total upah", "report", ::showReport),
            Module("Pengaturan tarif", "Atur tarif per kilogram dan denda grading", "settings", ::showRates),
            Module("Rincian premi", "Lihat komponen perhitungan upah", "premi", ::showPremium),
            Module("Sinkronisasi data", "Status data lokal dan kesiapan koneksi server", "sync", ::showSync),
            Module("Bukti pembayaran", "Riwayat detail dan dokumentasi transaksi", "proof", ::showProof)
        )
        modules.forEachIndexed { index, module ->
            val card = MaterialCardView(this).apply {
                radius = dp(18).toFloat()
                cardElevation = dp(1).toFloat()
                strokeWidth = dp(1)
                strokeColor = getColor(R.color.sipeka_neutral_200)
                setCardBackgroundColor(getColor(R.color.sipeka_white))
                isClickable = true
                isFocusable = true
                setOnClickListener { module.action() }
            }
            val content = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(18), dp(16), dp(18), dp(16))
            }
            content.addView(TextView(this).apply {
                text = module.title
                textSize = 16f
                setTextColor(getColor(R.color.sipeka_green_700))
                typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
            })
            content.addView(TextView(this).apply {
                text = module.subtitle
                textSize = 13f
                setTextColor(getColor(R.color.sipeka_neutral_500))
                setPadding(0, dp(4), 0, 0)
            })
            card.addView(content)
            root.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        }
        val scroll = android.widget.ScrollView(this).apply { addView(root) }
        outer.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(outer)
        setupSipekaToolbar("Panel Pengelola", onBack = { finish() })
    }

    private data class Module(val title: String, val subtitle: String, val key: String, val action: () -> Unit)

    private fun showWorkers() {
        val names = WorkerStore.all(this)
        val records = PanenRepositoryProvider.create(this).getAll()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(8))
        }

        if (names.isEmpty()) {
            container.addView(TextView(this).apply {
                text = "Belum ada pemanen terdaftar.\nKetuk Tambah untuk mendaftarkan pemanen."
                textSize = 13f
                setTextColor(getColor(R.color.sipeka_neutral_600))
                setPadding(0, dp(12), 0, dp(12))
            })
        }

        names.forEach { name ->
            val mine = records.filter { it.namaPemanen.equals(name, ignoreCase = true) }
            val totalKg = mine.sumOf { it.beratKg.replace(",", ".").toDoubleOrNull() ?: 0.0 }
            val subtitle = if (mine.isEmpty()) "Belum ada panen tercatat"
                else "${mine.size} kali panen • ${"%,.0f".format(totalKg).replace(",", ".")} kg"

            val card = MaterialCardView(this).apply {
                radius = dp(14).toFloat()
                cardElevation = 0f
                strokeWidth = dp(1)
                strokeColor = getColor(R.color.sipeka_neutral_200)
                setCardBackgroundColor(getColor(R.color.sipeka_white))
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
            }
            row.addView(TextView(this).apply {
                text = name.take(1).uppercase()
                textSize = 17f
                setTextColor(getColor(R.color.sipeka_white))
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.OVAL
                    setColor(getColor(R.color.sipeka_green_700))
                }
            }, LinearLayout.LayoutParams(dp(42), dp(42)))

            val textCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), 0, dp(8), 0)
            }
            textCol.addView(TextView(this).apply {
                text = name
                textSize = 15f
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                setTextColor(getColor(R.color.sipeka_green_700))
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            })
            textCol.addView(TextView(this).apply {
                text = subtitle
                textSize = 12f
                setTextColor(getColor(R.color.sipeka_neutral_500))
                setPadding(0, dp(2), 0, 0)
            })
            row.addView(textCol, LinearLayout.LayoutParams(0, -2, 1f))

            row.addView(TextView(this).apply {
                text = "Aktif"
                textSize = 11f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(getColor(R.color.sipeka_green_700))
                setPadding(dp(10), dp(4), dp(10), dp(4))
                background = android.graphics.drawable.GradientDrawable().apply {
                    cornerRadius = dp(50).toFloat()
                    setColor(getColor(R.color.sipeka_green_100))
                }
            })
            card.addView(row)
            container.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("Daftar Pemanen (${names.size})")
            .setView(android.widget.ScrollView(this).apply { addView(container) })
            .setNeutralButton("Tambah pemanen") { _, _ -> addWorker() }
            .setPositiveButton("Tutup", null)
            .show()
    }

    private fun addWorker() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(14), dp(22), dp(4))
        }
        container.addView(TextView(this).apply {
            text = "Nama akan muncul di pilihan pemanen saat Input Panen."
            textSize = 13f
            setTextColor(getColor(R.color.sipeka_neutral_600))
            setPadding(0, 0, 0, dp(12))
        })
        val field = TextInputEditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS or
                android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setSingleLine()
            textSize = 15f
        }
        val wrap = TextInputLayout(this).apply {
            hint = "Nama lengkap pemanen"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            setBoxCornerRadii(dp(12).toFloat(), dp(12).toFloat(), dp(12).toFloat(), dp(12).toFloat())
            addView(field)
        }
        container.addView(wrap, LinearLayout.LayoutParams(-1, -2))

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle("Tambah Pemanen Baru")
            .setView(container)
            .setNegativeButton("Batal") { _, _ -> showWorkers() }
            .setPositiveButton("Simpan", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                when (WorkerStore.add(this, field.text?.toString().orEmpty())) {
                    WorkerStore.AddResult.Blank -> wrap.error = "Nama pemanen wajib diisi"
                    WorkerStore.AddResult.Duplicate -> wrap.error = "Nama ini sudah terdaftar"
                    WorkerStore.AddResult.Success -> {
                        Toast.makeText(this, "Pemanen berhasil ditambahkan", Toast.LENGTH_SHORT).show()
                        dialog.dismiss()
                        showWorkers()
                    }
                }
            }
        }
        dialog.show()
    }


    private fun showPayments() {
        val records = PanenRepositoryProvider.create(this).getAll().sortedByDescending { it.id }
        val unpaid = records.filter { it.status != com.example.tns_tango.feature.riwayat.RiwayatItem.STATUS_SUDAH_DIBAYAR }
        val paid = records.size - unpaid.size
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        container.addView(TextView(this).apply {
            text = "Menunggu pembayaran: ${unpaid.size} transaksi\nSudah dibayar: $paid transaksi"
            textSize = 14f
            setTextColor(getColor(R.color.sipeka_green_700))
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(12))
        })
        if (records.isEmpty()) {
            container.addView(TextView(this).apply {
                text = "Belum ada data panen yang dikirim petani."
                textSize = 13f
                setTextColor(getColor(R.color.sipeka_neutral_600))
            })
        } else {
            records.forEach { item ->
                val card = MaterialCardView(this).apply {
                    radius = dp(12).toFloat()
                    strokeWidth = dp(1)
                    strokeColor = getColor(R.color.sipeka_neutral_200)
                    setCardBackgroundColor(getColor(R.color.sipeka_white))
                }
                val body = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(12), dp(12), dp(12), dp(12))
                }
                body.addView(TextView(this).apply {
                    text = item.namaPemanen
                    textSize = 15f
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    setTextColor(getColor(R.color.sipeka_green_700))
                })
                body.addView(TextView(this).apply {
                    text = "${item.tanggal}\n${item.beratKg} kg • ${item.upahBersih}\nStatus: ${item.status}"
                    textSize = 12f
                    setTextColor(getColor(R.color.sipeka_neutral_600))
                    setPadding(0, dp(4), 0, dp(8))
                })
                body.addView(MaterialButton(this@OwnerToolsActivity, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                    text = "Buka detail & ubah status"
                    isAllCaps = false
                    setOnClickListener {
                        paymentDialog?.dismiss()
                        startActivity(Intent(this@OwnerToolsActivity, com.example.tns_tango.feature.riwayat.DetailPanenActivity::class.java)
                            .putExtra(com.example.tns_tango.feature.riwayat.DetailPanenActivity.EXTRA_RIWAYAT_ID, item.id))
                    }
                })
                if (item.status != com.example.tns_tango.feature.riwayat.RiwayatItem.STATUS_SUDAH_DIBAYAR) {
                    body.addView(MaterialButton(this@OwnerToolsActivity).apply {
                        text = "Unggah bukti & tandai dibayar"
                        isAllCaps = false
                        setOnClickListener {
                            pendingPaymentId = item.id
                            paymentDialog?.dismiss()
                            paymentProofPicker.launch("image/*")
                        }
                    })
                } else {
                    body.addView(TextView(this).apply {
                        text = if (!item.buktiPembayaranPath.isNullOrBlank()) "✓ Bukti pembayaran tersimpan" else "✓ Sudah dibayar (data demo)"
                        textSize = 12f
                        setTextColor(getColor(R.color.sipeka_green_700))
                    })
                }
                card.addView(body)
                container.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
            }
        }
        val scroll = android.widget.ScrollView(this).apply { addView(container) }
        paymentDialog = MaterialAlertDialogBuilder(this)
            .setTitle("Validasi Pembayaran")
            .setView(scroll)
            .setPositiveButton("Tutup", null)
            .show()
    }

    private fun showReport() {
        val records = PanenRepositoryProvider.create(this).getAll()
        val totalKg = records.sumOf { it.beratKg.replace(",", ".").toDoubleOrNull() ?: 0.0 }
        val totalUpah = records.sumOf { rupiahValue(it.upahBersih) }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(14), dp(20), dp(14))
        }

        fun statRow(label: String, valStr: String) {
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            r.addView(TextView(this).apply { text = label; textSize = 13f; setTextColor(getColor(R.color.sipeka_neutral_700)) }, LinearLayout.LayoutParams(0, -2, 1f))
            r.addView(TextView(this).apply { text = valStr; textSize = 13f; setTextColor(getColor(R.color.sipeka_green_700)); typeface = android.graphics.Typeface.DEFAULT_BOLD })
            container.addView(r, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        }

        statRow("Total Transaksi Panen", "${records.size} kali")
        statRow("Total Berat Hasil Panen", "${"%,.2f".format(totalKg)} kg")
        statRow("Total Upah Bersih", formatMoney(totalUpah))
        if (records.isNotEmpty()) {
            val avg = totalUpah / records.size
            statRow("Rata-rata Upah / Transaksi", formatMoney(avg))
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("Laporan Ringkasan Bulanan")
            .setView(container)
            .setPositiveButton("Tutup", null)
            .show()
    }

    private fun showRates() {
        // Tarif, denda, dan koefisien lahan kini diatur dalam satu dialog yang sama dengan Rincian Premi.
        com.example.tns_tango.core.ui.SipekaDialogs.showEditPremiDialog(this) { }
    }

    private fun showPremium() {
        com.example.tns_tango.core.ui.SipekaDialogs.showRincianPremiDialog(this)
    }

    private fun showSync() {
        com.example.tns_tango.core.ui.SipekaDialogs.showSyncStatusDialog(this)
    }

    private fun showProof() {
        val records = PanenRepositoryProvider.create(this).getAll()
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(4), dp(4), dp(4), dp(4)) }
        val sample = BuktiPanenData(
            namaPemanen = "Budi Santoso", tanggal = "18 November 2026", beratKg = "520",
            jenisLahan = "Datar", koefisienLahan = "1,0", jumlahJanjangMentah = 3,
            tarifPerKg = "3500", dendaPerJanjang = "5000", upahKotor = "Rp 1.820.000",
            totalDenda = "Rp 15.000", upahBersih = "Rp 1.805.000", fotoPath = null, tandaTanganPath = ""
        )
        if (records.isEmpty()) {
            container.addView(TextView(this).apply { text = "Belum ada transaksi lokal. Berikut contoh bukti untuk melihat format dokumen."; textSize = 13f; setTextColor(getColor(R.color.sipeka_neutral_600)); setPadding(0, 0, 0, dp(12)) })
            addProofCard(container, "Budi Santoso", "18 November 2026", "520 kg", "Rp 1.805.000", "Contoh data", sample, null)
        } else {
            records.asReversed().forEach { item ->
                addProofCard(container, item.namaPemanen, item.tanggal, "${item.beratKg} kg", item.upahBersih, "${item.status}${if (!item.buktiPembayaranPath.isNullOrBlank()) " • Bukti pembayaran tersedia" else ""}", item.toBuktiPanenData(), item.id)
            }
        }
        val scroll = android.widget.ScrollView(this).apply { addView(container) }
        MaterialAlertDialogBuilder(this).setTitle("Bukti panen & rincian upah")
            .setView(scroll).setPositiveButton("Selesai", null).show()
    }

    private fun addProofCard(parent: LinearLayout, name: String, date: String, weight: String, amount: String, status: String, data: BuktiPanenData, recordId: String?) {
        val card = MaterialCardView(this).apply { radius = dp(14).toFloat(); cardElevation = dp(1).toFloat(); strokeWidth = dp(1); strokeColor = getColor(R.color.sipeka_neutral_200); setCardBackgroundColor(getColor(R.color.sipeka_white)) }
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12)) }
        content.addView(TextView(this).apply { text = name; textSize = 15f; setTextColor(getColor(R.color.sipeka_green_700)); typeface = android.graphics.Typeface.DEFAULT_BOLD })
        content.addView(TextView(this).apply { text = "$date\n$weight  |  $amount\n$status"; textSize = 13f; setTextColor(getColor(R.color.sipeka_neutral_600)); setPadding(0, dp(5), 0, dp(8)) })
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END; }
        val viewButton = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "Lihat detail"; isAllCaps = false
            setOnClickListener {
                if (recordId != null) startActivity(Intent(this@OwnerToolsActivity, com.example.tns_tango.feature.riwayat.DetailPanenActivity::class.java).putExtra(com.example.tns_tango.feature.riwayat.DetailPanenActivity.EXTRA_RIWAYAT_ID, recordId))
                else MaterialAlertDialogBuilder(this@OwnerToolsActivity).setTitle("Pratinjau bukti contoh").setMessage("$name\n$date\n$weight\n$amount\n\n${data.jenisLahan} • ${data.jumlahJanjangMentah} janjang\nUpah kotor: ${data.upahKotor}\nDenda: ${data.totalDenda}\n\nIni data contoh untuk demonstrasi.").setPositiveButton("Tutup", null).show()
            }
        }
        val pdfButton = MaterialButton(this).apply { text = "Unduh PDF"; isAllCaps = false; setOnClickListener { pendingPdfData = data; createPdf.launch("SIPEKA_Bukti_${name.replace(" ", "_")}.pdf") } }
        actions.addView(viewButton); actions.addView(pdfButton)
        content.addView(actions); card.addView(content); parent.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
    }

    private fun addOwnerOverview(root: LinearLayout) {
        val records = PanenRepositoryProvider.create(this).getAll()
        val demo = listOf(310f, 385f, 420f, 510f, 465f, 590f)
        val kg = if (records.isEmpty()) demo.sum() else records.sumOf { it.beratKg.replace(",", ".").toDoubleOrNull() ?: 0.0 }.toFloat()
        val pay = if (records.isEmpty()) 9_840_000L else records.sumOf { rupiahValue(it.upahBersih) }
        val totalTransactions = if (records.isEmpty()) 18 else records.size
        val workers = WorkerStore.all(this).size
        val kpiGrid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun kpiRow(leftTitle: String, leftValue: String, rightTitle: String, rightValue: String, leftDark: Boolean = false) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            fun card(title: String, value: String, dark: Boolean): MaterialCardView {
                val item = MaterialCardView(this).apply {
                    radius = dp(16).toFloat(); cardElevation = dp(1).toFloat()
                    setCardBackgroundColor(getColor(if (dark) R.color.sipeka_green_700 else R.color.sipeka_white))
                }
                val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(13), dp(12), dp(10), dp(12)) }
                body.addView(TextView(this).apply { text = title.uppercase(); textSize = 10f; setTextColor(getColor(if (dark) R.color.sipeka_green_200 else R.color.sipeka_neutral_500)); typeface = android.graphics.Typeface.DEFAULT_BOLD })
                body.addView(TextView(this).apply { text = value; textSize = 19f; setTextColor(getColor(if (dark) R.color.sipeka_white else R.color.sipeka_green_700)); typeface = android.graphics.Typeface.DEFAULT_BOLD; setPadding(0, dp(5), 0, 0) })
                item.addView(body); return item
            }
            row.addView(card(leftTitle, leftValue, leftDark), LinearLayout.LayoutParams(0, dp(94), 1f).apply { marginEnd = dp(6) })
            row.addView(card(rightTitle, rightValue, false), LinearLayout.LayoutParams(0, dp(94), 1f).apply { marginStart = dp(6) })
            kpiGrid.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        }
        kpiRow("Transaksi", "$totalTransactions", "Pemanen aktif", "$workers orang", true)
        kpiRow("Total berat", "${"%,.0f".format(kg)} kg", "Total upah bersih", formatMoney(pay))
        root.addView(TextView(this).apply { text = "RINGKASAN OPERASIONAL • DATA ${if (records.isEmpty()) "DEMO" else "LOKAL"}"; textSize = 12f; setTextColor(getColor(R.color.sipeka_neutral_500)); typeface = android.graphics.Typeface.DEFAULT_BOLD; setPadding(0, dp(2), 0, dp(8)) })
        root.addView(kpiGrid)
        val chartCard = MaterialCardView(this).apply { radius = dp(18).toFloat(); cardElevation = dp(1).toFloat(); setCardBackgroundColor(getColor(R.color.sipeka_white)) }
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12)) }
        content.addView(TextView(this).apply { text = "Tren berat panen"; textSize = 16f; setTextColor(getColor(R.color.sipeka_green_700)); typeface = android.graphics.Typeface.DEFAULT_BOLD })
        content.addView(com.example.tns_tango.feature.dashboard.SipekaBarChartView(this).apply {
            val chartEntries = if (records.isEmpty())
                listOf("Jun", "Jul", "Agu", "Sep", "Okt", "Nov").zip(demo).map { com.example.tns_tango.feature.dashboard.SipekaBarChartView.Entry(it.first, it.second) }
            else com.example.tns_tango.feature.dashboard.HarvestChartData.entries(records)
            setEntries(chartEntries)
            layoutParams = LinearLayout.LayoutParams(-1, dp(210))
        })
        content.addView(TextView(this).apply { text = if (records.isEmpty()) "Data contoh untuk pratinjau dashboard" else "Data berdasarkan transaksi lokal"; textSize = 11f; setTextColor(getColor(R.color.sipeka_neutral_500)) })
        chartCard.addView(content); root.addView(chartCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(16) })
    }

    private fun rupiahValue(value: String): Long =
        value.filter { it.isDigit() }.toLongOrNull() ?: 0L

    private fun formatMoney(value: Long): String = "Rp " + "%,d".format(value).replace(",", ".")
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
