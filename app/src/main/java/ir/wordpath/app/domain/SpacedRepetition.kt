package ir.wordpath.app.domain

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class LearningStatus(val persisted: String, val labelFa: String) {
    NEW("NEW", "جدید"),
    LEARNING("LEARNING", "در حال یادگیری"),
    ALMOST_MASTERED("ALMOST_MASTERED", "تقریباً مسلط"),
    MASTERED("MASTERED", "مسلط"),
    RELEARNING("RELEARNING", "نیازمند مرور مجدد"),
    ;

    companion object {
        fun from(value: String): LearningStatus =
            entries.firstOrNull { it.persisted == value } ?: NEW
    }
}

data class ReviewState(
    val repetitions: Int,
    val intervalDays: Int,
    val easeFactor: Double,
    val lapses: Int,
    val status: LearningStatus,
    val dueAt: Long,
)

/**
 * SM-2 spaced repetition, with a small five-state model on top. Quality is the
 * standard SM-2 grade 0..5 (0 = total blackout, 5 = perfect recall).
 */
object SpacedRepetition {
    private const val DAY_MS = 24L * 60L * 60L * 1000L
    private const val MIN_EASE = 1.3

    fun review(state: ReviewState, quality: Int, now: Long): ReviewState {
        val grade = quality.coerceIn(0, 5)
        val correct = grade >= 3
        val previousEase = if (state.easeFactor <= 0.0) 2.5 else state.easeFactor
        val newEase = (previousEase + (0.1 - (5 - grade) * (0.08 + (5 - grade) * 0.02)))
            .coerceAtLeast(MIN_EASE)

        if (!correct) {
            return ReviewState(
                repetitions = 0,
                intervalDays = 1,
                easeFactor = newEase,
                lapses = state.lapses + 1,
                status = LearningStatus.RELEARNING,
                dueAt = now + DAY_MS,
            )
        }

        val repetitions = state.repetitions + 1
        val interval = when {
            repetitions <= 1 -> 1
            repetitions == 2 -> 6
            else -> (state.intervalDays.coerceAtLeast(1) * newEase).toInt().coerceAtLeast(6)
        }
        val status = when {
            interval >= 21 -> LearningStatus.MASTERED
            interval >= 6 -> LearningStatus.ALMOST_MASTERED
            else -> LearningStatus.LEARNING
        }
        return ReviewState(
            repetitions = repetitions,
            intervalDays = interval,
            easeFactor = newEase,
            lapses = state.lapses,
            status = status,
            dueAt = now + interval * DAY_MS,
        )
    }

    fun qualityFor(correct: Boolean, hesitant: Boolean = false): Int = when {
        correct && hesitant -> 4
        correct -> 5
        else -> 1
    }

    /** Uses calendar days, so a review due in two hours still reads "today". */
    fun dueLabel(dueAt: Long, now: Long = System.currentTimeMillis()): String {
        if (dueAt <= now) return "امروز"
        val dueDay = Instant.ofEpochMilli(dueAt).atZone(ZoneId.systemDefault()).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate()
        val days = ChronoUnit.DAYS.between(today, dueDay)
        return when {
            days <= 0L -> "امروز"
            days == 1L -> "فردا"
            else -> "تا $days روز دیگر"
        }
    }
}
