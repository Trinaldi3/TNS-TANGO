package com.example.tns_tango.feature.profile

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.tns_tango.R
import com.example.tns_tango.core.ui.applySystemBarInsets
import com.example.tns_tango.core.ui.enableSipekaEdgeToEdge
import com.example.tns_tango.core.ui.setupSipekaToolbar
import com.example.tns_tango.databinding.ActivityDeveloperBinding

/**
 * Halaman Profil Developer (dipindah dari tab Profil): nama, hobi, kekuatan, sosial media.
 * File: app/src/main/java/com/example/tns_tango/feature/profile/DeveloperActivity.kt
 * Isi teks ada di res/values/strings_profile.xml (dev_*).
 *
 * Alur kode:
 * onCreate -> setupSipekaToolbar -> setupSocialLinks() -> baris sosmed diklik -> openLink() / sendEmail()
 */
class DeveloperActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDeveloperBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableSipekaEdgeToEdge()
        binding = ActivityDeveloperBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupSipekaToolbar(getString(R.string.title_developer), onBack = { finish() })
        binding.root.applySystemBarInsets(bottom = true)

        setupSocialLinks()
    }

    /** Sambungkan tiap baris sosial media ke aksi buka tautan / kirim email. */
    private fun setupSocialLinks() {
        binding.rowGithub.setOnClickListener { openLink(getString(R.string.dev_github_url)) }
        binding.rowInstagram.setOnClickListener { openLink(getString(R.string.dev_instagram_url)) }
        binding.rowLinkedin.setOnClickListener { openLink(getString(R.string.dev_linkedin_url)) }
        binding.rowEmail.setOnClickListener { sendEmail(getString(R.string.dev_email)) }
    }

    /** Buka tautan di browser. Jika tidak ada aplikasi pembuka, tampilkan pesan. */
    private fun openLink(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.dev_link_error, Toast.LENGTH_SHORT).show()
        }
    }

    /** Buka aplikasi email dengan alamat tujuan terisi. */
    private fun sendEmail(address: String) {
        try {
            startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$address")))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.dev_link_error, Toast.LENGTH_SHORT).show()
        }
    }
}
