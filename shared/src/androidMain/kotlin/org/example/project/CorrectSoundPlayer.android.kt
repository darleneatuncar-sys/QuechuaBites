package org.example.project

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberCorrectSoundPlayer(): CorrectSoundPlayer = remember { AndroidCorrectSoundPlayer() }

private class AndroidCorrectSoundPlayer : CorrectSoundPlayer {
    private val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 60)

    override fun play() {
        tone.startTone(ToneGenerator.TONE_PROP_ACK, 110)
    }
}
