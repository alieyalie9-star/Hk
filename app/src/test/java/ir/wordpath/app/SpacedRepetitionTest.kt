package ir.wordpath.app

import ir.wordpath.app.domain.LearningStatus
import ir.wordpath.app.domain.ReviewState
import ir.wordpath.app.domain.SpacedRepetition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpacedRepetitionTest {

    private val now = 1_700_000_000_000L
    private val day = 24L * 60 * 60 * 1000

    private fun fresh() = ReviewState(
        repetitions = 0,
        intervalDays = 0,
        easeFactor = 2.5,
        lapses = 0,
        status = LearningStatus.NEW,
        dueAt = now,
    )

    @Test
    fun `first correct answer schedules tomorrow`() {
        val next = SpacedRepetition.review(fresh(), 5, now)
        assertEquals(1, next.repetitions)
        assertEquals(1, next.intervalDays)
        assertEquals(LearningStatus.LEARNING, next.status)
        assertTrue(next.dueAt >= now + day)
        assertTrue(next.easeFactor > 2.5)
    }

    @Test
    fun `second and third correct answers grow the interval`() {
        var state = SpacedRepetition.review(fresh(), 5, now)
        state = SpacedRepetition.review(state, 5, now)
        assertEquals(6, state.intervalDays)
        assertEquals(LearningStatus.ALMOST_MASTERED, state.status)
        state = SpacedRepetition.review(state, 5, now)
        assertTrue(state.intervalDays > 6)
        state = SpacedRepetition.review(state, 5, now)
        assertEquals(LearningStatus.MASTERED, state.status)
        assertTrue(state.dueAt >= now + 21 * day)
    }

    @Test
    fun `wrong answer resets repetitions and marks relearning`() {
        var state = SpacedRepetition.review(fresh(), 5, now)
        state = SpacedRepetition.review(state, 5, now)
        val failed = SpacedRepetition.review(state, 1, now)
        assertEquals(0, failed.repetitions)
        assertEquals(1, failed.intervalDays)
        assertEquals(1, failed.lapses)
        assertEquals(LearningStatus.RELEARNING, failed.status)
        assertTrue(failed.easeFactor < state.easeFactor)
    }

    @Test
    fun `ease factor never drops below one point three`() {
        var state = fresh()
        repeat(30) {
            state = SpacedRepetition.review(state, 0, now)
        }
        assertTrue(state.easeFactor >= 1.3)
    }

    @Test
    fun `quality mapping is stable`() {
        assertEquals(5, SpacedRepetition.qualityFor(true))
        assertEquals(4, SpacedRepetition.qualityFor(true, hesitant = true))
        assertEquals(1, SpacedRepetition.qualityFor(false))
    }
}
