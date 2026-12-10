package com.example.tns_tango.core.session

import android.content.Context
import android.content.SharedPreferences

/** Sesi lokal SIPEKA. Token disimpan di SharedPreferences privat aplikasi. */
class SessionManager(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    fun saveLogin(username: String, role: String = ROLE_PETANI, accessToken: String = "", userId: String = "", refreshToken: String = "") {
        prefs.edit().putBoolean(KEY_IS_LOGIN,true).putString(KEY_USERNAME,username).putString(KEY_ROLE,role)
            .putString(KEY_ACCESS_TOKEN,accessToken).putString(KEY_USER_ID,userId).putString(KEY_REFRESH_TOKEN,refreshToken).apply()
    }
    fun isLoggedIn() = prefs.getBoolean(KEY_IS_LOGIN,false)
    fun getUsername() = prefs.getString(KEY_USERNAME,"") ?: ""
    fun getRole() = prefs.getString(KEY_ROLE,ROLE_PETANI) ?: ROLE_PETANI
    fun isOwner() = getRole() == ROLE_OWNER
    fun getAccessToken() = prefs.getString(KEY_ACCESS_TOKEN,"") ?: ""
    fun getUserId() = prefs.getString(KEY_USER_ID,"") ?: ""
    fun logout() { prefs.edit().clear().apply() }
    companion object {
        const val PREF_NAME="sipeka_session"; const val KEY_IS_LOGIN="isLogin"; const val KEY_USERNAME="username"; const val KEY_ROLE="role"
        const val ROLE_OWNER="OWNER"; const val ROLE_PETANI="PETANI"
        private const val KEY_ACCESS_TOKEN="access_token"; private const val KEY_USER_ID="user_id"; private const val KEY_REFRESH_TOKEN="refresh_token"
    }
}
