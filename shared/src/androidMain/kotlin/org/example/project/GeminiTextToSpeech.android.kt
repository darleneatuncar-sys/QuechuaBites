package org.example.project

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

internal actual suspend fun requestGeminiSpeech(apiKey: String, text: String): ByteArray = withContext(Dispatchers.IO) {
    val connection = (URL("https://generativelanguage.googleapis.com/v1beta/models/$GEMINI_TTS_MODEL:generateContent")
        .openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 20_000
        readTimeout = 30_000
        doOutput = true
        setRequestProperty("Content-Type", "application/json; charset=utf-8")
        setRequestProperty("x-goog-api-key", apiKey)
    }
    try {
        connection.outputStream.bufferedWriter().use { it.write(geminiRequestBody(text)) }
        val response = (if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream)
            ?.bufferedReader()?.use { it.readText() }.orEmpty()
        check(connection.responseCode in 200..299) { "Gemini request failed (HTTP ${connection.responseCode})." }
        Base64.decode(extractAudioData(response), Base64.DEFAULT)
    } finally {
        connection.disconnect()
    }
}

private fun geminiRequestBody(text: String) = """{
  "contents": [{"parts": [{"text": "${text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ")}"}]}],
  "generationConfig": {
    "responseModalities": ["AUDIO"],
    "speechConfig": {"voiceConfig": {"prebuiltVoiceConfig": {"voiceName": "Kore"}}}
  }
}"""

private fun extractAudioData(response: String): String =
    Regex("\\\"data\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"").find(response)?.groupValues?.get(1)
        ?: error("Gemini did not return audio.")
