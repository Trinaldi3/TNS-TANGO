package com.example.tns_tango.core.session

import android.content.Context
import android.content.SharedPreferences
import com.example.tns_tango.data.remote.SipekaSupabaseClient

/**
 * Sesi lokal SIPEKA. Token disimpan di SharedPreferences privat aplikasi.
 * File: app/src/main/java/com/example/tns_tango/core/session/SessionManager.kt
 *
 * Pertemuan 15: ditambah nama tampilan (saveDisplayName / getDisplayName) dan
 * pengaturan aplikasi (hemat data WebView, konfirmasi keluar) untuk halaman Pengaturan.
 */
class SessionManager(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    init { SipekaSupabaseClient.session = this }

    fun getRefreshToken() = prefs.getString(KEY_REFRESH_TOKEN, "") ?: ""
    fun saveTokens(accessToken: String, refreshToken: String) {
        prefs.edit().putString(KEY_ACCESS_TOKEN, accessToken).putString(KEY_REFRESH_TOKEN, refreshToken).apply()
    }

    fun saveLogin(username: String, role: String = ROLE_PETANI, accessToken: String = "", userId: String = "", refreshToken: String = "") {
        prefs.edit().putBoolean(KEY_IS_LOGIN, true).putString(KEY_USERNAME, username).putString(KEY_ROLE, role)
            .putString(KEY_ACCESS_TOKEN, accessToken).putString(KEY_USER_ID, userId).putString(KEY_REFRESH_TOKEN, refreshToken).apply()
    }

    fun isLoggedIn() = prefs.getBoolean(KEY_IS_LOGIN, false)
    fun getUsername() = prefs.getString(KEY_USERNAME, "") ?: ""
    fun getRole() = prefs.getString(KEY_ROLE, ROLE_PETANI) ?: ROLE_PETANI
    fun isOwner() = getRole() == ROLE_OWNER
    fun getAccessToken() = prefs.getString(KEY_ACCESS_TOKEN, "") ?: ""
    fun getUserId() = prefs.getString(KEY_USER_ID, "") ?: ""

    /** Nama lengkap hasil edit profil; kosong jika belum pernah dimuat dari Supabase. */
    fun saveDisplayName(name: String) { prefs.edit().putString(KEY_DISPLAY_NAME, name).apply() }
    fun getDisplayName() = prefs.getString(KEY_DISPLAY_NAME, "") ?: ""

    /** Pengaturan: matikan gambar di halaman Website supaya hemat kuota. */
    fun isDataSaver() = prefs.getBoolean(KEY_DATA_SAVER, false)
    fun setDataSaver(value: Boolean) { prefs.edit().putBoolean(KEY_DATA_SAVER, value).apply() }

    /** Pengaturan: tampilkan dialog konfirmasi sebelum keluar (default aktif). */
    fun isConfirmLogout() = prefs.getBoolean(KEY_CONFIRM_LOGOUT, true)
    fun setConfirmLogout(value: Boolean) { prefs.edit().putBoolean(KEY_CONFIRM_LOGOUT, value).apply() }

    /** Hapus sesi login, tetapi pengaturan aplikasi (hemat data, konfirmasi keluar) tetap dipertahankan. */
    fun logout() {
        val dataSaver = isDataSaver()
        val confirmLogout = isConfirmLogout()
        prefs.edit().clear().putBoolean(KEY_DATA_SAVER, dataSaver).putBoolean(KEY_CONFIRM_LOGOUT, confirmLogout).apply()
    }

    companion object {
        const val PREF_NAME = "sipeka_session"
        const val KEY_IS_LOGIN = "isLogin"
        const val KEY_USERNAME = "username"
        const val KEY_ROLE = "role"
        const val ROLE_OWNER = "OWNER"
        const val ROLE_PETANI = "PETANI"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_DISPLAY_NAME = "display_name"
        private const val KEY_DATA_SAVER = "data_saver"
        private const val KEY_CONFIRM_LOGOUT = "confirm_logout"
    }
}
