package ir.wordpath.app.data.repository

import ir.wordpath.app.data.db.SavedWordEntity
import ir.wordpath.app.data.dictionary.DictionaryRepository
import ir.wordpath.app.data.dictionary.WordDetails
import ir.wordpath.app.domain.ExerciseGenerator
import ir.wordpath.app.domain.ExerciseQuestion
import ir.wordpath.app.domain.ExerciseType
import ir.wordpath.app.domain.StudyCard
import ir.wordpath.app.domain.StudyExample
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

class PracticeRepository(
    private val dictionary: DictionaryRepository,
    private val userRepository: UserRepository,
    private val generator: ExerciseGenerator = ExerciseGenerator(Random.Default),
) {

    suspend fun buildSession(
        count: Int,
        types: List<ExerciseType> = ExerciseType.all,
        onlyWords: List<SavedWordEntity>? = null,
    ): List<ExerciseQuestion> = withContext(Dispatchers.IO) {
        val saved = onlyWords ?: userRepository.allSavedOnce()
        if (saved.isEmpty()) return@withContext emptyList()
        val targets = saved.shuffled().take(30)
        val cards = targets.mapNotNull { word ->
            dictionary.lookup(word.term)?.let { details -> toCard(word.id, details) }
        }
        if (cards.isEmpty()) return@withContext emptyList()
        val excluded = saved.map { it.term }.toSet()
        val commonWords = dictionary.commonWords(excluded, 12)
        val poolCards = commonWords.mapNotNull { word ->
            dictionary.lookup(word)?.let { details -> toCard(null, details) }
        }
        val englishPool = (cards + poolCards).map { it.term }.distinct()
        val meaningPool = (cards + poolCards).flatMap { it.meanings }.distinct()
        generator.generate(cards, englishPool, meaningPool, count, types)
    }

    suspend fun recordAnswer(question: ExerciseQuestion, correct: Boolean) {
        val id = question.savedId ?: return
        userRepository.review(id, if (correct) 5 else 1, "practice")
    }

    fun toCard(savedId: Long?, details: WordDetails): StudyCard = StudyCard(
        savedId = savedId,
        term = details.term,
        meanings = details.persianMeanings.take(6),
        definitions = details.senses.map { it.definitionEn }.filter { it.isNotBlank() }.take(4),
        examples = details.examples.map { StudyExample(it.en, it.fa) }.take(6),
        ipaUs = details.ipaUs,
        synonyms = details.synonyms.take(5),
        antonyms = details.antonyms.take(5),
    )
}
