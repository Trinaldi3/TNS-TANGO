package com.example.tns_tango.data.remote

/** Isi dua nilai ini dari Supabase Dashboard > Connect / Project Settings > API. */
object SupabaseConfig {
    const val PROJECT_URL = "https://mvgttjqmdtkqbetnwjca.supabase.co"
    const val PUBLISHABLE_KEY = "sb_publishable_Gqj-E4WrR0Hf6HDzbhfQfw_mFKGO66W"
    const val AUTH_URL = "$PROJECT_URL/auth/v1"
    const val REST_URL = "$PROJECT_URL/rest/v1"
    fun validate() {
        require(!PROJECT_URL.contains("YOUR_PROJECT_REF") && PROJECT_URL.startsWith("https://")) {
            "PROJECT_URL belum diisi pada SupabaseConfig.kt"
        }
        require(!PUBLISHABLE_KEY.contains("YOUR_SUPABASE") && PUBLISHABLE_KEY.isNotBlank()) {
            "PUBLISHABLE_KEY belum diisi pada SupabaseConfig.kt"
        }
    }
}