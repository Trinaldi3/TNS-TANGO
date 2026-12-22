package com.example.tns_tango.feature.profile

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.example.tns_tango.R
import com.example.tns_tango.core.session.SessionManager
import com.example.tns_tango.core.ui.applyBottomInsetsWithIme
import com.example.tns_tango.core.ui.enableSipekaEdgeToEdge
import com.example.tns_tango.core.ui.setupSipekaToolbar
import com.example.tns_tango.data.remote.SipekaSupabaseClient
import com.example.tns_tango.databinding.ActivityEditProfilBinding
import java.util.concurrent.Executors

/**
 * Halaman Edit Profil: ubah nama, username, no. HP, dan alamat. Email dikunci.
 * File: app/src/main/java/com/example/tns_tango/feature/profile/EditProfilActivity.kt
 *
 * Alur kode:
 * onCreate -> setupSipekaToolbar -> loadProfile() -> form terisi
 *   -> btnSimpan -> save() -> ProfileValidator.validateEdit() -> SipekaSupabaseClient.updateProfile()
 *   -> berhasil: simpan nama di sesi -> Toast -> finish() (tab Profil memuat ulang di onResume)
 */
class EditProfilActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditProfilBinding
    private lateinit var session: SessionManager
    private val executor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableSipekaEdgeToEdge()
        binding = ActivityEditProfilBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupSipekaToolbar(getString(R.string.title_edit_profil), onBack = { finish() })
        binding.root.applyBottomInsetsWithIme()

        session = SessionManager(this)

        // Email dikunci: dipakai untuk login, jadi tidak boleh diubah di sini
        binding.etEmail.apply {
            setText(session.getUsername())
            isFocusable = false
            isFocusableInTouchMode = false
            isCursorVisible = false
            keyListener = null
        }

        // Hapus pesan error saat pengguna mulai mengetik lagi
        binding.etNama.doAfterTextChanged { binding.tilNama.error = null }
        binding.etUsername.doAfterTextChanged { binding.tilUsername.error = null }
        binding.etHp.doAfterTextChanged { binding.tilHp.error = null }

        binding.btnSimpan.setOnClickListener { save() }
        loadProfile()
    }

    /** Isi form dengan profil saat ini dari Supabase. Form dikunci selama loading. */
    private fun loadProfile() {
        setFormEnabled(false)
        executor.execute {
            val result = runCatching {
                SipekaSupabaseClient.getProfile(session.getAccessToken(), session.getUserId())
            }
            runOnUiThread {
                setFormEnabled(true)
                result
                    .onSuccess {
                        binding.etNama.setText(it.namaLengkap)
                        binding.etUsername.setText(it.username)
                        binding.etHp.setText(it.noHp)
                        binding.etAlamat.setText(it.alamat)
                    }
                    .onFailure {
                        Toast.makeText(this, it.message ?: getString(R.string.profile_load_error), Toast.LENGTH_LONG).show()
                    }
            }
        }
    }

    /** Validasi form, lalu kirim perubahan ke Supabase. */
    private fun save() {
        val nama = binding.etNama.text.toString().trim()
        val username = binding.etUsername.text.toString().trim()
        val hp = binding.etHp.text.toString().trim()
        val alamat = binding.etAlamat.text.toString().trim()

        val errors = ProfileValidator.validateEdit(nama, username, hp)
        binding.tilNama.error = errors.nama?.let { getString(it) }
        binding.tilUsername.error = errors.username?.let { getString(it) }
        binding.tilHp.error = errors.hp?.let { getString(it) }
        if (errors.hasError) return

        binding.btnSimpan.isEnabled = false
        executor.execute {
            val result = runCatching {
                SipekaSupabaseClient.updateProfile(session.getAccessToken(), session.getUserId(), nama, username, hp, alamat)
            }
            runOnUiThread {
                binding.btnSimpan.isEnabled = true
                result
                    .onSuccess {
                        session.saveDisplayName(nama)
                        Toast.makeText(this, R.string.edit_sukses, Toast.LENGTH_SHORT).show()
                        setResult(Activity.RESULT_OK)
                        finish()
                    }
                    .onFailure {
                        Toast.makeText(this, it.message ?: getString(R.string.edit_gagal), Toast.LENGTH_LONG).show()
                    }
            }
        }
    }

    /** Kunci atau buka semua kolom dan tombol. */
    private fun setFormEnabled(enabled: Boolean) {
        binding.etNama.isEnabled = enabled
        binding.etUsername.isEnabled = enabled
        binding.etHp.isEnabled = enabled
        binding.etAlamat.isEnabled = enabled
        binding.btnSimpan.isEnabled = enabled
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
