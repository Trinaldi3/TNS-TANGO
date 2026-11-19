package com.example.tns_tango.core.ui

import android.content.Context
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import android.text.InputType
import android.widget.Toast
import com.example.tns_tango.R
import com.example.tns_tango.core.config.PremiConfig
import com.example.tns_tango.core.session.SessionManager
import com.example.tns_tango.feature.panen.JenisLahan
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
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
    fun showRincianPremiDialog(context: Context, onChanged: (() -> Unit)? = null) {
        val isOwner = SessionManager(context).isOwner()
        val tariff = PremiConfig.tarif(context)
        val fine = PremiConfig.denda(context)

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 20), dp(context, 14), dp(context, 20), dp(context, 14))
        }

        if (!isOwner) {
            container.addView(TextView(context).apply {
                text = "Hanya lihat. Perubahan tarif dan premi dilakukan oleh Pengelola."
                textSize = 12f
                setTextColor(ContextCompat.getColor(context, R.color.sipeka_neutral_500))
                setPadding(0, 0, 0, dp(context, 10))
            })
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

        val icons = mapOf(
            JenisLahan.DATAR to "🌿 Lahan Datar",
            JenisLahan.MIRING to "⛰️ Lahan Miring / Bukit",
            JenisLahan.GAMBUT to "🌾 Lahan Gambut",
            JenisLahan.RAWA to "🌊 Lahan Rawa"
        )
        JenisLahan.values().forEach { lahan ->
            val k = PremiConfig.koefisien(context, lahan)
            coefRow(icons[lahan] ?: lahan.label, String.format(Locale("id", "ID"), "%.2fx", k), PremiConfig.premiLabel(k))
        }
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
        val kMiring = PremiConfig.koefisien(context, JenisLahan.MIRING)
        val upahKotorEx = Math.round(500 * tariff * kMiring)
        val dendaEx = 2 * fine
        val upahBersihEx = upahKotorEx - dendaEx
        val exampleText = "Panen 500 kg di Lahan Miring (${String.format(Locale("id", "ID"), "%.2f", kMiring)}x) & 2 janjang mentah:\n" +
                "• Upah Kotor: 500 × ${formatRupiah(tariff)} × ${String.format(Locale("id", "ID"), "%.2f", kMiring)} = ${formatRupiah(upahKotorEx)}\n" +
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

        val builder = MaterialAlertDialogBuilder(context)
            .setTitle("Rincian Premi & Komponen Upah")
            .setView(scroll)
            .setPositiveButton("Tutup", null)
        if (isOwner) {
            builder.setNeutralButton("Ubah") { _, _ ->
                showEditPremiDialog(context) {
                    onChanged?.invoke()
                    showRincianPremiDialog(context, onChanged)
                }
            }
        }
        builder.show()
    }

    /**
     * Dialog ubah tarif, denda, dan koefisien lahan. Hanya untuk Owner.
     * [onSaved] dipanggil setelah data tersimpan.
     */
    fun showEditPremiDialog(context: Context, onSaved: () -> Unit) {
        if (!SessionManager(context).isOwner()) {
            Toast.makeText(context, "Hanya Pengelola yang dapat mengubah rincian premi.", Toast.LENGTH_LONG).show()
            return
        }
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 20), dp(context, 12), dp(context, 20), dp(context, 4))
        }

        fun section(title: String) = TextView(context).apply {
            text = title
            textSize = 11f
            setTextColor(ContextCompat.getColor(context, R.color.sipeka_neutral_500))
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(0, dp(context, 6), 0, dp(context, 8))
        }

        fun field(hintText: String, valueText: String, decimal: Boolean, prefixStr: String? = null, suffixStr: String? = null)
                : Pair<TextInputLayout, TextInputEditText> {
            val input = TextInputEditText(context).apply {
                inputType = if (decimal) InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                            else InputType.TYPE_CLASS_NUMBER
                setText(valueText)
                textSize = 15f
            }
            val layout = TextInputLayout(context).apply {
                hint = hintText
                prefixStr?.let { prefixText = it }
                suffixStr?.let { suffixText = it }
                boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
                val r = dp(context, 12).toFloat()
                setBoxCornerRadii(r, r, r, r)
                addView(input)
            }
            container.addView(layout, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(context, 10) })
            return layout to input
        }

        container.addView(section("TARIF & DENDA"))
        val (tarifLayout, tarifInput) = field("Tarif per kg", PremiConfig.tarif(context).toString(), false, prefixStr = "Rp ")
        val (dendaLayout, dendaInput) = field("Denda per janjang mentah", PremiConfig.denda(context).toString(), false, prefixStr = "Rp ")

        container.addView(section("KOEFISIEN KONDISI LAHAN (1,00 = standar)"))
        val coefFields = JenisLahan.values().associateWith { lahan ->
            field("Lahan ${lahan.label}", String.format(Locale("id", "ID"), "%.2f", PremiConfig.koefisien(context, lahan)), true, suffixStr = "x")
        }

        container.addView(TextView(context).apply {
            text = "Perubahan berlaku untuk input panen berikutnya. Catatan panen lama tidak berubah."
            textSize = 12f
            setTextColor(ContextCompat.getColor(context, R.color.sipeka_green_700))
            setPadding(0, dp(context, 2), 0, dp(context, 6))
        })

        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle("Ubah Rincian Premi")
            .setView(android.widget.ScrollView(context).apply { addView(container) })
            .setNegativeButton("Batal", null)
            .setNeutralButton("Reset default", null)
            .setPositiveButton("Simpan", null)
            .create()

        // Listener dipasang manual agar dialog tidak menutup saat input belum valid.
        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                var valid = true
                tarifLayout.error = null; dendaLayout.error = null
                coefFields.values.forEach { it.first.error = null }

                val tarif = tarifInput.text?.toString()?.trim()?.toLongOrNull()
                if (tarif == null || tarif <= 0) { tarifLayout.error = "Isi tarif lebih dari 0"; valid = false }
                val denda = dendaInput.text?.toString()?.trim()?.toLongOrNull()
                if (denda == null || denda < 0) { dendaLayout.error = "Isi denda 0 atau lebih"; valid = false }

                val coefs = mutableMapOf<JenisLahan, Double>()
                coefFields.forEach { (lahan, pair) ->
                    val v = pair.second.text?.toString()?.trim()?.replace(',', '.')?.toDoubleOrNull()
                    if (v == null || v < 0.5 || v > 3.0) {
                        pair.first.error = "Isi angka 0,50 sampai 3,00"; valid = false
                    } else coefs[lahan] = v
                }
                if (!valid) return@setOnClickListener

                PremiConfig.save(context, tarif!!, denda!!, coefs)
                Toast.makeText(context, "Rincian premi diperbarui", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
                onSaved()
            }
            dialog.getButton(android.app.AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                MaterialAlertDialogBuilder(context)
                    .setTitle("Kembalikan ke default?")
                    .setMessage("Tarif Rp 3.500/kg, denda Rp 5.000/janjang, dan koefisien lahan standar akan dipulihkan.")
                    .setNegativeButton("Batal", null)
                    .setPositiveButton("Reset") { _, _ ->
                        PremiConfig.resetDefault(context)
                        Toast.makeText(context, "Dikembalikan ke default", Toast.LENGTH_SHORT).show()
                        dialog.dismiss()
                        onSaved()
                    }
                    .show()
            }
        }
        dialog.show()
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
