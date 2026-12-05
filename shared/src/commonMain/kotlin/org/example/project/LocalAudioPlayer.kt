package org.example.project

import androidx.compose.runtime.Composable

/** A small, platform-native player for the lesson audio bundled with the app. */
interface LocalAudioPlayer {
    /** Pronounces exactly the phrase displayed by the current lesson. */
    suspend fun play(phrase: String): AudioPlaybackResult
}

data class AudioPlaybackResult(val message: String)

/**
 * Maps lesson text to the lowercase file name used by both native platforms.
 * Human recordings are intentionally preferred because they work offline and
 * preserve the intended Chanka Quechua pronunciation.
 */
internal fun bundledAudioName(phrase: String): String? = when (phrase.trim().lowercase()) {
    "allqu" -> "allqu"
    "ama hina kaspa" -> "ama_hina_kaspa"
    "ari" -> "ari"
    "chuku" -> "chuku"
    "churi" -> "churi"
    "hamuy" -> "hamuy"
    "hatun" -> "hatun"
    "inti" -> "inti"
    "kachi" -> "kachi"
    "killa" -> "killa"
    "kiwicha" -> "kiwicha"
    "kunan" -> "kunan"
    "kusi" -> "kusi"
    "llama" -> "llama"
    "llaqta" -> "llaqta"
    "mama" -> "mama"
    "mana" -> "mana"
    "manka" -> "manka"
    "mayu" -> "mayu"
    "misi" -> "misi"
    "nina" -> "nina"
    "ñawi" -> "nawi"
    "pampachaway" -> "pampachaway"
    "pani" -> "pani"
    "papa" -> "papa"
    "paqarin" -> "paqarin"
    "puma" -> "puma"
    "punku" -> "punku"
    "puñuy" -> "punuy"
    "qillqa" -> "qillqa"
    "rinri" -> "rinri"
    "riy" -> "riy"
    "sara" -> "sara"
    "sinqa" -> "sinqa"
    "sulpayki", "sulpayki / añay" -> "sulpayki"
    "sunqu" -> "sunqu"
    "tayta" -> "tayta"
    "tupananchiskama" -> "tupananchiskama"
    "tuta" -> "tuta"
    "uchu" -> "uchu"
    "uma" -> "uma"
    "urpi" -> "urpi"
    "ususi" -> "ususi"
    "wasi" -> "wasi"
    "wata" -> "wata"
    "yaku" -> "yaku"
    else -> null
}

/**
 * Supplies the appropriate offline audio player for the current platform.
 * Android uses its packaged `res/raw` resource and desktop uses a classpath resource.
 */
@Composable
expect fun rememberLocalAudioPlayer(): LocalAudioPlayer
