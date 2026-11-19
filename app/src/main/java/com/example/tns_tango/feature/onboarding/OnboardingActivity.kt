package com.example.tns_tango.feature.onboarding

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.tns_tango.R
import com.example.tns_tango.core.session.SessionManager
import com.example.tns_tango.databinding.ActivityOnboardingBinding
import com.example.tns_tango.feature.auth.LoginActivity
import com.example.tns_tango.feature.main.MainActivity

/** Pengenalan singkat yang hanya tampil pada pembukaan pertama aplikasi. */
class OnboardingActivity : AppCompatActivity() {
    private lateinit var binding: ActivityOnboardingBinding
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.btnMulai.setOnClickListener {
            getSharedPreferences("sipeka_onboarding", MODE_PRIVATE).edit().putBoolean("completed", true).apply()
            val target = if (SessionManager(this).isLoggedIn()) MainActivity::class.java else LoginActivity::class.java
            startActivity(Intent(this, target))
            finish()
        }
    }
}
