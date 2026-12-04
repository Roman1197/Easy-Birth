package com.birthease.app.domain.contraction

import com.birthease.app.domain.model.ContractionRecord

/**
 * A "when to call" rule. 5-1-1 is the common default; some providers prefer 4-1-1 or 3-1-1,
 * so the rule is configurable (e.g. via settings or Remote Config).
 */
data class LaborPatternRule(
    val name: String,
    val maxIntervalMinutes: Int,
    val minDurationMinutes: Int,
    val sustainedMinutes: Int,
    /** Slack on the interval so a single 5 m 20 s gap does not reset the pattern. */
    val intervalToleranceMillis: Long = 30_000L,
    /** Slack on the duration: users tap "stop" a few seconds early as the wave fades. */
    val durationToleranceMillis: Long = 15_000L,
) {
    val maxIntervalMillis: Long get() = maxIntervalMinutes * MINUTE + intervalToleranceMillis
    val minDurationMillis: Long get() = minDurationMinutes * MINUTE - durationToleranceMillis
    val sustainedMillis: Long get() = sustainedMinutes * MINUTE

    companion object {
        private const val MINUTE = 60_000L
        val FIVE_ONE_ONE = LaborPatternRule("5-1-1", maxIntervalMinutes = 5, minDurationMinutes = 1, sustainedMinutes = 60)
        val FOUR_ONE_ONE = LaborPatternRule("4-1-1", maxIntervalMinutes = 4, minDurationMinutes = 1, sustainedMinutes = 60)
        val THREE_ONE_ONE = LaborPatternRule("3-1-1", maxIntervalMinutes = 3, minDurationMinutes = 1, sustainedMinutes = 60)
    }
}

/** A completed contraction with its derived timings. */
data class ContractionTiming(
    val record: ContractionRecord,
    val durationMillis: Long,
    /** Start of previous contraction → start of this one. Null for the first in the log. */
    val intervalMillis: Long?,
)

data class ContractionStats(
    val count: Int,
    val averageDurationMillis: Long?,
    val averageIntervalMillis: Long?,
)

sealed interface LaborPatternStatus {
    /** Fewer than two completed contractions — nothing to evaluate yet. */
    data object NotEnoughData : LaborPatternStatus

    /** Recent contractions do not fit the rule. */
    data object NotMatching : LaborPatternStatus

    /** Contractions fit the rule but have not been sustained long enough. */
    data class Building(val sustainedMillis: Long, val requiredMillis: Long) : LaborPatternStatus {
        val progress: Float get() = (sustainedMillis.toFloat() / requiredMillis).coerceIn(0f, 1f)
    }

    /** The full rule is met — show the calm "consider calling" banner. */
    data class Matched(val sustainedMillis: Long, val rule: LaborPatternRule) : LaborPatternStatus
}

object ContractionAnalyzer {

    fun matchedMessage(rule: LaborPatternRule = LaborPatternRule.FIVE_ONE_ONE): String =
        "Your contractions match the ${rule.name} pattern. Consider calling your midwife or hospital."

    /** If nothing has been logged for this long, the pattern is treated as stale. */
    const val STALE_AFTER_MILLIS: Long = 15 * 60_000L

    /** Completed contractions in chronological order with duration and interval. */
    fun timings(records: List<ContractionRecord>): List<ContractionTiming> {
        val completed = records
            .filter { !it.isInProgress }
            .sortedBy { it.startedAtEpochMillis }
        return completed.mapIndexed { index, record ->
            ContractionTiming(
                record = record,
                durationMillis = record.durationMillis ?: 0L,
                intervalMillis = if (index == 0) null else record.startedAtEpochMillis - completed[index - 1].startedAtEpochMillis,
            )
        }
    }

    /** Averages over the most recent [lastN] completed contractions. */
    fun stats(records: List<ContractionRecord>, lastN: Int = 6): ContractionStats {
        val recent = timings(records).takeLast(lastN)
        val intervals = recent.mapNotNull { it.intervalMillis }
        return ContractionStats(
            count = recent.size,
            averageDurationMillis = recent.takeIf { it.isNotEmpty() }?.map { it.durationMillis }?.average()?.toLong(),
            averageIntervalMillis = intervals.takeIf { it.isNotEmpty() }?.average()?.toLong(),
        )
    }

    /**
     * Walks backwards from the latest contraction, extending the run while each contraction
     * lasts long enough and started close enough to the previous one. The rule is met when
     * the run spans at least [LaborPatternRule.sustainedMillis].
     */
    fun evaluate(
        records: List<ContractionRecord>,
        nowEpochMillis: Long,
        rule: LaborPatternRule = LaborPatternRule.FIVE_ONE_ONE,
    ): LaborPatternStatus {
        val timings = timings(records)
        if (timings.size < 2) return LaborPatternStatus.NotEnoughData

        val latest = timings.last()
        val latestEnd = latest.record.endedAtEpochMillis ?: return LaborPatternStatus.NotEnoughData
        if (nowEpochMillis - latestEnd > STALE_AFTER_MILLIS) return LaborPatternStatus.NotMatching
        if (latest.durationMillis < rule.minDurationMillis) return LaborPatternStatus.NotMatching

        var runStartIndex = timings.lastIndex
        for (i in timings.lastIndex downTo 1) {
            val current = timings[i]
            val previous = timings[i - 1]
            val interval = current.intervalMillis ?: break
            val fits = interval <= rule.maxIntervalMillis &&
                current.durationMillis >= rule.minDurationMillis &&
                previous.durationMillis >= rule.minDurationMillis
            if (!fits) break
            runStartIndex = i - 1
        }

        if (runStartIndex == timings.lastIndex) return LaborPatternStatus.NotMatching

        val sustained = latestEnd - timings[runStartIndex].record.startedAtEpochMillis
        return if (sustained >= rule.sustainedMillis) {
            LaborPatternStatus.Matched(sustained, rule)
        } else {
            LaborPatternStatus.Building(sustained, rule.sustainedMillis)
        }
    }

    /** Plain-text log for sharing with a doctor, midwife or doula. */
    fun formatLog(
        records: List<ContractionRecord>,
        formatTime: (Long) -> String,
    ): String {
        val timings = timings(records)
        if (timings.isEmpty()) return "No completed contractions logged."
        val stats = stats(records, lastN = timings.size)
        return buildString {
            appendLine("BirthEase — Contraction Log")
            appendLine("Contractions: ${timings.size}")
            stats.averageDurationMillis?.let { appendLine("Average duration: ${formatDuration(it)}") }
            stats.averageIntervalMillis?.let { appendLine("Average frequency: every ${formatDuration(it)}") }
            appendLine()
            appendLine("Start      | Duration | Frequency | Intensity")
            timings.forEach { t ->
                append(formatTime(t.record.startedAtEpochMillis).padEnd(11))
                append("| ")
                append(formatDuration(t.durationMillis).padEnd(9))
                append("| ")
                append((t.intervalMillis?.let(::formatDuration) ?: "—").padEnd(10))
                append("| ")
                appendLine(t.record.intensity?.displayName ?: "—")
            }
        }.trimEnd()
    }

    fun formatDuration(millis: Long): String {
        val totalSeconds = (millis / 1000).coerceAtLeast(0)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return if (minutes == 0L) "${seconds}s" else "${minutes}m ${seconds.toString().padStart(2, '0')}s"
    }
}
