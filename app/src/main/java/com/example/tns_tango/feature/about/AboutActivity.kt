package com.example.tns_tango.feature.about

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.tns_tango.R
import com.example.tns_tango.core.ui.applySystemBarInsets
import com.example.tns_tango.core.ui.enableSipekaEdgeToEdge
import com.example.tns_tango.core.ui.setupSipekaToolbar
import com.example.tns_tango.databinding.ActivityAboutBinding

/**
 * Halaman "Tentang Aplikasi": info aplikasi, fokus fitur, dan pengembang.
 * Dulu menjadi tab Bottom Navigation (AboutFragment), sekarang dibuka dari menu di tab Profil.
 * File: app/src/main/java/com/example/tns_tango/feature/about/AboutActivity.kt
 * Seluruh teks ada di res/values/strings_about.xml.
 *
 * Alur kode: menu Tentang di Profil -> startActivity(AboutActivity) -> onCreate -> Toolbar + tombol back.
 */
class AboutActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAboutBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableSipekaEdgeToEdge()
        binding = ActivityAboutBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupSipekaToolbar(getString(R.string.title_about), onBack = { finish() })
        binding.root.applySystemBarInsets(bottom = true)
    }
}
