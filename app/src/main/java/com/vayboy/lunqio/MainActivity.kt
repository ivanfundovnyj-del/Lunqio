package com.vayboy.lunqio

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.isSystemInDarkTheme
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore

private val LunqioRed = Color(0xFFE53945)
private val AccentChoices = listOf(
    0xFFE53945.toInt(),
    0xFF7C4DFF.toInt(),
    0xFF2196F3.toInt(),
    0xFF00A884.toInt(),
    0xFFFF9800.toInt()
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LunqioApp() }
    }
}

@Composable
fun LunqioApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("lunqio_settings", Context.MODE_PRIVATE) }
    var selectedTab by remember { mutableStateOf(0) }
    var themeMode by remember { mutableStateOf(prefs.getString("theme_mode", "system") ?: "system") }
    var accent by remember { mutableStateOf(prefs.getInt("accent_color", AccentChoices.first())) }
    var compact by remember { mutableStateOf(prefs.getBoolean("compact_ui", false)) }
    var showOnline by remember { mutableStateOf(prefs.getBoolean("show_online", true)) }
    var readReceipts by remember { mutableStateOf(prefs.getBoolean("read_receipts", true)) }
    var discoverable by remember { mutableStateOf(prefs.getBoolean("discoverable_phone", true)) }
    val dark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val accentColor = Color(accent)
    val scheme = if (dark) {
        darkColorScheme(
            primary = accentColor,
            secondary = accentColor,
            background = Color(0xFF101114),
            surface = Color(0xFF191B20),
            onPrimary = Color.White,
            onBackground = Color(0xFFF4F4F6),
            onSurface = Color(0xFFF4F4F6)
        )
    } else {
        lightColorScheme(
            primary = accentColor,
            secondary = accentColor,
            background = Color(0xFFF7F7F9),
            surface = Color.White,
            onPrimary = Color.White
        )
    }

    MaterialTheme(colorScheme = scheme) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Rounded.ChatBubble, contentDescription = "Чаты") },
                        label = { Text("Чаты") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Rounded.PersonSearch, contentDescription = "Поиск") },
                        label = { Text("Найти") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Rounded.Settings, contentDescription = "Настройки") },
                        label = { Text("Настройки") }
                    )
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
            ) {
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(46.dp).background(accentColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Text("🐧", fontSize = 25.sp) }
                    Column(Modifier.padding(start = 12.dp)) {
                        Text("Lunqio", fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Общайся. Делись. Будь ближе.", fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f))
                    }
                }
                Spacer(Modifier.height(26.dp))
                when (selectedTab) {
                    0 -> ChatsScreen(onFindPeople = { selectedTab = 1 })
                    1 -> PhoneSearchScreen(compact = compact)
                    else -> SettingsScreen(
                        themeMode = themeMode,
                        onThemeChange = {
                            themeMode = it
                            prefs.edit().putString("theme_mode", it).apply()
                        },
                        accent = accent,
                        onAccentChange = {
                            accent = it
                            prefs.edit().putInt("accent_color", it).apply()
                        },
                        compact = compact,
                        onCompactChange = {
                            compact = it
                            prefs.edit().putBoolean("compact_ui", it).apply()
                        },
                        showOnline = showOnline,
                        onShowOnlineChange = {
                            showOnline = it
                            prefs.edit().putBoolean("show_online", it).apply()
                        },
                        readReceipts = readReceipts,
                        onReadReceiptsChange = {
                            readReceipts = it
                            prefs.edit().putBoolean("read_receipts", it).apply()
                        },
                        discoverable = discoverable,
                        onDiscoverableChange = {
                            discoverable = it
                            prefs.edit().putBoolean("discoverable_phone", it).apply()
                        }
                    )
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun ChatsScreen(onFindPeople: () -> Unit) {
    Text("Твои чаты", fontSize = 25.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(7.dp))
    Text("Все разговоры будут собраны здесь.",
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
    Spacer(Modifier.height(20.dp))
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🐧", fontSize = 48.sp)
            Spacer(Modifier.height(10.dp))
            Text("Пока тихо", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text("Найди человека по номеру телефона и начни общаться.",
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onFindPeople,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Найти людей") }
        }
    }
}

@Composable
private fun PhoneSearchScreen(compact: Boolean) {
    var phone by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Введи номер в международном формате, например +421900123456.") }
    var foundName by remember { mutableStateOf<String?>(null) }
    var foundUsername by remember { mutableStateOf<String?>(null) }

    Text("Найти человека", fontSize = 25.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(7.dp))
    Text("Поиск по номеру телефона",
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
    Spacer(Modifier.height(18.dp))
    OutlinedTextField(
        value = phone,
        onValueChange = { phone = it; foundName = null; foundUsername = null },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text("Номер телефона") },
        placeholder = { Text("+421...") }
    )
    Spacer(Modifier.height(12.dp))
    Button(
        onClick = {
            val normalized = phone.trim().replace(" ", "").replace("-", "")
                .replace("(", "").replace(")", "")
            if (!normalized.matches(Regex("^\\+[1-9][0-9]{7,14}$"))) {
                message = "Проверь номер. Нужен формат +код страны и номер."
                foundName = null
                foundUsername = null
            } else {
                searching = true
                message = "Ищу пользователя…"
                foundName = null
                foundUsername = null
                FirebaseFirestore.getInstance().collection("users")
                    .whereEqualTo("phoneE164", normalized)
                    .whereEqualTo("discoverableByPhone", true)
                    .limit(1)
                    .get()
                    .addOnSuccessListener { snapshot ->
                        searching = false
                        val user = snapshot.documents.firstOrNull()
                        if (user == null) {
                            message = "Пользователь не найден или запретил поиск по номеру."
                        } else {
                            foundName = user.getString("displayName") ?: "Пользователь Lunqio"
                            foundUsername = user.getString("username")
                            message = "Пользователь найден"
                        }
                    }
                    .addOnFailureListener { error ->
                        searching = false
                        message = if (error.message?.contains("PERMISSION_DENIED") == true) {
                            "Поиск пока недоступен: сначала нужно войти в аккаунт и настроить правила доступа Firebase."
                        } else {
                            "Не удалось выполнить поиск. Проверь интернет и настройки Firebase."
                        }
                    }
            }
        },
        enabled = !searching,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        shape = RoundedCornerShape(14.dp)
    ) { Text(if (searching) "Поиск…" else "Найти") }
    Spacer(Modifier.height(if (compact) 10.dp else 16.dp))
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(message, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
            if (foundName != null) {
                Spacer(Modifier.height(8.dp))
                Text(foundName!!, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                foundUsername?.let { Text("@$it", color = MaterialTheme.colorScheme.primary) }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Text("Номер ищется только у пользователей, которые разрешили находить себя по телефону.",
        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
}

@Composable
private fun SettingsScreen(
    themeMode: String,
    onThemeChange: (String) -> Unit,
    accent: Int,
    onAccentChange: (Int) -> Unit,
    compact: Boolean,
    onCompactChange: (Boolean) -> Unit,
    showOnline: Boolean,
    onShowOnlineChange: (Boolean) -> Unit,
    readReceipts: Boolean,
    onReadReceiptsChange: (Boolean) -> Unit,
    discoverable: Boolean,
    onDiscoverableChange: (Boolean) -> Unit
) {
    Text("Настройки", fontSize = 25.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    Text("Настрой Lunqio под себя",
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
    Spacer(Modifier.height(18.dp))
    SettingsCard(title = "Оформление") {
        Text("Тема")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("system" to "Авто", "light" to "Светлая", "dark" to "Чёрная").forEach { (value, label) ->
                FilterChip(
                    selected = themeMode == value,
                    onClick = { onThemeChange(value) },
                    label = { Text(label) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Цвет акцента")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AccentChoices.forEach { color ->
                Box(
                    modifier = Modifier.size(34.dp).background(Color(color), CircleShape)
                        .padding(3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (accent == color) Text("✓", color = Color.White, fontWeight = FontWeight.Bold)
                }
                // The colored swatch is made clickable through the chip below.
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            AccentChoices.forEach { color ->
                FilterChip(
                    selected = accent == color,
                    onClick = { onAccentChange(color) },
                    label = { Text(
                        when (color) {
                            AccentChoices[0] -> "Красный"
                            AccentChoices[1] -> "Фиолетовый"
                            AccentChoices[2] -> "Синий"
                            AccentChoices[3] -> "Зелёный"
                            else -> "Оранжевый"
                        }
                    ) }
                )
            }
        }
        SettingSwitch("Компактный интерфейс", compact, onCompactChange)
    }
    Spacer(Modifier.height(12.dp))
    SettingsCard(title = "Приватность") {
        SettingSwitch("Показывать статус онлайн", showOnline, onShowOnlineChange)
        SettingSwitch("Отчёты о прочтении", readReceipts, onReadReceiptsChange)
        SettingSwitch("Находить меня по номеру", discoverable, onDiscoverableChange)
        Text("Эти переключатели сохраняют предпочтения на устройстве. Для применения приватности на сервере потребуются аккаунт и правила Firebase.",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f))
    }
    Spacer(Modifier.height(12.dp))
    SettingsCard(title = "О приложении") {
        Text("Lunqio • ранняя версия")
        Text("Дальше подключаются аккаунты, реальные чаты, группы, вложения и уведомления.",
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
