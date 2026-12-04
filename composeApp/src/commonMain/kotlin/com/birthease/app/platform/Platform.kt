package com.birthease.app.platform

import androidx.compose.runtime.Composable
import com.birthease.app.domain.model.HapticCue

/**
 * Haptic engine for eyes-closed breathing and contraction pacing.
 * Android: Vibrator waveforms. iOS: UIImpactFeedbackGenerator sequences.
 */
interface HapticEngine {
    fun play(cue: HapticCue)
    fun stop()
}

/** Short bundled sound cues (files in composeResources/files). */
enum class SoundCue(val resourcePath: String) {
    INHALE("files/chime_inhale.wav"),
    EXHALE("files/chime_exhale.wav"),
    COMPLETE("files/bell_complete.wav"),
}

/** Low-latency chime playback. Android: SoundPool. iOS: AVAudioPlayer. */
interface SoundPlayer {
    suspend fun preload()
    fun play(cue: SoundCue, volume: Float = 0.8f)
    fun release()
}

/**
 * Spoken guidance (text-to-speech), so every cue in the seed data can be voiced without
 * shipping recorded audio. Android: TextToSpeech. iOS: AVSpeechSynthesizer.
 * Both are configured to keep playing with the screen dimmed during a session.
 */
interface VoiceCoach {
    /**
     * Speaks [text] with a voice for [languageTag] (e.g. "he-IL"). If the device has no voice for that
     * language the cue is skipped rather than read with the wrong accent; haptics and chimes still guide.
     */
    fun speak(text: String, languageTag: String)
    fun stop()
    fun shutdown()
}

/** System share sheet, used to export the contraction log. */
interface ShareService {
    fun shareText(subject: String, text: String)
}

/** Keeps the display awake while the composable is in composition (active labor / breathing screens). */
@Composable
expect fun KeepScreenOn()
