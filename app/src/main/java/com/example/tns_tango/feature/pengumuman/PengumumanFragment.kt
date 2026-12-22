package com.example.tns_tango.feature.pengumuman

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.example.tns_tango.R
import com.example.tns_tango.core.session.SessionManager
import com.example.tns_tango.core.ui.applySystemBarInsets
import com.example.tns_tango.data.remote.SipekaSupabaseClient
import com.example.tns_tango.databinding.DialogPengumumanBinding
import com.example.tns_tango.databinding.FragmentPengumumanBinding
import com.example.tns_tango.databinding.ItemPengumumanBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.concurrent.Executors

/**
 * Tab 3 "Pengumuman" (dua role). Owner membuat dan menghapus, Petani dan Owner sama-sama membaca.
 * File: app/src/main/java/com/example/tns_tango/feature/pengumuman/PengumumanFragment.kt
 * Data: tabel public.pengumuman di Supabase (supabase/06_PENGUMUMAN_PENGAJUAN.sql).
 *
 * Alur kode:
 * onViewCreated -> btnBuat hanya terlihat untuk Owner
 *   -> onResume / onHiddenChanged -> loadData() -> SipekaSupabaseClient.listPengumuman() -> render()
 *   Owner: btnBuat -> showBuatDialog() -> createPengumuman() -> loadData()
 *   Owner: btnHapus di kartu -> konfirmasi -> deletePengumuman() -> loadData()
 */
class PengumumanFragment : Fragment() {

    private var _binding: FragmentPengumumanBinding? = null
    private val binding get() = _binding!!

    private lateinit var session: SessionManager
    private val executor = Executors.newSingleThreadExecutor()

    /** Buat tampilan dari fragment_pengumuman.xml. */
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentPengumumanBinding.inflate(inflater, container, false)
        return binding.root
    }

    /** Pasang header, tombol Buat (khusus Owner). */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        session = SessionManager(requireContext())
        binding.pageHeader.tvPageTitle.setText(R.string.title_pengumuman)
        binding.pageHeader.root.applySystemBarInsets(top = true)

        binding.btnBuat.visibility = if (session.isOwner()) View.VISIBLE else View.GONE
        binding.btnBuat.setOnClickListener { showBuatDialog() }
    }

    /** Muat ulang setiap tab terlihat, supaya pengumuman terbaru langsung muncul. */
    override fun onResume() {
        super.onResume()
        loadData()
    }

    /** Tab di-show/hide oleh MainActivity, jadi onResume tidak terpanggil saat pindah tab. */
    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) loadData()
    }

    /** Ambil semua pengumuman dari Supabase di background thread. */
    private fun loadData() {
        if (_binding == null) return
        binding.tvStatus.visibility = View.VISIBLE
        binding.tvStatus.setText(R.string.pengumuman_loading)
        val token = session.getAccessToken()
        executor.execute {
            val result = runCatching { SipekaSupabaseClient.listPengumuman(token) }
            activity?.runOnUiThread {
                if (_binding == null) return@runOnUiThread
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
        val dialog: AlertDialog = MaterialAlertDialogBuilder(requireContext())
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
        val token = session.getAccessToken()
        val userId = session.getUserId()
        val penulis = session.getDisplayName().ifBlank { session.getUsername().substringBefore("@") }
        executor.execute {
            val result = runCatching { SipekaSupabaseClient.createPengumuman(token, userId, judul, isi, penulis) }
            activity?.runOnUiThread {
                if (_binding == null) return@runOnUiThread
                result
                    .onSuccess { toast(getString(R.string.pengumuman_sukses)); loadData() }
                    .onFailure { toast(it.message ?: getString(R.string.pengumuman_gagal)) }
            }
        }
    }

    /** Konfirmasi sebelum menghapus pengumuman. */
    private fun confirmHapus(row: SipekaSupabaseClient.PengumumanRow) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.pengumuman_hapus_title)
            .setMessage(R.string.pengumuman_hapus_msg)
            .setNegativeButton(R.string.dialog_batal, null)
            .setPositiveButton(R.string.pengumuman_hapus) { _, _ -> hapus(row.id) }
            .show()
    }

    private fun hapus(id: String) {
        val token = session.getAccessToken()
        executor.execute {
            val result = runCatching { SipekaSupabaseClient.deletePengumuman(token, id) }
            activity?.runOnUiThread {
                if (_binding == null) return@runOnUiThread
                result
                    .onSuccess { toast(getString(R.string.pengumuman_dihapus)); loadData() }
                    .onFailure { toast(it.message ?: getString(R.string.pengumuman_gagal)) }
            }
        }
    }

    private fun toast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
    }

    /** "2026-12-22T01:02:03+00:00" menjadi "22/12/2026". */
    private fun formatTanggal(iso: String): String {
        if (iso.length < 10) return ""
        return "${iso.substring(8, 10)}/${iso.substring(5, 7)}/${iso.substring(0, 4)}"
    }

    /** Lepas binding agar tidak bocor. */
    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    /** Hentikan thread jaringan. */
    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
