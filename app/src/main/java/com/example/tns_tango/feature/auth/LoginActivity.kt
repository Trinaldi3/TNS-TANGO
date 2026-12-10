package com.example.tns_tango.feature.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.tns_tango.R
import com.example.tns_tango.core.session.SessionManager
import com.example.tns_tango.core.ui.applySystemBarInsets
import com.example.tns_tango.core.ui.enableSipekaEdgeToEdge
import com.example.tns_tango.core.ui.setupSipekaToolbar
import com.example.tns_tango.data.remote.SipekaSupabaseClient
import com.example.tns_tango.feature.main.MainActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.util.concurrent.Executors

class LoginActivity : AppCompatActivity() {
    private lateinit var tilUsername:TextInputLayout; private lateinit var tilPassword:TextInputLayout
    private lateinit var etUsername:TextInputEditText; private lateinit var etPassword:TextInputEditText
    private lateinit var btnLogin:Button; private lateinit var btnRegisterGmail:Button; private lateinit var session:SessionManager
    private val executor=Executors.newSingleThreadExecutor()
    override fun onCreate(savedInstanceState:Bundle?){ super.onCreate(savedInstanceState); enableSipekaEdgeToEdge(); setContentView(R.layout.activity_login)
        setupSipekaToolbar(getString(R.string.title_login),onBack={finish()}); findViewById<View>(R.id.rootLogin).applySystemBarInsets(bottom=true)
        session=SessionManager(this); tilUsername=findViewById(R.id.tilUsername); tilPassword=findViewById(R.id.tilPassword); etUsername=findViewById(R.id.etUsername); etPassword=findViewById(R.id.etPassword); btnLogin=findViewById(R.id.btnLogin); btnRegisterGmail=findViewById(R.id.btnRegisterGmail)
        etUsername.hint="Email terdaftar"; intent.getStringExtra(EXTRA_USERNAME)?.let { etUsername.setText(it) }
        btnLogin.setOnClickListener { login() }; btnRegisterGmail.setOnClickListener { startActivity(Intent(this,EmailInputActivity::class.java)) }
    }
    private fun login(){ val email=etUsername.text.toString().trim(); val password=etPassword.text.toString()
        tilUsername.error=if(email.isBlank()) "Email wajib diisi" else null; tilPassword.error=if(password.isBlank()) "Password wajib diisi" else null
        if(email.isBlank()||password.isBlank()) return
        btnLogin.isEnabled=false
        executor.execute { val result=runCatching { SipekaSupabaseClient.login(email,password) }; runOnUiThread {
            btnLogin.isEnabled=true
            result.onSuccess { auth -> session.saveLogin(auth.email,auth.role,auth.accessToken,auth.userId,auth.refreshToken); Toast.makeText(this,"Login Supabase berhasil",Toast.LENGTH_SHORT).show(); startActivity(Intent(this,MainActivity::class.java).apply { flags=Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK }) }
                .onFailure { MaterialAlertDialogBuilder(this).setTitle(R.string.login_dialog_title).setMessage(it.message ?: getString(R.string.sipeka_err_login_gagal)).setPositiveButton(R.string.dialog_ok,null).show() }
        } }
    }
    override fun onDestroy(){executor.shutdown();super.onDestroy()}
    companion object { const val EXTRA_USERNAME="extra_username" }
}
