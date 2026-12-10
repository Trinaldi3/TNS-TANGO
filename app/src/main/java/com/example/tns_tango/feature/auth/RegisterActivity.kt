package com.example.tns_tango.feature.auth

import android.content.Intent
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
import com.example.tns_tango.databinding.ActivityRegisterBinding
import com.example.tns_tango.feature.main.MainActivity
import java.util.concurrent.Executors

class RegisterActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRegisterBinding
    private val executor = Executors.newSingleThreadExecutor()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); enableSipekaEdgeToEdge()
        val email = intent.getStringExtra(EXTRA_EMAIL).orEmpty()
        if (email.isBlank()) { finish(); return }
        binding = ActivityRegisterBinding.inflate(layoutInflater); setContentView(binding.root)
        setupSipekaToolbar(getString(R.string.title_register), onBack = { finish() }); binding.root.applyBottomInsetsWithIme()
        binding.etEmail.apply { setText(email); isFocusable=false; isFocusableInTouchMode=false; isCursorVisible=false; keyListener=null }
        binding.etNama.doAfterTextChanged { binding.tilNama.error=null }
        binding.etUsername.doAfterTextChanged { binding.tilUsername.error=null }
        binding.etPassword.doAfterTextChanged { binding.tilPassword.error=null }
        binding.btnRegister.setOnClickListener { register(email) }
    }
    private fun register(email:String) {
        val name=binding.etNama.text.toString().trim(); val username=binding.etUsername.text.toString().trim(); val password=binding.etPassword.text.toString()
        val errors=AuthValidator.validateRegistration(name,username,password)
        binding.tilNama.error=errors.nama?.let { getString(it) }; binding.tilUsername.error=errors.username?.let { getString(it) }; binding.tilPassword.error=errors.password?.let { getString(it) }
        if(errors.hasError) return
        binding.btnRegister.isEnabled=false
        executor.execute {
            val result=runCatching { SipekaSupabaseClient.register(name,username,email,password) }
            runOnUiThread {
                binding.btnRegister.isEnabled=true
                result.onSuccess { auth ->
                    if(auth.accessToken.isNotBlank()) {
                        SessionManager(this).saveLogin(email, SessionManager.ROLE_PETANI, auth.accessToken, auth.userId, auth.refreshToken)
                        startActivity(Intent(this, MainActivity::class.java).apply { flags=Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK })
                    } else Toast.makeText(this,"Akun dibuat. Verifikasi email lalu login.",Toast.LENGTH_LONG).show()
                    finish()
                }.onFailure { Toast.makeText(this,it.message ?: "Registrasi gagal",Toast.LENGTH_LONG).show() }
            }
        }
    }
    override fun onDestroy(){ executor.shutdown(); super.onDestroy() }
    companion object { const val EXTRA_EMAIL="extra_email" }
}
