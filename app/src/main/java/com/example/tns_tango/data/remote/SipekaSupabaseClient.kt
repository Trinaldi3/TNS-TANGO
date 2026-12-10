package com.example.tns_tango.data.remote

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

    private fun request(path: String, method: String, token: String? = null, body: JSONObject? = null, prefer: String? = null): String {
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
                throw IllegalStateException("Supabase HTTP $code: ${message.ifBlank { response }}")
            }
            return response
        } finally { connection.disconnect() }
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

    private fun enc(value: String) = URLEncoder.encode(value, "UTF-8")
    private fun rupiahNumber(value: String): Long = value.filter { it.isDigit() }.toLongOrNull() ?: 0L
}
