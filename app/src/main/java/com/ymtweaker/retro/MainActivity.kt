package com.ymtweaker.retro

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Vibrator
import android.os.VibrationEffect
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.Divider
import androidx.compose.material.FloatingActionButton
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.github.jan.supabase.exceptions.RestException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Palet biru Yahoo! Messenger ala replika 2007.
val YmBlue = Color(0xFF2565B8)
val YmBlueDark = Color(0xFF1A4F96)
val YmBlueLight = Color(0xFF6FB1F2)
val YmTextBlue = Color(0xFF1F3F73)
val YmTextDark = Color(0xFF1C2733)
val YmBg = Color(0xFFE8F0FA)
val YmPanel = Color.White
val YmStroke = Color(0xFFB6C9E6)
val YmChatStroke = Color(0xFF8AA8D0)
val YmMe = Color(0xFF1F5FB4)
val YmThem = Color(0xFFC0392B)
val YmSystem = Color(0xFF888888)
val YmSubText = Color(0xFF777777)
val YmCountBg = Color(0xFFD6E4F7)
val YmDivider = Color(0xFFE3EAF5)
val YmOnline = Color(0xFF3CB043)
val YmOffline = Color(0xFFB5BAC0)
val YmBusy = Color(0xFFD9382C)
val YmOrangeStart = Color(0xFFFFC15E)
val YmOrangeEnd = Color(0xFFF08A00)

private val Emoticons = listOf(":)", ":D", ";)", ":P", ":(", ":O", "<3")

private fun ymHeaderBrush(): Brush =
    Brush.linearGradient(listOf(YmBlueLight, YmBlue))

@Suppress("DEPRECATION")
private fun buzzVibrate(context: Context) {
    val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vib.vibrate(VibrationEffect.createOneShot(400, VibrationEffect.DEFAULT_AMPLITUDE))
    } else {
        vib.vibrate(400)
    }
}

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
            primary = YmBlue,
            background = YmBg,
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
private fun StatusDot(color: Color, online: Boolean = true) {
    Box(
        modifier = Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(if (online) color else YmOffline)
            .border(1.dp, Color.White, CircleShape)
    )
}

// ----------------------------- Splash -----------------------------

@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(YmBlueLight, YmBlueDark))),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Text("Y!", color = YmBlue, fontWeight = FontWeight.Bold, fontSize = 38.sp)
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text("YAHOO! MESSENGER", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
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
            .background(YmBg)
            .verticalScroll(rememberScrollState())
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ymHeaderBrush())
                .padding(top = 48.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Y!",
                color = Color.White,
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic
            )
            Text("Messenger", color = Color(0xFFFFF3D6), fontSize = 14.sp)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(YmPanel)
                .border(1.dp, YmStroke, RoundedCornerShape(6.dp))
                .padding(16.dp)
        ) {
            Text("Messenger ID:", color = YmTextBlue, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                singleLine = true,
                placeholder = { Text("username") },
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    backgroundColor = YmPanel,
                    textColor = YmTextDark
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text("Password:", color = YmTextBlue, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = pass,
                onValueChange = { pass = it },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    backgroundColor = YmPanel,
                    textColor = YmTextDark
                ),
                modifier = Modifier.fillMaxWidth()
            )
            if (err.isNotBlank()) {
                Text(err, color = YmThem, modifier = Modifier.padding(top = 8.dp))
            }
            if (info.isNotBlank()) {
                Text(info, color = YmBlue, modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(modifier = Modifier.height(12.dp))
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
                colors = ButtonDefaults.buttonColors(backgroundColor = YmBlue),
                enabled = !loading
            ) {
                Text(if (isRegister) "Daftar" else "Sign In", color = Color.White, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = { isRegister = !isRegister }) {
                Text(
                    if (isRegister) "Sudah punya akun? Sign In" else "Belum punya akun? Daftar",
                    color = YmBlue
                )
            }
        }

        Text(
            "Demo bergaya 2007: obrolan tersambung ke server Supabase Anda sendiri.",
            color = Color(0xFF6B7A90),
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

// ----------------------------- Home (Contacts) -----------------------------

@Composable
fun HomeScreen(
    repo: YMRepository,
    openChat: (String) -> Unit,
    openNewGroup: () -> Unit
) {
    var tab by remember { mutableStateOf(0) }
    var users by remember { mutableStateOf<List<Profile>>(emptyList()) }
    var selfProfile by remember { mutableStateOf<Profile?>(null) }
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
                selfProfile = repo.currentProfile()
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

    val selfName = selfProfile?.let { it.display_name ?: it.username } ?: "Me"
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
            Column(modifier = Modifier.background(ymHeaderBrush())) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(selfName, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("Available", color = Color(0xFFFFF3D6), fontSize = 12.sp)
                    }
                    Button(
                        onClick = { scope.launch { runCatching { repo.signOut() } } },
                        colors = ButtonDefaults.buttonColors(backgroundColor = YmBlueDark),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("Sign Out", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        floatingActionButton = {
            if (tab == 1) {
                FloatingActionButton(onClick = openNewGroup, backgroundColor = YmBlue) {
                    Icon(Icons.Default.Group, contentDescription = "Buat grup", tint = Color.White)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(YmBg)
                .verticalScroll(rememberScrollState())
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Type a name or phone number") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Cari", tint = YmSubText) },
                colors = TextFieldDefaults.outlinedTextFieldColors(backgroundColor = YmPanel),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(YmCountBg)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TextButton(onClick = { tab = 0 }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                    Text(
                        "Pesan",
                        fontWeight = if (tab == 0) FontWeight.Bold else FontWeight.Normal,
                        color = if (tab == 0) YmTextBlue else YmSubText
                    )
                }
                TextButton(onClick = { tab = 1 }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                    Text(
                        "Pengguna",
                        fontWeight = if (tab == 1) FontWeight.Bold else FontWeight.Normal,
                        color = if (tab == 1) YmTextBlue else YmSubText
                    )
                }
            }

            if (err.isNotBlank()) {
                Text(err, color = YmThem, modifier = Modifier.padding(12.dp))
            }
            if (loading) {
                CircularProgressIndicator(
                    color = YmBlue,
                    modifier = Modifier.padding(top = 24.dp).align(Alignment.CenterHorizontally)
                )
            } else if (tab == 0) {
                ContactCount(groups.size, groups.size)
                if (groups.isEmpty()) {
                    Text(
                        "Belum ada percakapan. Buka tab Pengguna untuk mulai chat.",
                        color = YmSubText,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    groups.forEach { group ->
                        ContactRow(
                            name = groupTitle(group),
                            note = if (group.type == "group") "Grup" else "Chat pribadi",
                            statusColor = YmOnline,
                            onClick = { openChat(group.id) }
                        )
                    }
                }
            } else {
                val q = query.trim().lowercase()
                val others = users.filter {
                    it.id != selfId && (
                        q.isEmpty() ||
                            it.username.lowercase().contains(q) ||
                            (it.display_name?.lowercase()?.contains(q) == true)
                        )
                }
                ContactCount(others.size, others.size)
                if (others.isEmpty()) {
                    Text(
                        if (q.isEmpty()) "Belum ada pengguna lain." else "Tidak ada hasil untuk \"$query\".",
                        color = YmSubText,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                others.forEach { profile ->
                    ContactRow(
                        name = profile.display_name ?: profile.username,
                        note = "@${profile.username}",
                        statusColor = YmOnline,
                        onClick = {
                            scope.launch {
                                try {
                                    val gid = repo.getOrCreateDm(profile.id)
                                    openChat(gid)
                                } catch (ex: Exception) {
                                    err = friendlyError(ex)
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactCount(online: Int, total: Int) {
    Text(
        "Contacts ($online online dari $total)",
        color = YmTextBlue,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .fillMaxWidth()
            .background(YmCountBg)
            .padding(8.dp)
    )
}

@Composable
private fun ContactRow(
    name: String,
    note: String,
    statusColor: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(YmPanel)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusDot(statusColor)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(name, color = YmTextBlue, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(note, color = YmSubText, fontSize = 12.sp)
            }
        }
        Divider(color = YmDivider, thickness = 1.dp)
    }
}

// ----------------------------- Chat room -----------------------------

@Composable
fun ChatRoomScreen(repo: YMRepository, groupId: String, onBack: () -> Unit) {
    var messages by remember { mutableStateOf<List<Message>>(emptyList()) }
    var users by remember { mutableStateOf<List<Profile>>(emptyList()) }
    var selfProfile by remember { mutableStateOf<Profile?>(null) }
    var members by remember { mutableStateOf<List<GroupMember>>(emptyList()) }
    var group by remember { mutableStateOf<ChatGroup?>(null) }
    var draft by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var err by remember { mutableStateOf("") }
    var sendingMedia by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val selfId = repo.getCurrentUserId()

    var buzzCount by remember { mutableStateOf(0) }
    var lastBuzzId by remember { mutableStateOf<Long?>(null) }
    var lastBuzzAt by remember { mutableStateOf(0L) }
    val shake = remember { Animatable(0f) }

    suspend fun reloadMessages() {
        messages = repo.listMessages(groupId)
    }

    LaunchedEffect(groupId) {
        try {
            users = repo.listUsers()
            selfProfile = repo.currentProfile()
            members = repo.listMembers(groupId)
            group = repo.listMyGroups().firstOrNull { it.id == groupId }
            reloadMessages()
        } catch (ex: Exception) {
            err = friendlyError(ex)
        } finally {
            loading = false
        }
        while (true) {
            delay(3000)
            runCatching { reloadMessages() }
        }
    }

    LaunchedEffect(messages) {
        val incoming = messages.lastOrNull {
            it.body == BUZZ_BODY && it.sender_id != selfId && it.id != lastBuzzId
        }
        if (incoming != null) {
            lastBuzzId = incoming.id
            buzzCount++
            buzzVibrate(context)
        }
    }

    LaunchedEffect(buzzCount) {
        if (buzzCount == 0) return@LaunchedEffect
        shake.snapTo(0f)
        shake.animateTo(
            0f,
            animationSpec = keyframes {
                durationMillis = 600
                14f at 60
                -14f at 120
                12f at 180
                -12f at 240
                7f at 300
                -7f at 360
                0f at 420
            }
        )
    }

    val pickMedia = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    sendingMedia = true
                    val resolver = context.contentResolver
                    val mime = resolver.getType(uri) ?: "image/jpeg"
                    val bytes = resolver.openInputStream(uri)?.readBytes() ?: ByteArray(0)
                    if (bytes.isEmpty()) return@launch
                    val (url, type) = repo.uploadMedia(groupId, bytes, mime)
                    repo.sendMessage(groupId, "", url, type)
                    runCatching { reloadMessages() }
                } catch (ex: Exception) {
                    err = friendlyError(ex)
                } finally {
                    sendingMedia = false
                }
            }
        }
    }

    val usernameOf: (String) -> String = { id ->
        users.firstOrNull { it.id == id }?.let { it.display_name ?: it.username } ?: "Pengguna"
    }
    val selfName = selfProfile?.let { it.display_name ?: it.username } ?: "Me"

    val title = when {
        group?.type == "group" -> group?.name ?: "Grup"
        else -> members.map { it.user_id }.filter { it != selfId }.firstOrNull()?.let { usernameOf(it) } ?: "Chat"
    }
    val note = if (group?.type == "group") "${members.size} anggota" else "Available"

    fun sendBuzz() {
        val now = System.currentTimeMillis()
        if (now - lastBuzzAt < 3000) return
        lastBuzzAt = now
        scope.launch {
            try {
                repo.sendMessage(groupId, BUZZ_BODY)
                buzzVibrate(context)
                runCatching { reloadMessages() }
            } catch (ex: Exception) {
                err = friendlyError(ex)
            }
        }
    }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.background(ymHeaderBrush()).padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(note, color = Color(0xFFFFF3D6), fontSize = 12.sp)
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(YmBg)
                .padding(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .offset(x = shake.value.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(YmPanel)
                    .border(1.dp, YmChatStroke, RoundedCornerShape(3.dp))
                    .padding(8.dp)
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (loading) {
                        CircularProgressIndicator(
                            color = YmBlue,
                            modifier = Modifier.padding(top = 16.dp).align(Alignment.CenterHorizontally)
                        )
                    } else if (messages.isEmpty()) {
                        Text("Belum ada pesan. Kirim sapaan pertama!", color = YmSubText)
                    } else {
                        messages.forEach { msg ->
                            val mine = msg.sender_id == selfId
                            TranscriptLine(
                                message = msg,
                                mine = mine,
                                selfName = selfName,
                                senderName = if (!mine) usernameOf(msg.sender_id) else null
                            )
                        }
                    }
                    if (err.isNotBlank()) Text(err, color = YmThem, modifier = Modifier.padding(top = 8.dp))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Emoticons.forEach { emo ->
                    TextButton(onClick = { draft += "$emo " }) {
                        Text(emo, color = YmMe, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Ketik pesan…") },
                    modifier = Modifier.weight(1f),
                    singleLine = false,
                    colors = TextFieldDefaults.outlinedTextFieldColors(backgroundColor = YmPanel)
                )
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = {
                        pickMedia.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    enabled = !sendingMedia
                ) {
                    Icon(
                        Icons.Default.AddPhotoAlternate,
                        contentDescription = "Kirim gambar/video",
                        tint = YmBlue
                    )
                }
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
                    colors = ButtonDefaults.buttonColors(backgroundColor = YmBlue)
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Kirim", tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Send", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { sendBuzz() },
                    colors = ButtonDefaults.buttonColors(backgroundColor = YmOrangeEnd)
                ) {
                    Text("BUZZ!", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TranscriptLine(
    message: Message,
    mine: Boolean,
    selfName: String,
    senderName: String?
) {
    if (message.body == BUZZ_BODY) {
        Text(
            "⚡ BUZZ!",
            color = YmSystem,
            fontStyle = FontStyle.Italic,
            modifier = Modifier.padding(vertical = 3.dp, horizontal = 8.dp)
        )
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp, horizontal = 8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    if (mine) "$selfName: " else "${senderName ?: "Pengguna"}: ",
                    color = if (mine) YmMe else YmThem,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                if (message.body.isNotBlank()) {
                    Text(message.body, color = YmTextDark, fontSize = 14.sp)
                }
            }
            if (!message.attachment_url.isNullOrBlank()) {
                when (message.attachment_type) {
                    "image" -> AsyncImage(
                        model = message.attachment_url,
                        contentDescription = "Gambar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(150.dp)
                            .height(110.dp)
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                    "video" -> Box(
                        modifier = Modifier
                            .width(150.dp)
                            .height(90.dp)
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF333333)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = "Video",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                            Text("Video", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
            if (!message.created_at.isNullOrBlank() && message.created_at.length >= 16) {
                Text(
                    message.created_at.substring(11, 16),
                    fontSize = 10.sp,
                    color = YmSystem
                )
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
            Column(modifier = Modifier.background(ymHeaderBrush()).padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                    }
                    Column {
                        Text("Buat Grup", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text("Pilih anggota", color = Color(0xFFFFF3D6), fontSize = 11.sp)
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(YmBg)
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
            Text("Pilih anggota", fontWeight = FontWeight.Bold, color = YmTextBlue)
            if (loading) {
                CircularProgressIndicator(
                    color = YmBlue,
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
            if (err.isNotBlank()) Text(err, color = YmThem, modifier = Modifier.padding(top = 8.dp))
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
                colors = ButtonDefaults.buttonColors(backgroundColor = YmBlue)
            ) {
                Text("Buat Grup", color = Color.White)
            }
        }
    }
}
