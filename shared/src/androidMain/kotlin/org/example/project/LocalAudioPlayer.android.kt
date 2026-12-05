package org.example.project

import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

@Composable
actual fun rememberLocalAudioPlayer(): LocalAudioPlayer {
    val context = LocalContext.current.applicationContext
    return remember(context) { AndroidLocalAudioPlayer(context) }
}

private class AndroidLocalAudioPlayer(
    private val context: Context,
) : LocalAudioPlayer {
    private val generatedAudio = mutableMapOf<String, ByteArray>()

    override suspend fun play(phrase: String): AudioPlaybackResult {
        bundledAudioName(phrase)?.let { audioName ->
            val resourceId = context.resources.getIdentifier(
                audioName,
                "raw",
                context.packageName,
            )
            if (resourceId != 0) return playBundledAudio(resourceId)
        }

        val apiKey = context.packageManager
            .getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
            .metaData
            ?.getString("org.example.project.GEMINI_API_KEY")
            .orEmpty()
        if (apiKey.isNotBlank()) {
            return try {
                val pcmAudio = generatedAudio[phrase]
                    ?: requestGeminiSpeech(apiKey, pronunciationPrompt(phrase)).also { generatedAudio[phrase] = it }
                playPcmAudio(pcmAudio)
                AudioPlaybackResult("Playing Gemini-generated pronunciation…")
            } catch (error: Exception) {
                val message = error.message.orEmpty()
                if (message.contains("HTTP 429")) {
                    AudioPlaybackResult("Gemini has reached its temporary request limit. Please wait a moment and try again.")
                } else {
                    AudioPlaybackResult("Gemini could not generate the pronunciation: ${error.message ?: "unknown error"}")
                }
            }
        }

        return AudioPlaybackResult("This word does not have a bundled recording yet.")
    }

    private fun playBundledAudio(resourceId: Int): AudioPlaybackResult {
        return try {
            MediaPlayer.create(context, resourceId)?.let { player ->
                player.setOnCompletionListener { it.release() }
                player.setOnErrorListener { mediaPlayer, _, _ ->
                    mediaPlayer.release()
                    true
                }
                player.start()
                AudioPlaybackResult("Playing pronunciation…")
            } ?: AudioPlaybackResult("The audio file could not be opened.")
        } catch (_: Exception) {
            AudioPlaybackResult("The audio file could not be played.")
        }
    }

    private fun playPcmAudio(pcmAudio: ByteArray) {
        val wavFile = File.createTempFile("rimaykullayki", ".wav", context.cacheDir)
        wavFile.outputStream().use { output ->
            output.write(wavHeader(pcmAudio.size))
            output.write(pcmAudio)
        }
        MediaPlayer.create(context, Uri.fromFile(wavFile))?.let { player ->
            player.setOnCompletionListener { mediaPlayer ->
                mediaPlayer.release()
                wavFile.delete()
            }
            player.setOnErrorListener { mediaPlayer, _, _ ->
                mediaPlayer.release()
                wavFile.delete()
                true
            }
            player.start()
        } ?: error("The generated audio could not be opened.")
    }

    private fun wavHeader(dataSize: Int): ByteArray = ByteBuffer.allocate(44)
        .order(ByteOrder.LITTLE_ENDIAN)
        .put("RIFF".encodeToByteArray()).putInt(36 + dataSize).put("WAVE".encodeToByteArray())
        .put("fmt ".encodeToByteArray()).putInt(16).putShort(1.toShort()).putShort(1.toShort())
        .putInt(24_000).putInt(48_000).putShort(2.toShort()).putShort(16.toShort())
        .put("data".encodeToByteArray()).putInt(dataSize).array()
}
