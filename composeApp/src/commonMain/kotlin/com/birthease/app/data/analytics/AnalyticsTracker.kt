package com.birthease.app.data.analytics

import dev.gitlive.firebase.analytics.FirebaseAnalytics
import dev.gitlive.firebase.crashlytics.FirebaseCrashlytics

/**
 * Thin, privacy-conscious wrapper over Firebase Analytics + Crashlytics.
 * No health details (due date, contraction timings, notes) are ever sent as event parameters.
 */
interface AnalyticsTracker {
    fun setUserId(uid: String)
    fun exerciseCompleted(exerciseId: String, durationSeconds: Int)
    fun breathingCompleted(patternId: String, cycles: Int)
    fun contractionTimerUsed()
    fun laborPatternMatched(ruleName: String)
    fun paywallViewed(source: String, variant: String)
    fun purchaseCompleted(productId: String)
    fun recordNonFatal(throwable: Throwable)
}

class FirebaseAnalyticsTracker(
    private val analytics: FirebaseAnalytics,
    private val crashlytics: FirebaseCrashlytics,
) : AnalyticsTracker {

    override fun setUserId(uid: String) {
        safely {
            analytics.setUserId(uid)
            crashlytics.setUserId(uid)
        }
    }

    override fun exerciseCompleted(exerciseId: String, durationSeconds: Int) =
        log("exercise_completed", mapOf("exercise_id" to exerciseId, "duration_s" to durationSeconds))

    override fun breathingCompleted(patternId: String, cycles: Int) =
        log("breathing_completed", mapOf("pattern_id" to patternId, "cycles" to cycles))

    override fun contractionTimerUsed() = log("contraction_timer_used")

    override fun laborPatternMatched(ruleName: String) = log("labor_pattern_matched", mapOf("rule" to ruleName))

    override fun paywallViewed(source: String, variant: String) =
        log("paywall_viewed", mapOf("source" to source, "variant" to variant))

    override fun purchaseCompleted(productId: String) = log("purchase_completed", mapOf("product_id" to productId))

    override fun recordNonFatal(throwable: Throwable) {
        safely { crashlytics.recordException(throwable) }
    }

    private fun log(name: String, params: Map<String, Any>? = null) {
        safely { analytics.logEvent(name, params) }
    }

    /** Analytics must never crash the app or block a user in labor. */
    private inline fun safely(block: () -> Unit) {
        try {
            block()
        } catch (ignored: Throwable) {
            // Swallowed on purpose: telemetry failures are never user-facing.
        }
    }
}
