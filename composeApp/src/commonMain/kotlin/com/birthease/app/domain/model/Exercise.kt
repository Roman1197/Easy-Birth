package com.birthease.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ExerciseCategory(val displayName: String, val description: String) {
    PRENATAL_PREP(
        displayName = "Prenatal Prep",
        description = "Gentle mobility for the pelvis, hips and back across all three trimesters.",
    ),
    BIRTH_BALL(
        displayName = "Birth Ball Routines",
        description = "Swiss-ball movements that keep the pelvis mobile and ease back pressure.",
    ),
    LABOR_POSITIONS(
        displayName = "Pain-Relief Positions for Labor",
        description = "Positions and partner techniques for coping with contractions.",
    ),
    PELVIC_FLOOR_RELAXATION(
        displayName = "Pelvic Floor Relaxation",
        description = "Lengthening and down-training the pelvic floor to prepare for birth.",
    ),
}

@Serializable
enum class Equipment(val displayName: String) {
    YOGA_MAT("Mat or soft surface"),
    BIRTH_BALL("Birth ball"),
    PILLOWS("Pillows or cushions"),
    YOGA_BLOCK("Yoga block or firm cushion"),
    REBOZO_SCARF("Rebozo or long scarf"),
    STURDY_SUPPORT("Wall, counter or sturdy chair"),
    BED_OR_COUCH("Bed or couch"),
}

/**
 * One timed segment inside the exercise player (e.g. "Hold – breathe" for 30 s).
 * The player loops [Exercise.intervals] for [Exercise.rounds] rounds.
 */
@Serializable
data class IntervalSegment(
    val label: String,
    val durationSeconds: Int,
    val voiceCue: String,
    val haptic: HapticCue = HapticCue.TRANSITION,
) {
    init {
        require(label.isNotBlank()) { "Interval label must not be blank" }
        require(durationSeconds in 1..600) { "Interval duration must be 1..600 s, was $durationSeconds" }
    }
}

@Serializable
data class Exercise(
    val id: String,
    val title: String,
    val category: ExerciseCategory,
    val summary: String,
    val steps: List<String>,
    val whyItHelps: String,
    val precautions: List<String>,
    val stages: Set<PregnancyStage>,
    val equipment: Set<Equipment>,
    val requiresPartner: Boolean,
    val intervals: List<IntervalSegment>,
    val rounds: Int,
    val defaultAccess: AccessTier,
    /** Key resolved to a Compose resource illustration / Lottie-style animation. */
    val illustrationKey: String,
    /** Key resolved to a bundled or downloadable voice-coach audio file. */
    val voiceTrackKey: String,
) {
    init {
        require(id.matches(ID_PATTERN)) { "Exercise id must be kebab-case, was '$id'" }
        require(steps.isNotEmpty()) { "Exercise '$id' needs at least one step" }
        require(precautions.isNotEmpty()) { "Exercise '$id' needs at least one precaution" }
        require(stages.isNotEmpty()) { "Exercise '$id' needs at least one stage" }
        require(intervals.isNotEmpty()) { "Exercise '$id' needs at least one interval" }
        require(rounds in 1..30) { "Exercise '$id' rounds must be 1..30" }
    }

    val roundDurationSeconds: Int get() = intervals.sumOf { it.durationSeconds }

    val totalDurationSeconds: Int get() = roundDurationSeconds * rounds

    val totalDurationLabel: String
        get() {
            val minutes = totalDurationSeconds / 60
            val seconds = totalDurationSeconds % 60
            return when {
                minutes == 0 -> "${seconds}s"
                seconds == 0 -> "$minutes min"
                else -> "$minutes min ${seconds}s"
            }
        }

    fun isSuitableFor(stage: PregnancyStage): Boolean = stage in stages

    private companion object {
        val ID_PATTERN = Regex("^[a-z0-9]+(-[a-z0-9]+)*$")
    }
}
