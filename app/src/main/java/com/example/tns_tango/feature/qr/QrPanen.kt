package com.example.tns_tango.feature.qr

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.provider.MediaStore
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

/** Format isi QR bukti panen dan pembuatan gambarnya (ZXing). */
object QrPanen {
    private const val PREFIX = "SIPEKA:PANEN:"

    fun isi(idPanen: String) = PREFIX + idPanen

    /** Id panen dari teks QR, atau null jika bukan QR SIPEKA. */
    fun bacaId(teks: String): String? =
        teks.takeIf { it.startsWith(PREFIX) }?.removePrefix(PREFIX)?.takeIf { it.isNotBlank() }

    /** Simpan QR sebagai PNG di Galeri, folder Pictures/SIPEKA. */
    fun simpanKeGaleri(context: Context, idPanen: String): Boolean = runCatching {
        val resolver = context.contentResolver
        val info = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "QR_Panen_${idPanen.take(8)}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/SIPEKA")
        }
        val uri = checkNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, info))
        try {
            checkNotNull(resolver.openOutputStream(uri)).use {
                check(buatBitmap(isi(idPanen)).compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
    }.isSuccess

    fun buatBitmap(teks: String, ukuran: Int = 720): Bitmap {
        val matrix = QRCodeWriter().encode(teks, BarcodeFormat.QR_CODE, ukuran, ukuran)
        val pixels = IntArray(ukuran * ukuran) { i ->
            if (matrix.get(i % ukuran, i / ukuran)) Color.BLACK else Color.WHITE
        }
        return Bitmap.createBitmap(pixels, ukuran, ukuran, Bitmap.Config.ARGB_8888)
    }
}
