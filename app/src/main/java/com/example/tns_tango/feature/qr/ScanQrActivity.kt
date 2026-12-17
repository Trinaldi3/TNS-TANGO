package com.example.tns_tango.feature.qr

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.example.tns_tango.R
import com.example.tns_tango.core.ui.enableSipekaEdgeToEdge
import com.example.tns_tango.core.ui.setupSipekaToolbar
import com.example.tns_tango.databinding.ActivityScanQrBinding
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

/** Memindai QR bukti panen (CameraX + ML Kit) lalu mengembalikan id panen. */
class ScanQrActivity : AppCompatActivity() {
    private lateinit var binding: ActivityScanQrBinding
    private var cameraProvider: ProcessCameraProvider? = null
    private val executor = Executors.newSingleThreadExecutor()
    private val scanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
    )
    @Volatile private var selesai = false
    private var teksTerakhir = ""

    private val pilihGambar =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) bacaDariGaleri(uri)
        }

    private val izinKamera =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { diizinkan ->
            if (diizinkan) mulaiKamera() else {
                Toast.makeText(this, R.string.qr_izin_ditolak, Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableSipekaEdgeToEdge()
        binding = ActivityScanQrBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupSipekaToolbar(getString(R.string.qr_scan))

        binding.btnGaleri.setOnClickListener { pilihGambar.launch("image/*") }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        ) mulaiKamera() else izinKamera.launch(Manifest.permission.CAMERA)
    }

    private fun mulaiKamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            if (isFinishing || isDestroyed) return@addListener
            try {
                val provider = future.get()
                cameraProvider = provider
                val preview = Preview.Builder().build()
                preview.setSurfaceProvider(binding.previewView.surfaceProvider)
                val analisis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analisis.setAnalyzer(executor, ::analisa)
                provider.unbindAll()
                provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, analisis)
            } catch (_: Exception) {
                Toast.makeText(this, R.string.qr_kamera_gagal, Toast.LENGTH_LONG).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    /** Berjalan di background thread untuk setiap frame kamera. */
    private fun analisa(frame: ImageProxy) {
        frame.use {
            if (selesai) return
            val teks = runCatching {
                val gambar = InputImage.fromBitmap(it.toBitmap(), it.imageInfo.rotationDegrees)
                Tasks.await(scanner.process(gambar)).firstOrNull()?.rawValue
            }.getOrNull() ?: return
            runOnUiThread { tangani(teks) }
        }
    }

    private fun bacaDariGaleri(uri: Uri) {
        val gambar = runCatching { InputImage.fromFilePath(this, uri) }.getOrNull()
        if (gambar == null) {
            Toast.makeText(this, R.string.qr_gambar_gagal, Toast.LENGTH_SHORT).show()
            return
        }
        scanner.process(gambar)
            .addOnSuccessListener(this) { hasil ->
                val teks = hasil.firstOrNull()?.rawValue
                teksTerakhir = ""
                if (teks != null) tangani(teks)
                else Toast.makeText(this, R.string.qr_tidak_ada, Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener(this) {
                Toast.makeText(this, R.string.qr_gambar_gagal, Toast.LENGTH_SHORT).show()
            }
    }

    private fun tangani(teks: String) {
        if (selesai) return
        val id = QrPanen.bacaId(teks)
        if (id == null) {
            if (teks != teksTerakhir) {
                Toast.makeText(this, R.string.qr_bukan_sipeka, Toast.LENGTH_SHORT).show()
            }
            teksTerakhir = teks
            return
        }
        selesai = true
        setResult(RESULT_OK, Intent().putExtra(EXTRA_ID_PANEN, id))
        finish()
    }

    override fun onDestroy() {
        cameraProvider?.unbindAll()
        executor.shutdown()
        scanner.close()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_ID_PANEN = "com.example.tns_tango.extra.ID_PANEN"
    }
}
