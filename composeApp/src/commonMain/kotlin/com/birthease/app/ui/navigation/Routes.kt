package com.birthease.app.ui.navigation

import kotlinx.serialization.Serializable

/** Type-safe destinations for JetBrains Navigation Compose. */
object Route {
    @Serializable data object Onboarding
    @Serializable data object Home
    @Serializable data object Library
    @Serializable data class Breathing(val patternId: String = "up-breathing")
    @Serializable data object ContractionTimer
    @Serializable data object ContractionHistory
    @Serializable data class ExerciseDetail(val exerciseId: String)
    @Serializable data class ExercisePlayer(val exerciseId: String)
    @Serializable data class Paywall(val source: String)
    @Serializable data object Settings
}
