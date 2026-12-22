package com.example.tns_tango.feature.profile

import androidx.annotation.StringRes
import com.example.tns_tango.R

/** Hasil validasi form Edit Profil. Nilai null berarti kolom tersebut valid. */
data class EditProfilErrors(
    @StringRes val nama: Int?,
    @StringRes val username: Int?,
    @StringRes val hp: Int?
) {
    val hasError: Boolean get() = nama != null || username != null || hp != null
}

/** Hasil validasi form Ubah Kata Sandi. Nilai null berarti kolom tersebut valid. */
data class UbahPasswordErrors(
    @StringRes val lama: Int?,
    @StringRes val baru: Int?,
    @StringRes val ulang: Int?
) {
    val hasError: Boolean get() = lama != null || baru != null || ulang != null
}

/**
 * Aturan validasi untuk Edit Profil dan Ubah Kata Sandi. Murni logika, tanpa tampilan.
 * File: app/src/main/java/com/example/tns_tango/feature/profile/ProfileValidator.kt
 *
 * Dipanggil oleh: EditProfilActivity (validateEdit) dan UbahPasswordActivity (validatePassword).
 */
object ProfileValidator {

    const val MIN_PASSWORD_LENGTH = 6
    private const val HP_MIN = 10
    private const val HP_MAX = 14

    /**
     * Validasi Edit Profil:
     * - nama wajib diisi
     * - username wajib diisi dan tanpa spasi
     * - no. HP boleh kosong; jika diisi harus angka 10-14 digit
     */
    fun validateEdit(nama: String, username: String, hp: String): EditProfilErrors {
        val namaError = if (nama.isBlank()) R.string.edit_err_wajib else null
        val usernameError = when {
            username.isEmpty() -> R.string.edit_err_wajib
            username.any { it.isWhitespace() } -> R.string.edit_err_username_spasi
            else -> null
        }
        val hpError = if (hp.isNotEmpty() && !(hp.all { it.isDigit() } && hp.length in HP_MIN..HP_MAX)) {
            R.string.edit_err_hp
        } else null
        return EditProfilErrors(namaError, usernameError, hpError)
    }

    /**
     * Validasi Ubah Kata Sandi:
     * - password lama wajib diisi
     * - password baru minimal [MIN_PASSWORD_LENGTH] karakter dan berbeda dari yang lama
     * - ulangi password harus sama dengan password baru
     */
    fun validatePassword(lama: String, baru: String, ulang: String): UbahPasswordErrors {
        val lamaError = if (lama.isEmpty()) R.string.pw_err_wajib else null
        val baruError = when {
            baru.isEmpty() -> R.string.pw_err_wajib
            baru.length < MIN_PASSWORD_LENGTH -> R.string.pw_err_pendek
            baru == lama -> R.string.pw_err_sama
            else -> null
        }
        val ulangError = if (ulang != baru) R.string.pw_err_tidak_cocok else null
        return UbahPasswordErrors(lamaError, baruError, ulangError)
    }
}
