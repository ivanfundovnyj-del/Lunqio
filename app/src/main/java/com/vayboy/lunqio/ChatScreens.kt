package com.vayboy.lunqio

import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions

private data class LunqioChatRow(
    val id: String,
    val title: String,
    val preview: String,
    val updatedAt: Long
)

private data class LunqioMessage(
    val id: String,
    val senderId: String,
    val text: String,
    val attachmentUrl: String? = null,
    val attachmentType: String? = null,
    val fileName: String? = null
)

@Composable
fun RealChatsScreen(onOpenChat: (String, String) -> Unit) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid
    val db = remember { FirebaseFirestore.getInstance() }
    var chats by remember { mutableStateOf<List<LunqioChatRow>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    DisposableEffect(uid) {
        var registration: ListenerRegistration? = null
        if (uid != null) {
            registration = db.collection("chats").whereArrayContains("memberIds", uid)
                .addSnapshotListener { snapshot, exception ->
                    if (exception != null) {
                        loading = false
                        error = "Не удалось загрузить чаты: проверь правила Firestore."
                    } else {
                        chats = snapshot?.documents.orEmpty().mapNotNull { doc ->
                            val members = doc.get("memberIds") as? List<*> ?: return@mapNotNull null
                            val peer = members.filterIsInstance<String>().firstOrNull { it != uid }
                            val names = doc.get("memberNames") as? Map<*, *>
                            val title = if (doc.getString("type") == "group") {
                                doc.getString("title") ?: "Группа Lunqio"
                            } else {
                                (peer?.let { names?.get(it) as? String }) ?: "Чат Lunqio"
                            }
                            LunqioChatRow(
                                doc.id, title,
                                doc.getString("lastMessage") ?: "Начни общение",
                                doc.getTimestamp("updatedAt")?.toDate()?.time ?: 0L
                            )
                        }.sortedByDescending { it.updatedAt }
                        loading = false
                        error = null
                    }
                }
        } else {
            loading = false
            error = "Сначала войди в аккаунт."
        }
        onDispose { registration?.remove() }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp)) {
        Text("Сообщения", fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Твои переписки синхронизируются через интернет.",
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f), fontSize = 13.sp)
        Spacer(Modifier.size(12.dp))
        when {
            loading -> Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Text("Загружаю чаты…", modifier = Modifier.padding(top = 12.dp))
            }
            error != null -> Text(error!!, color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(12.dp))
            chats.isEmpty() -> Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🐧", fontSize = 40.sp)
                    Text("Пока нет чатов", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("Найди пользователя в разделе «Контакты» и начни переписку.",
                        modifier = Modifier.padding(top = 6.dp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
                }
            }
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(chats, key = { it.id }) { chat ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenChat(chat.id, chat.title) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                Modifier.size(48.dp).clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) { Text("🐧", fontSize = 24.sp) }
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(chat.title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                                Text(chat.preview, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

fun openOrCreateDirectChat(
    targetUid: String,
    targetName: String,
    onReady: (String) -> Unit,
    onError: (String) -> Unit
) {
    val currentUid = FirebaseAuth.getInstance().currentUser?.uid
    if (currentUid.isNullOrBlank()) {
        onError("Сначала войди в аккаунт.")
        return
    }
    if (currentUid == targetUid) {
        onError("Это твой собственный профиль.")
        return
    }
    val db = FirebaseFirestore.getInstance()
    val members = listOf(currentUid, targetUid).sorted()
    val chatId = members.joinToString("_")
    val ref = db.collection("chats").document(chatId)
    val currentProfileRef = db.collection("users").document(currentUid)
    currentProfileRef.get().addOnSuccessListener { currentProfile ->
        val currentName = currentProfile.getString("displayName") ?: "Пользователь"
        val data = hashMapOf<String, Any>(
            "memberIds" to members,
            "memberNames" to mapOf(currentUid to currentName, targetUid to targetName),
            "type" to "direct",
            "updatedAt" to FieldValue.serverTimestamp()
        )
        ref.set(data, SetOptions.merge()).addOnSuccessListener { onReady(chatId) }
            .addOnFailureListener { onError("Не удалось создать чат. Проверь правила Firestore.") }
    }.addOnFailureListener { onError("Не удалось загрузить твой профиль. Попробуй войти снова.") }
}

@Composable
fun ConversationScreen(chatId: String, title: String) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
    val context = androidx.compose.ui.platform.LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    var uploading by remember { mutableStateOf(false) }
    var messages by remember { mutableStateOf<List<LunqioMessage>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val attachmentPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            uploading = true
            error = null
            Thread {
                val result = runCatching { CloudinaryUploader.upload(context, uri) }
                Handler(Looper.getMainLooper()).post {
                    uploading = false
                    result.onSuccess { media ->
                        val label = if (media.resourceType == "image") "Фото" else "Файл: ${media.fileName}"
                        val chatRef = db.collection("chats").document(chatId)
                        chatRef.collection("messages").add(mapOf(
                            "senderId" to uid,
                            "text" to label,
                            "attachmentUrl" to media.secureUrl,
                            "attachmentType" to media.resourceType,
                            "fileName" to media.fileName,
                            "createdAt" to FieldValue.serverTimestamp()
                        )).addOnSuccessListener { messageDoc ->
                            chatRef.update(mapOf(
                                "lastMessage" to label,
                                "lastSenderId" to uid,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )).addOnSuccessListener {
                                PushNotifier.notifyChat(chatId, messageDoc.id)
                            }
                        }.addOnFailureListener {
                            error = "Файл загружен, но сообщение не отправилось."
                        }
                    }.onFailure {
                        error = it.message ?: "Не удалось загрузить файл."
                    }
                }
            }.start()
        }
    }

    DisposableEffect(chatId) {
        val registration = db.collection("chats").document(chatId)
            .collection("messages").orderBy("createdAt", Query.Direction.ASCENDING).limit(300)
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    error = "Не удалось загрузить сообщения. Проверь правила Firestore."
                } else {
                    messages = snapshot?.documents.orEmpty().map { doc ->
                        LunqioMessage(
                            doc.id,
                            doc.getString("senderId") ?: "",
                            doc.getString("text") ?: "",
                            doc.getString("attachmentUrl"),
                            doc.getString("attachmentType"),
                            doc.getString("fileName")
                        )
                    }
                    error = null
                }
            }
        onDispose { registration.remove() }
    }

    Column(Modifier.fillMaxSize()) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp))
        if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(horizontal = 16.dp))
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
            reverseLayout = false,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            items(messages, key = { it.id }) { message ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (message.senderId == uid) Arrangement.End else Arrangement.Start
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (message.senderId == uid)
                                MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(17.dp)
                    ) {
                        Column(Modifier.padding(8.dp)) {
                            if (message.attachmentUrl != null) {
                                if (message.attachmentType == "image") {
                                    AsyncImage(
                                        model = message.attachmentUrl,
                                        contentDescription = message.fileName ?: "Изображение",
                                        modifier = Modifier.width(220.dp).height(180.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(message.attachmentUrl)))
                                                }
                                            },
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Text(
                                        "📎 ${message.fileName ?: "Открыть файл"}",
                                        modifier = Modifier.clickable {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(message.attachmentUrl)))
                                            }
                                        }.padding(8.dp),
                                        color = if (message.senderId == uid) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.primary
                                    )
                                }
                            } else {
                                Text(message.text, modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp),
                                    color = if (message.senderId == uid) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        }
        if (uploading) Text("Загружаю вложение…", modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.primary)
        Row(
            Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { attachmentPicker.launch("*/*") }, enabled = !uploading) {
                Text("＋", fontSize = 23.sp, color = MaterialTheme.colorScheme.primary)
            }
            OutlinedTextField(
                value = draft, onValueChange = { draft = it },
                modifier = Modifier.weight(1f), placeholder = { Text("Сообщение…") },
                maxLines = 4, shape = RoundedCornerShape(22.dp)
            )
            IconButton(
                enabled = draft.isNotBlank() && !sending && !uploading,
                onClick = {
                    val text = draft.trim()
                    if (text.isNotEmpty() && uid.isNotBlank()) {
                        sending = true
                        val chatRef = db.collection("chats").document(chatId)
                        chatRef.collection("messages").add(mapOf(
                            "senderId" to uid,
                            "text" to text,
                            "createdAt" to FieldValue.serverTimestamp()
                        )).addOnSuccessListener { messageDoc ->
                            chatRef.update(
                                mapOf(
                                    "lastMessage" to text,
                                    "lastSenderId" to uid,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).addOnSuccessListener {
                                sending = false
                                PushNotifier.notifyChat(chatId, messageDoc.id)
                            }.addOnFailureListener { sending = false; error = "Сообщение отправлено, но чат не обновился." }
                            draft = ""
                        }.addOnFailureListener {
                            sending = false
                            error = "Не удалось отправить. Проверь правила Firestore."
                        }
                    }
                }
            ) {
                Text(if (sending) "…" else "➤", color = MaterialTheme.colorScheme.primary, fontSize = 22.sp)
            }
        }
    }
}
