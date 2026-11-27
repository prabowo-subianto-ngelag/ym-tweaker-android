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

    private val usernameRegex = Regex("^[a-z0-9._]{3,20}$")

    fun isValidUsername(username: String): Boolean =
        usernameRegex.matches(username.trim().lowercase())

    /** Supabase Auth tetap memakai email; email bersifat buatan dari username. */
    private fun fakeEmail(username: String): String =
        username.trim().lowercase() + "@ymtweaker.local"

    suspend fun signIn(username: String, userPassword: String) {
        supabase.auth.signInWith(Email) {
            email = fakeEmail(username)
            password = userPassword
        }
    }

    /** Return true jika langsung login, false jika perlu konfirmasi email dulu. */
    suspend fun signUp(username: String, userPassword: String): Boolean {
        val uname = username.trim().lowercase()
        supabase.auth.signUpWith(Email) {
            email = fakeEmail(uname)
            password = userPassword
        }
        val session = supabase.auth.currentSessionOrNull()
        val user = supabase.auth.currentUserOrNull()
        if (session != null && user != null) {
            val existing = supabase.from("ymtweaker_profiles")
                .select { filter { eq("id", user.id) } }
                .decodeList<Profile>()
            if (existing.isEmpty()) {
                supabase.from("ymtweaker_profiles")
                    .insert(Profile(id = user.id, username = uname))
            }
            return true
        }
        return false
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
