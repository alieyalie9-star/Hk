package ir.wordpath.app.domain

import kotlin.random.Random

enum class ExerciseType(val titleFa: String) {
    EN_TO_FA("کلمه انگلیسی ← معنی فارسی"),
    FA_TO_EN("معنی فارسی ← کلمه انگلیسی"),
    LISTENING("شنیدن تلفظ و انتخاب کلمه"),
    DEFINITION("تشخیص کلمه از تعریف"),
    FILL_BLANK("تکمیل جای خالی در جمله"),
    SPELLING("تمرین املای کلمه"),
    SYNONYM_ANTONYM("تشخیص مترادف و متضاد"),
    CONTEXT_MEANING("معنی کلمه در جمله"),
    ;

    companion object {
        val all: List<ExerciseType> = entries.toList()
    }
}

data class StudyExample(val en: String, val fa: String?)

data class StudyCard(
    val savedId: Long?,
    val term: String,
    val meanings: List<String>,
    val definitions: List<String>,
    val examples: List<StudyExample>,
    val ipaUs: String?,
    val synonyms: List<String>,
    val antonyms: List<String>,
)

data class ExerciseQuestion(
    val id: String,
    val savedId: Long?,
    val type: ExerciseType,
    val word: String,
    val prompt: String,
    val hint: String?,
    val options: List<String>,
    val correctIndex: Int,
    val typedAnswer: String?,
    val correctAnswer: String,
    val explanation: String,
    val exampleEn: String?,
    val exampleFa: String?,
    val speakText: String?,
    val ipaUs: String?,
)

/**
 * Pure question generation. Every question is built only from dictionary data
 * that exists for the word; a type is skipped when its required data is absent.
 */
class ExerciseGenerator(private val random: Random = Random.Default) {

    fun availableTypes(card: StudyCard): List<ExerciseType> {
        val types = mutableListOf<ExerciseType>()
        if (card.meanings.isNotEmpty()) types += ExerciseType.EN_TO_FA
        if (card.meanings.isNotEmpty()) types += ExerciseType.FA_TO_EN
        types += ExerciseType.LISTENING
        if (card.definitions.isNotEmpty()) types += ExerciseType.DEFINITION
        if (exampleFor(card) != null) {
            types += ExerciseType.FILL_BLANK
            if (card.meanings.isNotEmpty()) types += ExerciseType.CONTEXT_MEANING
        }
        if (card.meanings.isNotEmpty()) types += ExerciseType.SPELLING
        if (card.synonyms.isNotEmpty() || card.antonyms.isNotEmpty()) {
            types += ExerciseType.SYNONYM_ANTONYM
        }
        return types
    }

    fun generate(
        cards: List<StudyCard>,
        englishPool: List<String>,
        meaningPool: List<String>,
        count: Int,
        allowed: List<ExerciseType> = ExerciseType.all,
    ): List<ExerciseQuestion> {
        if (cards.isEmpty() || count <= 0) return emptyList()
        val questions = mutableListOf<ExerciseQuestion>()
        val used = mutableSetOf<String>()
        var typeBag = mutableListOf<ExerciseType>()
        var attempts = 0
        while (questions.size < count && attempts < count * 40) {
            attempts++
            val card = cards[random.nextInt(cards.size)]
            if (typeBag.isEmpty()) {
                typeBag = allowed.shuffled(random).toMutableList()
            }
            val type = typeBag.removeAt(0)
            if (type !in availableTypes(card)) continue
            val question = build(card, type, englishPool, meaningPool) ?: continue
            val key = "${question.type}:${question.word}"
            if (used.contains(key)) continue
            used += key
            questions += question
        }
        return questions
    }

    private fun build(
        card: StudyCard,
        type: ExerciseType,
        englishPool: List<String>,
        meaningPool: List<String>,
    ): ExerciseQuestion? {
        val id = "$type-${card.term}-${random.nextInt(100000)}"
        val meaning = card.meanings.firstOrNull()
        val definition = card.definitions.firstOrNull()
        val example = exampleFor(card)
        return when (type) {
            ExerciseType.EN_TO_FA -> {
                if (meaning == null) return null
                val options = options(meaning, meaningPool) ?: return null
                ExerciseQuestion(
                    id = id, savedId = card.savedId, type = type, word = card.term,
                    prompt = card.term,
                    hint = if (card.ipaUs != null) card.ipaUs else "معنی فارسی این کلمه کدام است؟",
                    options = options.first, correctIndex = options.second,
                    typedAnswer = null, correctAnswer = meaning,
                    explanation = buildExplanation(card),
                    exampleEn = example?.en, exampleFa = example?.fa,
                    speakText = card.term.readIfBlank(), ipaUs = card.ipaUs,
                )
            }
            ExerciseType.FA_TO_EN -> {
                if (meaning == null) return null
                val options = options(card.term, englishPool + card.term) ?: return null
                ExerciseQuestion(
                    id = id, savedId = card.savedId, type = type, word = card.term,
                    prompt = meaning,
                    hint = "کدام کلمه انگلیسی این معنی را دارد؟",
                    options = options.first, correctIndex = options.second,
                    typedAnswer = null, correctAnswer = card.term,
                    explanation = buildExplanation(card),
                    exampleEn = example?.en, exampleFa = example?.fa,
                    speakText = null, ipaUs = card.ipaUs,
                )
            }
            ExerciseType.LISTENING -> {
                if (card.term.isBlank()) return null
                val options = options(card.term, englishPool + card.term) ?: return null
                ExerciseQuestion(
                    id = id, savedId = card.savedId, type = type, word = card.term,
                    prompt = "به تلفظ گوش کن",
                    hint = "کدام کلمه را شنیدی؟",
                    options = options.first, correctIndex = options.second,
                    typedAnswer = null, correctAnswer = card.term,
                    explanation = buildExplanation(card),
                    exampleEn = example?.en, exampleFa = example?.fa,
                    speakText = card.term, ipaUs = card.ipaUs,
                )
            }
            ExerciseType.DEFINITION -> {
                if (definition == null) return null
                val options = options(card.term, englishPool + card.term) ?: return null
                ExerciseQuestion(
                    id = id, savedId = card.savedId, type = type, word = card.term,
                    prompt = definition,
                    hint = "کدام کلمه با این تعریف مطابقت دارد؟",
                    options = options.first, correctIndex = options.second,
                    typedAnswer = null, correctAnswer = card.term,
                    explanation = buildExplanation(card),
                    exampleEn = null, exampleFa = null,
                    speakText = null, ipaUs = card.ipaUs,
                )
            }
            ExerciseType.FILL_BLANK -> {
                if (example == null) return null
                val blanked = blankOut(example.en, card.term) ?: return null
                val options = options(card.term, englishPool + card.term) ?: return null
                ExerciseQuestion(
                    id = id, savedId = card.savedId, type = type, word = card.term,
                    prompt = blanked,
                    hint = "جای خالی را با کلمه درست پر کن",
                    options = options.first, correctIndex = options.second,
                    typedAnswer = null, correctAnswer = card.term,
                    explanation = buildExplanation(card),
                    exampleEn = example.en, exampleFa = example.fa,
                    speakText = null, ipaUs = card.ipaUs,
                )
            }
            ExerciseType.SPELLING -> {
                if (meaning == null) return null
                ExerciseQuestion(
                    id = id, savedId = card.savedId, type = type, word = card.term,
                    prompt = meaning,
                    hint = "املای انگلیسی کلمه را بنویس",
                    options = emptyList(), correctIndex = -1,
                    typedAnswer = card.term, correctAnswer = card.term,
                    explanation = buildExplanation(card),
                    exampleEn = example?.en, exampleFa = example?.fa,
                    speakText = card.term, ipaUs = card.ipaUs,
                )
            }
            ExerciseType.SYNONYM_ANTONYM -> {
                val useSynonym = card.synonyms.isNotEmpty() &&
                    (card.antonyms.isEmpty() || random.nextBoolean())
                val correctList = if (useSynonym) card.synonyms else card.antonyms
                val correct = correctList.firstOrNull() ?: return null
                val relationPool = correctList.drop(1) + card.synonyms + card.antonyms
                val options = options(correct, relationPool + englishPool) ?: return null
                val label = if (useSynonym) "مترادف" else "متضاد"
                ExerciseQuestion(
                    id = id, savedId = card.savedId, type = type, word = card.term,
                    prompt = card.term,
                    hint = "کدام کلمه $label این کلمه است؟",
                    options = options.first, correctIndex = options.second,
                    typedAnswer = null, correctAnswer = correct,
                    explanation = buildExplanation(card) +
                        if (useSynonym) "\nمترادف‌ها: ${card.synonyms.joinToString("، ")}"
                        else "\nمتضادها: ${card.antonyms.joinToString("، ")}",
                    exampleEn = null, exampleFa = null,
                    speakText = null, ipaUs = card.ipaUs,
                )
            }
            ExerciseType.CONTEXT_MEANING -> {
                if (meaning == null || example == null) return null
                val blanked = blankOut(example.en, card.term) ?: return null
                val options = options(meaning, meaningPool) ?: return null
                ExerciseQuestion(
                    id = id, savedId = card.savedId, type = type, word = card.term,
                    prompt = blanked,
                    hint = "معنی کلمه حذف‌شده در این جمله کدام است؟",
                    options = options.first, correctIndex = options.second,
                    typedAnswer = null, correctAnswer = meaning,
                    explanation = "«${card.term}» یعنی: $meaning\n" + buildExplanation(card),
                    exampleEn = example.en, exampleFa = example.fa,
                    speakText = null, ipaUs = card.ipaUs,
                )
            }
        }
    }

    private fun exampleFor(card: StudyCard): StudyExample? =
        card.examples.firstOrNull { it.en.contains(card.term, ignoreCase = true) }
            ?: card.examples.firstOrNull()

    private fun blankOut(sentence: String, word: String): String? {
        val regex = Regex("(?i)(?<![A-Za-z])${Regex.escape(word)}(?![A-Za-z])")
        if (!regex.containsMatchIn(sentence)) return null
        return regex.replaceFirst(sentence, "_____")
    }

    private fun options(correct: String, pool: List<String>): Pair<List<String>, Int>? {
        val cleanedCorrect = correct.trim()
        if (cleanedCorrect.isBlank()) return null
        val others = pool.map { it.trim() }
            .filter { it.isNotBlank() && !it.equals(cleanedCorrect, ignoreCase = true) }
            .distinct()
            .shuffled(random)
            .take(3)
        if (others.size < 3) return null
        val options = (others + cleanedCorrect).shuffled(random)
        return options to options.indexOf(cleanedCorrect)
    }

    private fun buildExplanation(card: StudyCard): String {
        val builder = StringBuilder()
        if (card.meanings.isNotEmpty()) {
            builder.append("معنی: ").append(card.meanings.take(3).joinToString("، "))
        }
        if (card.definitions.isNotEmpty()) {
            if (builder.isNotEmpty()) builder.append('\n')
            builder.append("تعریف: ").append(card.definitions.first())
        }
        if (builder.isEmpty()) builder.append("داده‌ای برای این کلمه در فرهنگ آفلاین موجود نیست.")
        return builder.toString()
    }

    private fun String.readIfBlank(): String? = takeIf { it.isNotBlank() }
}
