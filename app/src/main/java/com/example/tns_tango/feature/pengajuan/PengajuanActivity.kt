package com.example.tns_tango.feature.pengajuan

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.tns_tango.R
import com.example.tns_tango.core.session.SessionManager
import com.example.tns_tango.core.ui.applySystemBarInsets
import com.example.tns_tango.core.ui.enableSipekaEdgeToEdge
import com.example.tns_tango.core.ui.setupSipekaToolbar
import com.example.tns_tango.data.remote.SipekaSupabaseClient
import com.example.tns_tango.databinding.ActivityPengajuanBinding
import com.example.tns_tango.databinding.DialogCatatanOwnerBinding
import com.example.tns_tango.databinding.DialogPengajuanBinding
import com.example.tns_tango.databinding.ItemPengajuanBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.NumberFormat
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Pengajuan Potongan Pupuk untuk dua role.
 * Petani: mengajukan dan melihat status pengajuannya sendiri.
 * Owner: melihat semua pengajuan, lalu menyetujui atau menolak.
 * File: app/src/main/java/com/example/tns_tango/feature/pengajuan/PengajuanActivity.kt
 * Data: tabel public.pengajuan (supabase/06_PENGUMUMAN_PENGAJUAN.sql), akses dibatasi RLS.
 *
 * Alur kode:
 * onCreate -> Petani: tombol Ajukan terlihat -> loadData() -> listPengajuan() -> render()
 *   Petani: btnAjukan -> showAjukanDialog() -> parseJumlah() -> createPengajuan() -> loadData()
 *   Owner: btnSetujui / btnTolak di kartu "Menunggu" -> showKeputusanDialog() -> updatePengajuanStatus() -> loadData()
 */
class PengajuanActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPengajuanBinding
    private lateinit var session: SessionManager
    private val executor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableSipekaEdgeToEdge()
        binding = ActivityPengajuanBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupSipekaToolbar(getString(R.string.title_pengajuan), onBack = { finish() })
        binding.root.applySystemBarInsets(bottom = true)

        session = SessionManager(this)
        if (session.isOwner()) {
            binding.tvIntro.setText(R.string.pengajuan_intro_owner)
        } else {
            binding.btnAjukan.visibility = View.VISIBLE
            binding.btnAjukan.setOnClickListener { showAjukanDialog() }
        }
        loadData()
    }

    /** Ambil pengajuan dari Supabase di background thread (Petani hanya menerima miliknya, diatur RLS). */
    private fun loadData() {
        binding.tvStatus.visibility = View.VISIBLE
        binding.tvStatus.setText(R.string.pengajuan_loading)
        executor.execute {
            val result = runCatching { SipekaSupabaseClient.listPengajuan(session.getAccessToken()) }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                result
                    .onSuccess { render(it) }
                    .onFailure {
                        binding.listContainer.removeAllViews()
                        binding.tvStatus.visibility = View.VISIBLE
                        binding.tvStatus.text = it.message ?: getString(R.string.pengajuan_error)
                    }
            }
        }
    }

    /** Satu kartu per pengajuan. Tombol Setujui/Tolak hanya untuk Owner pada status Menunggu. */
    private fun render(items: List<SipekaSupabaseClient.PengajuanRow>) {
        binding.listContainer.removeAllViews()
        binding.tvStatus.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        binding.tvStatus.setText(R.string.pengajuan_kosong)

        items.forEach { row ->
            val item = ItemPengajuanBinding.inflate(layoutInflater, binding.listContainer, false)
            item.tvNama.text = row.nama
            item.tvJumlah.text = formatRupiah(row.jumlah)
            item.tvCatatan.text = row.catatan
            item.tvCatatan.visibility = if (row.catatan.isBlank()) View.GONE else View.VISIBLE
            item.tvTanggal.text = formatTanggal(row.createdAt)
            if (row.catatanOwner.isNotBlank()) {
                item.tvCatatanOwner.visibility = View.VISIBLE
                item.tvCatatanOwner.text = getString(R.string.pengajuan_label_catatan_owner) + " " + row.catatanOwner
            }
            styleStatus(item, row.status)

            if (session.isOwner() && row.status == STATUS_MENUNGGU) {
                item.layoutAksi.visibility = View.VISIBLE
                item.btnSetujui.setOnClickListener { showKeputusanDialog(row, STATUS_DISETUJUI) }
                item.btnTolak.setOnClickListener { showKeputusanDialog(row, STATUS_DITOLAK) }
            }
            binding.listContainer.addView(item.root)
        }
    }

    /** Warna lencana: kuning = menunggu, hijau = disetujui, merah = ditolak. */
    private fun styleStatus(item: ItemPengajuanBinding, status: String) {
        val (bg, fg, label) = when (status) {
            STATUS_DISETUJUI -> Triple(R.color.sipeka_green_100, R.color.sipeka_green_700, R.string.pengajuan_status_disetujui)
            STATUS_DITOLAK -> Triple(R.color.sipeka_red_100, R.color.sipeka_red_600, R.string.pengajuan_status_ditolak)
            else -> Triple(R.color.sipeka_yellow_100, R.color.sipeka_yellow_700, R.string.pengajuan_status_menunggu)
        }
        item.tvStatus.setText(label)
        item.tvStatus.setTextColor(ContextCompat.getColor(this, fg))
        item.tvStatus.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, bg))
    }

    // ------------------------------------------------------------------ Petani: ajukan

    /** Dialog form pengajuan. Tetap terbuka jika jumlah belum valid. */
    private fun showAjukanDialog() {
        val form = DialogPengajuanBinding.inflate(layoutInflater)
        val dialog: AlertDialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.pengajuan_dialog_title)
            .setView(form.root)
            .setNegativeButton(R.string.dialog_batal, null)
            .setPositiveButton(R.string.pengajuan_btn_kirim, null)
            .create()
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val jumlah = parseJumlah(form.etJumlah.text.toString())
            form.tilJumlah.error = if (jumlah == null) getString(R.string.pengajuan_err_jumlah) else null
            if (jumlah == null) return@setOnClickListener
            dialog.dismiss()
            kirimPengajuan(jumlah, form.etCatatan.text.toString().trim())
        }
    }

    /** Jumlah wajib angka lebih dari 0; selain itu null (tidak valid). */
    private fun parseJumlah(text: String): Long? {
        val value = text.trim().toLongOrNull() ?: return null
        return if (value > 0) value else null
    }

    private fun kirimPengajuan(jumlah: Long, catatan: String) {
        val nama = session.getDisplayName().ifBlank { session.getUsername().substringBefore("@") }
        executor.execute {
            val result = runCatching {
                SipekaSupabaseClient.createPengajuan(session.getAccessToken(), session.getUserId(), nama, jumlah, catatan)
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                result
                    .onSuccess { Toast.makeText(this, R.string.pengajuan_sukses, Toast.LENGTH_LONG).show(); loadData() }
                    .onFailure { Toast.makeText(this, it.message ?: getString(R.string.pengajuan_gagal), Toast.LENGTH_LONG).show() }
            }
        }
    }

    // ------------------------------------------------------------------ Owner: setujui / tolak

    /** Dialog catatan opsional, lalu ubah status pengajuan. */
    private fun showKeputusanDialog(row: SipekaSupabaseClient.PengajuanRow, status: String) {
        val form = DialogCatatanOwnerBinding.inflate(layoutInflater)
        val title = if (status == STATUS_DISETUJUI) R.string.pengajuan_dialog_setuju_title else R.string.pengajuan_dialog_tolak_title
        MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage("${row.nama} • ${formatRupiah(row.jumlah)}")
            .setView(form.root)
            .setNegativeButton(R.string.dialog_batal, null)
            .setPositiveButton(if (status == STATUS_DISETUJUI) R.string.pengajuan_btn_setujui else R.string.pengajuan_btn_tolak) { _, _ ->
                updateStatus(row.id, status, form.etCatatanOwner.text.toString().trim())
            }
            .show()
    }

    private fun updateStatus(id: String, status: String, catatanOwner: String) {
        executor.execute {
            val result = runCatching {
                SipekaSupabaseClient.updatePengajuanStatus(session.getAccessToken(), id, status, catatanOwner)
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                result
                    .onSuccess { Toast.makeText(this, R.string.pengajuan_diperbarui, Toast.LENGTH_SHORT).show(); loadData() }
                    .onFailure { Toast.makeText(this, it.message ?: getString(R.string.pengajuan_gagal_update), Toast.LENGTH_LONG).show() }
            }
        }
    }

    private fun formatRupiah(value: Long): String =
        "Rp " + NumberFormat.getNumberInstance(Locale("id", "ID")).format(value)

    /** "2026-12-22T01:02:03+00:00" menjadi "22/12/2026". */
    private fun formatTanggal(iso: String): String {
        if (iso.length < 10) return ""
        return "${iso.substring(8, 10)}/${iso.substring(5, 7)}/${iso.substring(0, 4)}"
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    companion object {
        const val STATUS_MENUNGGU = "Menunggu"
        const val STATUS_DISETUJUI = "Disetujui"
        const val STATUS_DITOLAK = "Ditolak"
    }
}
