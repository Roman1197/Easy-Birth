package com.birthease.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class BreathingTechnique(val displayName: String) {
    UP_BREATHING("Up-Breathing"),
    WAVE_BREATHING("Wave Breathing"),
    DOWN_BREATHING("Down-Breathing (J-Breath)"),
}

/**
 * Phases intentionally exclude a breath-hold: sustained breath-holding while pushing
 * ("purple pushing") is what Down-Breathing is designed to avoid.
 */
@Serializable
enum class BreathPhaseType(val prompt: String) {
    INHALE("Breathe in"),
    EXHALE("Breathe out"),
    REST("Rest"),
}

/**
 * @property targetScale radius of the visualizer circle at the end of this phase, 0.0–1.0.
 */
@Serializable
data class BreathPhase(
    val type: BreathPhaseType,
    val durationMillis: Long,
    val cue: String,
    val targetScale: Float,
    val haptic: HapticCue,
) {
    init {
        require(durationMillis in 1_000L..20_000L) { "Breath phase must be 1–20 s, was $durationMillis ms" }
        require(targetScale in 0f..1f) { "targetScale must be within 0..1, was $targetScale" }
    }
}

@Serializable
data class BreathingPattern(
    val id: String,
    val technique: BreathingTechnique,
    val title: String,
    val subtitle: String,
    val description: String,
    val instructions: List<String>,
    val safetyNotes: List<String>,
    val recommendedStages: Set<PregnancyStage>,
    /** One full cycle; the visualizer repeats it [defaultCycles] times. */
    val phases: List<BreathPhase>,
    val defaultCycles: Int,
    val defaultAccess: AccessTier,
    val voiceTrackKey: String,
) {
    init {
        require(phases.isNotEmpty()) { "Pattern '$id' needs phases" }
        require(defaultCycles in 1..60) { "Pattern '$id' cycles must be 1..60" }
    }

    val cycleDurationMillis: Long get() = phases.sumOf { it.durationMillis }

    val sessionDurationMillis: Long get() = cycleDurationMillis * defaultCycles
}
