package com.ymtweaker.retro

import kotlinx.serialization.Serializable

/** Profil akun: 1 baris per user Supabase, disimpan berdasarkan username. */
@Serializable
data class Profile(
    val id: String,
    val username: String,
    val display_name: String? = null
)

/** Percakapan: bisa DM (type "dm") atau grup (type "group"). */
@Serializable
data class ChatGroup(
    val id: String,
    val name: String? = null,
    val type: String,
    val owner_id: String? = null,
    val created_at: String? = null
)

/** Data untuk membuat percakapan baru (tanpa id/waktu yang diisi DB). */
@Serializable
data class NewChatGroup(
    val id: String? = null,
    val name: String? = null,
    val type: String,
    val owner_id: String
)

/** Keanggotaan grup/DM. */
@Serializable
data class GroupMember(
    val group_id: String,
    val user_id: String,
    val joined_at: String? = null
)

@Serializable
data class NewGroupMember(
    val group_id: String,
    val user_id: String
)

/** Pesan di dalam sebuah percakapan. */
@Serializable
data class Message(
    val id: Long? = null,
    val group_id: String,
    val sender_id: String,
    val body: String,
    val attachment_url: String? = null,
    val attachment_type: String? = null,
    val created_at: String? = null
)

@Serializable
data class NewMessage(
    val group_id: String,
    val sender_id: String,
    val body: String,
    val attachment_url: String? = null,
    val attachment_type: String? = null
)
