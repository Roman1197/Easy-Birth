package com.birthease.app.i18n

import com.birthease.app.domain.contraction.ContractionAnalyzer
import com.birthease.app.domain.model.ContractionRecord
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** 24-hour clock (used in Israel and Russia alike), e.g. "14:05". */
fun formatTimeOfDay(epochMillis: Long): String {
    val t = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(TimeZone.currentSystemDefault())
    return "${t.hour.toString().padStart(2, '0')}:${t.minute.toString().padStart(2, '0')}"
}

/** Day.month.year + time, e.g. "05.12.2026 14:05" — the common format for he-IL and ru-RU. */
fun formatDateTime(epochMillis: Long, strings: Strings): String {
    val t = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(TimeZone.currentSystemDefault())
    val day = t.dayOfMonth.toString().padStart(2, '0')
    val month = (t.month.ordinal + 1).toString().padStart(2, '0')
    val date = when (strings.language) {
        AppLanguage.ENGLISH -> "${t.year}-$month-$day"
        AppLanguage.HEBREW, AppLanguage.RUSSIAN -> "$day.$month.${t.year}"
    }
    return "$date ${formatTimeOfDay(epochMillis)}"
}

/** Plain-text contraction log, in the user's language, for sharing with a midwife or doctor. */
fun formatContractionLog(
    records: List<ContractionRecord>,
    strings: Strings,
    formatTime: (Long) -> String = ::formatTimeOfDay,
): String {
    val timings = ContractionAnalyzer.timings(records)
    if (timings.isEmpty()) return strings.logEmpty
    val stats = ContractionAnalyzer.stats(records, lastN = timings.size)
    return buildString {
        appendLine(strings.logTitle)
        appendLine(strings.logCount(timings.size))
        stats.averageDurationMillis?.let { appendLine(strings.logAverageDuration(strings.duration(it))) }
        stats.averageIntervalMillis?.let { appendLine(strings.logAverageFrequency(strings.duration(it))) }
        appendLine()
        appendLine(strings.logColumns)
        timings.forEach { t ->
            append(formatTime(t.record.startedAtEpochMillis))
            append(" | ")
            append(strings.duration(t.durationMillis))
            append(" | ")
            append(t.intervalMillis?.let(strings::duration) ?: "—")
            append(" | ")
            appendLine(t.record.intensity?.let(strings::intensity) ?: "—")
        }
    }.trimEnd()
}
