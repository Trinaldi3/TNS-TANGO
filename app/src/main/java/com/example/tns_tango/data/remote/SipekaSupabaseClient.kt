package com.example.tns_tango.data.remote

import com.example.tns_tango.core.session.SessionManager
import com.example.tns_tango.feature.panen.BuktiPanenData
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate

/** REST client SIPEKA. Panggil seluruh fungsi jaringan dari background thread. */
object SipekaSupabaseClient {
    data class AuthResult(val accessToken: String, val refreshToken: String, val userId: String, val email: String, val role: String = "PETANI")
    data class PanenRow(
        val id: String, val userId: String, val namaPemanen: String, val tanggal: String, val beratKg: String,
        val jenisLahan: String, val koefisien: String, val janjangMentah: Int,
        val tarifPerKg: String, val dendaPerJanjang: String,
        val upahKotor: String, val totalDenda: String, val upahBersih: String,
        val status: String, val localId: String
    )
    data class PaymentRow(
        val id: String, val userId: String, val panenId: String, val namaPemanen: String, val tanggal: String,
        val jumlah: String, val status: String, val metode: String, val catatan: String, val updatedAt: String
    )

    /** Data profil satu pengguna dari tabel public.users (halaman Profil dan Edit Profil). */
    data class ProfileRow(
        val namaLengkap: String, val username: String, val email: String,
        val role: String, val noHp: String, val alamat: String
    )

    /** Satu pengumuman dari Owner (tabel public.pengumuman). */
    data class PengumumanRow(val id: String, val judul: String, val isi: String, val penulis: String, val createdAt: String)

    /** Satu pengajuan potongan pupuk dari Petani (tabel public.pengajuan). */
    data class PengajuanRow(
        val id: String, val nama: String, val jumlah: Long, val catatan: String,
        val status: String, val catatanOwner: String, val createdAt: String
    )

    /** Diisi otomatis oleh SessionManager, dipakai untuk memperbarui token yang kedaluwarsa. */
    @Volatile var session: SessionManager? = null

    private fun request(path: String, method: String, token: String? = null, body: JSONObject? = null, prefer: String? = null, bolehUlang: Boolean = true): String {
        SupabaseConfig.validate()
        val connection = (URL(path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15000
            readTimeout = 20000
            setRequestProperty("apikey", SupabaseConfig.PUBLISHABLE_KEY)
            setRequestProperty("Accept", "application/json")
            token?.let { setRequestProperty("Authorization", "Bearer $it") }
            if (prefer != null) setRequestProperty("Prefer", prefer)
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.use { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() }.orEmpty()
            if (code !in 200..299) {
                val message = runCatching { JSONObject(response).optString("message") }.getOrDefault(response)
                // Access token Supabase punya masa berlaku: perbarui, lalu ulangi permintaan satu kali.
                if (bolehUlang && code == 401 && token != null && message.contains("JWT expired", ignoreCase = true)) {
                    refreshAccessToken(token)?.let { baru ->
                        return request(path, method, baru, body, prefer, bolehUlang = false)
                    }
                    throw IllegalStateException("Sesi berakhir. Silakan keluar lalu login kembali.")
                }
                throw IllegalStateException("Supabase HTTP $code: ${message.ifBlank { response }}")
            }
            return response
        } finally { connection.disconnect() }
    }

    /** Tukar refresh token dengan access token baru; null jika gagal. */
    @Synchronized
    private fun refreshAccessToken(tokenLama: String): String? {
        val s = session ?: return null
        if (!s.isLoggedIn()) return null
        // Sudah diperbarui oleh permintaan lain
        val tersimpan = s.getAccessToken()
        if (tersimpan.isNotBlank() && tersimpan != tokenLama) return tersimpan
        val refresh = s.getRefreshToken()
        if (refresh.isBlank()) return null
        return runCatching {
            val json = JSONObject(request("${SupabaseConfig.AUTH_URL}/token?grant_type=refresh_token", "POST",
                body = JSONObject().put("refresh_token", refresh)))
            val access = json.getString("access_token")
            s.saveTokens(access, json.getString("refresh_token"))
            access
        }.getOrNull()
    }

    fun register(name: String, username: String, email: String, password: String): AuthResult {
        val payload = JSONObject().put("email", email).put("password", password)
            .put("data", JSONObject().put("nama_lengkap", name).put("username", username).put("role", "PETANI"))
        val json = JSONObject(request("${SupabaseConfig.AUTH_URL}/signup", "POST", body = payload))
        val user = json.optJSONObject("user") ?: throw IllegalStateException("Registrasi belum menghasilkan user. Periksa verifikasi email.")
        return AuthResult(json.optString("access_token"), json.optString("refresh_token"), user.optString("id"), user.optString("email", email))
    }

    fun login(identifier: String, password: String): AuthResult {
        val email = identifier.trim()
        require(email.contains("@")) { "Login Supabase menggunakan email. Masukkan alamat email yang didaftarkan." }
        val json = JSONObject(request("${SupabaseConfig.AUTH_URL}/token?grant_type=password", "POST",
            body = JSONObject().put("email", email).put("password", password)))
        val user = json.getJSONObject("user")
        val token = json.getString("access_token")
        val profile = JSONArray(request("${SupabaseConfig.REST_URL}/users?select=role&id=eq.${user.getString("id")}", "GET", token))
        val role = if (profile.length() > 0) profile.getJSONObject(0).optString("role", "PETANI") else "PETANI"
        return AuthResult(token, json.optString("refresh_token"), user.getString("id"), user.optString("email", email), role)
    }

    fun createPanen(userId: String, token: String, data: BuktiPanenData, tarif: Long, dendaPerJanjang: Long, koefisien: Double, localId: String = "") {
        val body = JSONObject()
            .put("user_id", userId)
            .put("nama_pemanen", data.namaPemanen)
            .put("tanggal", LocalDate.now().toString())
            .put("berat_kg", data.beratKg.replace(',', '.').toBigDecimal())
            .put("jenis_lahan", data.jenisLahan)
            .put("koefisien_lahan", koefisien)
            .put("jumlah_janjang_mentah", data.jumlahJanjangMentah)
            .put("tarif_per_kg", tarif)
            .put("denda_per_janjang", dendaPerJanjang)
            .put("upah_kotor", rupiahNumber(data.upahKotor))
            .put("total_denda", rupiahNumber(data.totalDenda))
            .put("upah_bersih", rupiahNumber(data.upahBersih))
            .put("status_pembayaran", data.status)
            .put("local_id", localId)
        request("${SupabaseConfig.REST_URL}/panen", "POST", token, body, "return=minimal")
    }

    /** Petani: hanya baris miliknya (RLS). Owner: seluruh panen (policy owner di 04_PINDAH_CRUD_ROLE.sql). */
    fun listPanen(token: String): List<PanenRow> {
        val arr = JSONArray(request("${SupabaseConfig.REST_URL}/panen?select=*&order=created_at.desc", "GET", token))
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            PanenRow(
                o.getString("id"), o.optString("user_id"), o.optString("nama_pemanen"), o.optString("tanggal"),
                o.optString("berat_kg"), o.optString("jenis_lahan"), o.optString("koefisien_lahan"),
                o.optInt("jumlah_janjang_mentah", 0), o.optString("tarif_per_kg"), o.optString("denda_per_janjang"),
                o.optString("upah_kotor"), o.optString("total_denda"), o.optString("upah_bersih"),
                o.optString("status_pembayaran", "Belum Dibayar"),
                if (o.isNull("local_id")) "" else o.optString("local_id")
            )
        }
    }

    // ---------------------------------------------------------------- CRUD 1 (PETANI): panen

    /** Update oleh Petani: berat, jenis lahan, janjang mentah. Nilai upah dihitung di aplikasi. */
    fun updatePanen(
        token: String, id: String, berat: String, lahan: String, koefisien: Double, janjang: Int,
        upahKotor: Long, totalDenda: Long, upahBersih: Long
    ) {
        val body = JSONObject().put("berat_kg", berat.replace(',', '.').toBigDecimal())
            .put("jenis_lahan", lahan).put("koefisien_lahan", koefisien)
            .put("jumlah_janjang_mentah", janjang)
            .put("upah_kotor", upahKotor).put("total_denda", totalDenda).put("upah_bersih", upahBersih)
        request("${SupabaseConfig.REST_URL}/panen?id=eq.${enc(id)}", "PATCH", token, body, "return=minimal")
    }

    fun deletePanen(token: String, id: String) {
        request("${SupabaseConfig.REST_URL}/panen?id=eq.${enc(id)}", "DELETE", token, prefer = "return=minimal")
    }

    // ---------------------------------------------------------------- CRUD 2 (OWNER): pembayaran

    fun listPayments(token: String): List<PaymentRow> {
        val url = "${SupabaseConfig.REST_URL}/pembayaran?select=*&order=created_at.desc"
        val arr = JSONArray(request(url, "GET", token))
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            PaymentRow(
                o.getString("id"), o.optString("user_id"), o.optString("panen_id"), o.optString("nama_pemanen"),
                o.optString("tanggal_pembayaran"), o.optString("jumlah_bayar"), o.optString("status"),
                o.optString("metode"), if (o.isNull("catatan")) "" else o.optString("catatan"), o.optString("updated_at")
            )
        }
    }

    /** user_id pembayaran = pemilik panen (petani), supaya petani ikut melihat status bayarnya. */
    fun createPayment(token: String, panen: PanenRow, amount: String, status: String, method: String, note: String) {
        val body = JSONObject().put("user_id", panen.userId).put("panen_id", panen.id).put("nama_pemanen", panen.namaPemanen)
            .put("tanggal_pembayaran", LocalDate.now().toString()).put("jumlah_bayar", amount.toBigDecimal())
            .put("status", status).put("metode", method.ifBlank { "Tunai" }).put("catatan", note)
        request("${SupabaseConfig.REST_URL}/pembayaran", "POST", token, body, "return=minimal")
    }

    fun updatePayment(token: String, id: String, amount: String, status: String, method: String, note: String) {
        val body = JSONObject().put("jumlah_bayar", amount.toBigDecimal()).put("status", status)
            .put("metode", method.ifBlank { "Tunai" }).put("catatan", note)
        request("${SupabaseConfig.REST_URL}/pembayaran?id=eq.${enc(id)}", "PATCH", token, body, "return=minimal")
    }

    fun deletePayment(token: String, id: String) {
        request("${SupabaseConfig.REST_URL}/pembayaran?id=eq.${enc(id)}", "DELETE", token, prefer = "return=minimal")
    }

    // ---------------------------------------------------------------- Profil pengguna (Pertemuan 15)

    /** Ambil profil milik pengguna yang sedang login (RLS: hanya barisnya sendiri). */
    fun getProfile(token: String, userId: String): ProfileRow {
        val arr = JSONArray(request("${SupabaseConfig.REST_URL}/users?select=*&id=eq.${enc(userId)}", "GET", token))
        require(arr.length() > 0) { "Data profil tidak ditemukan" }
        val o = arr.getJSONObject(0)
        fun text(key: String) = if (o.isNull(key)) "" else o.optString(key)
        return ProfileRow(text("nama_lengkap"), text("username"), text("email"), text("role").ifBlank { "PETANI" }, text("no_hp"), text("alamat"))
    }

    /** Simpan perubahan profil. Kolom role sengaja tidak dikirim (dilindungi trigger di Supabase). */
    fun updateProfile(token: String, userId: String, nama: String, username: String, noHp: String, alamat: String) {
        val body = JSONObject().put("nama_lengkap", nama).put("username", username)
            .put("no_hp", noHp).put("alamat", alamat)
        request("${SupabaseConfig.REST_URL}/users?id=eq.${enc(userId)}", "PATCH", token, body, "return=minimal")
    }

    /**
     * Ganti password: (1) cek password lama lewat login ulang, (2) kirim password baru dengan token segar.
     * @return sesi baru supaya SessionManager memakai token yang masih berlaku
     */
    fun changePassword(email: String, oldPassword: String, newPassword: String): AuthResult {
        val json = JSONObject(request("${SupabaseConfig.AUTH_URL}/token?grant_type=password", "POST",
            body = JSONObject().put("email", email).put("password", oldPassword)))
        val token = json.getString("access_token")
        request("${SupabaseConfig.AUTH_URL}/user", "PUT", token, JSONObject().put("password", newPassword))
        return AuthResult(token, json.optString("refresh_token"), json.getJSONObject("user").getString("id"), email)
    }

    // ---------------------------------------------------------------- Pengumuman dan Pengajuan (Pertemuan 15)

    /** Semua pengumuman, terbaru di atas. Dibaca Petani dan Owner. */
    fun listPengumuman(token: String): List<PengumumanRow> {
        val arr = JSONArray(request("${SupabaseConfig.REST_URL}/pengumuman?select=*&order=created_at.desc", "GET", token))
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            PengumumanRow(o.str("id"), o.str("judul"), o.str("isi"), o.str("penulis"), o.str("created_at"))
        }
    }

    /** Owner membuat pengumuman (dijaga policy RLS pengumuman_insert_owner). */
    fun createPengumuman(token: String, userId: String, judul: String, isi: String, penulis: String) {
        val body = JSONObject().put("judul", judul).put("isi", isi).put("penulis", penulis).put("created_by", userId)
        request("${SupabaseConfig.REST_URL}/pengumuman", "POST", token, body, "return=minimal")
    }

    /** Owner menghapus pengumuman. */
    fun deletePengumuman(token: String, id: String) {
        request("${SupabaseConfig.REST_URL}/pengumuman?id=eq.${enc(id)}", "DELETE", token)
    }

    /** Petani hanya menerima pengajuan miliknya, Owner menerima semua (diatur RLS di Supabase). */
    fun listPengajuan(token: String): List<PengajuanRow> {
        val arr = JSONArray(request("${SupabaseConfig.REST_URL}/pengajuan?select=*&order=created_at.desc", "GET", token))
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            PengajuanRow(o.str("id"), o.str("nama_pemanen"), o.optLong("jumlah"), o.str("catatan"),
                o.str("status"), o.str("catatan_owner"), o.str("created_at"))
        }
    }

    /** Petani mengajukan potongan pupuk. Status awal otomatis "Menunggu". */
    fun createPengajuan(token: String, userId: String, nama: String, jumlah: Long, catatan: String) {
        val body = JSONObject().put("user_id", userId).put("nama_pemanen", nama)
            .put("jenis", "Potongan Pupuk").put("jumlah", jumlah).put("catatan", catatan)
        request("${SupabaseConfig.REST_URL}/pengajuan", "POST", token, body, "return=minimal")
    }

    /** Owner menyetujui atau menolak pengajuan. */
    fun updatePengajuanStatus(token: String, id: String, status: String, catatanOwner: String) {
        val body = JSONObject().put("status", status).put("catatan_owner", catatanOwner)
        request("${SupabaseConfig.REST_URL}/pengajuan?id=eq.${enc(id)}", "PATCH", token, body, "return=minimal")
    }

    private fun enc(value: String) = URLEncoder.encode(value, "UTF-8")
    private fun rupiahNumber(value: String): Long = value.filter { it.isDigit() }.toLongOrNull() ?: 0L
}

/** Baca teks dari JSON; nilai null menjadi string kosong (optString biasa mengembalikan "null"). */
private fun JSONObject.str(key: String): String = if (isNull(key)) "" else optString(key)
