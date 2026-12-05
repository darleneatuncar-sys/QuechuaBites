package org.example.project

import androidx.compose.runtime.Composable

/** Plays a short, non-verbal confirmation sound after a correct answer. */
interface CorrectSoundPlayer {
    fun play()
}

@Composable
expect fun rememberCorrectSoundPlayer(): CorrectSoundPlayer
