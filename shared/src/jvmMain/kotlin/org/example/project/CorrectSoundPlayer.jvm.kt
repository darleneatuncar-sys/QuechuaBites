package org.example.project

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import kotlin.math.sin

@Composable
actual fun rememberCorrectSoundPlayer(): CorrectSoundPlayer = remember { JvmCorrectSoundPlayer() }

private class JvmCorrectSoundPlayer : CorrectSoundPlayer {
    override fun play() {
        Thread {
            runCatching {
                val format = AudioFormat(44_100f, 16, 1, true, false)
                val frames = 4_850
                val data = ByteArray(frames * 2)
                repeat(frames) { index ->
                    val fade = (1f - index.toFloat() / frames).coerceAtLeast(0f)
                    val sample = (sin(2.0 * Math.PI * 880.0 * index / 44_100.0) * 7_500 * fade).toInt().toShort()
                    data[index * 2] = (sample.toInt() and 0xFF).toByte()
                    data[index * 2 + 1] = (sample.toInt() shr 8).toByte()
                }
                val line = AudioSystem.getSourceDataLine(format)
                line.open(format)
                line.start()
                line.write(data, 0, data.size)
                line.drain()
                line.close()
            }
        }.apply { isDaemon = true; start() }
    }
}
