package ir.wordpath.app.data.dictionary

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import ir.wordpath.app.util.dayKey
import ir.wordpath.app.util.englishWordCandidates
import ir.wordpath.app.util.normalizeEnglishWord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

/**
 * Read-only access to the dictionary SQLite database shipped in assets.
 *
 * The database is copied once to the app's databases directory. It contains no
 * user data, so it is safe to replace whenever the bundled asset changes.
 */
class DictionaryRepository(private val context: Context) {

    private val openMutex = Mutex()

    @Volatile
    private var database: SQLiteDatabase? = null

    @Volatile
    private var databaseFile: File? = null

    private suspend fun db(): SQLiteDatabase = withContext(Dispatchers.IO) {
        openMutex.withLock {
            database?.takeIf { it.isOpen } ?: openDatabase().also { database = it }
        }
    }

    private fun openDatabase(): SQLiteDatabase {
        val target = context.getDatabasePath(ASSET_NAME)
        target.parentFile?.mkdirs()
        val assetSize = context.assets.openFd(ASSET_NAME).use { it.length }
        if (!target.exists() || target.length() != assetSize) {
            context.assets.open(ASSET_NAME).use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
        }
        databaseFile = target
        return SQLiteDatabase.openDatabase(
            target.path,
            null,
            SQLiteDatabase.OPEN_READONLY,
        )
    }

    suspend fun isReady(): Boolean = runCatching { db(); true }.getOrDefault(false)

    suspend fun countEntries(): Int = withContext(Dispatchers.IO) {
        db().rawQuery("SELECT COUNT(*) FROM entries", null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    suspend fun lookup(rawTerm: String): WordDetails? = withContext(Dispatchers.IO) {
        val candidates = englishWordCandidates(rawTerm)
        if (candidates.isEmpty()) return@withContext null
        val database = db()
        var matchedForm: String? = null
        var entries = queryEntries(database, "word = ?", arrayOf(candidates.first()))
        if (entries.isEmpty()) {
            for (candidate in candidates) {
                entries = queryEntries(
                    database,
                    "id IN (SELECT entry_id FROM forms WHERE lower(form) = ?)",
                    arrayOf(candidate),
                )
                if (entries.isNotEmpty()) {
                    matchedForm = candidate
                    break
                }
            }
        }
        if (entries.isEmpty()) return@withContext null
        val term = entries.first().word
        val ids = entries.map { it.id }
        val inClause = ids.joinToString(",") { "?" }
        val args = ids.map { it.toString() }.toTypedArray()

        val senses = mutableListOf<DictionarySense>()
        database.rawQuery(
            "SELECT id, entry_id, sense_order, definition_en FROM senses " +
                "WHERE entry_id IN ($inClause) ORDER BY entry_id, sense_order",
            args,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                senses += DictionarySense(
                    id = cursor.getLong(0),
                    entryId = cursor.getLong(1),
                    order = cursor.getInt(2),
                    definitionEn = cursor.getString(3),
                )
            }
        }

        val translations = mutableListOf<DictionaryTranslation>()
        database.rawQuery(
            "SELECT entry_id, sense_id, fa FROM translations WHERE entry_id IN ($inClause) " +
                "ORDER BY entry_id, id",
            args,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                translations += DictionaryTranslation(
                    entryId = cursor.getLong(0),
                    senseId = if (cursor.isNull(1)) null else cursor.getLong(1),
                    fa = cursor.getString(2),
                )
            }
        }

        val examples = mutableListOf<DictionaryExample>()
        database.rawQuery(
            "SELECT entry_id, sense_id, en, fa, source FROM examples WHERE entry_id IN ($inClause) " +
                "ORDER BY entry_id, id",
            args,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                examples += DictionaryExample(
                    entryId = cursor.getLong(0),
                    senseId = if (cursor.isNull(1)) null else cursor.getLong(1),
                    en = cursor.getString(2),
                    fa = if (cursor.isNull(3)) null else cursor.getString(3),
                    source = cursor.getString(4),
                )
            }
        }

        val relations = mutableListOf<DictionaryRelation>()
        database.rawQuery(
            "SELECT entry_id, kind, value FROM relations WHERE entry_id IN ($inClause) " +
                "ORDER BY entry_id, kind, value",
            args,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                relations += DictionaryRelation(
                    entryId = cursor.getLong(0),
                    kind = cursor.getString(1),
                    value = cursor.getString(2),
                )
            }
        }

        val forms = mutableListOf<String>()
        database.rawQuery(
            "SELECT form FROM forms WHERE entry_id IN ($inClause) ORDER BY id",
            args,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val form = cursor.getString(0)
                if (form != term) forms += form
            }
        }

        WordDetails(
            term = term,
            entries = entries,
            senses = senses,
            translations = translations,
            examples = examples,
            relations = relations,
            forms = forms.distinct(),
            matchedForm = matchedForm,
        ).takeIf { it.hasData }
    }

    suspend fun suggest(prefix: String, limit: Int = 20): List<WordSuggestion> =
        withContext(Dispatchers.IO) {
            val query = normalizeEnglishWord(prefix)
            if (query.isEmpty()) return@withContext emptyList()
            val database = db()
            val rows = mutableListOf<WordSuggestion>()
            // Escape LIKE wildcards so typing "_" or "%" searches for that character.
            val escaped = query
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_")
            database.rawQuery(
                "SELECT word, GROUP_CONCAT(DISTINCT pos) AS poss, MAX(ipa_us) AS ipa, " +
                    "MIN(freq_rank) AS rank, MIN(id) AS first_id FROM entries " +
                    "WHERE word LIKE ? ESCAPE '\\' GROUP BY word " +
                    "ORDER BY CASE WHEN MIN(freq_rank) IS NULL THEN 1 ELSE 0 END, " +
                    "MIN(freq_rank), word LIMIT ?",
                arrayOf("$escaped%", limit.toString()),
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    rows += WordSuggestion(
                        word = cursor.getString(0),
                        posSummary = cursor.getString(1) ?: "",
                        ipaUs = if (cursor.isNull(2)) null else cursor.getString(2),
                        firstMeaning = null,
                        frequencyRank = if (cursor.isNull(3)) null else cursor.getInt(3),
                    )
                }
            }
            if (rows.isEmpty()) return@withContext emptyList()
            val meanings = mutableMapOf<String, String>()
            val inClause = rows.joinToString(",") { "?" }
            database.rawQuery(
                "SELECT e.word, t.fa FROM entries e JOIN translations t ON t.entry_id = e.id " +
                    "WHERE e.word IN ($inClause) GROUP BY e.word",
                rows.map { it.word }.toTypedArray(),
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    meanings[cursor.getString(0)] = cursor.getString(1)
                }
            }
            rows.map { it.copy(firstMeaning = meanings[it.word]) }
        }

    suspend fun wordOfTheDay(daySeed: Long = System.currentTimeMillis()): WordDetails? =
        withContext(Dispatchers.IO) {
            val database = db()
            val calendar = Calendar.getInstance().apply { timeInMillis = daySeed }
            val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR).toLong()
            val offset = ((dayOfYear * 17 + calendar.get(Calendar.YEAR)) % 1800).toInt()
            var word: String? = null
            database.rawQuery(
                "SELECT word FROM entries WHERE freq_rank IS NOT NULL " +
                    "GROUP BY word ORDER BY MIN(freq_rank) LIMIT 1 OFFSET ?",
                arrayOf(offset.toString()),
            ).use { cursor ->
                if (cursor.moveToFirst()) word = cursor.getString(0)
            }
            word?.let { lookup(it) }
        }

    /** Common words used as distractors in quizzes. */
    suspend fun commonWords(excluded: Set<String>, limit: Int): List<String> =
        withContext(Dispatchers.IO) {
            val database = db()
            val result = mutableListOf<String>()
            database.rawQuery(
                "SELECT word, MIN(freq_rank) AS r FROM entries WHERE freq_rank IS NOT NULL " +
                    "GROUP BY word ORDER BY r LIMIT 4000",
                null,
            ).use { cursor ->
                while (cursor.moveToNext() && result.size < limit * 8) {
                    val word = cursor.getString(0)
                    if (word.lowercase() !in excluded) result += word
                }
            }
            result.shuffled().take(limit)
        }

    suspend fun randomWords(limit: Int): List<String> = withContext(Dispatchers.IO) {
        val result = mutableListOf<String>()
        db().rawQuery(
            "SELECT word FROM entries WHERE freq_rank IS NOT NULL " +
                "GROUP BY word ORDER BY RANDOM() LIMIT ?",
            arrayOf(limit.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) result += cursor.getString(0)
        }
        result
    }

    suspend fun examplesContaining(word: String, limit: Int = 20): List<DictionaryExample> =
        withContext(Dispatchers.IO) {
            val needle = word.trim()
            if (needle.isEmpty()) return@withContext emptyList()
            // Match whole words only: a plain "% word %" misses sentence starts,
            // ends and punctuation.
            val boundary = Regex("(?i)(?<![A-Za-z])${Regex.escape(needle)}(?![A-Za-z])")
            val result = mutableListOf<DictionaryExample>()
            db().rawQuery(
                "SELECT entry_id, sense_id, en, fa, source FROM examples " +
                    "WHERE en LIKE ? ORDER BY LENGTH(en) LIMIT ?",
                arrayOf("%$needle%", (limit * 6).toString()),
            ).use { cursor ->
                while (cursor.moveToNext() && result.size < limit) {
                    val english = cursor.getString(2)
                    if (!boundary.containsMatchIn(english)) continue
                    result += DictionaryExample(
                        entryId = cursor.getLong(0),
                        senseId = if (cursor.isNull(1)) null else cursor.getLong(1),
                        en = english,
                        fa = if (cursor.isNull(3)) null else cursor.getString(3),
                        source = cursor.getString(4),
                    )
                }
            }
            result
        }

    suspend fun dayIndex(): String = dayKey(System.currentTimeMillis())

    private fun queryEntries(
        database: SQLiteDatabase,
        selection: String,
        args: Array<String>,
    ): List<DictionaryEntry> {
        val result = mutableListOf<DictionaryEntry>()
        database.rawQuery(
            "SELECT id, word, pos, ipa_us, ipa_uk, cefr, freq_rank FROM entries " +
                "WHERE $selection ORDER BY pos",
            args,
        ).use { cursor: Cursor ->
            while (cursor.moveToNext()) {
                result += DictionaryEntry(
                    id = cursor.getLong(0),
                    word = cursor.getString(1),
                    pos = cursor.getString(2),
                    ipaUs = if (cursor.isNull(3)) null else cursor.getString(3),
                    ipaUk = if (cursor.isNull(4)) null else cursor.getString(4),
                    cefr = if (cursor.isNull(5)) null else cursor.getString(5),
                    frequencyRank = if (cursor.isNull(6)) null else cursor.getInt(6),
                )
            }
        }
        return result
    }

    companion object {
        private const val ASSET_NAME = "dictionary.db"
    }
}
