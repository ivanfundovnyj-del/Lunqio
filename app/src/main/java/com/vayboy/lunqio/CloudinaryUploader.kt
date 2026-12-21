package com.vayboy.lunqio

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class UploadedLunqioMedia(
    val secureUrl: String,
    val resourceType: String,
    val fileName: String
)

object CloudinaryUploader {
    fun upload(context: Context, uri: Uri): UploadedLunqioMedia {
        val cloud = BuildConfig.CLOUDINARY_CLOUD_NAME
        val preset = BuildConfig.CLOUDINARY_UPLOAD_PRESET
        require(cloud.matches(Regex("^[A-Za-z0-9_-]+$")) && preset.isNotBlank()) {
            "Сначала настрой CLOUDINARY_CLOUD_NAME и CLOUDINARY_UPLOAD_PRESET в GitHub Secrets."
        }

        val fileName = queryFileName(context, uri)
        val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Не удалось прочитать выбранный файл.")
        require(bytes.isNotEmpty()) { "Файл пустой." }
        require(bytes.size <= 20 * 1024 * 1024) { "Максимальный размер файла — 20 МБ." }

        val boundary = "Lunqio-${UUID.randomUUID()}"
        val connection = (URL("https://api.cloudinary.com/v1_1/$cloud/auto/upload").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 20000
            readTimeout = 60000
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }

        connection.outputStream.use { output ->
            fun field(name: String, value: String) {
                output.write("--$boundary\r\n".toByteArray())
                output.write("Content-Disposition: form-data; name=\"$name\"\r\n\r\n".toByteArray())
                output.write(value.toByteArray(Charsets.UTF_8))
                output.write("\r\n".toByteArray())
            }
            field("upload_preset", preset)
            output.write("--$boundary\r\n".toByteArray())
            output.write("Content-Disposition: form-data; name=\"file\"; filename=\"${fileName.replace("\"", "_")}\"\r\n".toByteArray())
            output.write("Content-Type: $mime\r\n\r\n".toByteArray())
            output.write(bytes)
            output.write("\r\n--$boundary--\r\n".toByteArray())
            output.flush()
        }

        val code = connection.responseCode
        val response = (if (code in 200..299) connection.inputStream else connection.errorStream)
            ?.bufferedReader()?.use { it.readText() }.orEmpty()
        connection.disconnect()
        if (code !in 200..299) {
            val reason = runCatching { JSONObject(response).optJSONObject("error")?.optString("message") ?: "HTTP $code" }
                .getOrDefault("HTTP $code")
            throw IllegalStateException("Загрузка не удалась: $reason")
        }
        val json = JSONObject(response)
        return UploadedLunqioMedia(
            secureUrl = json.getString("secure_url"),
            resourceType = json.optString("resource_type", "raw"),
            fileName = fileName
        )
    }

    private fun queryFileName(context: Context, uri: Uri): String {
        var name = "attachment"
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) name = cursor.getString(index) ?: name
            }
        }
        return name.take(120).replace(Regex("[\\r\\n]"), "_")
    }
}
