package com.birthease.app.i18n

import com.birthease.app.data.seed.SafetyContent
import com.birthease.app.domain.contraction.LaborPatternRule
import com.birthease.app.domain.model.BirthGoal
import com.birthease.app.domain.model.ContractionIntensity
import com.birthease.app.domain.model.Equipment
import com.birthease.app.domain.model.ExerciseCategory
import com.birthease.app.domain.model.PregnancyStage
import com.birthease.app.domain.model.Trimester

object EnStrings : Strings {
    override val language = AppLanguage.ENGLISH

    override val start = "Start"
    override val stop = "Stop"
    override val pause = "Pause"
    override val continueLabel = "Continue"
    override val back = "Back"
    override val done = "Done"
    override val delete = "Delete"
    override val keep = "Keep"
    override val tryAgain = "Try again"
    override val pleaseWait = "Please wait…"
    override val plusBadge = "Plus"
    override val plusName = "BirthEase Plus"
    override val seePlus = "See BirthEase Plus"
    override val restorePurchases = "Restore Purchases"
    override val termsShort = "Terms"
    override val privacyShort = "Privacy"
    override val termsOfService = "Terms of Service"
    override val privacyPolicy = "Privacy Policy"
    override val settings = "Settings"
    override val favorite = "Favorite"
    override val languageTitle = "Language"
    override val languageSystem = "Match my phone"

    override val tabToday = "Today"
    override val tabLibrary = "Library"
    override val tabBreathe = "Breathe"
    override val tabContractions = "Contractions"

    override val welcome = "Welcome to BirthEase"
    override val warningSignsIntro = "Stop and contact your provider if you notice:"
    override val weekQuestion = "How far along are you?"
    override val weekExplain = "We use this to suggest routines that suit your trimester."
    override val weekNotSure = "Not sure yet"
    override fun weekLabel(week: Int) = "Week $week"
    override val weekPreferNot = "I'd rather not say / I'm not sure"
    override val goalQuestion = "What's your main goal?"
    override val remindersTitle = "Gentle reminders"
    override val remindersBody = "A short daily nudge for your 10-minute routine. You can change this any time."
    override val dailyReminder = "Daily routine reminder"
    override val morning = "Morning"
    override val afternoon = "Afternoon"
    override val evening = "Evening"
    override val startUsing = "Start using BirthEase"

    override val todayTitle = "Today"
    override fun weekAndTrimester(week: Int, trimester: Trimester) = "Week $week · ${trimester(trimester)}"
    override val yourPregnancy = "Your pregnancy"
    override fun dueDateLine(daysUntilDue: Int) = when {
        daysUntilDue > 1 -> "$daysUntilDue days until your due date"
        daysUntilDue == 1 -> "1 day until your due date"
        daysUntilDue == 0 -> "Your due date is today"
        daysUntilDue == -1 -> "1 day past your due date"
        else -> "${-daysUntilDue} days past your due date"
    }
    override val todaysTip = "Today's tip"
    override fun routineTitle(minutes: Int) = "Your $minutes-minute routine"
    override val calmBreathingTitle = "Calm breathing"
    override val calmBreathingBody = "A one-minute Up-Breathing session. In for 4, out for 6."
    override val unlockFullPrep = "Unlock Full Prep"
    override val unlockFullPrepBody = "Birth ball and partner routines, all breathing modes and a voice coach."
    override val laborButtonDescription = "I'm in labor. Open contraction mode."
    override val laborButtonTitle = "I'm in labor"
    override val laborButtonSubtitle = "Open Contraction Mode"

    override val libraryTitle = "Exercise Library"
    override val all = "All"
    override val favorites = "Favorites"
    override val noFavorites = "No favorites yet. Tap the heart on any exercise to save it here."
    override val withPartner = "With partner"

    override val addFavorite = "Add to favorites"
    override val removeFavorite = "Remove from favorites"
    override fun startWithDuration(duration: String) = "Start · $duration"
    override val unlockWithPlus = "Unlock with BirthEase Plus"
    override val aBirthPartner = "A birth partner"
    override fun youllNeed(items: List<String>) = "You'll need: " + items.joinToString(" · ")
    override val howToDoIt = "How to do it"
    override val whyItHelpsTitle = "Why it helps during labor"
    override val safetyPrecautions = "Safety precautions"
    override val stopIfUnwell = "Stop if you feel pain, dizziness or anything unusual."
    override fun suitableFor(stages: List<String>) = "Suitable for: " + stages.joinToString(", ")
    override val lockedExercise = "This exercise is part of BirthEase Plus."
    override val wellDone = "Well done"
    override fun roundOf(round: Int, total: Int) = "Round $round of $total"
    override val restAndNotice = "Take a moment to rest and notice how you feel."
    override val doItAgain = "Do it again"
    override val restart = "Restart"
    override val skip = "Skip"
    override fun exerciseDuration(totalSeconds: Int): String {
        val m = totalSeconds / 60
        val s = totalSeconds % 60
        return when {
            m == 0 -> "${s}s"
            s == 0 -> "$m min"
            else -> "$m min ${s}s"
        }
    }

    override val breathingTitle = "Labor Breathing"
    override fun lockedPatternChip(title: String) = "$title · Plus"
    override val tapStartWhenReady = "Tap start when you're ready"
    override val unlockAllBreathing = "Unlock all breathing modes"
    override val eyesClosedTitle = "Eyes-closed mode"
    override val eyesClosedBody = "Dark screen. Follow vibrations and chimes."
    override val tapToStop = "Tap to stop"
    override val startWave = "Start wave (contraction starting)"

    override val waveTracker = "Wave Tracker"
    override val shareLog = "Share contraction log"
    override val startContraction = "Start contraction"
    override val stopContraction = "Stop contraction"
    override val contractionWord = "contraction"
    override val breatheSlowlyTapStop = "Breathe slowly. Tap stop when the wave fades."
    override fun lastStartedAgo(clock: String) = "Last one started $clock ago"
    override val tapStartWhenBegins = "Tap start when a contraction begins."
    override val avgDuration = "Avg duration"
    override val avgFrequency = "Avg frequency"
    override val breatheWithMe = "Breathe with me"
    override val fullHistory = "Full history"
    override val columnStart = "Start"
    override val columnDuration = "Duration"
    override val columnFrequency = "Frequency"
    override val deleteContraction = "Delete this contraction"
    override val deleteContractionTitle = "Delete this contraction?"
    override val deleteContractionBody = "Use this if you tapped by mistake."
    override fun patternMatched(rule: LaborPatternRule) =
        "Your contractions match the ${rule.name} pattern. Consider calling your midwife or hospital."
    override val patternMatchedFollowUp =
        "Follow your provider's instructions—they may want you to call sooner or later. " +
            "Call right away if your water breaks, you're bleeding, or your baby moves less."
    override val patternBuildingTitle = "Contractions are close and regular"
    override fun patternBuildingProgress(minutes: Long, required: Int) = "Sustained for $minutes of $required minutes."
    override val historyTitle = "Contraction history"
    override val exportAll = "Export all"
    override val last24hTitle = "Showing the last 24 hours"
    override val last24hBody =
        "Everything you log is kept. BirthEase Plus shows your full history and the doctor export."
    override val noContractions = "No contractions logged yet."
    override fun sessionSummary(count: Int, avgDuration: String, avgFrequency: String) =
        "${if (count == 1) "1 contraction" else "$count contractions"} · avg $avgDuration every $avgFrequency"
    override val shareSession = "Share this session"
    override fun sessionShareSubject(date: String) = "Contraction log $date"
    override fun sessionHeader(date: String) = "Session starting $date"
    override val historyShareSubject = "BirthEase contraction history"

    override val logSubject = "Contraction log"
    override val logTitle = "BirthEase — Contraction Log"
    override fun logCount(count: Int) = "Contractions: $count"
    override fun logAverageDuration(value: String) = "Average duration: $value"
    override fun logAverageFrequency(value: String) = "Average frequency: every $value"
    override val logColumns = "Start | Duration | Frequency | Intensity"
    override val logEmpty = "No completed contractions logged."
    override fun duration(millis: Long): String {
        val total = (millis / 1000).coerceAtLeast(0)
        val m = total / 60
        val s = total % 60
        return if (m == 0L) "${s}s" else "${m}m ${twoDigits(s)}s"
    }

    override val defaultPaywallHeadline = "Feel prepared for every wave"
    override val alwaysFree = "The contraction timer, Up-Breathing and core exercises stay free, always."
    override val plusFeatures = listOf(
        "Full Birth Ball, partner counter-pressure and trimester routines",
        "Wave Breathing and Down-Breathing for every stage of labor",
        "Voice-guided, eyes-closed sessions",
        "Unlimited contraction history and doctor export",
    )
    override val plansUnavailable = "Plans are not available right now. Please try again later."
    override val storeUnreachable = "Couldn't reach the store. Check your connection and try again."
    override val purchasesUnavailable = "Purchases are not available in this build."
    override val purchaseFailed = "The purchase didn't go through. You have not been charged. Please try again."
    override val noPurchasesForAccount = "No previous purchases were found for this account."
    override val startTrial = "Start 7-day free trial"
    override val buyOnce = "Buy once, keep forever"
    override val monthly = "Monthly"
    override val yearly = "Yearly"
    override val lifetime = "Lifetime"
    override fun trialThenYearly(price: String) = "7 days free, then $price/year"
    override val oneTimePurchase = "One-time purchase"
    override val renewsMonthly = "Renews monthly until cancelled. Cancel any time in your store account settings."
    override val renewsYearlyAfterTrial =
        "Free for 7 days, then billed yearly until cancelled. Cancel at least 24 hours before the trial ends to avoid being charged."
    override val renewsYearly = "Renews yearly until cancelled. Cancel any time in your store account settings."
    override val lifetimeNote = "A single payment. No subscription."

    override val plusRestored = "BirthEase Plus restored."
    override val noPurchasesFound = "No previous purchases were found."
    override val display = "Display"
    override val themeSystem = "Match my phone"
    override val themeLight = "Light"
    override val themeLowLight = "Low-Light Labor mode"
    override val guidance = "Guidance"
    override val vibrationCues = "Vibration cues"
    override val softChimes = "Soft chimes"
    override val voiceCoach = "Voice coach"
    override val voiceCoachPlus = "Voice coach · BirthEase Plus"
    override val subscription = "Subscription"
    override val plusActive = "BirthEase Plus is active."
    override val freePlan = "You're on the free plan."
    override val manageSubscription = "Manage subscription"
    override val backupSync = "Backup & sync"
    override val syncIdle = "Waiting to sync."
    override val syncing = "Syncing…"
    override fun backedUpAt(time: String) = "Backed up at $time."
    override val syncDeferred = "Saved on this phone. Will back up when you're online."
    override val anonymousNote =
        "Your data is backed up privately to this install. Link a Google or Apple account to use it on another phone."
    override val syncNow = "Sync now"
    override val safetyLegal = "Safety & legal"

    override val reminderTitle = "Time for your routine"
    override val reminderBody = "A few calm minutes of movement and breathing. Your body will thank you."
    override val reminderChannelName = "Daily routine reminders"
    override val notificationsBlocked =
        "Notifications are turned off for BirthEase. You can allow them in your phone's settings."

    override val account = "Account"
    override val accountBenefit = "Sign in to keep your history if you change or reset your phone."
    override val continueWithGoogle = "Continue with Google"
    override val continueWithApple = "Continue with Apple"
    override fun signedInAs(emailOrName: String?) = if (emailOrName.isNullOrBlank()) "You're signed in." else "Signed in as $emailOrName"
    override val accountLinked = "Your account is connected. Your history is now backed up."
    override val switchedAccount = "Signed in to your existing account. Data from this phone was added to it."
    override val signInFailed = "Sign-in didn't work. Please try again."
    override val signInUnavailable = "Sign-in isn't set up in this build yet."
    override val signOut = "Sign out"
    override val signOutNote = "Your data stays on this phone."

    override fun category(category: ExerciseCategory) = category.displayName
    override fun categoryDescription(category: ExerciseCategory) = category.description
    override fun equipment(equipment: Equipment) = equipment.displayName
    override fun stage(stage: PregnancyStage) = stage.displayName
    override fun goal(goal: BirthGoal) = goal.displayName
    override fun goalDescription(goal: BirthGoal) = goal.description
    override fun trimester(trimester: Trimester) = trimester.displayName
    override fun intensity(intensity: ContractionIntensity) = intensity.displayName

    override val disclaimerTitle = SafetyContent.DISCLAIMER_TITLE
    override val disclaimerBody = SafetyContent.DISCLAIMER_BODY
    override val disclaimerAccept = SafetyContent.DISCLAIMER_ACCEPT
    override val emergencyNotice = SafetyContent.EMERGENCY_NOTICE
    override val warningSigns = SafetyContent.warningSigns
    override val dailyTips = SafetyContent.dailyTips.map { it.second }

    override val exercises: Map<String, ExerciseText> = emptyMap()
    override val breathing: Map<String, BreathingText> = emptyMap()
}
