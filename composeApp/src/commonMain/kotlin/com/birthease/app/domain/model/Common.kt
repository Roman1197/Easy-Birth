package com.birthease.app.domain.model

import kotlinx.serialization.Serializable

/** Whether content ships free or behind the "BirthEase Plus" entitlement. Remote Config can override per item. */
@Serializable
enum class AccessTier { FREE, PREMIUM }

/** Stages of pregnancy and labor that content is appropriate for. */
@Serializable
enum class PregnancyStage(val displayName: String) {
    FIRST_TRIMESTER("1st trimester"),
    SECOND_TRIMESTER("2nd trimester"),
    THIRD_TRIMESTER("3rd trimester"),
    EARLY_LABOR("Early labor"),
    ACTIVE_LABOR("Active labor"),
    PUSHING_STAGE("Pushing stage"),
    ;

    companion object {
        val ALL_TRIMESTERS: Set<PregnancyStage> = setOf(FIRST_TRIMESTER, SECOND_TRIMESTER, THIRD_TRIMESTER)
        val LABOR: Set<PregnancyStage> = setOf(EARLY_LABOR, ACTIVE_LABOR)
    }
}

/**
 * Semantic haptic cues. Mapped to platform engines in the expect/actual HapticFeedback layer
 * (UIImpactFeedbackGenerator on iOS, VibrationEffect compositions on Android).
 */
@Serializable
enum class HapticCue {
    NONE,
    SOFT_TICK,
    INHALE_RISE,
    EXHALE_FALL,
    TRANSITION,
    DOUBLE_PULSE,
}
