package com.vayboy.lunqio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun GroupCreateScreen(onCreated: (String, String) -> Unit) {
    val auth = remember { FirebaseAuth.getInstance() }
    val db = remember { FirebaseFirestore.getInstance() }
    var title by remember { mutableStateOf("") }
    var usernames by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Укажи название и username участников через запятую. Ты автоматически попадёшь в группу.") }

    Column(
        Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Новая группа", style = MaterialTheme.typography.headlineSmall)
        Text("Создай общий чат для друзей и сообщества.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
        OutlinedTextField(
            value = title, onValueChange = { title = it },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("Название группы") }, placeholder = { Text("Например, Друзья 🐧") }
        )
        OutlinedTextField(
            value = usernames, onValueChange = { usernames = it },
            modifier = Modifier.fillMaxWidth(), minLines = 3,
            label = { Text("Участники") }, placeholder = { Text("@user1, @user2") }
        )
        Button(
            enabled = !busy && title.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(15.dp),
            onClick = {
                val me = auth.currentUser?.uid
                if (me.isNullOrBlank()) {
                    status = "Сначала войди в аккаунт."
                } else {
                    val requested = usernames.split(",", ";", "\n")
                        .map { it.trim().removePrefix("@").lowercase() }
                        .filter { it.isNotBlank() }.distinct()
                    if (requested.size > 49) {
                        status = "Можно добавить не более 49 участников за раз."
                    } else {
                        busy = true
                        status = "Ищу участников…"
                        db.collection("users").document(me).get()
                            .addOnSuccessListener { myProfile ->
                                val myName = myProfile.getString("displayName") ?: "Пользователь"
                                val ids = mutableListOf(me)
                                val names = mutableMapOf(me to myName)
                                fun createGroup() {
                                    val chatRef = db.collection("chats").document()
                                    val members = ids.distinct()
                                    chatRef.set(mapOf(
                                        "memberIds" to members,
                                        "memberNames" to names,
                                        "type" to "group",
                                        "title" to title.trim(),
                                        "createdBy" to me,
                                        "lastMessage" to "",
                                        "createdAt" to FieldValue.serverTimestamp(),
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )).addOnSuccessListener {
                                        busy = false
                                        onCreated(chatRef.id, title.trim())
                                    }.addOnFailureListener {
                                        busy = false
                                        status = "Не удалось создать группу. Проверь правила Firestore."
                                    }
                                }
                                if (requested.isEmpty()) {
                                    busy = false
                                    status = "Добавь хотя бы одного участника по @username."
                                } else {
                                    var remaining = requested.size
                                    requested.forEach { username ->
                                        db.collection("usernameDirectory").document(username).get()
                                            .addOnSuccessListener { userDoc ->
                                                val uid = userDoc.getString("uid")
                                                if (!uid.isNullOrBlank() && uid != me) {
                                                    db.collection("users").document(uid).get()
                                                        .addOnSuccessListener { profile ->
                                                            if (profile.exists()) {
                                                                ids.add(uid)
                                                                names[uid] = profile.getString("displayName") ?: username
                                                            }
                                                            remaining--
                                                            if (remaining == 0) createGroup()
                                                        }
                                                        .addOnFailureListener {
                                                            remaining--
                                                            if (remaining == 0) createGroup()
                                                        }
                                                } else {
                                                    remaining--
                                                    if (remaining == 0) createGroup()
                                                }
                                            }
                                            .addOnFailureListener {
                                                remaining--
                                                if (remaining == 0) createGroup()
                                            }
                                    }
                                }
                            }
                            .addOnFailureListener {
                                busy = false
                                status = "Не удалось загрузить твой профиль."
                            }
                    }
                }
            }
        ) {
            if (busy) CircularProgressIndicator() else Text("Создать группу")
        }
        Text(status, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f))
    }
}
