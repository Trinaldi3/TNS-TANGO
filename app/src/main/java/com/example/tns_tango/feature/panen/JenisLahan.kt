package com.example.tns_tango.feature.panen

/**
 * Jenis lahan tempat buah dipanen. Koefisien memengaruhi upah kotor.
 * Sesuai dengan rincian premi:
 * - Datar (1.0x)
 * - Miring / Bukit (1.2x)
 * - Gambut (1.1x)
 * - Rawa (1.3x)
 */
enum class JenisLahan(val label: String, val koefisien: Double) {
    DATAR("Datar", 1.0),
    MIRING("Miring", 1.2),
    GAMBUT("Gambut", 1.1),
    RAWA("Rawa", 1.3);

    val displayName: String
        get() = "$label (${"%.1f".format(koefisien)}x)"
}
