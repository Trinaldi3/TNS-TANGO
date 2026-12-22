package com.example.tns_tango.feature.pengumuman

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.tns_tango.R
import com.example.tns_tango.core.session.SessionManager
import com.example.tns_tango.core.ui.applySystemBarInsets
import com.example.tns_tango.core.ui.enableSipekaEdgeToEdge
import com.example.tns_tango.core.ui.setupSipekaToolbar
import com.example.tns_tango.data.remote.SipekaSupabaseClient
import com.example.tns_tango.databinding.ActivityPengumumanBinding
import com.example.tns_tango.databinding.DialogPengumumanBinding
import com.example.tns_tango.databinding.ItemPengumumanBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.concurrent.Executors

/**
 * Pengumuman untuk dua role. Owner membuat dan menghapus, Petani dan Owner sama-sama membaca.
 * File: app/src/main/java/com/example/tns_tango/feature/pengumuman/PengumumanActivity.kt
 * Data: tabel public.pengumuman di Supabase (supabase/06_PENGUMUMAN_PENGAJUAN.sql).
 *
 * Alur kode:
 * onCreate -> btnBuat hanya terlihat untuk Owner -> loadData() -> SipekaSupabaseClient.listPengumuman()
 *   -> render() satu kartu per pengumuman
 *   Owner: btnBuat -> showBuatDialog() -> createPengumuman() -> loadData()
 *   Owner: btnHapus di kartu -> konfirmasi -> deletePengumuman() -> loadData()
 */
class PengumumanActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPengumumanBinding
    private lateinit var session: SessionManager
    private val executor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableSipekaEdgeToEdge()
        binding = ActivityPengumumanBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupSipekaToolbar(getString(R.string.title_pengumuman), onBack = { finish() })
        binding.root.applySystemBarInsets(bottom = true)

        session = SessionManager(this)
        binding.btnBuat.visibility = if (session.isOwner()) View.VISIBLE else View.GONE
        binding.btnBuat.setOnClickListener { showBuatDialog() }
        loadData()
    }

    /** Ambil semua pengumuman dari Supabase di background thread. */
    private fun loadData() {
        binding.tvStatus.visibility = View.VISIBLE
        binding.tvStatus.setText(R.string.pengumuman_loading)
        executor.execute {
            val result = runCatching { SipekaSupabaseClient.listPengumuman(session.getAccessToken()) }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                result
                    .onSuccess { render(it) }
                    .onFailure {
                        binding.listContainer.removeAllViews()
                        binding.tvStatus.visibility = View.VISIBLE
                        binding.tvStatus.text = it.message ?: getString(R.string.pengumuman_error)
                    }
            }
        }
    }

    /** Tampilkan satu kartu untuk tiap pengumuman. Tombol Hapus hanya untuk Owner. */
    private fun render(items: List<SipekaSupabaseClient.PengumumanRow>) {
        binding.listContainer.removeAllViews()
        binding.tvStatus.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        binding.tvStatus.setText(R.string.pengumuman_kosong)

        items.forEach { row ->
            val item = ItemPengumumanBinding.inflate(layoutInflater, binding.listContainer, false)
            item.tvJudul.text = row.judul
            item.tvMeta.text = listOf(row.penulis, formatTanggal(row.createdAt)).filter { it.isNotBlank() }.joinToString(" • ")
            item.tvIsi.text = row.isi
            if (session.isOwner()) {
                item.btnHapus.visibility = View.VISIBLE
                item.btnHapus.setOnClickListener { confirmHapus(row) }
            }
            binding.listContainer.addView(item.root)
        }
    }

    /** Dialog form pengumuman baru. Dialog tidak menutup sendiri jika form belum valid. */
    private fun showBuatDialog() {
        val form = DialogPengumumanBinding.inflate(layoutInflater)
        val dialog: AlertDialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.pengumuman_dialog_title)
            .setView(form.root)
            .setNegativeButton(R.string.dialog_batal, null)
            .setPositiveButton(R.string.pengumuman_btn_kirim, null)
            .create()
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val judul = form.etJudul.text.toString().trim()
            val isi = form.etIsi.text.toString().trim()
            form.tilJudul.error = if (judul.isEmpty()) getString(R.string.pengumuman_err_wajib) else null
            form.tilIsi.error = if (isi.isEmpty()) getString(R.string.pengumuman_err_wajib) else null
            if (judul.isEmpty() || isi.isEmpty()) return@setOnClickListener
            dialog.dismiss()
            kirim(judul, isi)
        }
    }

    /** Kirim pengumuman ke Supabase lalu muat ulang daftar. */
    private fun kirim(judul: String, isi: String) {
        val penulis = session.getDisplayName().ifBlank { session.getUsername().substringBefore("@") }
        executor.execute {
            val result = runCatching {
                SipekaSupabaseClient.createPengumuman(session.getAccessToken(), session.getUserId(), judul, isi, penulis)
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                result
                    .onSuccess { Toast.makeText(this, R.string.pengumuman_sukses, Toast.LENGTH_SHORT).show(); loadData() }
                    .onFailure { Toast.makeText(this, it.message ?: getString(R.string.pengumuman_gagal), Toast.LENGTH_LONG).show() }
            }
        }
    }

    /** Konfirmasi sebelum menghapus pengumuman. */
    private fun confirmHapus(row: SipekaSupabaseClient.PengumumanRow) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.pengumuman_hapus_title)
            .setMessage(R.string.pengumuman_hapus_msg)
            .setNegativeButton(R.string.dialog_batal, null)
            .setPositiveButton(R.string.pengumuman_hapus) { _, _ -> hapus(row.id) }
            .show()
    }

    private fun hapus(id: String) {
        executor.execute {
            val result = runCatching { SipekaSupabaseClient.deletePengumuman(session.getAccessToken(), id) }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                result
                    .onSuccess { Toast.makeText(this, R.string.pengumuman_dihapus, Toast.LENGTH_SHORT).show(); loadData() }
                    .onFailure { Toast.makeText(this, it.message ?: getString(R.string.pengumuman_gagal), Toast.LENGTH_LONG).show() }
            }
        }
    }

    /** "2026-12-22T01:02:03+00:00" menjadi "22/12/2026". */
    private fun formatTanggal(iso: String): String {
        if (iso.length < 10) return ""
        return "${iso.substring(8, 10)}/${iso.substring(5, 7)}/${iso.substring(0, 4)}"
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
