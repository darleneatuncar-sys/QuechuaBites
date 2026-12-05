package org.example.project

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.Clip

@Composable
actual fun rememberLocalAudioPlayer(): LocalAudioPlayer = remember { JvmLocalAudioPlayer() }

private class JvmLocalAudioPlayer : LocalAudioPlayer {
    private val generatedAudio = mutableMapOf<String, ByteArray>()
    private val activeClips = mutableSetOf<Clip>()

    override suspend fun play(phrase: String): AudioPlaybackResult {
        bundledAudioName(phrase)?.let { audioName ->
            val audioUrl = javaClass.classLoader.getResource("audio/$audioName.wav")
            if (audioUrl != null) return playBundledAudio(audioUrl)
        }

        val apiKey = System.getenv("GEMINI_API_KEY").orEmpty()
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

    private fun playBundledAudio(audioUrl: java.net.URL): AudioPlaybackResult {
        return try {
            AudioSystem.getAudioInputStream(BufferedInputStream(audioUrl.openStream())).use { stream ->
                // A 44.1 kHz PCM stream is accepted by more Windows audio devices
                // than the original 48 kHz recordings while preserving the voice.
                val deviceFormat = AudioFormat(44_100f, 16, 1, true, false)
                val playableStream = if (AudioSystem.isConversionSupported(deviceFormat, stream.format)) {
                    AudioSystem.getAudioInputStream(deviceFormat, stream)
                } else {
                    stream
                }
                val clip = AudioSystem.getClip()
                clip.open(playableStream)
                activeClips += clip
                clip.addLineListener { event ->
                    if (event.type == javax.sound.sampled.LineEvent.Type.STOP) {
                        event.line.close()
                        activeClips -= clip
                    }
                }
                clip.start()
            }
            AudioPlaybackResult("Playing pronunciation…")
        } catch (_: Exception) {
            AudioPlaybackResult("Audio could not start. Check that your computer audio output is available.")
        }
    }

    private fun playPcmAudio(pcmAudio: ByteArray) {
        val format = AudioFormat(24_000f, 16, 1, true, false)
        AudioInputStream(ByteArrayInputStream(pcmAudio), format, (pcmAudio.size / format.frameSize).toLong()).use { stream ->
            val clip = AudioSystem.getClip()
            clip.open(stream)
            clip.addLineListener { event ->
                if (event.type == javax.sound.sampled.LineEvent.Type.STOP) event.line.close()
            }
            clip.start()
        }
    }
}
