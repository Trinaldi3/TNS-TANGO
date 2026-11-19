package com.example.tns_tango.feature.owner

import android.content.Context

/**
 * Daftar pemanen yang dikelola Owner. Kunci "workers" di SharedPreferences
 * "sipeka_owner_demo" sama seperti sebelumnya, sehingga dropdown di Input Panen tetap terbaca.
 */
object WorkerStore {
    private const val PREF = "sipeka_owner_demo"
    private const val KEY = "workers"
    val DEFAULTS = listOf("Budi Santoso", "Andi Saputra", "Rahmat Hidayat")

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun all(context: Context): List<String> {
        val p = prefs(context)
        if (!p.contains(KEY)) return DEFAULTS
        return (p.getString(KEY, "") ?: "").lines().map { it.trim() }.filter { it.isNotBlank() }
    }

    sealed class AddResult {
        object Success : AddResult()
        object Blank : AddResult()
        object Duplicate : AddResult()
    }

    /** Tambah pemanen. Daftar bawaan ikut dipertahankan (sebelumnya hilang saat tambah pertama). */
    fun add(context: Context, rawName: String): AddResult {
        val name = rawName.trim().replace(Regex("\\s+"), " ")
        if (name.isBlank()) return AddResult.Blank
        val current = all(context)
        if (current.any { it.equals(name, ignoreCase = true) }) return AddResult.Duplicate
        prefs(context).edit().putString(KEY, (current + name).joinToString("\n")).apply()
        return AddResult.Success
    }
}
