package com.ymtweaker.retro

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class YMRepository {
    val sessionFlow: Flow<Boolean> = supabase.auth.sessionStatus
        .map { it is SessionStatus.Authenticated }

    suspend fun signIn(userEmail: String, userPassword: String) {
        supabase.auth.signInWith(Email) {
            email = userEmail
            password = userPassword
        }
    }

    /** Return true jika langsung login, false jika perlu konfirmasi email dulu. */
    suspend fun signUp(userEmail: String, userPassword: String): Boolean {
        supabase.auth.signUpWith(Email) {
            email = userEmail
            password = userPassword
        }
        return supabase.auth.currentSessionOrNull() != null
    }

    suspend fun signOut() {
        supabase.auth.signOut()
    }

    fun getCurrentUserId(): String? = supabase.auth.currentUserOrNull()?.id

    suspend fun fetchPresets(): List<TweakPreset> {
        val uid = getCurrentUserId() ?: return emptyList()
        return supabase.from("tweak_presets")
            .select { filter { eq("user_id", uid) } }
            .decodeList<TweakPreset>()
    }

    suspend fun savePreset(preset: NewTweakPreset) {
        supabase.from("tweak_presets").insert(preset)
    }

    suspend fun deletePreset(presetId: Long) {
        supabase.from("tweak_presets").delete {
            filter { eq("id", presetId) }
        }
    }
}
