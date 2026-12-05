package org.example.project

internal const val GEMINI_TTS_MODEL = "gemini-3.8-flash-lite-tts"
/** Gemini TTS reads its input aloud, so send only the lesson phrase itself. */
internal fun pronunciationPrompt(phrase: String) = phrase.trim()

internal expect suspend fun requestGeminiSpeech(apiKey: String, text: String): ByteArray
