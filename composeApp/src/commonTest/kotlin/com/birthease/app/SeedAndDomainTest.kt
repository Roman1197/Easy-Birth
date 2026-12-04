package com.birthease.app

import com.birthease.app.data.seed.BreathingSeedData
import com.birthease.app.data.seed.ExerciseSeedData
import com.birthease.app.domain.contraction.ContractionAnalyzer
import com.birthease.app.domain.contraction.LaborPatternStatus
import com.birthease.app.domain.model.AccessTier
import com.birthease.app.domain.model.ContractionRecord
import com.birthease.app.domain.model.Trimester
import com.birthease.app.domain.model.UserProfile
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SeedAndDomainTest {

    @Test
    fun exerciseIdsAreUnique() {
        val ids = ExerciseSeedData.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun freeTierHasThreeExercisesAndUpBreathing() {
        assertEquals(3, ExerciseSeedData.freeExerciseIds.size)
        assertEquals(AccessTier.FREE, BreathingSeedData.upBreathing.defaultAccess)
    }

    @Test
    fun waveBreathingLastsOneMinute() {
        assertEquals(60_000L, BreathingSeedData.waveBreathing.cycleDurationMillis)
    }

    @Test
    fun gestationalAgeFromDueDate() {
        val profile = UserProfile(uid = "u", dueDate = LocalDate(2027, 3, 1))
        val age = profile.gestationalAge(today = LocalDate(2026, 12, 1))!!
        assertEquals(27, age.weeks)
        assertEquals(Trimester.SECOND, age.trimester)
    }

    @Test
    fun fiveOneOneMatchesAfterAnHour() {
        val minute = 60_000L
        val records = (0 until 14).map { i ->
            val start = i * 5 * minute
            ContractionRecord(id = "c$i", sessionId = "s", startedAtEpochMillis = start, endedAtEpochMillis = start + 65_000)
        }
        val now = records.last().endedAtEpochMillis!! + minute
        assertIs<LaborPatternStatus.Matched>(ContractionAnalyzer.evaluate(records, now))
    }

    @Test
    fun fiveOneOneBuildsBeforeAnHour() {
        val minute = 60_000L
        val records = (0 until 4).map { i ->
            val start = i * 5 * minute
            ContractionRecord(id = "c$i", sessionId = "s", startedAtEpochMillis = start, endedAtEpochMillis = start + 60_000)
        }
        val status = ContractionAnalyzer.evaluate(records, records.last().endedAtEpochMillis!!)
        assertIs<LaborPatternStatus.Building>(status)
        assertTrue(status.progress < 1f)
    }

    @Test
    fun shortContractionsDoNotMatch() {
        val minute = 60_000L
        val records = (0 until 14).map { i ->
            val start = i * 5 * minute
            ContractionRecord(id = "c$i", sessionId = "s", startedAtEpochMillis = start, endedAtEpochMillis = start + 30_000)
        }
        val now = records.last().endedAtEpochMillis!!
        assertIs<LaborPatternStatus.NotMatching>(ContractionAnalyzer.evaluate(records, now))
    }
}
