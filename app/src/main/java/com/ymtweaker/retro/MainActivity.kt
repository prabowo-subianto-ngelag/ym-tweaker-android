package com.ymtweaker.retro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val YmPurple = Color(0xFF6B4499)
val YmDarkGray = Color(0xFF2B2B2B)
val YmLightGray = Color(0xFFE6E6E6)
val YmBgCard = Color(0xFFF3F3F8)
val YmTextDark = Color(0xFF1A1A1A)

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
        colors = lightColors(
            primary = YmPurple,
            background = YmLightGray,
            surface = Color.White
        ),
        content = content
    )
}

enum class Screen { SPLASH, LOGIN, DASHBOARD, ADD_PRESET }

@Composable
fun AppNavigator(repo: YMRepository) {
    var currentScreen by remember { mutableStateOf(Screen.SPLASH) }
    var loggedIn by remember { mutableStateOf(false) }
    var sessionKnown by remember { mutableStateOf(false) }
    var splashDone by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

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
    // Keluar dari splash hanya setelah status sesi diketahui dan splash selesai.
    LaunchedEffect(splashDone, sessionKnown, loggedIn) {
        if (currentScreen == Screen.SPLASH && splashDone && sessionKnown) {
            currentScreen = if (loggedIn) Screen.DASHBOARD else Screen.LOGIN
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colors.background) {
        when (currentScreen) {
            Screen.SPLASH -> SplashScreen()
            Screen.LOGIN -> LoginScreen(
                repo = repo,
                onSuccess = { currentScreen = Screen.DASHBOARD }
            )
            Screen.DASHBOARD -> DashboardScreen(
                repo = repo,
                goAddPreset = { currentScreen = Screen.ADD_PRESET },
                logout = {
                    scope.launch {
                        runCatching { repo.signOut() }
                        currentScreen = Screen.LOGIN
                    }
                }
            )
            Screen.ADD_PRESET -> AddPresetScreen(
                repo = repo,
                onBack = { currentScreen = Screen.DASHBOARD }
            )
        }
    }
}

@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(YmDarkGray),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "Yahoo! Messenger",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Text("Tweaker Retro", color = YmPurple, fontSize = 22.sp)
            Spacer(modifier = Modifier.height(24.dp))
            CircularProgressIndicator(color = YmPurple)
        }
    }
}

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
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            if (isRegister) "Daftar Akun" else "Masuk",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = YmTextDark
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Username") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            "Huruf kecil, angka, titik atau _ (3–20 karakter)",
            fontSize = 12.sp,
            color = Color.Gray,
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
                        if (pass.length < 4) {
                            err = "Password minimal 4 karakter"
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
                        err = ex.message ?: "Gagal"
                    } finally {
                        loading = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(backgroundColor = YmPurple),
            enabled = !loading
        ) {
            Text(if (isRegister) "Daftar" else "Login", color = Color.White)
        }
        TextButton(onClick = { isRegister = !isRegister }) {
            Text(if (isRegister) "Sudah punya akun? Login" else "Belum punya akun? Daftar")
        }
    }
}

@Composable
fun DashboardScreen(
    repo: YMRepository,
    goAddPreset: () -> Unit,
    logout: () -> Unit
) {
    var presetList by remember { mutableStateOf<List<TweakPreset>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var err by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun reload() {
        scope.launch {
            loading = true
            err = ""
            try {
                presetList = repo.fetchPresets()
            } catch (ex: Exception) {
                err = ex.message ?: "Gagal memuat preset"
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { reload() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("YM Tweaker", color = Color.White) },
                backgroundColor = YmPurple,
                actions = {
                    IconButton(onClick = logout) {
                        Icon(
                            Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Keluar",
                            tint = Color.White
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = goAddPreset, backgroundColor = YmPurple) {
                Icon(Icons.Default.Add, contentDescription = "Tambah preset", tint = Color.White)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("Daftar Preset Tersimpan", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Spacer(modifier = Modifier.height(10.dp))
            if (err.isNotBlank()) {
                Text(err, color = Color.Red)
            }
            if (loading) {
                CircularProgressIndicator(color = YmPurple)
            } else if (presetList.isEmpty()) {
                Text("Belum ada preset, tekan + buat baru")
            } else {
                presetList.forEach { preset ->
                    PresetCard(
                        preset = preset,
                        onDelete = {
                            scope.launch {
                                try {
                                    preset.id?.let { repo.deletePreset(it) }
                                } catch (ex: Exception) {
                                    err = ex.message ?: "Gagal menghapus"
                                }
                                reload()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun TweakSwitchItem(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        backgroundColor = YmBgCard,
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label)
            Switch(checked = value, onCheckedChange = onChange)
        }
    }
}

@Composable
fun PresetCard(preset: TweakPreset, onDelete: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        elevation = 2.dp,
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(preset.name, fontWeight = FontWeight.Bold)
                Text(preset.description ?: "", fontSize = 14.sp, color = Color.Gray)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Color.Red)
            }
        }
    }
}

@Composable
fun AddPresetScreen(repo: YMRepository, onBack: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var removeAds by remember { mutableStateOf(true) }
    var multiAcc by remember { mutableStateOf(false) }
    var tabChat by remember { mutableStateOf(false) }
    var disableAnim by remember { mutableStateOf(false) }
    var isPublic by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Buat Preset Baru", color = Color.White) },
                backgroundColor = YmPurple,
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Kembali", color = Color.White)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nama Preset") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = desc,
                onValueChange = { desc = it },
                label = { Text("Deskripsi") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            TweakSwitchItem("Hapus Iklan", removeAds) { removeAds = it }
            TweakSwitchItem("Multi Akun", multiAcc) { multiAcc = it }
            TweakSwitchItem("Tab Chat", tabChat) { tabChat = it }
            TweakSwitchItem("Nonaktif Animasi Login", disableAnim) { disableAnim = it }
            TweakSwitchItem("Publik", isPublic) { isPublic = it }

            if (err.isNotBlank()) {
                Text(err, color = Color.Red, modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    if (name.isBlank()) {
                        err = "Nama preset wajib diisi"
                        return@Button
                    }
                    loading = true
                    err = ""
                    scope.launch {
                        try {
                            val uid = repo.getCurrentUserId()
                            if (uid == null) {
                                err = "Sesi habis, silakan login ulang"
                                return@launch
                            }
                            repo.savePreset(
                                NewTweakPreset(
                                    user_id = uid,
                                    name = name.trim(),
                                    description = desc.ifBlank { null },
                                    config = TweakConfig(
                                        removeAds = removeAds,
                                        multiAccount = multiAcc,
                                        tabChat = tabChat,
                                        disableAnimation = disableAnim
                                    ),
                                    is_public = isPublic
                                )
                            )
                            onBack()
                        } catch (ex: Exception) {
                            err = ex.message ?: "Gagal menyimpan"
                        } finally {
                            loading = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(backgroundColor = YmPurple),
                enabled = !loading
            ) {
                Icon(Icons.Default.Save, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Simpan Preset", color = Color.White)
            }
        }
    }
}
