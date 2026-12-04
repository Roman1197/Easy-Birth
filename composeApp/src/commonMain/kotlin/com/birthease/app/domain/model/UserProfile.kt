package com.birthease.app.domain.model

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable

@Serializable
enum class BirthGoal(val displayName: String, val description: String) {
    PRENATAL_PELVIC_PREP(
        displayName = "Prenatal Pelvic Prep",
        description = "Keep your hips and pelvis mobile and ready for birth.",
    ),
    LOWER_BACK_RELIEF(
        displayName = "Lower Back Relief",
        description = "Ease the back pressure that builds as your baby grows.",
    ),
    ACTIVE_LABOR_BREATHING(
        displayName = "Active Labor Breathing",
        description = "Practice calm breathing and positions for contractions.",
    ),
}

@Serializable
enum class ThemePreference { SYSTEM, LIGHT, LOW_LIGHT_DARK }

@Serializable
data class NotificationPreferences(
    val dailyRoutineReminder: Boolean = true,
    val reminderHour: Int = 19,
    val reminderMinute: Int = 0,
    val weeklyMilestones: Boolean = true,
) {
    init {
        require(reminderHour in 0..23) { "reminderHour must be 0..23" }
        require(reminderMinute in 0..59) { "reminderMinute must be 0..59" }
    }
}

@Serializable
enum class Trimester(val displayName: String, val stage: PregnancyStage) {
    FIRST("1st trimester", PregnancyStage.FIRST_TRIMESTER),
    SECOND("2nd trimester", PregnancyStage.SECOND_TRIMESTER),
    THIRD("3rd trimester", PregnancyStage.THIRD_TRIMESTER),
}

/** Gestational age in completed weeks + days, counted from a 280-day (40-week) pregnancy. */
data class GestationalAge(val weeks: Int, val days: Int) {
    val trimester: Trimester
        get() = when {
            weeks < 14 -> Trimester.FIRST
            weeks < 28 -> Trimester.SECOND
            else -> Trimester.THIRD
        }

    val label: String get() = if (days == 0) "$weeks weeks" else "$weeks weeks, $days days"
}

@Serializable
data class UserProfile(
    val uid: String,
    val displayName: String? = null,
    val dueDate: LocalDate? = null,
    val goal: BirthGoal? = null,
    val notifications: NotificationPreferences = NotificationPreferences(),
    val favoriteExerciseIds: Set<String> = emptySet(),
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val disclaimerAcceptedAtEpochMillis: Long? = null,
    val onboardingCompleted: Boolean = false,
    val updatedAtEpochMillis: Long = 0L,
) {
    val hasAcceptedDisclaimer: Boolean get() = disclaimerAcceptedAtEpochMillis != null

    /** Null when no due date is set. Clamped to 0w0d … 42w6d. */
    fun gestationalAge(today: LocalDate): GestationalAge? {
        val due = dueDate ?: return null
        val gestationalDays = (FULL_TERM_DAYS - today.daysUntil(due)).coerceIn(0, MAX_TRACKED_DAYS)
        return GestationalAge(weeks = gestationalDays / 7, days = gestationalDays % 7)
    }

    fun daysUntilDue(today: LocalDate): Int? = dueDate?.let { today.daysUntil(it) }

    fun toggleFavorite(exerciseId: String, nowEpochMillis: Long): UserProfile = copy(
        favoriteExerciseIds = if (exerciseId in favoriteExerciseIds) {
            favoriteExerciseIds - exerciseId
        } else {
            favoriteExerciseIds + exerciseId
        },
        updatedAtEpochMillis = nowEpochMillis,
    )

    companion object {
        const val FULL_TERM_DAYS: Int = 280
        const val MAX_TRACKED_DAYS: Int = 42 * 7 + 6

        /** Onboarding lets the user enter "I'm N weeks" instead of a due date. */
        fun estimateDueDate(currentWeek: Int, today: LocalDate): LocalDate {
            require(currentWeek in 1..42) { "currentWeek must be 1..42, was $currentWeek" }
            return today.plus(FULL_TERM_DAYS - currentWeek * 7, DateTimeUnit.DAY)
        }
    }
}
