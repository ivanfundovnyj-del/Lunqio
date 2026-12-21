package com.vayboy.lunqio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import com.google.firebase.auth.FirebaseAuth

private val AccentChoices = listOf(
    0xFFE53945.toInt(), 0xFF7C4DFF.toInt(), 0xFF2196F3.toInt(),
    0xFF00A884.toInt(), 0xFFFF9800.toInt()
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AuthGate { LunqioApp() } }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 501)
        }
    }
}

@Composable
fun LunqioApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("lunqio_settings", Context.MODE_PRIVATE) }
    var selectedTab by remember { mutableStateOf(0) }
    var activeWindow by remember { mutableStateOf("main") }
    var activeChatId by remember { mutableStateOf<String?>(null) }
    var activeChatTitle by remember { mutableStateOf("Чат") }
    var themeMode by remember { mutableStateOf(prefs.getString("theme_mode", "system") ?: "system") }
    var accent by remember { mutableStateOf(prefs.getInt("accent_color", AccentChoices.first())) }
    var compact by remember { mutableStateOf(prefs.getBoolean("compact_ui", false)) }
    var showOnline by remember { mutableStateOf(prefs.getBoolean("show_online", true)) }
    var readReceipts by remember { mutableStateOf(prefs.getBoolean("read_receipts", true)) }
    var discoverable by remember { mutableStateOf(prefs.getBoolean("discoverable_phone", true)) }
    var displayName by remember { mutableStateOf(prefs.getString("profile_name", "Твой профиль") ?: "Твой профиль") }
    var username by remember { mutableStateOf(prefs.getString("profile_username", "lunqio_user") ?: "lunqio_user") }
    var about by remember { mutableStateOf(prefs.getString("profile_about", "Привет! Я в Lunqio 👋") ?: "Привет! Я в Lunqio 👋") }
    var track by remember { mutableStateOf(prefs.getString("profile_track", "") ?: "") }
    var artist by remember { mutableStateOf(prefs.getString("profile_artist", "") ?: "") }
    var trackUrl by remember { mutableStateOf(prefs.getString("profile_track_url", "") ?: "") }

    val dark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val accentColor = Color(accent)
    val scheme = if (dark) {
        darkColorScheme(
            primary = accentColor, secondary = accentColor,
            background = Color(0xFF090B10), surface = Color(0xFF171B24),
            onPrimary = Color.White, onBackground = Color(0xFFF4F5F8),
            onSurface = Color(0xFFF4F5F8)
        )
    } else {
        lightColorScheme(
            primary = accentColor, secondary = accentColor,
            background = Color(0xFFF1F3F8), surface = Color(0xFFFFFFFF),
            onPrimary = Color.White
        )
    }

    MaterialTheme(colorScheme = scheme) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    tonalElevation = 0.dp
                ) {
                    NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Rounded.ChatBubble, contentDescription = "Чаты") },
                        label = { Text("Чаты") })
                    NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Rounded.Contacts, contentDescription = "Контакты") },
                        label = { Text("Контакты") })
                    NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Rounded.Call, contentDescription = "Звонки") },
                        label = { Text("Звонки") })
                    NavigationBarItem(selected = selectedTab == 3, onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Rounded.Person, contentDescription = "Профиль") },
                        label = { Text("Профиль") })
                    NavigationBarItem(selected = selectedTab == 4, onClick = { selectedTab = 4 },
                        icon = { Icon(Icons.Rounded.Settings, contentDescription = "Настройки") },
                        label = { Text("Настройки") })
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(
                    Brush.linearGradient(
                        if (dark) listOf(Color(0xFF111827), Color(0xFF090B10), Color(0xFF17111F))
                        else listOf(Color(0xFFE9EFFB), Color(0xFFF7F8FC), Color(0xFFFFEEF0))
                    )
                ))
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp, top = 7.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            if (activeChatId != null) activeChatId = null
                            else if (activeWindow == "main") activeWindow = "menu" else activeWindow = "main"
                        }) {
                            Icon(if (activeWindow == "main" && activeChatId == null) Icons.Rounded.Menu else Icons.Rounded.ArrowBack,
                                contentDescription = if (activeWindow == "main" && activeChatId == null) "Меню" else "Назад",
                                tint = MaterialTheme.colorScheme.onSurface)
                        }
                        val headerTitle = if (activeChatId != null) activeChatTitle else when (activeWindow) {
                            "menu" -> "Меню Lunqio"
                            "more" -> "Дополнительно"
                            "search" -> "Поиск"
                            else -> listOf("Lunqio", "Контакты", "Звонки", "Профиль", "Настройки")[selectedTab]
                        }
                        Text(headerTitle, modifier = Modifier.weight(1f).padding(start = 4.dp),
                            fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        if (activeWindow == "main" && activeChatId == null) {
                            IconButton(onClick = { activeWindow = "search" }) {
                                Icon(Icons.Rounded.Search, contentDescription = "Поиск",
                                    tint = MaterialTheme.colorScheme.onSurface)
                            }
                            IconButton(onClick = { activeWindow = "more" }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "Ещё",
                                    tint = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    when (activeWindow) {
                        "menu" -> MenuWindow(
                            onSelect = { tab -> selectedTab = tab; activeWindow = "main" }
                        )
                        "more" -> MoreWindow(
                            onSelect = { tab -> selectedTab = tab; activeWindow = "main" },
                            onSearch = { activeWindow = "search" },
                            onNewGroup = { activeWindow = "new_group" }
                        )
                        "search" -> SearchWindow(
                            onFindByPhone = { selectedTab = 1; activeWindow = "main" }
                        )
                        "new_group" -> GroupCreateScreen(onCreated = { id, title ->
                            activeChatId = id
                            activeChatTitle = title
                            activeWindow = "main"
                        })
                        else -> when {
                            activeChatId != null -> ConversationScreen(activeChatId!!, activeChatTitle)
                            selectedTab == 0 -> RealChatsScreen(onOpenChat = { id, title ->
                                activeChatId = id
                                activeChatTitle = title
                            })
                            selectedTab == 1 -> Column(
                                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)
                            ) { PhoneSearchScreen(compact = compact, onOpenChat = { uid, name ->
                                    openOrCreateDirectChat(uid, name,
                                        onReady = { id -> activeChatId = id; activeChatTitle = name },
                                        onError = { Toast.makeText(context, it, Toast.LENGTH_LONG).show() })
                                }) }
                            selectedTab == 2 -> CallsScreen()
                            selectedTab == 3 -> Column(
                                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                ProfileScreen(
                                    displayName, { displayName = it; prefs.edit().putString("profile_name", it).apply() },
                                    username, { username = it; prefs.edit().putString("profile_username", it).apply() },
                                    about, { about = it; prefs.edit().putString("profile_about", it).apply() },
                                    track, { track = it; prefs.edit().putString("profile_track", it).apply() },
                                    artist, { artist = it; prefs.edit().putString("profile_artist", it).apply() },
                                    trackUrl, { trackUrl = it; prefs.edit().putString("profile_track_url", it).apply() }
                                )
                            }
                            else -> Column(
                                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                SettingsScreen(
                                    themeMode, { themeMode = it; prefs.edit().putString("theme_mode", it).apply() },
                                    accent, { accent = it; prefs.edit().putInt("accent_color", it).apply() },
                                    compact, { compact = it; prefs.edit().putBoolean("compact_ui", it).apply() },
                                    showOnline, { showOnline = it; prefs.edit().putBoolean("show_online", it).apply()
                                        FirebaseAuth.getInstance().currentUser?.uid?.let { uid ->
                                            FirebaseFirestore.getInstance().collection("users").document(uid)
                                                .update("showOnline", it)
                                        }
                                    },
                                    readReceipts, { readReceipts = it; prefs.edit().putBoolean("read_receipts", it).apply()
                                        FirebaseAuth.getInstance().currentUser?.uid?.let { uid ->
                                            FirebaseFirestore.getInstance().collection("users").document(uid)
                                                .update("readReceipts", it)
                                        }
                                    },
                                    discoverable, { discoverable = it; prefs.edit().putBoolean("discoverable_phone", it).apply()
                                        FirebaseAuth.getInstance().currentUser?.uid?.let { uid ->
                                            FirebaseFirestore.getInstance().collection("users").document(uid)
                                                .update("discoverableByPhone", it)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassCard(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, shape)
            .border(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), shape)
            .padding(16.dp)
    ) { content() }
}

@Composable
private fun SectionTitle(title: String, subtitle: String? = null) {
    Text(title, fontSize = 25.sp, fontWeight = FontWeight.Bold)
    if (subtitle != null) {
        Spacer(Modifier.height(5.dp))
        Text(subtitle, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f), fontSize = 13.sp)
    }
}

@Composable
private fun ChatsScreen(onFindPeople: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("Все") }
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp),
            singleLine = true,
            placeholder = { Text("Поиск") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            shape = RoundedCornerShape(24.dp)
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Все", "Личные", "Группы", "Каналы").forEach { item ->
                FilterChip(
                    selected = selectedFilter == item,
                    onClick = { selectedFilter = item },
                    label = { Text(item) },
                    shape = RoundedCornerShape(18.dp)
                )
            }
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 28.dp).padding(bottom = 35.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier.size(82.dp).background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.10f), CircleShape
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.ChatBubble, contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp)
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text("Пока нет сообщений", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(7.dp))
                Text(
                    "Напиши кому-нибудь, чтобы начать общение. Здесь будут отображаться твои чаты.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.60f),
                    fontSize = 14.sp, lineHeight = 20.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onFindPeople,
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Rounded.PersonSearch, contentDescription = null)
                    Spacer(Modifier.width(7.dp))
                    Text("Найти собеседника")
                }
            }
        }
    }
}

@Composable
private fun PhoneSearchScreen(compact: Boolean, onOpenChat: (String, String) -> Unit) {
    var phone by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Введи номер в международном формате, например +421900123456.") }
    var foundName by remember { mutableStateOf<String?>(null) }
    var foundUsername by remember { mutableStateOf<String?>(null) }
    var foundUid by remember { mutableStateOf<String?>(null) }

    SectionTitle("Найти людей", "Поиск по номеру телефона")
    Spacer(Modifier.height(16.dp))
    GlassCard {
        OutlinedTextField(value = phone,
            onValueChange = { phone = it; foundName = null; foundUsername = null; foundUid = null },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("Номер телефона") }, placeholder = { Text("+421...") })
        Spacer(Modifier.height(12.dp))
        Button(onClick = {
            val normalized = phone.trim().replace(" ", "").replace("-", "").replace("(", "").replace(")", "")
            if (!normalized.matches(Regex("^\\+[1-9][0-9]{7,14}$"))) {
                message = "Проверь номер. Нужен формат +код страны и номер."
                foundName = null; foundUsername = null; foundUid = null
            } else {
                searching = true; message = "Ищу пользователя…"; foundName = null; foundUsername = null; foundUid = null
                FirebaseFirestore.getInstance().collection("phoneDirectory").document(normalized).get()
                    .addOnSuccessListener { directory ->
                        val uid = directory.getString("uid")
                        if (uid.isNullOrBlank()) {
                            searching = false
                            message = "Пользователь не найден или запретил поиск по номеру."
                        } else {
                            FirebaseFirestore.getInstance().collection("users").document(uid).get()
                                .addOnSuccessListener { user ->
                                    searching = false
                                    if (!user.exists() || user.getBoolean("discoverableByPhone") != true) {
                                        message = "Пользователь не найден или запретил поиск по номеру."
                                    } else {
                                        foundName = user.getString("displayName") ?: "Пользователь Lunqio"
                                        foundUsername = user.getString("username")
                                        foundUid = uid
                                        message = "Пользователь найден"
                                    }
                                }
                                .addOnFailureListener {
                                    searching = false
                                    message = "Не удалось загрузить профиль. Попробуй ещё раз."
                                }
                        }
                    }
                    .addOnFailureListener { error ->
                        searching = false
                        message = if (error.message?.contains("PERMISSION_DENIED") == true)
                            "Поиск недоступен. Проверь правила Firestore в Firebase."
                        else "Не удалось выполнить поиск. Проверь интернет и настройки Firebase."
                    }
            }
        }, enabled = !searching, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(15.dp)) { Text(if (searching) "Поиск…" else "Найти пользователя") }
        Spacer(Modifier.height(if (compact) 9.dp else 14.dp))
        Text(message, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f))
        if (foundName != null) {
            Spacer(Modifier.height(10.dp))
            Text(foundName!!, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            foundUsername?.let { Text("@$it", color = MaterialTheme.colorScheme.primary) }
            Spacer(Modifier.height(10.dp))
            Button(onClick = { foundUid?.let { onOpenChat(it, foundName ?: "Чат") } },
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp)) {
                Text("Написать")
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Text("Поиск доступен только для пользователей, разрешивших находить себя по номеру.",
        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f))
}

@Composable
private fun ProfileScreen(
    name: String, onName: (String) -> Unit,
    username: String, onUsername: (String) -> Unit,
    about: String, onAbout: (String) -> Unit,
    track: String, onTrack: (String) -> Unit,
    artist: String, onArtist: (String) -> Unit,
    trackUrl: String, onTrackUrl: (String) -> Unit
) {
    val context = LocalContext.current
    val currentUid = FirebaseAuth.getInstance().currentUser?.uid
    DisposableEffect(currentUid) {
        if (!currentUid.isNullOrBlank()) {
            FirebaseFirestore.getInstance().collection("users").document(currentUid).get()
                .addOnSuccessListener { profile ->
                    if (profile.exists()) {
                        profile.getString("displayName")?.let(onName)
                        profile.getString("username")?.let(onUsername)
                        profile.getString("about")?.let(onAbout)
                        profile.getString("musicTitle")?.let(onTrack)
                        profile.getString("musicArtist")?.let(onArtist)
                        profile.getString("musicUrl")?.let(onTrackUrl)
                    }
                }
        }
        onDispose { }
    }
    SectionTitle("Мой профиль", "Расскажи о себе и поделись любимой музыкой")
    Spacer(Modifier.height(16.dp))
    GlassCard {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(
                Modifier.size(104.dp).clip(CircleShape).background(
                    Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, Color(0xFF9B8CFF), Color(0xFF55C8C0)))
                ), contentAlignment = Alignment.Center
            ) { Text("🐧", fontSize = 54.sp) }
            Spacer(Modifier.height(12.dp))
            Text(name.ifBlank { "Без имени" }, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text("@${username.removePrefix("@")}", color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            Text(about.ifBlank { "Здесь пока ничего нет" }, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProfilePill("✦  Lunqio")
                ProfilePill("●  На связи")
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    GlassCard {
        Text("Информация", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(value = name, onValueChange = onName, modifier = Modifier.fillMaxWidth(),
            singleLine = true, label = { Text("Имя") })
        OutlinedTextField(value = username, onValueChange = onUsername, modifier = Modifier.fillMaxWidth(),
            singleLine = true, label = { Text("Имя пользователя") }, placeholder = { Text("username") })
        OutlinedTextField(value = about, onValueChange = onAbout, modifier = Modifier.fillMaxWidth(),
            label = { Text("О себе") }, minLines = 2)
    }
    Spacer(Modifier.height(14.dp))
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(
                Brush.linearGradient(listOf(Color(0xFFE85B73), Color(0xFF9B72D8)))
            ), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White)
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("Моя музыка", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("Любимый трек в профиле", fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f))
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(value = track, onValueChange = onTrack, modifier = Modifier.fillMaxWidth(),
            singleLine = true, label = { Text("Название трека") }, placeholder = { Text("Например, ЗВОНИ") })
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = artist, onValueChange = onArtist, modifier = Modifier.fillMaxWidth(),
            singleLine = true, label = { Text("Исполнитель") }, placeholder = { Text("Имя артиста") })
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = trackUrl, onValueChange = onTrackUrl, modifier = Modifier.fillMaxWidth(),
            singleLine = true, label = { Text("Ссылка на музыку") }, placeholder = { Text("https://...") })
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(track.ifBlank { "Трек не выбран" }, fontWeight = FontWeight.SemiBold)
                Text(artist.ifBlank { "Добавь любимую музыку" }, fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f))
            }
            Button(
                onClick = {
                    val raw = trackUrl.trim()
                    if (raw.startsWith("https://") || raw.startsWith("http://")) {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(raw))) }
                    }
                },
                enabled = trackUrl.startsWith("https://") || trackUrl.startsWith("http://"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null)
                Spacer(Modifier.width(5.dp))
                Text("Открыть")
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Button(
        onClick = {
            val uid = FirebaseAuth.getInstance().currentUser?.uid
            val cleanUsername = username.trim().removePrefix("@").lowercase()
            if (uid.isNullOrBlank()) {
                Toast.makeText(context, "Сначала войди в аккаунт.", Toast.LENGTH_LONG).show()
            } else if (!cleanUsername.matches(Regex("^[a-z0-9_]{3,32}$"))) {
                Toast.makeText(context, "Username: 3–32 символа, латиница, цифры и _.", Toast.LENGTH_LONG).show()
            } else {
                val db = FirebaseFirestore.getInstance()
                val batch = db.batch()
                batch.set(db.collection("users").document(uid), mapOf(
                    "uid" to uid,
                    "displayName" to name.trim(),
                    "username" to cleanUsername,
                    "about" to about.trim(),
                    "musicTitle" to track.trim(),
                    "musicArtist" to artist.trim(),
                    "musicUrl" to trackUrl.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ), SetOptions.merge())
                batch.set(db.collection("usernameDirectory").document(cleanUsername),
                    mapOf("uid" to uid, "username" to cleanUsername), SetOptions.merge())
                batch.commit().addOnSuccessListener {
                    onUsername(cleanUsername)
                    Toast.makeText(context, "Профиль синхронизирован.", Toast.LENGTH_SHORT).show()
                }.addOnFailureListener {
                    Toast.makeText(context, "Не удалось сохранить. Возможно, username уже занят.", Toast.LENGTH_LONG).show()
                }
            }
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp)
    ) { Text("Сохранить профиль в облаке") }
    Text("Профиль синхронизируется между устройствами через Firestore.",
        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f))
}

@Composable
private fun ProfilePill(label: String) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
        .padding(horizontal = 12.dp, vertical = 7.dp)) {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SettingsScreen(
    themeMode: String, onThemeChange: (String) -> Unit,
    accent: Int, onAccentChange: (Int) -> Unit,
    compact: Boolean, onCompactChange: (Boolean) -> Unit,
    showOnline: Boolean, onShowOnlineChange: (Boolean) -> Unit,
    readReceipts: Boolean, onReadReceiptsChange: (Boolean) -> Unit,
    discoverable: Boolean, onDiscoverableChange: (Boolean) -> Unit
) {
    SectionTitle("Настройки", "Сделай Lunqio удобным для себя")
    Spacer(Modifier.height(16.dp))
    GlassCard {
        Text("Оформление", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("Тема", fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("system" to "Авто", "light" to "Светлая", "dark" to "Чёрная").forEach { (value, label) ->
                FilterChip(selected = themeMode == value, onClick = { onThemeChange(value) }, label = { Text(label) })
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Цвет акцента", fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AccentChoices.forEach { color ->
                Box(
                    Modifier.size(35.dp).clip(CircleShape).background(Color(color))
                        .border(if (accent == color) 3.dp else 1.dp,
                            if (accent == color) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.7f),
                            CircleShape)
                        .clickable { onAccentChange(color) },
                    contentAlignment = Alignment.Center
                ) { if (accent == color) Text("✓", color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
        SettingSwitch("Компактный интерфейс", compact, onCompactChange)
    }
    Spacer(Modifier.height(14.dp))
    GlassCard {
        Text("Приватность", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        SettingSwitch("Показывать статус онлайн", showOnline, onShowOnlineChange)
        SettingSwitch("Отчёты о прочтении", readReceipts, onReadReceiptsChange)
        SettingSwitch("Находить меня по номеру", discoverable, onDiscoverableChange)
        Text("Настройки приватности синхронизируются с твоим аккаунтом.",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f))
    }
    Spacer(Modifier.height(14.dp))
    GlassCard {
        Text("О Lunqio", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("Мессенджер с твоим стилем общения.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f))
        Text("Версия 1.3 • Liquid Glass UI", fontSize = 12.sp,
            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
    }
    Spacer(Modifier.height(14.dp))
    Button(onClick = { FirebaseAuth.getInstance().signOut() },
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
        Text("Выйти из аккаунта")
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun CallsScreen() {
    var filter by remember { mutableStateOf("Все") }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        OutlinedTextField(
            value = "", onValueChange = {}, readOnly = true,
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text("Поиск по звонкам") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            shape = RoundedCornerShape(16.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Все", "Пропущенные").forEach { item ->
                FilterChip(selected = filter == item, onClick = { filter = item }, label = { Text(item) })
            }
        }
        GlassCard {
            Column(Modifier.fillMaxWidth().padding(vertical = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(76.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Call, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text("Звонков пока нет", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Здесь будет история аудио- и видеозвонков.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        Text("Экран истории вызовов. Реальные аудио- и видеозвонки потребуют подключения отдельного сервиса связи.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f))
    }
}

@Composable
private fun MenuWindow(onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(58.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center) { Text("🐧", fontSize = 30.sp) }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("Твой профиль", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("@lunqio_user", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                }
                Text("›", fontSize = 28.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    modifier = Modifier.clickable { onSelect(3) })
            }
        }
        Text("РАЗДЕЛЫ", fontSize = 11.sp, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
        MenuEntry("Сообщения", "Все личные и групповые чаты") { onSelect(0) }
        MenuEntry("Контакты", "Найти людей по номеру телефона") { onSelect(1) }
        MenuEntry("Звонки", "История вызовов") { onSelect(2) }
        MenuEntry("Профиль", "Имя, статус и музыка") { onSelect(3) }
        MenuEntry("Настройки", "Тема, приватность и оформление") { onSelect(4) }
    }
}

@Composable
private fun MoreWindow(onSelect: (Int) -> Unit, onSearch: () -> Unit, onNewGroup: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Быстрые действия", "Дополнительные разделы Lunqio")
        MenuEntry("Поиск", "Найти чаты и пользователей", onSearch)
        MenuEntry("Новая группа", "Создание группового чата", onNewGroup)
        MenuEntry("Новый канал", "Публикации и подписчики") { onSelect(0) }
        MenuEntry("Избранное", "Личные заметки и сохранённые сообщения") { onSelect(0) }
        MenuEntry("Контакты", "Поиск пользователей") { onSelect(1) }
        MenuEntry("Настройки", "Управление приложением") { onSelect(4) }
        Text("Группы работают через общую базу сообщений. Каналы и избранное добавляются следующим серверным модулем.",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f))
    }
}

@Composable
private fun SearchWindow(onFindByPhone: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf("Все") }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(value = query, onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text("Поиск сообщений и людей") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            shape = RoundedCornerShape(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("Все", "Чаты", "Люди", "Группы", "Каналы").forEach {
                FilterChip(selected = scope == it, onClick = { scope = it }, label = { Text(it) })
            }
        }
        if (query.isBlank()) {
            GlassCard {
                Text("Глобальный поиск", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("Введи имя, @username или текст сообщения. Поиск по серверным чатам станет доступен после подключения аккаунтов.",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
            }
            MenuEntry("Найти по номеру телефона", "Открыть поиск контактов", onFindByPhone)
        } else {
            GlassCard {
                Text("По запросу «$query» пока нет результатов", fontWeight = FontWeight.SemiBold)
                Text("Серверный поиск сообщений появится после подключения базы чатов.",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
            MenuEntry("Искать пользователя по номеру", "Перейти к контактам", onFindByPhone)
        }
    }
}

@Composable
private fun MenuEntry(title: String, subtitle: String, onClick: () -> Unit) {
    GlassCard {
        Row(Modifier.fillMaxWidth().clickable { onClick() }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f))
            }
            Text("›", fontSize = 27.sp, color = MaterialTheme.colorScheme.primary)
        }
    }
}
