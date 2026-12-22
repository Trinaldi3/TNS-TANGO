package com.example.tns_tango.feature.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.SimpleAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import android.graphics.Typeface
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.tns_tango.R
import com.example.tns_tango.core.config.PremiConfig
import com.example.tns_tango.core.ui.SipekaDialogs
import com.example.tns_tango.feature.panen.JenisLahan
import com.example.tns_tango.core.session.SessionManager
import com.example.tns_tango.core.ui.applySystemBarInsets
import com.example.tns_tango.data.PanenRepositoryProvider
import com.example.tns_tango.databinding.FragmentDashboardBinding
import com.example.tns_tango.feature.main.MainActivity
import com.example.tns_tango.feature.owner.OwnerToolsActivity
import com.example.tns_tango.feature.pengajuan.PengajuanActivity
import com.example.tns_tango.feature.panen.InputPanenActivity
import java.text.NumberFormat
import java.util.Locale

/**
 * Tab 1 "Beranda": ringkasan panen dan pendapatan (versi petani & pengelola).
 */
class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    private val inputPanenLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            (activity as? MainActivity)?.openRiwayatTab()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.headerDashboard.applySystemBarInsets(top = true)
        binding.root.applySystemBarInsets(bottom = true)
        showGreeting()
        setupInputPanenButton()
        setupQuickActions()
        renderDashboardStats()
        setupPremiCard()
    }

    override fun onResume() {
        super.onResume()
        // Segarkan data setelah kembali dari Panel Pengelola / Riwayat.
        if (_binding != null) {
            renderDashboardStats()
            renderPremiRows()
        }
    }

    private fun setupInputPanenButton() {
        val isOwner = SessionManager(requireContext()).isOwner()
        binding.btnInputPanen.visibility = if (isOwner) View.GONE else View.VISIBLE
        binding.btnInputPanen.setOnClickListener {
            if (!isOwner) inputPanenLauncher.launch(Intent(requireContext(), InputPanenActivity::class.java))
        }
    }

    private fun setupQuickActions() {
        val isOwner = SessionManager(requireContext()).isOwner()
        val actions = if (isOwner) {
            listOf(
                mapOf("icon" to "▤", "title" to "Riwayat panen"),
                mapOf("icon" to "↻", "title" to "Status sinkronisasi"),
                mapOf("icon" to "♧", "title" to "Panel pengelola"),
                mapOf("icon" to "✉", "title" to "Pengumuman"),
                mapOf("icon" to "✎", "title" to "Pengajuan pupuk")
            )
        } else {
            listOf(
                mapOf("icon" to "＋", "title" to "Input panen"),
                mapOf("icon" to "▤", "title" to "Riwayat panen"),
                mapOf("icon" to "✓", "title" to "Panduan panen"),
                mapOf("icon" to "↻", "title" to "Status sinkronisasi"),
                mapOf("icon" to "✉", "title" to "Pengumuman"),
                mapOf("icon" to "✎", "title" to "Pengajuan pupuk")
            )
        }
        val adapter = SimpleAdapter(
            requireContext(), actions, R.layout.item_home_action,
            arrayOf("icon", "title"), intArrayOf(R.id.tvActionIcon, R.id.tvActionTitle)
        )
        binding.gridHomeActions.adapter = adapter
        binding.gridHomeActions.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            val action = if (isOwner) listOf("history", "sync", "owner", "announce", "request").getOrNull(position)
                else listOf("input", "history", "guide", "sync", "announce", "request").getOrNull(position)
            when (action) {
                "input" -> inputPanenLauncher.launch(Intent(requireContext(), InputPanenActivity::class.java))
                "history" -> (activity as? MainActivity)?.openRiwayatTab()
                "guide" -> showHarvestGuide()
                "sync" -> com.example.tns_tango.core.ui.SipekaDialogs.showSyncStatusDialog(requireContext())
                "owner" -> startActivity(Intent(requireContext(), OwnerToolsActivity::class.java))
                "announce" -> (activity as? MainActivity)?.openPengumumanTab()
                "request" -> startActivity(Intent(requireContext(), PengajuanActivity::class.java))
            }
        }
    }

    // ------------------------------------------------------------------ Rincian premi

    /** Owner: tombol Ubah. Petani: label "Hanya lihat". Keduanya melihat angka yang sama. */
    private fun setupPremiCard() {
        val isOwner = SessionManager(requireContext()).isOwner()
        binding.btnEditPremi.visibility = if (isOwner) View.VISIBLE else View.GONE
        binding.tvPremiBadge.visibility = if (isOwner) View.GONE else View.VISIBLE
        binding.tvPremiCaption.text =
            if (isOwner) "Atur tarif, denda, dan koefisien lahan" else "Dasar perhitungan upah Anda"
        binding.btnEditPremi.setOnClickListener {
            SipekaDialogs.showEditPremiDialog(requireContext()) { renderPremiRows() }
        }
        binding.btnLihatRumus.setOnClickListener {
            SipekaDialogs.showRincianPremiDialog(requireContext()) { renderPremiRows() }
        }
        renderPremiRows()
    }

    private fun renderPremiRows() {
        val ctx = requireContext()
        val rows = binding.layoutPremiRows
        rows.removeAllViews()
        val id = Locale("id", "ID")

        fun row(label: String, value: String, note: String? = null, highlight: Boolean = false) {
            val line = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(7), 0, dp(7))
            }
            line.addView(TextView(ctx).apply {
                text = label
                textSize = 13f
                setTextColor(ContextCompat.getColor(ctx, R.color.sipeka_neutral_600))
            }, LinearLayout.LayoutParams(0, -2, 1f))
            if (note != null) {
                line.addView(TextView(ctx).apply {
                    text = note
                    textSize = 11f
                    setTextColor(ContextCompat.getColor(ctx, R.color.sipeka_neutral_500))
                    setPadding(0, 0, dp(10), 0)
                })
            }
            line.addView(TextView(ctx).apply {
                text = value
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(ContextCompat.getColor(ctx, if (highlight) R.color.sipeka_green_500 else R.color.sipeka_green_700))
            })
            rows.addView(line)
            rows.addView(View(ctx).apply {
                setBackgroundColor(ContextCompat.getColor(ctx, R.color.sipeka_neutral_100))
            }, LinearLayout.LayoutParams(-1, dp(1)))
        }

        row("Tarif dasar", "${formatRp(PremiConfig.tarif(ctx))} / kg", highlight = true)
        row("Denda janjang mentah", "${formatRp(PremiConfig.denda(ctx))} / janjang", highlight = true)
        JenisLahan.values().forEach { lahan ->
            val k = PremiConfig.koefisien(ctx, lahan)
            row("Lahan ${lahan.label}", String.format(id, "%.2fx", k), PremiConfig.premiLabel(k))
        }
    }

    private fun formatRp(value: Long): String =
        "Rp " + NumberFormat.getNumberInstance(Locale("id", "ID")).format(value)

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun showHarvestGuide() {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("Panduan Panen")
            .setMessage(
                "1. Pilih Input Panen dan isi berat hasil panen.\n\n" +
                "2. Pilih kondisi lahan dan jumlah janjang mentah dengan benar.\n\n" +
                "3. Lampirkan foto serta tanda tangan sebagai dokumentasi.\n\n" +
                "4. Kirim data panen. Status awal menjadi Belum Dibayar.\n\n" +
                "5. Setelah Owner mengunggah bukti pembayaran, status berubah menjadi Sudah Dibayar."
            )
            .setPositiveButton("Mengerti", null)
            .show()
    }

    private fun showGreeting() {
        val session = SessionManager(requireContext())
        val username = session.getUsername()
        val isOwner = session.isOwner()
        val name = when {
            isOwner -> "Pengelola"
            username.equals("petani", ignoreCase = true) -> "Petani"
            else -> username.replaceFirstChar { it.uppercase() }
        }
        binding.tvGreeting.text = getString(R.string.dash_hello, name)
    }

    private fun renderDashboardStats() {
        val allLocal = PanenRepositoryProvider.create(requireContext()).getAll()
        val username = SessionManager(requireContext()).getUsername()
        val isOwner = SessionManager(requireContext()).isOwner()
        val local = if (isOwner) allLocal else allLocal.filter {
            it.namaPemanen.equals(username, ignoreCase = true) ||
                    (username.equals("petani", true) && it.namaPemanen.equals("Petani", true))
        }
        val demo = listOf(
            Triple("Agu", 285f, 980000f), Triple("Sep", 340f, 1190000f),
            Triple("Okt", 410f, 1435000f), Triple("Nov", 520f, 1820000f),
            Triple("Des", 465f, 1627500f), Triple("Jan", 610f, 2135000f)
        )
        val kg = local.sumOf { it.beratKg.replace(",", ".").toDoubleOrNull() ?: 0.0 }.toFloat()
        val pay = local.sumOf { it.upahBersih.filter(Char::isDigit).toLongOrNull() ?: 0L }
        val count = if (local.isEmpty()) 8 else local.size
        val totalKg = if (local.isEmpty()) demo.sumOf { it.second.toDouble() }.toFloat() else kg
        val totalPay = if (local.isEmpty()) demo.sumOf { it.third.toDouble() }.toLong() else pay

        binding.tvKpiPanen.text = "$count kali"
        binding.tvKpiWeight.text = String.format(Locale("id", "ID"), "%,.0f kg", totalKg)
        binding.tvKpiPay.text = if (totalPay >= 1_000_000) String.format(Locale("id", "ID"), "Rp %.1f jt", totalPay / 1_000_000f) else "Rp " + NumberFormat.getNumberInstance(Locale("id", "ID")).format(totalPay)
        binding.tvKpiAverage.text = String.format(Locale("id", "ID"), "%,.0f kg", totalKg / count.coerceAtLeast(1))

        val chartEntries = if (local.isEmpty()) {
            demo.map { SipekaBarChartView.Entry(it.first, it.second) }
        } else {
            HarvestChartData.entries(local, 6)
        }

        binding.chartPanen.setEntries(chartEntries, "kg")
        binding.tvChartCaption.text = if (local.isEmpty()) "Data contoh • 6 periode terakhir" else "Berdasarkan ${local.size} transaksi lokal tersimpan"
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
