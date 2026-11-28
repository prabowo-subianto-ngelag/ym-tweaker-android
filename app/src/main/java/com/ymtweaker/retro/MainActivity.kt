package com.ymtweaker.retro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Checkbox
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.FloatingActionButton
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Send
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jan.supabase.exceptions.RestException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Palet klasik Yahoo! Messenger era 2005.
val YmPurple = Color(0xFF62469B)
val YmTitleStart = Color(0xFF2B4C8C)
val YmTitleEnd = Color(0xFF6E97D6)
val YmCream = Color(0xFFF5F1E6)
val YmWindowBg = Color(0xFFECE7D8)
val YmPanel = Color.White
val YmTextDark = Color(0xFF1A1A1A)
val YmSubText = Color(0xFF6B6B6B)
val YmOnline = Color(0xFF3CB043)
val YmLink = Color(0xFF2A5DB0)
val YmOutgoing = Color(0xFFD9E6F9)
val YmBorder = Color(0xFFC9C2B0)

private fun ymTitleBrush(): Brush =
    Brush.linearGradient(listOf(YmTitleStart, YmTitleEnd))

/** Ubah exception teknis (yang memuat URL, token, header) jadi pesan singkat yang aman. */
private fun friendlyError(ex: Throwable): String {
    val rest = ex as? RestException
    if (rest != null) {
        val detail = (rest.description ?: rest.error).trim().ifEmpty { "tanpa detail" }
        return when (rest.statusCode) {
            401 -> "Sesi habis, silakan login ulang."
            403 -> "Akses ditolak oleh aturan keamanan: $detail"
            404 -> "Tabel belum dibuat di Supabase. Jalankan migrasi SQL dulu."
            400 -> "Permintaan ditolak: $detail"
            else -> "HTTP ${rest.statusCode}: $detail"
        }
    }
    val m = ex.message?.lowercase() ?: ""
    return when {
        m.contains("invalid login") || m.contains("invalid credentials") -> "Username atau password salah."
        m.contains("network") || m.contains("connect") || m.contains("timeout") || m.contains("unknownhost") -> "Tidak bisa terhubung ke server. Cek koneksi internet."
        else -> "Terjadi kesalahan. Coba lagi."
    }
}

class MainActivity : ComponentActivity() {
    private val repo = YMRepository()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            YMTweakerTheme {
                AppNavigator(repo)
            }
        }
    }
}

@Composable
fun YMTweakerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colors = MaterialTheme.colors.copy(
            primary = YmPurple,
            background = YmWindowBg,
            surface = YmPanel
        ),
        content = content
    )
}

enum class Screen { SPLASH, LOGIN, HOME, CHAT, NEW_GROUP }

@Composable
fun AppNavigator(repo: YMRepository) {
    var currentScreen by remember { mutableStateOf(Screen.SPLASH) }
    var loggedIn by remember { mutableStateOf(false) }
    var sessionKnown by remember { mutableStateOf(false) }
    var splashDone by remember { mutableStateOf(false) }
    var activeGroupId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        repo.sessionFlow.collect {
            loggedIn = it
            sessionKnown = true
        }
    }
    LaunchedEffect(Unit) {
        delay(1000)
        splashDone = true
    }
    LaunchedEffect(splashDone, sessionKnown, loggedIn) {
        if (currentScreen == Screen.SPLASH && splashDone && sessionKnown) {
            currentScreen = if (loggedIn) Screen.HOME else Screen.LOGIN
        }
    }

    Scaffold { padding ->
        when (currentScreen) {
            Screen.SPLASH -> SplashScreen()
            Screen.LOGIN -> LoginScreen(
                repo = repo,
                onSuccess = { currentScreen = Screen.HOME }
            )
            Screen.HOME -> HomeScreen(
                repo = repo,
                openChat = { groupId ->
                    activeGroupId = groupId
                    currentScreen = Screen.CHAT
                },
                openNewGroup = { currentScreen = Screen.NEW_GROUP }
            )
            Screen.CHAT -> {
                val gid = activeGroupId
                if (gid != null) {
                    ChatRoomScreen(
                        repo = repo,
                        groupId = gid,
                        onBack = { currentScreen = Screen.HOME }
                    )
                } else {
                    currentScreen = Screen.HOME
                }
            }
            Screen.NEW_GROUP -> NewGroupScreen(
                repo = repo,
                onBack = { currentScreen = Screen.HOME }
            )
        }
    }
}

// ----------------------------- Komponen klasik -----------------------------

@Composable
private fun YmAvatar(
    name: String,
    sizeDp: Int = 38,
    online: Boolean = true
) {
    Box {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(YmPurple),
            contentAlignment = Alignment.Center
        ) {
            Text(
                name.trim().firstOrNull()?.uppercase() ?: "?",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
        if (online) {
            val transition = rememberInfiniteTransition(label = "presence")
            val alpha by transition.animateFloat(
                initialValue = 0.35f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(900, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "presenceAlpha"
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(YmOnline.copy(alpha = alpha))
                    .border(1.5.dp, YmPanel, CircleShape)
            )
        }
    }
}

@Composable
private fun YmTitleBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onLogout: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ymTitleBrush())
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Kembali", tint = Color.White)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            if (subtitle != null) {
                Text(subtitle, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
            }
        }
        if (onLogout != null) {
            IconButton(onClick = onLogout) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Keluar", tint = Color.White)
            }
        }
    }
}

// ----------------------------- Splash -----------------------------

@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF3A2A63), YmPurple))),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Text("Y!", color = YmPurple, fontWeight = FontWeight.Bold, fontSize = 34.sp)
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text("Yahoo! Messenger", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Retro Edition", color = Color.White.copy(alpha = 0.8f), fontSize = 15.sp)
            Spacer(modifier = Modifier.height(24.dp))
            CircularProgressIndicator(color = Color.White)
        }
    }
}

// ----------------------------- Login -----------------------------

@Composable
fun LoginScreen(repo: YMRepository, onSuccess: () -> Unit) {
    var username by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var isRegister by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }
    var info by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(YmWindowBg)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(YmPanel)
                .border(1.dp, YmBorder, RoundedCornerShape(10.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ymTitleBrush())
                    .padding(14.dp)
            ) {
                Text(
                    if (isRegister) "Daftar Akun" else "Masuk",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
            Column(modifier = Modifier.padding(20.dp)) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Yahoo! ID / Username") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Huruf kecil, angka, titik atau _ (3–20 karakter)",
                    fontSize = 12.sp,
                    color = YmSubText,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (err.isNotBlank()) {
                    Text(err, color = Color.Red, modifier = Modifier.padding(top = 8.dp))
                }
                if (info.isNotBlank()) {
                    Text(info, color = YmPurple, modifier = Modifier.padding(top = 8.dp))
                }
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = {
                        loading = true
                        err = ""
                        info = ""
                        val uname = username.trim().lowercase()
                        scope.launch {
                            try {
                                if (!repo.isValidUsername(uname)) {
                                    err = "Username tidak valid (huruf kecil, angka, titik, _; 3–20 karakter)"
                                    return@launch
                                }
                                if (pass.length < 6) {
                                    err = "Password minimal 6 karakter"
                                    return@launch
                                }
                                if (isRegister) {
                                    val loggedIn = repo.signUp(uname, pass)
                                    if (loggedIn) onSuccess()
                                    else {
                                        info = "Akun belum bisa masuk. Pastikan konfirmasi email dimatikan di Supabase."
                                        isRegister = false
                                    }
                                } else {
                                    repo.signIn(uname, pass)
                                    onSuccess()
                                }
                            } catch (ex: Exception) {
                                err = friendlyError(ex)
                            } finally {
                                loading = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(backgroundColor = YmTitleStart),
                    enabled = !loading
                ) {
                    Text(if (isRegister) "Daftar" else "Login", color = Color.White)
                }
                TextButton(onClick = { isRegister = !isRegister }) {
                    Text(
                        if (isRegister) "Sudah punya akun? Login" else "Belum punya akun? Daftar",
                        color = YmLink
                    )
                }
            }
        }
    }
}

// ----------------------------- Home (Buddy List) -----------------------------

@Composable
fun HomeScreen(
    repo: YMRepository,
    openChat: (String) -> Unit,
    openNewGroup: () -> Unit
) {
    var tab by remember { mutableStateOf(0) }
    var users by remember { mutableStateOf<List<Profile>>(emptyList()) }
    var groups by remember { mutableStateOf<List<ChatGroup>>(emptyList()) }
    var membersByGroup by remember { mutableStateOf<Map<String, List<GroupMember>>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    var err by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val selfId = repo.getCurrentUserId()

    fun reload() {
        scope.launch {
            loading = true
            err = ""
            try {
                users = repo.listUsers()
            } catch (ex: Exception) {
                users = emptyList()
                err = friendlyError(ex)
            }
            try {
                groups = repo.listMyGroups()
                val map = mutableMapOf<String, List<GroupMember>>()
                groups.forEach { g -> map[g.id] = repo.listMembers(g.id) }
                membersByGroup = map
            } catch (ex: Exception) {
                groups = emptyList()
                membersByGroup = emptyMap()
                err = friendlyError(ex)
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { reload() }

    val usernameOf: (String) -> String = { id ->
        users.firstOrNull { it.id == id }?.let { it.display_name ?: it.username } ?: "Pengguna"
    }

    fun groupTitle(group: ChatGroup): String {
        if (group.type == "group") return group.name ?: "Grup"
        val others = membersByGroup[group.id]?.map { it.user_id }?.filter { it != selfId }.orEmpty()
        return others.firstOrNull()?.let { usernameOf(it) } ?: "Chat"
    }

    Scaffold(
        topBar = {
            YmTitleBar(
                title = "Yahoo! Messenger",
                subtitle = "Daftar teman Anda",
                onLogout = {
                    scope.launch { runCatching { repo.signOut() } }
                }
            )
        },
        floatingActionButton = {
            if (tab == 1) {
                FloatingActionButton(onClick = openNewGroup, backgroundColor = YmPurple) {
                    Icon(Icons.Default.Group, contentDescription = "Buat grup", tint = Color.White)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(YmCream)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(YmWindowBg)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(onClick = { tab = 0 }) {
                    Text(
                        "Pesan",
                        fontWeight = if (tab == 0) FontWeight.Bold else FontWeight.Normal,
                        color = if (tab == 0) YmPurple else YmSubText
                    )
                }
                TextButton(onClick = { tab = 1 }) {
                    Text(
                        "Pengguna",
                        fontWeight = if (tab == 1) FontWeight.Bold else FontWeight.Normal,
                        color = if (tab == 1) YmPurple else YmSubText
                    )
                }
            }
            if (err.isNotBlank()) {
                Text(err, color = Color.Red, modifier = Modifier.padding(12.dp))
            }
            if (loading) {
                CircularProgressIndicator(
                    color = YmPurple,
                    modifier = Modifier.padding(top = 24.dp).align(Alignment.CenterHorizontally)
                )
            } else if (tab == 0) {
                if (groups.isEmpty()) {
                    Text(
                        "Belum ada percakapan. Buka tab Pengguna untuk mulai chat.",
                        color = YmSubText,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    groups.forEach { group ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { openChat(group.id) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            YmAvatar(groupTitle(group))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(groupTitle(group), fontWeight = FontWeight.Bold, color = YmTextDark)
                                Text(
                                    if (group.type == "group") "Grup" else "Chat pribadi",
                                    fontSize = 12.sp,
                                    color = YmSubText
                                )
                            }
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Cari username") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                )
                val q = query.trim().lowercase()
                val others = users.filter {
                    it.id != selfId && (
                        q.isEmpty() ||
                            it.username.lowercase().contains(q) ||
                            (it.display_name?.lowercase()?.contains(q) == true)
                        )
                }
                if (others.isEmpty()) {
                    Text(
                        if (q.isEmpty()) "Belum ada pengguna lain." else "Tidak ada hasil untuk \"$query\".",
                        color = YmSubText,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                others.forEach { profile ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                scope.launch {
                                    try {
                                        val gid = repo.getOrCreateDm(profile.id)
                                        openChat(gid)
                                    } catch (ex: Exception) {
                                        err = friendlyError(ex)
                                    }
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        YmAvatar(profile.display_name ?: profile.username)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                profile.display_name ?: profile.username,
                                fontWeight = FontWeight.Bold,
                                color = YmTextDark
                            )
                            Text(
                                "@${profile.username}",
                                fontSize = 12.sp,
                                color = YmSubText,
                                fontStyle = FontStyle.Italic
                            )
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------- Chat room -----------------------------

@Composable
fun ChatRoomScreen(repo: YMRepository, groupId: String, onBack: () -> Unit) {
    var messages by remember { mutableStateOf<List<Message>>(emptyList()) }
    var users by remember { mutableStateOf<List<Profile>>(emptyList()) }
    var members by remember { mutableStateOf<List<GroupMember>>(emptyList()) }
    var group by remember { mutableStateOf<ChatGroup?>(null) }
    var draft by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var err by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val selfId = repo.getCurrentUserId()

    suspend fun reloadMessages() {
        messages = repo.listMessages(groupId)
    }

    LaunchedEffect(groupId) {
        try {
            users = repo.listUsers()
            members = repo.listMembers(groupId)
            group = repo.listMyGroups().firstOrNull { it.id == groupId }
            reloadMessages()
        } catch (ex: Exception) {
            err = friendlyError(ex)
        } finally {
            loading = false
        }
        // Polling ringan supaya pesan masuk muncul tanpa reload manual.
        while (true) {
            delay(3000)
            runCatching { reloadMessages() }
        }
    }

    val usernameOf: (String) -> String = { id ->
        users.firstOrNull { it.id == id }?.let { it.display_name ?: it.username } ?: "Pengguna"
    }

    val title = when {
        group?.type == "group" -> group?.name ?: "Grup"
        else -> members.map { it.user_id }.filter { it != selfId }.firstOrNull()?.let { usernameOf(it) } ?: "Chat"
    }
    val subtitle = if (group?.type == "group") "${members.size} anggota" else "Online"

    Scaffold(
        topBar = {
            YmTitleBar(title = title, subtitle = subtitle, onBack = onBack)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(YmCream)
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        color = YmPurple,
                        modifier = Modifier.padding(top = 16.dp).align(Alignment.CenterHorizontally)
                    )
                } else if (messages.isEmpty()) {
                    Text("Belum ada pesan. Kirim sapaan pertama!", color = YmSubText)
                } else {
                    messages.forEach { msg ->
                        val mine = msg.sender_id == selfId
                        MessageBubble(
                            body = msg.body,
                            mine = mine,
                            senderName = if (!mine && group?.type == "group") usernameOf(msg.sender_id) else null,
                            time = msg.created_at
                        )
                    }
                }
                if (err.isNotBlank()) Text(err, color = Color.Red, modifier = Modifier.padding(top = 8.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Ketik pesan...") },
                    modifier = Modifier.weight(1f),
                    singleLine = false
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val text = draft.trim()
                        if (text.isEmpty()) return@Button
                        scope.launch {
                            try {
                                repo.sendMessage(groupId, text)
                                draft = ""
                                runCatching { reloadMessages() }
                            } catch (ex: Exception) {
                                err = friendlyError(ex)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(backgroundColor = YmTitleStart)
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Kirim", tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kirim", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun MessageBubble(body: String, mine: Boolean, senderName: String?, time: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
    ) {
        Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
            if (senderName != null) {
                Text(
                    senderName,
                    fontSize = 12.sp,
                    color = YmLink,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (mine) YmOutgoing else YmPanel)
                    .border(1.dp, YmBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Column {
                    Text(
                        body,
                        color = YmTextDark
                    )
                    if (!time.isNullOrBlank() && time.length >= 16) {
                        Text(
                            time.substring(11, 16),
                            fontSize = 10.sp,
                            color = YmSubText,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------- New group -----------------------------

@Composable
fun NewGroupScreen(repo: YMRepository, onBack: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var users by remember { mutableStateOf<List<Profile>>(emptyList()) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var loading by remember { mutableStateOf(true) }
    var err by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val selfId = repo.getCurrentUserId()

    LaunchedEffect(Unit) {
        try {
            users = repo.listUsers().filter { it.id != selfId }
        } catch (ex: Exception) {
            err = friendlyError(ex)
        } finally {
            loading = false
        }
    }

    Scaffold(
        topBar = {
            YmTitleBar(title = "Buat Grup", subtitle = "Pilih anggota", onBack = onBack)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(YmCream)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nama grup") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text("Pilih anggota", fontWeight = FontWeight.Bold, color = YmTextDark)
            if (loading) {
                CircularProgressIndicator(
                    color = YmPurple,
                    modifier = Modifier.padding(top = 16.dp).align(Alignment.CenterHorizontally)
                )
            } else if (users.isEmpty()) {
                Text("Tidak ada pengguna lain yang bisa diundang.", color = YmSubText)
            } else {
                users.forEach { profile ->
                    val checked = selected.contains(profile.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selected = if (checked) selected - profile.id else selected + profile.id
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                selected = if (it) selected + profile.id else selected - profile.id
                            }
                        )
                        Column {
                            Text(profile.display_name ?: profile.username, color = YmTextDark)
                            Text(
                                "@${profile.username}",
                                fontSize = 12.sp,
                                color = YmSubText,
                                fontStyle = FontStyle.Italic
                            )
                        }
                    }
                }
            }
            if (err.isNotBlank()) Text(err, color = Color.Red, modifier = Modifier.padding(top = 8.dp))
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    if (name.isBlank()) {
                        err = "Nama grup wajib diisi"
                        return@Button
                    }
                    scope.launch {
                        try {
                            repo.createGroup(name.trim(), selected.toList())
                            onBack()
                        } catch (ex: Exception) {
                            err = friendlyError(ex)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(backgroundColor = YmTitleStart)
            ) {
                Text("Buat Grup", color = Color.White)
            }
        }
    }
}
