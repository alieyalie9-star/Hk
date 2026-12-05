package ir.wordpath.app.data.repository

import ir.wordpath.app.data.db.SavedWordEntity
import ir.wordpath.app.data.dictionary.DictionaryRepository
import ir.wordpath.app.data.dictionary.WordDetails
import ir.wordpath.app.domain.ExerciseQuestion
import ir.wordpath.app.domain.ExerciseType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Fully offline study assistant. It composes answers only from the bundled
 * dictionary, the user's saved words and their review history. It never calls
 * a cloud service and clearly labels what the local data cannot answer.
 */
class AssistantRepository(
    private val dictionary: DictionaryRepository,
    private val userRepository: UserRepository,
    private val practiceRepository: PracticeRepository,
) {

    suspend fun compareWords(first: String, second: String): String = withContext(Dispatchers.IO) {
        val a = dictionary.lookup(first)
        val b = dictionary.lookup(second)
        if (a == null && b == null) {
            return@withContext "هیچ‌کدام از «$first» و «$second» در فرهنگ آفلاین پیدا نشد. املای انگلیسی را بررسی کن یا اطلاعات این کلمه‌ها را دستی اضافه کن."
        }
        val builder = StringBuilder()
        builder.append("مقایسه‌ی «${first.trim()}» و «${second.trim()}»\n\n")
        builder.append(describe(a, first))
        builder.append("\n")
        builder.append(describe(b, second))
        builder.append(
            "\nنکته: این مقایسه فقط بر پایه‌ی داده‌های فرهنگ آفلاین است. " +
                "اگر تفاوت کاربرد یا لحن این دو کلمه در داده‌ها نیامده باشد، این برنامه آن را حدس نمی‌زند.",
        )
        builder.toString()
    }

    suspend fun examplesFor(word: String): String = withContext(Dispatchers.IO) {
        val details = dictionary.lookup(word)
            ?: return@withContext "«$word» در فرهنگ آفلاین موجود نیست؛ بنابراین نمونه‌ی معتبری برای آن ندارم."
        val examples = details.examples.take(5)
        if (examples.isEmpty()) {
            return@withContext "برای «${details.term}» در فرهنگ آفلاین نمونه‌جمله ثبت نشده است. " +
                "می‌توانی از بخش «لغت‌نامه من» نمونه‌ی شخصی خودت را اضافه کنی."
        }
        buildString {
            append("نمونه‌جمله‌های «${details.term}»\n\n")
            examples.forEachIndexed { index, example ->
                append("${index + 1}. ${example.en}\n")
                append("   ${example.fa ?: "ترجمه‌ی فارسی این نمونه در فرهنگ آفلاین موجود نیست."}\n")
                append("   منبع: ${if (example.source == "tatoeba") "Tatoeba" else "ویکی‌واژه"}\n\n")
            }
            if (examples.none { it.fa != null }) {
                append("توجه: برای این نمونه‌ها ترجمه‌ی فارسی معتبر در دسترس نبود و ترجمه‌ای جعل نشده است.")
            }
        }
    }

    suspend fun mistakeReport(): String = withContext(Dispatchers.IO) {
        val hardest = userRepository.hardest(8)
        val logs = userRepository.recentLogs(80)
        val wrong = logs.count { !it.correct }
        val correct = logs.count { it.correct }
        if (logs.isEmpty()) {
            return@withContext "هنوز پاسخ درستی ثبت نشده است. یک جلسه‌ی تمرین یا مرور را شروع کن تا تحلیل اشتباهات ساخته شود."
        }
        buildString {
            append("تحلیل اشتباهات آفلاین\n\n")
            append("در ${logs.size} پاسخ اخیر، $correct پاسخ درست و $wrong پاسخ نادرست ثبت شده است.\n\n")
            if (hardest.isEmpty()) {
                append("کلمه‌ای با پاسخ نادرست ثبت نشده است. عالی است!\n")
            } else {
                append("کلمه‌هایی که بیشترین خطا را داشته‌اند:\n")
                hardest.forEach { word ->
                    val meaning = dictionary.lookup(word.term)?.persianMeanings?.take(2)
                        ?.joinToString("، ") ?: "معنی در فرهنگ آفلاین موجود نیست"
                    append("• ${word.term} — $meaning (${word.wrongCount} خطا، ${word.lapses} فراموشی)\n")
                }
                append("\nپیشنهاد: این کلمه‌ها را در جلسه‌ی مرور بعدی جلو بینداز؛ سیستم مرور، کلمه‌های پرضرر را زودتر نشان می‌دهد.")
            }
            val byMode = logs.filter { !it.correct }.groupingBy { it.mode }.eachCount()
            if (byMode.isNotEmpty()) {
                append("\nخطاها بر اساس بخش: ")
                append(byMode.entries.joinToString("، ") { "${it.key}: ${it.value}" })
                append("\n")
            }
        }
    }

    suspend fun conversation(words: List<SavedWordEntity>): String = withContext(Dispatchers.IO) {
        val selected = words.take(3).ifEmpty { userRepository.allSavedOnce().take(3) }
        if (selected.isEmpty()) {
            return@withContext "برای ساخت مکالمه‌ی تمرینی، اول چند کلمه ذخیره کن."
        }
        val details = selected.mapNotNull { word -> dictionary.lookup(word.term)?.let { word to it } }
        if (details.isEmpty()) {
            return@withContext "برای کلمه‌های ذخیره‌شده داده‌ی فرهنگ آفلاین پیدا نشد."
        }
        buildString {
            append("مکالمه‌ی تمرینی قالبی (کاملاً آفلاین)\n\n")
            details.forEach { (word, info) ->
                val meaning = info.persianMeanings.firstOrNull()
                    ?: "معنی در فرهنگ آفلاین موجود نیست"
                append("A: Do you know the word “${word.term}”?\n")
                append("B: Yes. It means «$meaning».\n")
                val example = info.examples.firstOrNull()
                if (example != null) {
                    append("A: ${example.en}\n")
                    append("B: ${example.fa ?: "ترجمه‌ی فارسی این نمونه در فرهنگ آفلاین موجود نیست."}\n")
                }
                append("\n")
            }
            append("— این مکالمه با قالب‌های محلی و داده‌های فرهنگ ساخته شده است؛ هیچ متنی به سرویس ابری فرستاده نمی‌شود.")
        }
    }

    suspend fun miniQuiz(count: Int, words: List<SavedWordEntity>): List<ExerciseQuestion> =
        practiceRepository.buildSession(
            count = count,
            types = ExerciseType.all,
            onlyWords = words.ifEmpty { userRepository.allSavedOnce() },
        )

    private fun describe(details: WordDetails?, requested: String): String {
        if (details == null) {
            return "«${requested.trim()}»: در فرهنگ آفلاین موجود نیست.\n"
        }
        return buildString {
            append("«${details.term}»\n")
            append("• نقش دستوری: ${details.entries.map { it.pos.ifBlank { "نامشخص" } }.distinct().joinToString("، ")}\n")
            append("• معنی فارسی: ${details.persianMeanings.take(5).joinToString("، ")}\n")
            if (details.ipaUs != null) append("• تلفظ آمریکایی: ${details.ipaUs}\n")
            if (details.ipaUk != null) append("• تلفظ بریتانیایی: ${details.ipaUk}\n")
            if (details.cefr != null) append("• سطح CEFR: ${details.cefr}\n")
            val definition = details.senses.firstOrNull()?.definitionEn
            if (definition != null) append("• تعریف انگلیسی: $definition\n")
            if (details.synonyms.isNotEmpty()) append("• مترادف‌ها: ${details.synonyms.take(5).joinToString("، ")}\n")
            if (details.antonyms.isNotEmpty()) append("• متضادها: ${details.antonyms.take(5).joinToString("، ")}\n")
            details.examples.firstOrNull()?.let { append("• نمونه: ${it.en}\n") }
        }
    }
}
