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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging

@Composable
fun AuthGate(content: @Composable () -> Unit) {
    val auth = remember { FirebaseAuth.getInstance() }
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { currentUser = it.currentUser }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }
    DisposableEffect(currentUser?.uid) {
        val uid = currentUser?.uid
        if (!uid.isNullOrBlank()) {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                FirebaseFirestore.getInstance().collection("users").document(uid)
                    .update("fcmTokens", FieldValue.arrayUnion(token))
            }
        }
        onDispose { }
    }
    if (currentUser == null) AuthScreen() else content()
}

@Composable
private fun AuthScreen() {
    val auth = remember { FirebaseAuth.getInstance() }
    val db = remember { FirebaseFirestore.getInstance() }
    var isRegister by remember { mutableStateOf(true) }
    var name by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Создай аккаунт, чтобы начать общаться.") }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("🐧", fontSize = 54.sp)
        Spacer(Modifier.height(12.dp))
        Text("Lunqio", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(if (isRegister) "Создать аккаунт" else "С возвращением",
            fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(18.dp))
        if (isRegister) {
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(),
                label = { Text("Твоё имя") }, singleLine = true)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(username, { username = it.trim().removePrefix("@").lowercase() },
                Modifier.fillMaxWidth(), label = { Text("Имя пользователя") },
                placeholder = { Text("username") }, singleLine = true)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(phone, { phone = it }, Modifier.fillMaxWidth(),
                label = { Text("Телефон (необязательно)") }, placeholder = { Text("+49...") }, singleLine = true)
            Spacer(Modifier.height(8.dp))
        }
        OutlinedTextField(email, { email = it.trim() }, Modifier.fillMaxWidth(),
            label = { Text("Электронная почта") }, singleLine = true)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(),
            label = { Text("Пароль") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                val cleanEmail = email.trim()
                val cleanPhone = phone.filter { it.isDigit() || it == '+' }
                if (!cleanEmail.contains("@") || password.length < 6) {
                    message = "Укажи правильную почту и пароль минимум из 6 символов."
                } else if (isRegister && (name.isBlank() || username.length < 3 ||
                    !username.matches(Regex("^[a-z0-9_]+$")))) {
                    message = "Имя обязательно. Username: от 3 символов, латиница, цифры и _."
                } else if (isRegister && cleanPhone.isNotBlank() &&
                    !cleanPhone.matches(Regex("^\\+[1-9][0-9]{7,14}$"))) {
                    message = "Телефон укажи в международном формате, например +491234567890."
                } else {
                    busy = true
                    message = if (isRegister) "Создаю аккаунт…" else "Выполняю вход…"
                    val finishError: (Exception) -> Unit = { error ->
                        busy = false
                        message = when {
                            error.message?.contains("EMAIL_EXISTS") == true -> "Эта почта уже зарегистрирована."
                            error.message?.contains("WEAK_PASSWORD") == true -> "Пароль слишком простой."
                            error.message?.contains("INVALID_LOGIN_CREDENTIALS") == true -> "Неверная почта или пароль."
                            error.message?.contains("OPERATION_NOT_ALLOWED") == true -> "В Firebase включи вход по Email/Password."
                            else -> error.localizedMessage ?: "Не удалось выполнить операцию. Проверь интернет."
                        }
                    }
                    if (isRegister) {
                        auth.createUserWithEmailAndPassword(cleanEmail, password)
                            .addOnSuccessListener { result ->
                                val uid = result.user?.uid
                                if (uid == null) {
                                    busy = false
                                    message = "Аккаунт создан, но не удалось получить его ID."
                                } else {
                                    val saveProfile: (Boolean) -> Unit = { includePhone ->
                                        val profile = hashMapOf<String, Any>(
                                            "uid" to uid,
                                            "displayName" to name.trim(),
                                            "username" to username.trim().removePrefix("@").lowercase(),
                                            "about" to "",
                                            "discoverableByPhone" to includePhone,
                                            "createdAt" to FieldValue.serverTimestamp(),
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                        val batch = db.batch()
                                        batch.set(db.collection("users").document(uid), profile)
                                        batch.set(db.collection("usernameDirectory").document(
                                            username.trim().removePrefix("@").lowercase()
                                        ), mapOf("uid" to uid, "username" to username.trim().removePrefix("@").lowercase()))
                                        if (includePhone) {
                                            batch.set(db.collection("phoneDirectory").document(cleanPhone),
                                                mapOf("uid" to uid, "phoneE164" to cleanPhone))
                                        }
                                        batch.commit().addOnSuccessListener {
                                            busy = false
                                            message = if (cleanPhone.isNotBlank() && !includePhone)
                                                "Аккаунт создан. Этот номер уже используется, поэтому его не привязали."
                                            else "Аккаунт готов!"
                                        }.addOnFailureListener { error ->
                                            busy = false
                                            message = "Аккаунт создан, но профиль не сохранился: ${error.localizedMessage}"
                                        }
                                    }
                                    if (cleanPhone.isNotBlank()) {
                                        db.collection("phoneDirectory").document(cleanPhone).get()
                                            .addOnSuccessListener { doc -> saveProfile(!doc.exists()) }
                                            .addOnFailureListener { saveProfile(false) }
                                    } else saveProfile(false)
                                }
                            }.addOnFailureListener(finishError)
                    } else {
                        auth.signInWithEmailAndPassword(cleanEmail, password)
                            .addOnSuccessListener { busy = false }
                            .addOnFailureListener(finishError)
                    }
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) { Text(if (busy) "Подожди…" else if (isRegister) "Зарегистрироваться" else "Войти") }
        TextButton(onClick = {
            isRegister = !isRegister
            message = if (isRegister) "Создай аккаунт, чтобы начать общаться." else "Войди в свой аккаунт Lunqio."
        }, modifier = Modifier.fillMaxWidth()) {
            Text(if (isRegister) "Уже есть аккаунт? Войти" else "Нет аккаунта? Зарегистрироваться")
        }
        Spacer(Modifier.height(8.dp))
        Text(message, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f))
        Spacer(Modifier.height(12.dp))
        Text("Для регистрации нужен интернет. Пароль хранится в Firebase Authentication, а профиль — в Firestore.",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
    }
}
