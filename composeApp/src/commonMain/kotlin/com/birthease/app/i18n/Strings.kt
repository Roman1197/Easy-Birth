package com.birthease.app.i18n

import com.birthease.app.domain.contraction.LaborPatternRule
import com.birthease.app.domain.model.BirthGoal
import com.birthease.app.domain.model.BreathingPattern
import com.birthease.app.domain.model.ContractionIntensity
import com.birthease.app.domain.model.Equipment
import com.birthease.app.domain.model.Exercise
import com.birthease.app.domain.model.ExerciseCategory
import com.birthease.app.domain.model.PregnancyStage
import com.birthease.app.domain.model.Trimester

/** Supported UI languages. [nativeName] is always shown in its own language in pickers. */
enum class AppLanguage(val code: String, val ttsTag: String, val nativeName: String, val isRtl: Boolean) {
    ENGLISH("en", "en-US", "English", isRtl = false),
    HEBREW("he", "he-IL", "עברית", isRtl = true),
    RUSSIAN("ru", "ru-RU", "Русский", isRtl = false),
    ;

    companion object {
        /** Maps a platform language code. Android may still report Hebrew as the legacy "iw". */
        fun fromCode(code: String?): AppLanguage = when (code?.lowercase()?.substringBefore('-')?.substringBefore('_')) {
            "he", "iw" -> HEBREW
            "ru" -> RUSSIAN
            else -> ENGLISH
        }
    }
}

/** Translated text for one exercise; lists must match the English seed item-for-item. */
data class ExerciseText(
    val title: String,
    val summary: String,
    val steps: List<String>,
    val whyItHelps: String,
    val precautions: List<String>,
    /** (label, spoken cue) per interval segment, in seed order. */
    val intervals: List<Pair<String, String>>,
)

/** Translated text for one breathing pattern; [phaseCues] must match the seed phases one-to-one. */
data class BreathingText(
    val title: String,
    val subtitle: String,
    val description: String,
    val instructions: List<String>,
    val safetyNotes: List<String>,
    val phaseCues: List<String>,
)

/**
 * Every user-facing string in the app. Implementations: [EnStrings], [HeStrings], [RuStrings].
 * Because this is an interface, a missing translation is a compile error rather than a blank label.
 * Functions handle plurals and word order per language.
 */
interface Strings {
    val language: AppLanguage

    // ---- Common
    val start: String
    val stop: String
    val pause: String
    val continueLabel: String
    val back: String
    val done: String
    val delete: String
    val keep: String
    val tryAgain: String
    val pleaseWait: String
    val plusBadge: String
    val plusName: String
    val seePlus: String
    val restorePurchases: String
    val termsShort: String
    val privacyShort: String
    val termsOfService: String
    val privacyPolicy: String
    val settings: String
    val favorite: String
    val languageTitle: String
    val languageSystem: String

    // ---- Tabs
    val tabToday: String
    val tabLibrary: String
    val tabBreathe: String
    val tabContractions: String

    // ---- Onboarding
    val welcome: String
    val warningSignsIntro: String
    val weekQuestion: String
    val weekExplain: String
    val weekNotSure: String
    fun weekLabel(week: Int): String
    val weekPreferNot: String
    val goalQuestion: String
    val remindersTitle: String
    val remindersBody: String
    val dailyReminder: String
    val morning: String
    val afternoon: String
    val evening: String
    val startUsing: String

    // ---- Home
    val todayTitle: String
    fun weekAndTrimester(week: Int, trimester: Trimester): String
    val yourPregnancy: String
    fun dueDateLine(daysUntilDue: Int): String
    val todaysTip: String
    fun routineTitle(minutes: Int): String
    val calmBreathingTitle: String
    val calmBreathingBody: String
    val unlockFullPrep: String
    val unlockFullPrepBody: String
    val laborButtonDescription: String
    val laborButtonTitle: String
    val laborButtonSubtitle: String

    // ---- Library
    val libraryTitle: String
    val all: String
    val favorites: String
    val noFavorites: String
    val withPartner: String

    // ---- Exercise detail & player
    val addFavorite: String
    val removeFavorite: String
    fun startWithDuration(duration: String): String
    val unlockWithPlus: String
    val aBirthPartner: String
    fun youllNeed(items: List<String>): String
    val howToDoIt: String
    val whyItHelpsTitle: String
    val safetyPrecautions: String
    val stopIfUnwell: String
    fun suitableFor(stages: List<String>): String
    val lockedExercise: String
    val wellDone: String
    fun roundOf(round: Int, total: Int): String
    val restAndNotice: String
    val doItAgain: String
    val restart: String
    val skip: String
    /** Total exercise length, e.g. "6 min 15s". */
    fun exerciseDuration(totalSeconds: Int): String

    // ---- Breathing
    val breathingTitle: String
    fun lockedPatternChip(title: String): String
    val tapStartWhenReady: String
    val unlockAllBreathing: String
    val eyesClosedTitle: String
    val eyesClosedBody: String
    val tapToStop: String
    val startWave: String

    // ---- Contraction timer & history
    val waveTracker: String
    val shareLog: String
    val startContraction: String
    val stopContraction: String
    val contractionWord: String
    val breatheSlowlyTapStop: String
    fun lastStartedAgo(clock: String): String
    val tapStartWhenBegins: String
    val avgDuration: String
    val avgFrequency: String
    val breatheWithMe: String
    val fullHistory: String
    val columnStart: String
    val columnDuration: String
    val columnFrequency: String
    val deleteContraction: String
    val deleteContractionTitle: String
    val deleteContractionBody: String
    fun patternMatched(rule: LaborPatternRule): String
    val patternMatchedFollowUp: String
    val patternBuildingTitle: String
    fun patternBuildingProgress(minutes: Long, required: Int): String
    val historyTitle: String
    val exportAll: String
    val last24hTitle: String
    val last24hBody: String
    val noContractions: String
    fun sessionSummary(count: Int, avgDuration: String, avgFrequency: String): String
    val shareSession: String
    fun sessionShareSubject(date: String): String
    fun sessionHeader(date: String): String
    val historyShareSubject: String

    // ---- Shared contraction log (sent to the midwife / doctor)
    val logSubject: String
    val logTitle: String
    fun logCount(count: Int): String
    fun logAverageDuration(value: String): String
    fun logAverageFrequency(value: String): String
    val logColumns: String
    val logEmpty: String
    /** Contraction duration/interval, e.g. "1m 05s". */
    fun duration(millis: Long): String

    // ---- Paywall
    val defaultPaywallHeadline: String
    val alwaysFree: String
    val plusFeatures: List<String>
    val plansUnavailable: String
    val storeUnreachable: String
    val purchasesUnavailable: String
    val purchaseFailed: String
    val noPurchasesForAccount: String
    val startTrial: String
    val buyOnce: String
    val monthly: String
    val yearly: String
    val lifetime: String
    fun trialThenYearly(price: String): String
    val oneTimePurchase: String
    val renewsMonthly: String
    val renewsYearlyAfterTrial: String
    val renewsYearly: String
    val lifetimeNote: String

    // ---- Settings
    val plusRestored: String
    val noPurchasesFound: String
    val display: String
    val themeSystem: String
    val themeLight: String
    val themeLowLight: String
    val guidance: String
    val vibrationCues: String
    val softChimes: String
    val voiceCoach: String
    val voiceCoachPlus: String
    val subscription: String
    val plusActive: String
    val freePlan: String
    val manageSubscription: String
    val backupSync: String
    val syncIdle: String
    val syncing: String
    fun backedUpAt(time: String): String
    val syncDeferred: String
    val anonymousNote: String
    val syncNow: String
    val safetyLegal: String

    // ---- Reminders
    val reminderTitle: String
    val reminderBody: String
    val reminderChannelName: String
    val notificationsBlocked: String

    // ---- Account
    val account: String
    val accountBenefit: String
    val continueWithGoogle: String
    val continueWithApple: String
    fun signedInAs(emailOrName: String?): String
    val accountLinked: String
    val switchedAccount: String
    val signInFailed: String
    val signInUnavailable: String
    val signOut: String
    val signOutNote: String

    // ---- Domain enums
    fun category(category: ExerciseCategory): String
    fun categoryDescription(category: ExerciseCategory): String
    fun equipment(equipment: Equipment): String
    fun stage(stage: PregnancyStage): String
    fun goal(goal: BirthGoal): String
    fun goalDescription(goal: BirthGoal): String
    fun trimester(trimester: Trimester): String
    fun intensity(intensity: ContractionIntensity): String

    // ---- Safety content
    val disclaimerTitle: String
    val disclaimerBody: String
    val disclaimerAccept: String
    val emergencyNotice: String
    val warningSigns: List<String>
    /** Six tips matching [com.birthease.app.data.seed.SafetyContent.dailyTips] week ranges. */
    val dailyTips: List<String>

    // ---- Seed content translations (empty for English: the seed itself is English)
    val exercises: Map<String, ExerciseText>
    val breathing: Map<String, BreathingText>
}

fun stringsFor(language: AppLanguage): Strings = when (language) {
    AppLanguage.ENGLISH -> EnStrings
    AppLanguage.HEBREW -> HeStrings
    AppLanguage.RUSSIAN -> RuStrings
}

/** Returns the exercise with all text in the current language (English seed when no translation). */
fun Exercise.localized(strings: Strings): Exercise {
    val t = strings.exercises[id] ?: return this
    return copy(
        title = t.title,
        summary = t.summary,
        steps = t.steps,
        whyItHelps = t.whyItHelps,
        precautions = t.precautions,
        intervals = intervals.mapIndexed { i, segment ->
            t.intervals.getOrNull(i)?.let { (label, cue) -> segment.copy(label = label, voiceCue = cue) } ?: segment
        },
    )
}

fun BreathingPattern.localized(strings: Strings): BreathingPattern {
    val t = strings.breathing[id] ?: return this
    return copy(
        title = t.title,
        subtitle = t.subtitle,
        description = t.description,
        instructions = t.instructions,
        safetyNotes = t.safetyNotes,
        phases = phases.mapIndexed { i, phase -> t.phaseCues.getOrNull(i)?.let { phase.copy(cue = it) } ?: phase },
    )
}

/** Russian plural form: 1 день, 2 дня, 5 дней (also 21 день, 22 дня, 11 дней). */
internal fun ruPlural(n: Long, one: String, few: String, many: String): String {
    val mod10 = n % 10
    val mod100 = n % 100
    return when {
        mod10 == 1L && mod100 != 11L -> one
        mod10 in 2..4 && mod100 !in 12..14 -> few
        else -> many
    }
}

internal fun twoDigits(n: Long): String = n.toString().padStart(2, '0')
