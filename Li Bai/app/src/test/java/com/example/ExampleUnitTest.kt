package com.example

import com.example.data.model.MasteryStatus
import com.example.data.model.ReviewQuality
import com.example.data.model.SearchNormalizer
import com.example.data.model.SpacedRepetitionScheduler
import com.example.ui.components.formatRussianWordCount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun russianPluralization_isAccurate() {
        assertEquals("0 слов", formatRussianWordCount(0))
        assertEquals("1 слово", formatRussianWordCount(1))
        assertEquals("2 слова", formatRussianWordCount(2))
        assertEquals("4 слова", formatRussianWordCount(4))
        assertEquals("5 слов", formatRussianWordCount(5))
        assertEquals("11 слов", formatRussianWordCount(11))
        assertEquals("14 слов", formatRussianWordCount(14))
        assertEquals("21 слово", formatRussianWordCount(21))
        assertEquals("23 слова", formatRussianWordCount(23))
    }

    @Test
    fun searchNormalizer_normalizesPinyinAndRussian() {
        assertEquals("yueliang", SearchNormalizer.normalizePinyin("yuèliang"))
        assertEquals("yueliang", SearchNormalizer.normalizePinyin("yue4liang5"))
        assertEquals("nv", SearchNormalizer.normalizePinyin("nǚ"))
        assertEquals("nu", SearchNormalizer.normalizePinyinWithUFallback("nǚ"))
        assertEquals("легкий", SearchNormalizer.normalizeRussian("Лёгкий"))
    }

    @Test
    fun spacedRepetitionScheduler_progressesIntervalsAndEaseFactor() {
        val now = 1_700_000_000_000L

        // GOOD progression: 0 -> 1.0 -> 3.0 -> 3.0 * ease
        val firstGood = SpacedRepetitionScheduler.schedule(
            currentIntervalDays = 0f,
            currentEaseFactor = 2.5f,
            currentMasteryLevel = MasteryStatus.NEW.level,
            quality = ReviewQuality.GOOD,
            nowMillis = now
        )
        assertEquals(1.0f, firstGood.intervalDays, 0.001f)
        assertEquals(2.58f, firstGood.easeFactor, 0.001f)
        assertEquals(MasteryStatus.MASTERED.level, firstGood.masteryLevel)
        assertEquals(now + SpacedRepetitionScheduler.MILLIS_PER_DAY, firstGood.nextReviewAt)

        val secondGood = SpacedRepetitionScheduler.schedule(
            currentIntervalDays = firstGood.intervalDays,
            currentEaseFactor = firstGood.easeFactor,
            currentMasteryLevel = firstGood.masteryLevel,
            quality = ReviewQuality.GOOD,
            nowMillis = now
        )
        assertEquals(3.0f, secondGood.intervalDays, 0.001f)
        assertEquals(2.66f, secondGood.easeFactor, 0.001f)

        val thirdGood = SpacedRepetitionScheduler.schedule(
            currentIntervalDays = secondGood.intervalDays,
            currentEaseFactor = secondGood.easeFactor,
            currentMasteryLevel = secondGood.masteryLevel,
            quality = ReviewQuality.GOOD,
            nowMillis = now
        )
        assertEquals(3.0f * 2.66f, thirdGood.intervalDays, 0.01f)

        // HARD progression: 0 -> 1.0 -> 1.5 -> 1.875
        val firstHard = SpacedRepetitionScheduler.schedule(0f, 2.5f, 0, ReviewQuality.HARD, now)
        assertEquals(1.0f, firstHard.intervalDays, 0.001f)
        assertEquals(MasteryStatus.LEARNING.level, firstHard.masteryLevel)

        val secondHard = SpacedRepetitionScheduler.schedule(firstHard.intervalDays, firstHard.easeFactor, firstHard.masteryLevel, ReviewQuality.HARD, now)
        assertEquals(1.5f, secondHard.intervalDays, 0.001f)

        val thirdHard = SpacedRepetitionScheduler.schedule(secondHard.intervalDays, secondHard.easeFactor, secondHard.masteryLevel, ReviewQuality.HARD, now)
        assertEquals(1.875f, thirdHard.intervalDays, 0.001f)

        // AGAIN resets interval to 0 and lowers ease
        val lapsed = SpacedRepetitionScheduler.schedule(6.0f, 2.5f, MasteryStatus.MASTERED.level, ReviewQuality.AGAIN, now)
        assertEquals(0f, lapsed.intervalDays, 0.001f)
        assertEquals(2.28f, lapsed.easeFactor, 0.001f)
        assertEquals(MasteryStatus.REPEAT.level, lapsed.masteryLevel)
        assertEquals(now, lapsed.nextReviewAt)
    }

    @Test
    fun spacedRepetitionScheduler_formatsRussianIntervalHints() {
        assertEquals("сейчас", SpacedRepetitionScheduler.formatIntervalHint(0f))
        assertEquals("1 день", SpacedRepetitionScheduler.formatIntervalHint(1.0f))
        assertEquals("2 дня", SpacedRepetitionScheduler.formatIntervalHint(1.8f))
        assertEquals("3 дня", SpacedRepetitionScheduler.formatIntervalHint(3.0f))
        assertEquals("8 дн.", SpacedRepetitionScheduler.formatIntervalHint(7.98f))
        assertEquals("11 дн.", SpacedRepetitionScheduler.formatIntervalHint(11.0f))
        assertEquals("21 день", SpacedRepetitionScheduler.formatIntervalHint(21.0f))
    }
}
