package com.ymtweaker.retro

import kotlinx.serialization.Serializable

@Serializable
data class TweakConfig(
    val removeAds: Boolean,
    val multiAccount: Boolean,
    val tabChat: Boolean,
    val disableAnimation: Boolean
)

/** Dipakai untuk membaca baris dari tabel. */
@Serializable
data class TweakPreset(
    val id: Long? = null,
    val user_id: String,
    val name: String,
    val description: String? = null,
    val config: TweakConfig,
    val is_public: Boolean = false
)

/** Dipakai untuk insert: tanpa id supaya kolom identity terisi otomatis. */
@Serializable
data class NewTweakPreset(
    val user_id: String,
    val name: String,
    val description: String? = null,
    val config: TweakConfig,
    val is_public: Boolean = false
)

/** Profil akun: 1 baris per user Supabase, disimpan berdasarkan username. */
@Serializable
data class Profile(
    val id: String,
    val username: String,
    val display_name: String? = null
)
