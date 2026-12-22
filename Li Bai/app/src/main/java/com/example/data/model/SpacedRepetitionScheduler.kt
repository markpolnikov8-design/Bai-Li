package com.example.data.model

import java.util.Calendar
import kotlin.math.roundToInt

enum class ReviewQuality(val grade: Int, val label: String) {
    AGAIN(1, "Заново"),
    HARD(2, "Трудно"),
    GOOD(3, "Помню")
}

data class SrsScheduleResult(
    val nextReviewAt: Long,
    val intervalDays: Float,
    val easeFactor: Float,
    val masteryLevel: Int
)

/**
 * Lightweight SM-2 / FSRS-inspired spaced repetition scheduler.
 * - AGAIN (grade 1): resets interval to 0 (due immediately), reduces ease factor, marks REPEAT (1).
 * - HARD  (grade 2): gentle interval growth (1.0d -> 1.5d -> x1.25), slightly lowers ease, marks LEARNING (2).
 * - GOOD  (grade 3): progressive stability growth (1.0d -> 3.0d -> interval * ease), raises ease, marks MASTERED (3).
 */
object SpacedRepetitionScheduler {

    const val MILLIS_PER_DAY: Long = 24L * 60L * 60L * 1000L
    private const val MIN_EASE_FACTOR = 1.30f
    private const val MAX_EASE_FACTOR = 3.00f
    private const val MAX_INTERVAL_DAYS = 365f

    fun schedule(
        currentIntervalDays: Float,
        currentEaseFactor: Float,
        currentMasteryLevel: Int,
        quality: ReviewQuality,
        nowMillis: Long = System.currentTimeMillis()
    ): SrsScheduleResult {
        val safeEase = currentEaseFactor.coerceIn(MIN_EASE_FACTOR, MAX_EASE_FACTOR)
        val safeInterval = currentIntervalDays.coerceAtLeast(0f)

        return when (quality) {
            ReviewQuality.AGAIN -> {
                val nextEase = (safeEase - 0.22f).coerceAtLeast(MIN_EASE_FACTOR)
                SrsScheduleResult(
                    nextReviewAt = nowMillis,
                    intervalDays = 0f,
                    easeFactor = nextEase,
                    masteryLevel = MasteryStatus.REPEAT.level
                )
            }

            ReviewQuality.HARD -> {
                val nextInterval = when {
                    safeInterval <= 0f -> 1.0f
                    safeInterval < 1.5f -> 1.5f
                    else -> (safeInterval * 1.25f).coerceAtMost(MAX_INTERVAL_DAYS)
                }
                val nextEase = (safeEase - 0.12f).coerceAtLeast(MIN_EASE_FACTOR)
                val nextMastery = maxOf(MasteryStatus.LEARNING.level, currentMasteryLevel.coerceAtMost(2))
                SrsScheduleResult(
                    nextReviewAt = nowMillis + (nextInterval * MILLIS_PER_DAY).toLong(),
                    intervalDays = nextInterval,
                    easeFactor = nextEase,
                    masteryLevel = nextMastery
                )
            }

            ReviewQuality.GOOD -> {
                val nextInterval = when {
                    safeInterval <= 0f -> 1.0f
                    safeInterval <= 1.5f -> 3.0f
                    else -> (safeInterval * safeEase).coerceAtMost(MAX_INTERVAL_DAYS)
                }
                val nextEase = (safeEase + 0.08f).coerceAtMost(MAX_EASE_FACTOR)
                SrsScheduleResult(
                    nextReviewAt = nowMillis + (nextInterval * MILLIS_PER_DAY).toLong(),
                    intervalDays = nextInterval,
                    easeFactor = nextEase,
                    masteryLevel = MasteryStatus.MASTERED.level
                )
            }
        }
    }

    fun formatIntervalHint(intervalDays: Float): String {
        if (intervalDays <= 0f) return "сейчас"
        val rounded = intervalDays.roundToInt().coerceAtLeast(1)
        val mod100 = rounded % 100
        val mod10 = rounded % 10
        val unit = when {
            mod100 in 11..14 -> "дн."
            mod10 == 1 -> "день"
            mod10 in 2..4 -> "дня"
            else -> "дн."
        }
        return "$rounded $unit"
    }

    fun endOfTodayMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }
}
