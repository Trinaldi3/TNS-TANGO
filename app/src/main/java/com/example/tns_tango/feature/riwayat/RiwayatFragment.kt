package com.example.tns_tango.feature.riwayat

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.tns_tango.R
import com.example.tns_tango.core.session.SessionManager
import com.example.tns_tango.core.ui.applySystemBarInsets
import com.example.tns_tango.data.PanenRepositoryProvider
import com.example.tns_tango.data.remote.SipekaSupabaseClient
import com.example.tns_tango.databinding.FragmentRiwayatBinding
import com.example.tns_tango.feature.qr.ScanQrActivity
import java.util.concurrent.Executors

/**
 * Riwayat Panen dibaca dari Supabase.
 * - Petani: hanya panen miliknya (Read CRUD 1; Edit/Hapus di halaman detail).
 * - Owner: semua panen + status pembayaran (CRUD 2 dikelola di halaman detail).
 * Jika Supabase tidak tersedia, daftar lokal ditampilkan sebagai cadangan.
 */
class RiwayatFragment : Fragment() {
    private var _binding: FragmentRiwayatBinding? = null
    private val binding get() = _binding!!
    private val executor = Executors.newSingleThreadExecutor()
    private val adapter by lazy {
        RiwayatAdapter { item -> bukaDetail(item.id) }
    }

    private val scanQr =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { hasil ->
            hasil.data?.getStringExtra(ScanQrActivity.EXTRA_ID_PANEN)?.let { cariPanen(it) }
        }

    private fun bukaDetail(id: String) {
        startActivity(
            Intent(requireContext(), DetailPanenActivity::class.java)
                .putExtra(DetailPanenActivity.EXTRA_RIWAYAT_ID, id)
        )
    }

    /** Cari data hasil scan: muat ulang dari Supabase, cadangannya data lokal. */
    private fun cariPanen(id: String) {
        val appContext = requireContext().applicationContext
        val session = SessionManager(appContext)
        val token = session.getAccessToken()
        executor.execute {
            val cloud = runCatching {
                CloudRiwayat.build(
                    appContext,
                    SipekaSupabaseClient.listPanen(token),
                    SipekaSupabaseClient.listPayments(token)
                )
            }.getOrNull()
            val daftar = cloud ?: PanenRepositoryProvider.create(appContext).getAll().filter {
                session.isOwner() || it.namaPemanen.equals(session.getUsername(), ignoreCase = true)
            }
            activity?.runOnUiThread {
                if (_binding == null) return@runOnUiThread
                if (daftar.any { it.id == id }) bukaDetail(id)
                else Toast.makeText(requireContext(), R.string.qr_tidak_ditemukan, Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRiwayatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.pageHeader.tvPageTitle.setText(R.string.title_riwayat)
        binding.pageHeader.root.applySystemBarInsets(top = true)
        binding.rvRiwayat.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRiwayat.adapter = adapter
        // Scan QR hanya untuk Owner.
        binding.btnScanQr.visibility =
            if (SessionManager(requireContext()).isOwner()) View.VISIBLE else View.GONE
        binding.btnScanQr.setOnClickListener {
            scanQr.launch(Intent(requireContext(), ScanQrActivity::class.java))
        }
        refreshRiwayat()
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) refreshRiwayat()
    }

    private fun refreshRiwayat() {
        val appContext = requireContext().applicationContext
        val session = SessionManager(appContext)
        val token = session.getAccessToken()
        if (token.isBlank()) { showLocal(session); return }
        executor.execute {
            val result = runCatching {
                val panen = SipekaSupabaseClient.listPanen(token)
                val payments = SipekaSupabaseClient.listPayments(token)
                CloudRiwayat.build(appContext, panen, payments)
            }
            activity?.runOnUiThread {
                if (_binding == null) return@runOnUiThread
                result.onSuccess { show(it) }.onFailure {
                    Toast.makeText(requireContext(), "Gagal memuat Supabase: ${it.message}", Toast.LENGTH_LONG).show()
                    showLocal(session)
                }
            }
        }
    }

    private fun showLocal(session: SessionManager) {
        val all = PanenRepositoryProvider.create(requireContext()).getAll()
        show(
            if (session.isOwner()) all else all.filter {
                it.namaPemanen.equals(session.getUsername(), ignoreCase = true)
            }
        )
    }

    private fun show(items: List<RiwayatItem>) {
        adapter.submitList(items)
        binding.tvEmpty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        binding.rvRiwayat.adapter = null
        _binding = null
        super.onDestroyView()
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }
}
