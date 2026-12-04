package com.birthease.app.core

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** Values supplied by each platform entry point (Android Application / iOS App). */
data class AppConfig(
    val revenueCatApiKey: String,
    val isDebug: Boolean,
    /** Required on every paywall by App Store review. */
    val termsUrl: String,
    val privacyUrl: String,
    /** Play Store or App Store subscription management page. */
    val manageSubscriptionsUrl: String,
)

/** Injectable clock so repositories and the 5-1-1 logic are testable. */
interface TimeProvider {
    fun nowMillis(): Long
    fun today(): LocalDate
}

class SystemTimeProvider : TimeProvider {
    override fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()
    override fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())
}

fun interface IdGenerator {
    fun newId(): String
}

class UuidGenerator : IdGenerator {
    override fun newId(): String = Uuid.random().toString()
}

val AppJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = false
}
