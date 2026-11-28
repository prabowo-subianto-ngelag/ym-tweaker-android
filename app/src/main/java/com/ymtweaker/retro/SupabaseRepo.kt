package com.ymtweaker.retro

import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.builtin.Email
import io.github.jan.supabase.gotrue.SessionStatus
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** Penanda pesan Buzz: dirender khusus dengan animasi getar. */
const val BUZZ_BODY = "__BUZZ__"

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

    // ---------- Profil & pengguna ----------

    suspend fun currentProfile(): Profile? {
        val uid = getCurrentUserId() ?: return null
        return supabase.from("ymtweaker_profiles")
            .select { filter { eq("id", uid) } }
            .decodeSingleOrNull<Profile>()
    }

    suspend fun listUsers(): List<Profile> =
        supabase.from("ymtweaker_profiles").select {}.decodeList<Profile>()

    // ---------- Percakapan ----------

    suspend fun listMyGroups(): List<ChatGroup> {
        val uid = getCurrentUserId() ?: return emptyList()
        val myMemberships = supabase.from("group_members")
            .select { filter { eq("user_id", uid) } }
            .decodeList<GroupMember>()
        val myGroupIds = myMemberships.map { it.group_id }.toSet()
        if (myGroupIds.isEmpty()) return emptyList()
        val all = supabase.from("chat_groups").select {}.decodeList<ChatGroup>()
        return all.filter { it.id in myGroupIds }
    }

    suspend fun listMembers(groupId: String): List<GroupMember> =
        supabase.from("group_members")
            .select { filter { eq("group_id", groupId) } }
            .decodeList<GroupMember>()

    suspend fun listMessages(groupId: String): List<Message> =
        supabase.from("messages")
            .select {
                filter { eq("group_id", groupId) }
                order("created_at", Order.ASCENDING)
            }
            .decodeList<Message>()

    suspend fun sendMessage(
        groupId: String,
        body: String,
        attachmentUrl: String? = null,
        attachmentType: String? = null
    ) {
        val uid = getCurrentUserId() ?: error("Sesi habis, silakan login ulang")
        supabase.from("messages").insert(
            NewMessage(
                group_id = groupId,
                sender_id = uid,
                body = body,
                attachment_url = attachmentUrl,
                attachment_type = attachmentType
            )
        )
    }

    /** Unggah gambar/video ke bucket chat-media; kembalikan (url publik, tipe: image|video). */
    suspend fun uploadMedia(groupId: String, bytes: ByteArray, mimeType: String): Pair<String, String> {
        val type = if (mimeType.startsWith("video/")) "video" else "image"
        val ext = when {
            mimeType == "image/png" -> "png"
            mimeType == "image/gif" -> "gif"
            mimeType == "image/webp" -> "webp"
            mimeType.startsWith("image/") -> "jpg"
            mimeType == "video/mp4" -> "mp4"
            mimeType == "video/webm" -> "webm"
            else -> "3gp"
        }
        val path = "$groupId/${UUID.randomUUID()}.$ext"
        val bucket = supabase.storage.from("chat-media")
        bucket.upload(path, bytes, upsert = true)
        return bucket.publicUrl(path) to type
    }

    /** Cari DM dengan pengguna lain, buat kalau belum ada. Mengembalikan group id. */
    suspend fun getOrCreateDm(otherUserId: String): String {
        val uid = getCurrentUserId() ?: error("Sesi habis, silakan login ulang")
        val mine = listMyGroups().filter { it.type == "dm" }
        for (g in mine) {
            val members = listMembers(g.id)
            if (members.any { it.user_id == otherUserId }) return g.id
        }
        val gid = UUID.randomUUID().toString()
        supabase.from("chat_groups")
            .insert(NewChatGroup(id = gid, type = "dm", owner_id = uid))
        supabase.from("group_members").insert(NewGroupMember(gid, uid))
        supabase.from("group_members").insert(NewGroupMember(gid, otherUserId))
        return gid
    }

    /** Buat grup baru dengan anggota terpilih (uid pembuat sudah otomatis masuk). */
    suspend fun createGroup(name: String, memberUserIds: List<String>): String {
        val uid = getCurrentUserId() ?: error("Sesi habis, silakan login ulang")
        val gid = UUID.randomUUID().toString()
        supabase.from("chat_groups")
            .insert(NewChatGroup(id = gid, name = name, type = "group", owner_id = uid))
        supabase.from("group_members").insert(NewGroupMember(gid, uid))
        memberUserIds.distinct().forEach { memberId ->
            if (memberId != uid) {
                supabase.from("group_members").insert(NewGroupMember(gid, memberId))
            }
        }
        return gid
    }
}
