package ir.wordpath.app

import ir.wordpath.app.domain.ExerciseGenerator
import ir.wordpath.app.domain.ExerciseType
import ir.wordpath.app.domain.StudyCard
import ir.wordpath.app.domain.StudyExample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ExerciseGeneratorTest {

    private val card = StudyCard(
        savedId = 7L,
        term = "resilient",
        meanings = listOf("تاب‌آور", "انعطاف‌پذیر"),
        definitions = listOf("able to recover quickly from difficulties"),
        examples = listOf(
            StudyExample(
                "She is resilient and recovers quickly.",
                "او تاب‌آور است و زود بهبود می‌یابد.",
            ),
        ),
        ipaUs = "/rɪˈzɪljənt/",
        synonyms = listOf("tough", "strong"),
        antonyms = listOf("fragile", "weak"),
    )

    private val pool = listOf("happy", "apple", "run", "book", "blue", "quick")
    private val meaningPool = listOf("شاد", "سیب", "دویدن", "کتاب", "آبی", "سریع")

    @Test
    fun `all eight exercise types are available with full data`() {
        val available = ExerciseGenerator(Random(1)).availableTypes(card)
        assertEquals(ExerciseType.entries.toSet(), available.toSet())
    }

    @Test
    fun `generated choice questions are consistent`() {
        val generator = ExerciseGenerator(Random(42))
        val questions = generator.generate(
            cards = listOf(card),
            englishPool = pool,
            meaningPool = meaningPool,
            count = 20,
        )
        assertFalse(questions.isEmpty())
        questions.forEach { question ->
            if (question.typedAnswer == null) {
                assertEquals(4, question.options.size)
                assertTrue(question.correctIndex in question.options.indices)
                assertEquals(
                    question.correctAnswer,
                    question.options[question.correctIndex],
                )
            } else {
                assertEquals(ExerciseType.SPELLING, question.type)
                assertEquals("resilient", question.typedAnswer)
            }
        }
    }

    @Test
    fun `spelling question is generated with typed answer`() {
        val generator = ExerciseGenerator(Random(3))
        val questions = generator.generate(
            cards = listOf(card),
            englishPool = pool,
            meaningPool = meaningPool,
            count = 30,
            allowed = listOf(ExerciseType.SPELLING),
        )
        assertTrue(questions.isNotEmpty())
        questions.forEach {
            assertEquals(ExerciseType.SPELLING, it.type)
            assertNotNull(it.typedAnswer)
            assertTrue(it.options.isEmpty())
        }
    }

    @Test
    fun `empty card produces no question`() {
        val empty = StudyCard(
            savedId = 1L,
            term = "unknown",
            meanings = emptyList(),
            definitions = emptyList(),
            examples = emptyList(),
            ipaUs = null,
            synonyms = emptyList(),
            antonyms = emptyList(),
        )
        val questions = ExerciseGenerator(Random(4)).generate(
            cards = listOf(empty),
            englishPool = pool,
            meaningPool = meaningPool,
            count = 5,
        )
        // Listening can still be practised from the term alone, but no question
        // may invent a meaning, definition or example that the dictionary lacks.
        questions.forEach {
            assertEquals(ExerciseType.LISTENING, it.type)
            assertEquals("unknown", it.correctAnswer)
            assertEquals(4, it.options.size)
        }
        assertFalse(questions.any { it.type == ExerciseType.SPELLING })
    }
}
