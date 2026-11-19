package com.example.tns_tango.core.ui

import android.content.Context
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.tns_tango.R
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.NumberFormat
import java.util.Locale

/**
 * Dialog-dialog interaktif SIPEKA untuk Rincian Premi, Status Sinkronisasi, dan Info Operasional.
 */
object SipekaDialogs {

    private fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    private fun formatRupiah(value: Long): String =
        "Rp " + NumberFormat.getNumberInstance(Locale("id", "ID")).format(value)

    /**
     * Dialog Rincian Premi & Rumus Perhitungan Upah yang lengkap, transparan, dan interaktif.
     */
    fun showRincianPremiDialog(context: Context) {
        val prefs = context.getSharedPreferences("sipeka_owner_demo", Context.MODE_PRIVATE)
        val tariff = prefs.getLong("tariff", 3500L)
        val fine = prefs.getLong("fine", 5000L)

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 20), dp(context, 14), dp(context, 20), dp(context, 14))
        }

        // 1. Header Rumus Perhitungan
        val formulaCard = MaterialCardView(context).apply {
            radius = dp(context, 14).toFloat()
            cardElevation = dp(context, 2).toFloat()
            setCardBackgroundColor(ContextCompat.getColor(context, R.color.sipeka_green_700))
        }
        val formulaBody = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 14), dp(context, 12), dp(context, 14), dp(context, 12))
        }
        formulaBody.addView(TextView(context).apply {
            text = "RUMUS PERHITUNGAN UPAH BERSIH"
            textSize = 10f
            setTextColor(ContextCompat.getColor(context, R.color.sipeka_green_200))
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        })
        formulaBody.addView(TextView(context).apply {
            text = "Upah Bersih = (Berat × Tarif × Koefisien) − (Janjang Mentah × Denda)"
            textSize = 13f
            setTextColor(ContextCompat.getColor(context, R.color.sipeka_lime))
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(0, dp(context, 4), 0, 0)
        })
        formulaCard.addView(formulaBody)
        container.addView(formulaCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(context, 12) })

        // 2. Card Komponen Tarif Saat Ini
        val rateCard = MaterialCardView(context).apply {
            radius = dp(context, 14).toFloat()
            strokeWidth = dp(context, 1)
            strokeColor = ContextCompat.getColor(context, R.color.sipeka_neutral_200)
            setCardBackgroundColor(ContextCompat.getColor(context, R.color.sipeka_white))
        }
        val rateBody = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 14), dp(context, 12), dp(context, 14), dp(context, 12))
        }
        rateBody.addView(TextView(context).apply {
            text = "TARIF & DENDA SAAT INI"
            textSize = 11f
            setTextColor(ContextCompat.getColor(context, R.color.sipeka_neutral_500))
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(context, 8))
        })

        fun rowItem(label: String, valStr: String) {
            val r = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            r.addView(TextView(context).apply {
                text = label
                textSize = 13f
                setTextColor(ContextCompat.getColor(context, R.color.sipeka_neutral_700))
            }, LinearLayout.LayoutParams(0, -2, 1f))
            r.addView(TextView(context).apply {
                text = valStr
                textSize = 13f
                setTextColor(ContextCompat.getColor(context, R.color.sipeka_green_700))
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            })
            rateBody.addView(r, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(context, 4) })
        }

        rowItem("Tarif Dasar Panen", "${formatRupiah(tariff)} / kg")
        rowItem("Denda Janjang Mentah", "${formatRupiah(fine)} / janjang")
        rateCard.addView(rateBody)
        container.addView(rateCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(context, 12) })

        // 3. Card Tabel Koefisien Lahan
        val coefCard = MaterialCardView(context).apply {
            radius = dp(context, 14).toFloat()
            strokeWidth = dp(context, 1)
            strokeColor = ContextCompat.getColor(context, R.color.sipeka_neutral_200)
            setCardBackgroundColor(ContextCompat.getColor(context, R.color.sipeka_white))
        }
        val coefBody = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 14), dp(context, 12), dp(context, 14), dp(context, 12))
        }
        coefBody.addView(TextView(context).apply {
            text = "KOEFISIEN KONDISI LAHAN"
            textSize = 11f
            setTextColor(ContextCompat.getColor(context, R.color.sipeka_neutral_500))
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(context, 8))
        })

        fun coefRow(lahan: String, mult: String, bonus: String) {
            val r = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            r.addView(TextView(context).apply {
                text = lahan
                textSize = 13f
                setTextColor(ContextCompat.getColor(context, R.color.sipeka_neutral_700))
            }, LinearLayout.LayoutParams(0, -2, 1f))
            r.addView(TextView(context).apply {
                text = "$mult ($bonus)"
                textSize = 12f
                setTextColor(ContextCompat.getColor(context, R.color.sipeka_green_700))
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            })
            coefBody.addView(r, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(context, 4) })
        }

        coefRow("🌿 Lahan Datar", "1.0x", "Standar")
        coefRow("⛰️ Lahan Miring / Bukit", "1.2x", "+20% Premi")
        coefRow("🌾 Lahan Gambut", "1.1x", "+10% Premi")
        coefRow("🌊 Lahan Rawa", "1.3x", "+30% Premi")
        coefCard.addView(coefBody)
        container.addView(coefCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(context, 12) })

        // 4. Card Contoh Perhitungan
        val simCard = MaterialCardView(context).apply {
            radius = dp(context, 14).toFloat()
            setCardBackgroundColor(ContextCompat.getColor(context, R.color.sipeka_green_100))
            strokeWidth = dp(context, 1)
            strokeColor = ContextCompat.getColor(context, R.color.sipeka_green_500)
        }
        val simBody = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 14), dp(context, 12), dp(context, 14), dp(context, 12))
        }
        simBody.addView(TextView(context).apply {
            text = "💡 CONTOH SIMULASI HASIL"
            textSize = 11f
            setTextColor(ContextCompat.getColor(context, R.color.sipeka_green_700))
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        })
        val upahKotorEx = (500 * tariff * 1.2).toLong()
        val dendaEx = 2 * fine
        val upahBersihEx = upahKotorEx - dendaEx
        val exampleText = "Panen 500 kg di Lahan Miring (1.2x) & 2 janjang mentah:\n" +
                "• Upah Kotor: 500 × ${formatRupiah(tariff)} × 1.2 = ${formatRupiah(upahKotorEx)}\n" +
                "• Total Denda: 2 × ${formatRupiah(fine)} = -${formatRupiah(dendaEx)}\n" +
                "• Upah Bersih: ${formatRupiah(upahBersihEx)}"
        simBody.addView(TextView(context).apply {
            text = exampleText
            textSize = 12f
            setTextColor(ContextCompat.getColor(context, R.color.sipeka_green_700))
            setPadding(0, dp(context, 4), 0, 0)
        })
        simCard.addView(simBody)
        container.addView(simCard)

        val scroll = android.widget.ScrollView(context).apply { addView(container) }

        MaterialAlertDialogBuilder(context)
            .setTitle("Rincian Premi & Komponen Upah")
            .setView(scroll)
            .setPositiveButton("Tutup", null)
            .show()
    }

    /**
     * Dialog Status Sinkronisasi & Mode Offline.
     */
    fun showSyncStatusDialog(context: Context) {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 20), dp(context, 14), dp(context, 20), dp(context, 14))
        }

        fun statusCard(title: String, desc: String, status: String, badgeColor: Int): MaterialCardView {
            val card = MaterialCardView(context).apply {
                radius = dp(context, 14).toFloat()
                strokeWidth = dp(context, 1)
                strokeColor = ContextCompat.getColor(context, R.color.sipeka_neutral_200)
                setCardBackgroundColor(ContextCompat.getColor(context, R.color.sipeka_white))
            }
            val body = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(context, 14), dp(context, 12), dp(context, 14), dp(context, 12))
            }
            val topRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            topRow.addView(TextView(context).apply {
                text = title
                textSize = 14f
                setTextColor(ContextCompat.getColor(context, R.color.sipeka_green_700))
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }, LinearLayout.LayoutParams(0, -2, 1f))
            topRow.addView(TextView(context).apply {
                text = status
                textSize = 11f
                setTextColor(ContextCompat.getColor(context, R.color.sipeka_white))
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setBackgroundColor(badgeColor)
                setPadding(dp(context, 8), dp(context, 3), dp(context, 8), dp(context, 3))
            })
            body.addView(topRow)
            body.addView(TextView(context).apply {
                text = desc
                textSize = 12f
                setTextColor(ContextCompat.getColor(context, R.color.sipeka_neutral_600))
                setPadding(0, dp(context, 4), 0, 0)
            })
            card.addView(body)
            return card
        }

        val greenBg = ContextCompat.getColor(context, R.color.sipeka_green_700)
        val yellowBg = 0xFFD84315.toInt()

        container.addView(statusCard("Penyimpanan Lokal", "Data panen tersimpan aman di database SQLite perangkat.", "AKTIF", greenBg), LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(context, 10) })
        container.addView(statusCard("Mode Offline", "Fitur pencatatan & rincian upah berfungsi 100% tanpa internet.", "SIAP", greenBg), LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(context, 10) })
        container.addView(statusCard("Koneksi Server", "Backend API belum terhubung. Antrean sinkronisasi akan berjalan otomatis jika API diaktifkan.", "STANDBY", yellowBg))

        MaterialAlertDialogBuilder(context)
            .setTitle("Status Sinkronisasi & Data")
            .setView(container)
            .setPositiveButton("Selesai", null)
            .show()
    }
}
