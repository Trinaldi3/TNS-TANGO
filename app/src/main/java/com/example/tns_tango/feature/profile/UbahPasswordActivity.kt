package com.example.tns_tango.feature.profile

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
import com.example.tns_tango.databinding.ActivityUbahPasswordBinding
import java.util.concurrent.Executors

/**
 * Halaman Ubah Kata Sandi: password lama, password baru, ulangi password baru.
 * File: app/src/main/java/com/example/tns_tango/feature/profile/UbahPasswordActivity.kt
 *
 * Alur kode:
 * btnSimpan -> save() -> ProfileValidator.validatePassword()
 *   -> SipekaSupabaseClient.changePassword(): cek password lama (login ulang) lalu kirim password baru
 *   -> berhasil: perbarui token di SessionManager -> Toast -> finish()
 */
class UbahPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityUbahPasswordBinding
    private lateinit var session: SessionManager
    private val executor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableSipekaEdgeToEdge()
        binding = ActivityUbahPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupSipekaToolbar(getString(R.string.title_ubah_password), onBack = { finish() })
        binding.root.applyBottomInsetsWithIme()

        session = SessionManager(this)

        binding.etLama.doAfterTextChanged { binding.tilLama.error = null }
        binding.etBaru.doAfterTextChanged { binding.tilBaru.error = null }
        binding.etUlang.doAfterTextChanged { binding.tilUlang.error = null }
        binding.btnSimpan.setOnClickListener { save() }
    }

    /** Validasi form, lalu ganti password di Supabase. */
    private fun save() {
        val lama = binding.etLama.text.toString()
        val baru = binding.etBaru.text.toString()
        val ulang = binding.etUlang.text.toString()

        val errors = ProfileValidator.validatePassword(lama, baru, ulang)
        binding.tilLama.error = errors.lama?.let { getString(it) }
        binding.tilBaru.error = errors.baru?.let { getString(it) }
        binding.tilUlang.error = errors.ulang?.let { getString(it) }
        if (errors.hasError) return

        binding.btnSimpan.isEnabled = false
        val email = session.getUsername()
        executor.execute {
            val result = runCatching { SipekaSupabaseClient.changePassword(email, lama, baru) }
            runOnUiThread {
                binding.btnSimpan.isEnabled = true
                result
                    .onSuccess { auth ->
                        // Token baru dari proses cek password lama; role tetap sama
                        session.saveLogin(email, session.getRole(), auth.accessToken, auth.userId, auth.refreshToken)
                        Toast.makeText(this, R.string.pw_sukses, Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    .onFailure {
                        Toast.makeText(this, it.message ?: getString(R.string.pw_gagal), Toast.LENGTH_LONG).show()
                    }
            }
        }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
