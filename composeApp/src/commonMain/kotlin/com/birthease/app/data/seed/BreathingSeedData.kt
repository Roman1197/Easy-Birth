package com.birthease.app.data.seed

import com.birthease.app.domain.model.AccessTier
import com.birthease.app.domain.model.BreathPhase
import com.birthease.app.domain.model.BreathPhaseType.EXHALE
import com.birthease.app.domain.model.BreathPhaseType.INHALE
import com.birthease.app.domain.model.BreathPhaseType.REST
import com.birthease.app.domain.model.BreathingPattern
import com.birthease.app.domain.model.BreathingTechnique
import com.birthease.app.domain.model.HapticCue
import com.birthease.app.domain.model.PregnancyStage

object BreathingSeedData {

    /** Always free: core calm breathing must never sit behind the paywall. */
    val upBreathing = BreathingPattern(
        id = "up-breathing",
        technique = BreathingTechnique.UP_BREATHING,
        title = "Up-Breathing",
        subtitle = "Calm · Early labor",
        description = "In for 4, out for 6. A longer exhale than inhale signals your nervous system to relax, " +
            "which helps you rest and stay calm between and during early contractions.",
        instructions = listOf(
            "Breathe in through your nose as the circle grows.",
            "Breathe out slowly through soft lips as the circle shrinks—let your shoulders drop.",
            "If you lose the count, just follow the vibration.",
        ),
        safetyNotes = listOf("If you feel lightheaded or tingly, breathe normally for a few breaths before continuing."),
        recommendedStages = PregnancyStage.ALL_TRIMESTERS + PregnancyStage.EARLY_LABOR,
        phases = listOf(
            BreathPhase(INHALE, 4_000, "Breathe in…", targetScale = 1.0f, haptic = HapticCue.INHALE_RISE),
            BreathPhase(EXHALE, 6_000, "…and slowly out.", targetScale = 0.4f, haptic = HapticCue.EXHALE_FALL),
        ),
        defaultCycles = 6,
        defaultAccess = AccessTier.FREE,
        voiceTrackKey = "vo_breath_up",
    )

    /** One 60-second contraction: building (20 s) → peak (24 s) → fading (16 s). */
    val waveBreathing = BreathingPattern(
        id = "wave-breathing",
        technique = BreathingTechnique.WAVE_BREATHING,
        title = "Wave Breathing",
        subtitle = "Active contractions",
        description = "A guided 60-second wave that matches a contraction: slow breaths as it builds, slightly " +
            "lighter breaths over the peak, and long releasing breaths as it fades.",
        instructions = listOf(
            "Start when the contraction starts.",
            "Ride the peak with lighter, steady breaths—never hold your breath.",
            "Let the final long exhale carry the contraction away, then rest.",
        ),
        safetyNotes = listOf(
            "Your contractions may be shorter or longer than 60 seconds—follow your body, not the timer.",
            "If you feel dizzy, slow down and return to normal breathing.",
        ),
        recommendedStages = PregnancyStage.LABOR,
        phases = listOf(
            // Building
            BreathPhase(INHALE, 4_000, "The wave is building. Breathe in…", 0.85f, HapticCue.INHALE_RISE),
            BreathPhase(EXHALE, 6_000, "…long breath out.", 0.5f, HapticCue.EXHALE_FALL),
            BreathPhase(INHALE, 4_000, "Breathe in…", 0.9f, HapticCue.INHALE_RISE),
            BreathPhase(EXHALE, 6_000, "…and release.", 0.55f, HapticCue.EXHALE_FALL),
            // Peak
            BreathPhase(INHALE, 3_000, "Over the peak. In…", 1.0f, HapticCue.INHALE_RISE),
            BreathPhase(EXHALE, 5_000, "…and out.", 0.65f, HapticCue.EXHALE_FALL),
            BreathPhase(INHALE, 3_000, "In…", 1.0f, HapticCue.INHALE_RISE),
            BreathPhase(EXHALE, 5_000, "…and out.", 0.65f, HapticCue.EXHALE_FALL),
            BreathPhase(INHALE, 3_000, "You're at the top. In…", 1.0f, HapticCue.INHALE_RISE),
            BreathPhase(EXHALE, 5_000, "…it's starting to ease.", 0.6f, HapticCue.EXHALE_FALL),
            // Fading
            BreathPhase(INHALE, 4_000, "The wave is fading. Breathe in…", 0.8f, HapticCue.INHALE_RISE),
            BreathPhase(EXHALE, 6_000, "…let it all go.", 0.35f, HapticCue.EXHALE_FALL),
            BreathPhase(REST, 6_000, "Rest. That wave is behind you.", 0.35f, HapticCue.TRANSITION),
        ),
        defaultCycles = 1,
        defaultAccess = AccessTier.PREMIUM,
        voiceTrackKey = "vo_breath_wave",
    )

    val downBreathing = BreathingPattern(
        id = "down-breathing",
        technique = BreathingTechnique.DOWN_BREATHING,
        title = "Down-Breathing (J-Breath)",
        subtitle = "Pushing stage",
        description = "A gentle inhale followed by a long, slow exhale directed down and forward, like the curve of the " +
            "letter J. It works with your body's urge to push without the strain of holding your breath.",
        instructions = listOf(
            "Breathe in gently as the circle grows.",
            "Exhale slowly and steadily, imagining the breath traveling down and out through the birth canal.",
            "Keep your jaw, mouth and pelvic floor soft. Low sounds or moans are fine.",
            "Follow the pushing guidance of your midwife or doctor—it takes priority over this guide.",
        ),
        safetyNotes = listOf(
            "Use only in the pushing stage, as directed by your care team.",
            "Do not hold your breath and strain (sometimes called \"purple pushing\").",
        ),
        recommendedStages = setOf(PregnancyStage.PUSHING_STAGE),
        phases = listOf(
            BreathPhase(INHALE, 4_000, "Breathe in gently…", 0.9f, HapticCue.INHALE_RISE),
            BreathPhase(EXHALE, 8_000, "…long breath down and out. Soft jaw.", 0.3f, HapticCue.EXHALE_FALL),
            BreathPhase(REST, 2_000, "Rest.", 0.3f, HapticCue.SOFT_TICK),
        ),
        defaultCycles = 5,
        defaultAccess = AccessTier.PREMIUM,
        voiceTrackKey = "vo_breath_down",
    )

    val all: List<BreathingPattern> = listOf(upBreathing, waveBreathing, downBreathing)

    fun byId(id: String): BreathingPattern? = all.firstOrNull { it.id == id }
}
