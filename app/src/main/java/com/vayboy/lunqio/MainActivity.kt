package com.vayboy.lunqio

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LunqioRed = Color(0xFFE53945)
private val Ink = Color(0xFF171719)
private val Muted = Color(0xFF77777F)
private val Canvas = Color(0xFFF7F7F9)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LunqioApp() }
    }
}

@Composable
fun LunqioApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    MaterialTheme {
        Scaffold(
            containerColor = Canvas,
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Rounded.ChatBubble, contentDescription = "Чаты") },
                        label = { Text("Чаты") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Rounded.People, contentDescription = "Друзья") },
                        label = { Text("Друзья") }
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
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 22.dp),
            ) {
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(46.dp).background(LunqioRed, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🐧", fontSize = 25.sp)
                    }
                    Column(Modifier.padding(start = 12.dp)) {
                        Text("Lunqio", fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                        Text("Общайся. Делись. Будь ближе.", fontSize = 12.sp, color = Muted)
                    }
                }
                Spacer(Modifier.height(34.dp))
                when (selectedTab) {
                    0 -> {
                        Text("Твои чаты", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(Modifier.height(8.dp))
                        Text("Здесь появятся твои разговоры", color = Muted, fontSize = 14.sp)
                        Spacer(Modifier.height(28.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = Color.White
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("🐧", fontSize = 48.sp)
                                Spacer(Modifier.height(12.dp))
                                Text("Пока тихо", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink)
                                Text(
                                    "Найди друзей — и начни общаться!",
                                    color = Muted,
                                    fontSize = 13.sp
                                )
                                Spacer(Modifier.height(18.dp))
                                Button(
                                    onClick = { selectedTab = 1 },
                                    colors = ButtonDefaults.buttonColors(containerColor = LunqioRed),
                                    shape = RoundedCornerShape(14.dp)
                                ) { Text("Найти друзей") }
                            }
                        }
                    }
                    1 -> {
                        Text("Друзья", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(Modifier.height(8.dp))
                        Text("Поиск пользователей появится здесь.", color = Muted)
                    }
                    else -> {
                        Text("Настройки", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(Modifier.height(8.dp))
                        Text("Профиль, оформление и приватность.", color = Muted)
                    }
                }
            }
        }
    }
}
