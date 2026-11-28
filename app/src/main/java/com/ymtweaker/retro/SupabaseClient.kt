package com.ymtweaker.retro

import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

// Klien Supabase: Project URL + Publishable key (anon/public). Jangan pakai Secret/service_role.
const val SUPABASE_URL = "https://qihxzazwdpvoaaujjlgp.supabase.co"
const val SUPABASE_ANON_KEY = "sb_publishable_UP6o1lOVF3jxI7GIWozF_Q_MzaenzuQ"

val supabase = createSupabaseClient(SUPABASE_URL, SUPABASE_ANON_KEY) {
    install(Auth)
    install(Postgrest)
    install(Storage)
}
