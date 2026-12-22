package com.example.tns_tango.feature.profile

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.tns_tango.R
import com.example.tns_tango.core.ui.applySystemBarInsets
import com.example.tns_tango.core.ui.enableSipekaEdgeToEdge
import com.example.tns_tango.core.ui.setupSipekaToolbar
import com.example.tns_tango.databinding.ActivityBantuanBinding
import com.example.tns_tango.databinding.ItemFaqBinding

/**
 * Halaman Bantuan & FAQ: daftar pertanyaan yang bisa dibuka-tutup dan tombol hubungi developer.
 * File: app/src/main/java/com/example/tns_tango/feature/profile/BantuanActivity.kt
 * Isi FAQ ada di res/values/strings_bantuan.xml (faq_questions dan faq_answers).
 *
 * Alur kode:
 * onCreate -> buildFaq() -> satu ItemFaqBinding per pertanyaan -> diketuk -> toggleAnswer()
 *   -> btnHubungi -> sendEmailToDeveloper() -> aplikasi email
 */
class BantuanActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBantuanBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableSipekaEdgeToEdge()
        binding = ActivityBantuanBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupSipekaToolbar(getString(R.string.title_bantuan), onBack = { finish() })
        binding.root.applySystemBarInsets(bottom = true)

        buildFaq()
        binding.btnHubungi.setOnClickListener { sendEmailToDeveloper() }
    }

    /** Buat satu kartu FAQ untuk tiap pasangan pertanyaan dan jawaban. */
    private fun buildFaq() {
        val questions = resources.getStringArray(R.array.faq_questions)
        val answers = resources.getStringArray(R.array.faq_answers)

        questions.forEachIndexed { index, question ->
            val item = ItemFaqBinding.inflate(layoutInflater, binding.faqContainer, false)
            item.tvQuestion.text = question
            item.tvAnswer.text = answers.getOrElse(index) { "" }
            item.faqRoot.setOnClickListener { toggleAnswer(item) }
            binding.faqContainer.addView(item.root)
        }
    }

    /** Buka atau tutup jawaban, panah ikut berputar. */
    private fun toggleAnswer(item: ItemFaqBinding) {
        val open = item.tvAnswer.visibility == View.VISIBLE
        item.tvAnswer.visibility = if (open) View.GONE else View.VISIBLE
        item.ivArrow.animate().rotation(if (open) 90f else 270f).setDuration(150).start()
    }

    /** Buka aplikasi email dengan alamat developer terisi. */
    private fun sendEmailToDeveloper() {
        try {
            startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + getString(R.string.dev_email))))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.dev_link_error, Toast.LENGTH_SHORT).show()
        }
    }
}
