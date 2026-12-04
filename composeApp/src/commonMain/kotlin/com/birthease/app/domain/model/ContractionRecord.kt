package com.birthease.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ContractionIntensity(val displayName: String) {
    MILD("Mild"),
    MODERATE("Moderate"),
    STRONG("Strong"),
}

/**
 * One contraction. Timestamps are epoch milliseconds so records survive offline storage,
 * Firestore sync and time-zone changes without conversion.
 *
 * @property sessionId groups contractions logged in one labor-tracking session.
 * @property endedAtEpochMillis null while the contraction is in progress.
 */
@Serializable
data class ContractionRecord(
    val id: String,
    val sessionId: String,
    val startedAtEpochMillis: Long,
    val endedAtEpochMillis: Long? = null,
    val intensity: ContractionIntensity? = null,
    val note: String? = null,
    val updatedAtEpochMillis: Long = startedAtEpochMillis,
) {
    init {
        require(id.isNotBlank()) { "Contraction id must not be blank" }
        require(endedAtEpochMillis == null || endedAtEpochMillis >= startedAtEpochMillis) {
            "Contraction cannot end before it starts"
        }
    }

    val isInProgress: Boolean get() = endedAtEpochMillis == null

    /** Duration in milliseconds, or null while in progress. */
    val durationMillis: Long? get() = endedAtEpochMillis?.minus(startedAtEpochMillis)

    fun end(atEpochMillis: Long): ContractionRecord =
        copy(endedAtEpochMillis = atEpochMillis, updatedAtEpochMillis = atEpochMillis)
}
