package com.example.tns_tango.feature.website

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.example.tns_tango.R
import com.example.tns_tango.core.session.SessionManager
import com.example.tns_tango.core.ui.applySystemBarInsets
import com.example.tns_tango.core.ui.enableSipekaEdgeToEdge
import com.example.tns_tango.core.ui.setupSipekaToolbar
import com.example.tns_tango.databinding.ActivityWebviewBinding

/**
 * Halaman Website Sawit (WebView), dibuka dari menu di tab Profil.
 * Menggantikan WebsiteFragment yang dulu menjadi tab Bottom Navigation.
 * File: app/src/main/java/com/example/tns_tango/feature/website/WebViewActivity.kt
 *
 * Alur kode:
 * onCreate -> setupSipekaToolbar -> setupWebView() -> loadUrl(sipeka_web_url)
 *   gagal memuat -> onReceivedError -> showError(true) -> tombol "Coba lagi" -> reload()
 * Tombol back / panah Toolbar: mundur satu halaman web dulu, jika sudah di awal baru menutup halaman.
 * Mode hemat data (Pengaturan) -> blockNetworkImage = true.
 */
class WebViewActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWebviewBinding

    private var hasError = false
    private var lastUrl: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableSipekaEdgeToEdge()
        binding = ActivityWebviewBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupSipekaToolbar(getString(R.string.title_web_activity))
        binding.root.applySystemBarInsets(bottom = true)

        lastUrl = getString(R.string.sipeka_web_url)
        setupWebView()
        setupBackNavigation()
        binding.btnRetry.setOnClickListener { reload() }

        // Pulihkan riwayat halaman setelah layar diputar; kalau tidak ada, muat halaman awal
        val restored = savedInstanceState?.let { binding.webView.restoreState(it) }
        if (restored == null) binding.webView.loadUrl(lastUrl)
    }

    /** Konfigurasi WebView: JavaScript, zoom, hemat data, indikator loading, dan penanganan error. */
    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        binding.webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            blockNetworkImage = SessionManager(this@WebViewActivity).isDataSaver()
        }

        binding.webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                hasError = false
                if (!url.isNullOrEmpty()) lastUrl = url
                binding.progressBar.visibility = View.VISIBLE
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                binding.progressBar.visibility = View.GONE
                showError(hasError)
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError
            ) {
                super.onReceivedError(view, request, error)
                if (request.isForMainFrame) {
                    hasError = true
                    showError(true)
                }
            }
        }

        binding.webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                binding.progressBar.progress = newProgress
                binding.progressBar.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
            }
        }
    }

    /** Back sistem dan panah Toolbar: mundur di riwayat web dulu, baru menutup halaman. */
    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.webView.canGoBack()) {
                    binding.webView.goBack()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    /** Muat ulang halaman terakhir (tombol "Coba lagi"). */
    private fun reload() {
        hasError = false
        showError(false)
        binding.webView.loadUrl(lastUrl)
    }

    /** Tampilkan layar error (true) atau halaman web (false). */
    private fun showError(show: Boolean) {
        binding.layoutError.visibility = if (show) View.VISIBLE else View.GONE
        binding.webView.visibility = if (show) View.INVISIBLE else View.VISIBLE
    }

    /** Simpan riwayat halaman WebView saat layar diputar. */
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        binding.webView.saveState(outState)
    }

    /** Hentikan dan hancurkan WebView agar tidak bocor. */
    override fun onDestroy() {
        binding.webView.apply {
            stopLoading()
            destroy()
        }
        super.onDestroy()
    }
}
