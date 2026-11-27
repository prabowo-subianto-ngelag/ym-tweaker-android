package com.ymtweaker.retro

import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest

// GANTI dengan URL dan anon key proyek Supabase kamu (Project Settings > API).
const val SUPABASE_URL = "GANTI_DENGAN_URL_KAMU"
const val SUPABASE_ANON_KEY = "GANTI_DENGAN_ANON_KEY_KAMU"

val supabase = createSupabaseClient(SUPABASE_URL, SUPABASE_ANON_KEY) {
    install(Auth)
    install(Postgrest)
}
