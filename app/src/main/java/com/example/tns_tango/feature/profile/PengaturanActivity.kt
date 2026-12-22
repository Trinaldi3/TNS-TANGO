package com.example.tns_tango.feature.profile

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.tns_tango.R
import com.example.tns_tango.core.session.SessionManager
import com.example.tns_tango.core.ui.applySystemBarInsets
import com.example.tns_tango.core.ui.enableSipekaEdgeToEdge
import com.example.tns_tango.core.ui.setupSipekaToolbar
import com.example.tns_tango.databinding.ActivityPengaturanBinding

/**
 * Halaman Pengaturan: Mode hemat data (WebView tanpa gambar), konfirmasi sebelum keluar,
 * dan info versi aplikasi. Nilai disimpan di SharedPreferences lewat SessionManager.
 * File: app/src/main/java/com/example/tns_tango/feature/profile/PengaturanActivity.kt
 *
 * Alur kode:
 * onCreate -> baca nilai SessionManager -> switch diubah -> SessionManager.setDataSaver / setConfirmLogout
 *   -> WebViewActivity membaca isDataSaver(), ProfileFragment membaca isConfirmLogout()
 */
class PengaturanActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPengaturanBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableSipekaEdgeToEdge()
        binding = ActivityPengaturanBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupSipekaToolbar(getString(R.string.title_pengaturan), onBack = { finish() })
        binding.root.applySystemBarInsets(bottom = true)

        val session = SessionManager(this)

        binding.switchDataSaver.isChecked = session.isDataSaver()
        binding.switchConfirmLogout.isChecked = session.isConfirmLogout()
        binding.tvPeran.setText(
            if (session.isOwner()) R.string.profile_role_owner else R.string.profile_role_petani
        )

        binding.switchDataSaver.setOnCheckedChangeListener { _, checked -> session.setDataSaver(checked) }
        binding.switchConfirmLogout.setOnCheckedChangeListener { _, checked -> session.setConfirmLogout(checked) }
    }
}
