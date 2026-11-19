package com.example.tns_tango.feature.riwayat

import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.tns_tango.R

/** Warna badge status pembayaran; dipakai daftar riwayat dan halaman detail. */
fun TextView.applyPaymentStatus(status: String) {
    text = status
    val (bg, fg) = when (status) {
        RiwayatItem.STATUS_SUDAH_DIBAYAR -> R.drawable.bg_badge_validated to R.color.sipeka_white
        RiwayatItem.STATUS_PENDING -> R.drawable.bg_badge_pending to R.color.sipeka_yellow_700
        RiwayatItem.STATUS_DITOLAK -> R.drawable.bg_badge_rejected to R.color.sipeka_red_600
        else -> R.drawable.bg_badge_unpaid to R.color.sipeka_neutral_700
    }
    setBackgroundResource(bg)
    setTextColor(ContextCompat.getColor(context, fg))
}
