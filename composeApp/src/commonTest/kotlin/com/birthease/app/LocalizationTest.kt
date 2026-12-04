package com.birthease.app

import com.birthease.app.data.seed.BreathingSeedData
import com.birthease.app.data.seed.ExerciseSeedData
import com.birthease.app.data.seed.SafetyContent
import com.birthease.app.domain.model.ContractionRecord
import com.birthease.app.i18n.AppLanguage
import com.birthease.app.i18n.EnStrings
import com.birthease.app.i18n.HeStrings
import com.birthease.app.i18n.RuStrings
import com.birthease.app.i18n.formatContractionLog
import com.birthease.app.i18n.localized
import com.birthease.app.i18n.stringsFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Guards "full" translation: every seed item, list entry and spoken cue exists in Hebrew and Russian. */
class LocalizationTest {

    private val translated = listOf(HeStrings, RuStrings)

    @Test
    fun everyExerciseIsTranslatedItemForItem() {
        translated.forEach { strings ->
            ExerciseSeedData.all.forEach { exercise ->
                val t = assertNotNull(strings.exercises[exercise.id], "${strings.language}: missing ${exercise.id}")
                assertEquals(exercise.steps.size, t.steps.size, "${strings.language} ${exercise.id} steps")
                assertEquals(exercise.precautions.size, t.precautions.size, "${strings.language} ${exercise.id} precautions")
                assertEquals(exercise.intervals.size, t.intervals.size, "${strings.language} ${exercise.id} intervals")
                assertTrue(t.title.isNotBlank() && t.summary.isNotBlank() && t.whyItHelps.isNotBlank())
            }
            assertEquals(ExerciseSeedData.all.map { it.id }.toSet(), strings.exercises.keys, "${strings.language}: stray ids")
        }
    }

    @Test
    fun everyBreathingCueIsTranslated() {
        translated.forEach { strings ->
            BreathingSeedData.all.forEach { pattern ->
                val t = assertNotNull(strings.breathing[pattern.id], "${strings.language}: missing ${pattern.id}")
                assertEquals(pattern.phases.size, t.phaseCues.size, "${strings.language} ${pattern.id} phase cues")
                assertEquals(pattern.instructions.size, t.instructions.size, "${strings.language} ${pattern.id} instructions")
                assertEquals(pattern.safetyNotes.size, t.safetyNotes.size, "${strings.language} ${pattern.id} safety notes")
            }
        }
    }

    @Test
    fun safetyListsMatchEnglish() {
        translated.forEach { strings ->
            assertEquals(SafetyContent.warningSigns.size, strings.warningSigns.size, "${strings.language} warning signs")
            assertEquals(SafetyContent.dailyTips.size, strings.dailyTips.size, "${strings.language} tips")
            assertEquals(EnStrings.plusFeatures.size, strings.plusFeatures.size, "${strings.language} plus features")
        }
    }

    @Test
    fun localizedExerciseKeepsTimingAndIds() {
        val base = ExerciseSeedData.catCow
        val he = base.localized(HeStrings)
        assertEquals(base.id, he.id)
        assertEquals(base.totalDurationSeconds, he.totalDurationSeconds)
        assertEquals("חתול-פרה", he.title)
    }

    @Test
    fun russianPluralsAreCorrect() {
        assertEquals("Ваша программа на 1 минуту", RuStrings.routineTitle(1))
        assertEquals("Ваша программа на 3 минуты", RuStrings.routineTitle(3))
        assertEquals("Ваша программа на 11 минут", RuStrings.routineTitle(11))
        assertEquals("Ваша программа на 21 минуту", RuStrings.routineTitle(21))
    }

    @Test
    fun hebrewIsRightToLeftAndLegacyCodeMaps() {
        assertTrue(AppLanguage.HEBREW.isRtl)
        assertEquals(AppLanguage.HEBREW, AppLanguage.fromCode("iw"))
        assertEquals(AppLanguage.HEBREW, AppLanguage.fromCode("he-IL"))
        assertEquals(AppLanguage.RUSSIAN, AppLanguage.fromCode("ru"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("fr"))
        assertEquals(HeStrings, stringsFor(AppLanguage.HEBREW))
    }

    @Test
    fun sharedLogIsInTheChosenLanguage() {
        val records = listOf(
            ContractionRecord("a", "s", startedAtEpochMillis = 0, endedAtEpochMillis = 65_000),
            ContractionRecord("b", "s", startedAtEpochMillis = 300_000, endedAtEpochMillis = 360_000),
        )
        val ru = formatContractionLog(records, RuStrings) { "t" }
        assertTrue(ru.startsWith(RuStrings.logTitle))
        assertTrue("5 мин 00 с" in ru, ru)
        val he = formatContractionLog(records, HeStrings) { "t" }
        assertTrue("1 דק׳ 05 שנ׳" in he, he)
    }
}
