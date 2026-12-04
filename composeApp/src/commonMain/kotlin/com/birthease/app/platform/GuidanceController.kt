package com.birthease.app.platform

import com.birthease.app.domain.model.BreathPhaseType
import com.birthease.app.domain.model.HapticCue
import com.birthease.app.i18n.LocalizationRepository
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GuidancePreferences(
    val hapticsEnabled: Boolean = true,
    val chimesEnabled: Boolean = true,
    /** Spoken cues. Premium ("Voice-Guided Audio Sessions"). */
    val voiceEnabled: Boolean = true,
)

/** Device-local guidance toggles (not synced: they depend on the phone, not the person). */
class GuidanceSettings(private val settings: Settings) {
    private val _prefs = MutableStateFlow(
        GuidancePreferences(
            hapticsEnabled = settings.getBoolean(KEY_HAPTICS, true),
            chimesEnabled = settings.getBoolean(KEY_CHIMES, true),
            voiceEnabled = settings.getBoolean(KEY_VOICE, true),
        ),
    )
    val prefs: StateFlow<GuidancePreferences> = _prefs.asStateFlow()

    fun update(transform: (GuidancePreferences) -> GuidancePreferences) {
        val next = transform(_prefs.value)
        settings.putBoolean(KEY_HAPTICS, next.hapticsEnabled)
        settings.putBoolean(KEY_CHIMES, next.chimesEnabled)
        settings.putBoolean(KEY_VOICE, next.voiceEnabled)
        _prefs.value = next
    }

    private companion object {
        const val KEY_HAPTICS = "guidance.haptics"
        const val KEY_CHIMES = "guidance.chimes"
        const val KEY_VOICE = "guidance.voice"
    }
}

/**
 * One place that turns a cue into haptics + chime + voice according to the user's settings
 * and entitlement. Screens call this instead of the platform engines directly.
 */
class GuidanceController(
    private val haptics: HapticEngine,
    private val sounds: SoundPlayer,
    private val voice: VoiceCoach,
    private val settings: GuidanceSettings,
    private val localization: LocalizationRepository,
) {
    private fun say(text: String) = voice.speak(text, localization.language.ttsTag)

    suspend fun prepare() = sounds.preload()

    fun breathPhase(type: BreathPhaseType, haptic: HapticCue, spokenCue: String?, voiceAllowed: Boolean) {
        val prefs = settings.prefs.value
        if (prefs.hapticsEnabled) haptics.play(haptic)
        if (prefs.chimesEnabled) {
            when (type) {
                BreathPhaseType.INHALE -> sounds.play(SoundCue.INHALE, volume = 0.5f)
                BreathPhaseType.EXHALE -> sounds.play(SoundCue.EXHALE, volume = 0.45f)
                BreathPhaseType.REST -> Unit
            }
        }
        if (voiceAllowed && prefs.voiceEnabled && spokenCue != null) say(spokenCue)
    }

    fun segment(haptic: HapticCue, spokenCue: String, voiceAllowed: Boolean) {
        val prefs = settings.prefs.value
        if (prefs.hapticsEnabled) haptics.play(haptic)
        if (prefs.chimesEnabled) sounds.play(SoundCue.INHALE, volume = 0.4f)
        if (voiceAllowed && prefs.voiceEnabled) say(spokenCue)
    }

    fun tap(cue: HapticCue = HapticCue.TRANSITION) {
        if (settings.prefs.value.hapticsEnabled) haptics.play(cue)
    }

    fun complete() {
        val prefs = settings.prefs.value
        if (prefs.hapticsEnabled) haptics.play(HapticCue.DOUBLE_PULSE)
        if (prefs.chimesEnabled) sounds.play(SoundCue.COMPLETE, volume = 0.6f)
    }

    fun stop() {
        haptics.stop()
        voice.stop()
    }
}
