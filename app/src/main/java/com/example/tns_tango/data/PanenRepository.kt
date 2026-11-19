package com.example.tns_tango.data

import android.content.Context
import com.example.tns_tango.feature.panen.BuktiPanenData
import com.example.tns_tango.feature.riwayat.RiwayatItem
import com.example.tns_tango.feature.riwayat.RiwayatPanenStore

/**
 * Kontrak data SIPEKA. UI bergantung pada interface ini, bukan format penyimpanan.
 * Saat backend Laravel siap, implementasi remote dapat menggantikan LocalPanenRepository.
 */
interface PanenRepository {
    fun getAll(): List<RiwayatItem>
    fun getById(id: String): RiwayatItem?
    fun save(data: BuktiPanenData): RiwayatItem
}

/** Implementasi lokal untuk demo/offline; data tersimpan pada internal storage aplikasi. */
class LocalPanenRepository(context: Context) : PanenRepository {
    private val appContext = context.applicationContext
    override fun getAll(): List<RiwayatItem> = RiwayatPanenStore.getAll(appContext)
    override fun getById(id: String): RiwayatItem? = RiwayatPanenStore.getById(appContext, id)
    override fun save(data: BuktiPanenData): RiwayatItem = RiwayatPanenStore.save(appContext, data)
}

/** Satu titik pemilihan sumber data; ganti implementasi di sini saat API tersedia. */
object PanenRepositoryProvider {
    fun create(context: Context): PanenRepository = LocalPanenRepository(context)
}
