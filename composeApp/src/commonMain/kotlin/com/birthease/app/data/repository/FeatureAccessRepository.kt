package com.birthease.app.data.repository

import com.birthease.app.data.analytics.AnalyticsTracker
import com.birthease.app.data.seed.BreathingSeedData
import com.birthease.app.data.seed.ExerciseSeedData
import com.birthease.app.domain.model.BreathingPattern
import com.birthease.app.domain.model.Exercise
import dev.gitlive.firebase.remoteconfig.FirebaseRemoteConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Duration.Companion.hours

data class RemoteFlags(
    val freeExerciseIds: Set<String> = ExerciseSeedData.freeExerciseIds,
    val paywallVariant: String = DEFAULT_PAYWALL_VARIANT,
    val paywallHeadline: String = DEFAULT_PAYWALL_HEADLINE,
) {
    companion object {
        const val DEFAULT_PAYWALL_VARIANT = "control"
        const val DEFAULT_PAYWALL_HEADLINE = "Feel prepared for every wave"
    }
}

data class AccessState(
    val isPremium: Boolean,
    val flags: RemoteFlags,
) {
    fun canUse(exercise: Exercise): Boolean = isPremium || exercise.id in flags.freeExerciseIds

    fun canUse(pattern: BreathingPattern): Boolean =
        isPremium || pattern.id in FeatureAccessRepository.ALWAYS_FREE_BREATHING_IDS

    /** Full history and doctor export of past sessions; the current session is always shareable. */
    val hasUnlimitedHistory: Boolean get() = isPremium
    val hasVoiceGuidance: Boolean get() = isPremium
    val hasOfflineAudioDownloads: Boolean get() = isPremium
}

/**
 * Combines the RevenueCat entitlement with Remote Config flags into one access decision.
 * Emergency tools are hard-coded as free and cannot be locked remotely: the contraction timer
 * is never checked, and Up-Breathing is in [ALWAYS_FREE_BREATHING_IDS].
 */
class FeatureAccessRepository(
    private val remoteConfig: FirebaseRemoteConfig,
    subscriptions: SubscriptionRepository,
    private val analytics: AnalyticsTracker,
    appScope: CoroutineScope,
) {
    private val _flags = MutableStateFlow(RemoteFlags())
    val flags: StateFlow<RemoteFlags> = _flags.asStateFlow()

    val access: StateFlow<AccessState> = combine(subscriptions.state, _flags) { sub, flags ->
        AccessState(isPremium = sub.isPremium, flags = flags)
    }.stateIn(appScope, SharingStarted.Eagerly, AccessState(isPremium = false, flags = RemoteFlags()))

    /** Applies cached values immediately, then fetches. Offline failures keep the defaults. */
    suspend fun refresh() {
        runSuspendCatching {
            remoteConfig.settings { minimumFetchInterval = 1.hours }
            remoteConfig.setDefaults(
                KEY_FREE_EXERCISES to ExerciseSeedData.freeExerciseIds.joinToString(","),
                KEY_PAYWALL_VARIANT to RemoteFlags.DEFAULT_PAYWALL_VARIANT,
                KEY_PAYWALL_HEADLINE to RemoteFlags.DEFAULT_PAYWALL_HEADLINE,
            )
            applyActivatedValues()
            remoteConfig.fetchAndActivate()
            applyActivatedValues()
        }.onFailure(analytics::recordNonFatal)
    }

    private fun applyActivatedValues() {
        val knownIds = ExerciseSeedData.all.mapTo(hashSetOf()) { it.id }
        val freeIds = remoteConfig.getValue(KEY_FREE_EXERCISES).asString()
            .split(',')
            .map { it.trim() }
            .filter { it in knownIds }
            .toSet()
            // A misconfigured empty list must never lock every exercise.
            .ifEmpty { ExerciseSeedData.freeExerciseIds }

        _flags.value = RemoteFlags(
            freeExerciseIds = freeIds,
            paywallVariant = remoteConfig.getValue(KEY_PAYWALL_VARIANT).asString()
                .ifBlank { RemoteFlags.DEFAULT_PAYWALL_VARIANT },
            paywallHeadline = remoteConfig.getValue(KEY_PAYWALL_HEADLINE).asString()
                .ifBlank { RemoteFlags.DEFAULT_PAYWALL_HEADLINE },
        )
    }

    companion object {
        val ALWAYS_FREE_BREATHING_IDS: Set<String> = setOf(BreathingSeedData.upBreathing.id)

        const val KEY_FREE_EXERCISES = "free_exercise_ids"
        const val KEY_PAYWALL_VARIANT = "paywall_variant"
        const val KEY_PAYWALL_HEADLINE = "paywall_headline"
    }
}
