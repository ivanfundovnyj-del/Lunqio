package com.vayboy.lunqio

import com.google.firebase.auth.FirebaseAuth
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object PushNotifier {
    fun notifyChat(chatId: String, preview: String) {
        val endpoint = BuildConfig.PUSH_WORKER_URL
        val user = FirebaseAuth.getInstance().currentUser
        if (endpoint.isBlank() || user == null) return

        user.getIdToken(false).addOnSuccessListener { tokenResult ->
            val idToken = tokenResult.token ?: return@addOnSuccessListener
            Thread {
                runCatching {
                    val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        doOutput = true
                        connectTimeout = 10000
                        readTimeout = 15000
                        setRequestProperty("Authorization", "Bearer $idToken")
                        setRequestProperty("Content-Type", "application/json")
                    }
                    connection.outputStream.use { output ->
                        output.write(JSONObject()
                            .put("chatId", chatId)
                            .put("text", preview.take(240))
                            .toString().toByteArray(Charsets.UTF_8))
                    }
                    connection.inputStream?.close()
                    connection.disconnect()
                }
            }.start()
        }
    }
}
