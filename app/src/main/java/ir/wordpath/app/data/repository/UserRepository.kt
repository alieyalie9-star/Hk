package ir.wordpath.app.data.repository

import androidx.room.withTransaction
import ir.wordpath.app.data.db.AppDatabase
import ir.wordpath.app.data.db.DailyStatEntity
import ir.wordpath.app.data.db.FolderEntity
import ir.wordpath.app.data.db.ReadingTextEntity
import ir.wordpath.app.data.db.ReviewLogEntity
import ir.wordpath.app.data.db.SavedWordEntity
import ir.wordpath.app.data.db.UserExampleEntity
import ir.wordpath.app.data.db.UserSenseEntity
import ir.wordpath.app.data.dictionary.DictionaryRepository
import ir.wordpath.app.domain.LearningStatus
import ir.wordpath.app.domain.ReviewState
import ir.wordpath.app.domain.SpacedRepetition
import ir.wordpath.app.util.lastNDayKeys
import ir.wordpath.app.util.normalizeEnglishWord
import ir.wordpath.app.util.todayKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import java.util.Calendar

sealed interface AddWordResult {
    data class Added(val id: Long) : AddWordResult
    data class Existing(val id: Long) : AddWordResult
    data object Invalid : AddWordResult
}

data class BulkAddResult(val added: Int, val existing: Int, val invalid: Int)

data class HomeSnapshot(
    val total: Int = 0,
    val mastered: Int = 0,
    val learning: Int = 0,
    val dueToday: Int = 0,
    val addedToday: Int = 0,
    val reviewedToday: Int = 0,
    val dailyGoal: Int = 10,
    val streak: Int = 0,
)

data class ProgressSnapshot(
    val total: Int = 0,
    val mastered: Int = 0,
    val learning: Int = 0,
    val almost: Int = 0,
    val relearning: Int = 0,
    val newWords: Int = 0,
    val dueToday: Int = 0,
    val streak: Int = 0,
    val reviewedToday: Int = 0,
    val correctToday: Int = 0,
    val wrongToday: Int = 0,
    val activity: List<DailyStatEntity> = emptyList(),
)

class UserRepository(
    private val db: AppDatabase,
    private val dictionary: DictionaryRepository,
    private val settings: SettingsRepository,
) {
    private val savedDao = db.savedWordDao()
    private val folderDao = db.folderDao()
    private val contentDao = db.userContentDao()
    private val reviewDao = db.reviewDao()
    private val readingDao = db.readingDao()
    private val statDao = db.dailyStatDao()

    val savedWords: Flow<List<SavedWordEntity>> = savedDao.observeAll()
    val folders: Flow<List<FolderEntity>> = folderDao.observeAll()
    val readingTexts: Flow<List<ReadingTextEntity>> = readingDao.observeAll()

    fun dueWords(): Flow<List<SavedWordEntity>> = savedDao.observeDue(System.currentTimeMillis())

    fun observeSavedWord(term: String): Flow<SavedWordEntity?> =
        savedDao.observeByTerm(normalizeEnglishWord(term))

    fun observeSenses(wordId: Long): Flow<List<UserSenseEntity>> = contentDao.observeSenses(wordId)
    fun observeExamples(wordId: Long): Flow<List<UserExampleEntity>> = contentDao.observeExamples(wordId)

    val homeSnapshot: Flow<HomeSnapshot> = combine(
        savedDao.observeStatusCounts(),
        savedDao.observeDueCount(System.currentTimeMillis()),
        savedDao.observeAddedSince(ir.wordpath.app.util.startOfToday()),
        statDao.observeSince(todayKey()),
        settings.settings,
    ) { statuses, due, addedToday, stats, prefs ->
        val today = stats.firstOrNull()
        HomeSnapshot(
            total = statuses.sumOf { it.count },
            mastered = statuses.firstOrNull { it.status == LearningStatus.MASTERED.persisted }?.count ?: 0,
            learning = statuses.filter {
                it.status in listOf(
                    LearningStatus.LEARNING.persisted,
                    LearningStatus.ALMOST_MASTERED.persisted,
                    LearningStatus.RELEARNING.persisted,
                )
            }.sumOf { it.count },
            dueToday = due,
            addedToday = addedToday,
            reviewedToday = today?.reviewed ?: 0,
            dailyGoal = prefs.dailyGoal,
            streak = 0,
        )
    }

    val progressSnapshot: Flow<ProgressSnapshot> = combine(
        savedDao.observeStatusCounts(),
        savedDao.observeDueCount(System.currentTimeMillis()),
        statDao.observeSince(lastNDayKeys(7).first()),
        statDao.observeSince("2000-01-01"),
        statDao.observeSince(todayKey()),
    ) { statuses, due, week, all, todayStats ->
        fun count(vararg names: String) = statuses.filter { it.status in names }.sumOf { it.count }
        val today = todayStats.firstOrNull()
        ProgressSnapshot(
            total = statuses.sumOf { it.count },
            mastered = count(LearningStatus.MASTERED.persisted),
            learning = count(LearningStatus.LEARNING.persisted),
            almost = count(LearningStatus.ALMOST_MASTERED.persisted),
            relearning = count(LearningStatus.RELEARNING.persisted),
            newWords = count(LearningStatus.NEW.persisted),
            dueToday = due,
            streak = calculateStreak(all),
            reviewedToday = today?.reviewed ?: 0,
            correctToday = today?.correct ?: 0,
            wrongToday = today?.wrong ?: 0,
            activity = week,
        )
    }

    suspend fun addWord(
        rawTerm: String,
        note: String = "",
        source: String = "",
        folderId: Long? = null,
    ): AddWordResult = withContext(Dispatchers.IO) {
        val term = normalizeEnglishWord(rawTerm)
        if (term.isBlank() || term.length > 60) return@withContext AddWordResult.Invalid
        val now = System.currentTimeMillis()
        val existing = savedDao.byTerm(term)
        if (existing != null) {
            savedDao.update(
                existing.copy(
                    note = note.ifBlank { existing.note },
                    source = source.ifBlank { existing.source },
                    folderId = folderId ?: existing.folderId,
                    updatedAt = now,
                ),
            )
            return@withContext AddWordResult.Existing(existing.id)
        }
        val id = savedDao.insert(
            SavedWordEntity(
                term = term,
                note = note,
                source = source,
                folderId = folderId,
                addedAt = now,
                updatedAt = now,
                dueAt = now,
            ),
        )
        if (id > 0) bumpDaily { it.copy(added = it.added + 1) }
        if (id > 0) AddWordResult.Added(id) else AddWordResult.Existing(0)
    }

    suspend fun addWordsBulk(
        rawText: String,
        note: String = "",
        source: String = "",
        folderId: Long? = null,
    ): BulkAddResult = withContext(Dispatchers.IO) {
        val terms = rawText.split(Regex("[\n,;،]+"))
            .map { normalizeEnglishWord(it) }
            .filter { it.isNotBlank() && it.length <= 60 }
            .distinct()
        var added = 0
        var existing = 0
        var invalid = 0
        db.withTransaction {
            terms.forEach { term ->
                val now = System.currentTimeMillis()
                val old = savedDao.byTerm(term)
                if (old != null) {
                    existing++
                } else {
                    val id = savedDao.insert(
                        SavedWordEntity(
                            term = term,
                            note = note,
                            source = source,
                            folderId = folderId,
                            addedAt = now,
                            updatedAt = now,
                            dueAt = now,
                        ),
                    )
                    if (id > 0) added++ else invalid++
                }
            }
            if (added > 0) bumpDaily { it.copy(added = it.added + added) }
        }
        BulkAddResult(added, existing, invalid)
    }

    suspend fun updateNote(id: Long, note: String) = withContext(Dispatchers.IO) {
        savedDao.byId(id)?.let { savedDao.update(it.copy(note = note, updatedAt = System.currentTimeMillis())) }
    }

    suspend fun toggleFavorite(id: Long) = withContext(Dispatchers.IO) {
        savedDao.byId(id)?.let {
            savedDao.update(it.copy(isFavorite = !it.isFavorite, updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun setStatus(id: Long, status: LearningStatus) = withContext(Dispatchers.IO) {
        val word = savedDao.byId(id) ?: return@withContext
        val now = System.currentTimeMillis()
        val due = when (status) {
            LearningStatus.MASTERED -> now + 21L * 24 * 60 * 60 * 1000
            LearningStatus.ALMOST_MASTERED -> now + 7L * 24 * 60 * 60 * 1000
            LearningStatus.NEW -> now
            else -> now
        }
        savedDao.update(
            word.copy(
                status = status.persisted,
                dueAt = due,
                intervalDays = if (status == LearningStatus.MASTERED) 21 else word.intervalDays,
                repetitions = if (status == LearningStatus.MASTERED) maxOf(3, word.repetitions) else word.repetitions,
                updatedAt = now,
            ),
        )
    }

    suspend fun moveToFolder(id: Long, folderId: Long?) = withContext(Dispatchers.IO) {
        savedDao.byId(id)?.let {
            savedDao.update(it.copy(folderId = folderId, updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun deleteWord(id: Long) = withContext(Dispatchers.IO) {
        db.withTransaction { savedDao.deleteById(id) }
    }

    suspend fun markKnown(rawTerm: String) = withContext(Dispatchers.IO) {
        val term = normalizeEnglishWord(rawTerm)
        if (term.isBlank()) return@withContext
        val now = System.currentTimeMillis()
        val existing = savedDao.byTerm(term)
        if (existing == null) {
            savedDao.insert(
                SavedWordEntity(
                    term = term,
                    status = LearningStatus.MASTERED.persisted,
                    repetitions = 3,
                    intervalDays = 21,
                    easeFactor = 2.5,
                    dueAt = now + 21L * 24 * 60 * 60 * 1000,
                    lastReviewedAt = now,
                    correctCount = 1,
                ),
            )
            bumpDaily { it.copy(added = it.added + 1) }
        } else {
            savedDao.update(
                existing.copy(
                    status = LearningStatus.MASTERED.persisted,
                    repetitions = maxOf(3, existing.repetitions),
                    intervalDays = maxOf(21, existing.intervalDays),
                    dueAt = now + 21L * 24 * 60 * 60 * 1000,
                    updatedAt = now,
                ),
            )
        }
    }

    suspend fun review(wordId: Long, quality: Int, mode: String) = withContext(Dispatchers.IO) {
        db.withTransaction {
            val word = savedDao.byId(wordId) ?: return@withTransaction
            val now = System.currentTimeMillis()
            val next = SpacedRepetition.review(
                ReviewState(
                    repetitions = word.repetitions,
                    intervalDays = word.intervalDays,
                    easeFactor = word.easeFactor,
                    lapses = word.lapses,
                    status = LearningStatus.from(word.status),
                    dueAt = word.dueAt,
                ),
                quality,
                now,
            )
            val correct = quality >= 3
            savedDao.update(
                word.copy(
                    repetitions = next.repetitions,
                    intervalDays = next.intervalDays,
                    easeFactor = next.easeFactor,
                    dueAt = next.dueAt,
                    status = next.status.persisted,
                    lapses = next.lapses,
                    correctCount = word.correctCount + if (correct) 1 else 0,
                    wrongCount = word.wrongCount + if (correct) 0 else 1,
                    lastReviewedAt = now,
                    updatedAt = now,
                ),
            )
            reviewDao.insert(
                ReviewLogEntity(
                    savedWordId = wordId,
                    reviewedAt = now,
                    quality = quality,
                    mode = mode,
                    correct = correct,
                ),
            )
            bumpDaily {
                it.copy(
                    reviewed = it.reviewed + 1,
                    correct = it.correct + if (correct) 1 else 0,
                    wrong = it.wrong + if (correct) 0 else 1,
                )
            }
        }
    }

    suspend fun dueNow(limit: Int): List<SavedWordEntity> = withContext(Dispatchers.IO) {
        savedDao.dueNow(System.currentTimeMillis(), limit)
    }

    suspend fun hardest(limit: Int = 10): List<SavedWordEntity> = withContext(Dispatchers.IO) {
        savedDao.hardestWords(limit)
    }

    suspend fun recentLogs(limit: Int = 30): List<ReviewLogEntity> = withContext(Dispatchers.IO) {
        reviewDao.recent(limit)
    }

    suspend fun wordById(id: Long): SavedWordEntity? = withContext(Dispatchers.IO) { savedDao.byId(id) }

    suspend fun createFolder(name: String): Long = withContext(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isBlank()) -1 else folderDao.insert(FolderEntity(name = clean.take(40)))
    }

    suspend fun renameFolder(id: Long, name: String) = withContext(Dispatchers.IO) {
        if (name.isNotBlank()) folderDao.rename(id, name.trim().take(40))
    }

    suspend fun deleteFolder(id: Long) = withContext(Dispatchers.IO) {
        db.withTransaction {
            folderDao.clearFolder(id)
            folderDao.delete(id)
        }
    }

    suspend fun addUserSense(wordId: Long, persian: String, definition: String, note: String) =
        withContext(Dispatchers.IO) {
            contentDao.insertSense(
                UserSenseEntity(
                    savedWordId = wordId,
                    persian = persian.trim(),
                    englishDefinition = definition.trim(),
                    note = note.trim(),
                ),
            )
        }

    suspend fun addUserExample(wordId: Long, english: String, persian: String) =
        withContext(Dispatchers.IO) {
            contentDao.insertExample(
                UserExampleEntity(
                    savedWordId = wordId,
                    english = english.trim(),
                    persian = persian.trim(),
                ),
            )
        }

    suspend fun deleteUserSense(sense: UserSenseEntity) = withContext(Dispatchers.IO) {
        contentDao.deleteSense(sense)
    }

    suspend fun deleteUserExample(example: UserExampleEntity) = withContext(Dispatchers.IO) {
        contentDao.deleteExample(example)
    }

    suspend fun addReadingText(title: String, content: String): Long = withContext(Dispatchers.IO) {
        readingDao.insert(ReadingTextEntity(title = title.ifBlank { "متن بدون عنوان" }, content = content))
    }

    suspend fun updateReadingText(id: Long, title: String, content: String) = withContext(Dispatchers.IO) {
        readingDao.update(id, title.ifBlank { "متن بدون عنوان" }, content)
    }

    suspend fun deleteReadingText(id: Long) = withContext(Dispatchers.IO) { readingDao.delete(id) }

    suspend fun readingText(id: Long): ReadingTextEntity? = withContext(Dispatchers.IO) {
        readingDao.byId(id)
    }

    // ---- backup access -----------------------------------------------------

    suspend fun allSavedOnce(): List<SavedWordEntity> = withContext(Dispatchers.IO) { savedDao.allOnce() }
    suspend fun allFoldersOnce(): List<FolderEntity> = withContext(Dispatchers.IO) { folderDao.allOnce() }
    suspend fun allSensesOnce(): List<UserSenseEntity> = withContext(Dispatchers.IO) { contentDao.allSensesOnce() }
    suspend fun allExamplesOnce(): List<UserExampleEntity> = withContext(Dispatchers.IO) { contentDao.allExamplesOnce() }
    suspend fun allLogsOnce(): List<ReviewLogEntity> = withContext(Dispatchers.IO) { reviewDao.allOnce() }
    suspend fun allReadingOnce(): List<ReadingTextEntity> = withContext(Dispatchers.IO) { readingDao.allOnce() }
    suspend fun allStatsOnce(): List<DailyStatEntity> = withContext(Dispatchers.IO) { statDao.allOnce() }

    /** Merges a backup. Existing terms are kept and their IDs are reused so
     *  user notes and review history stay attached to the right word. */
    suspend fun importData(
        words: List<SavedWordEntity>,
        folders: List<FolderEntity>,
        senses: List<UserSenseEntity>,
        examples: List<UserExampleEntity>,
        logs: List<ReviewLogEntity>,
        texts: List<ReadingTextEntity>,
        stats: List<DailyStatEntity>,
    ) = withContext(Dispatchers.IO) {
        db.withTransaction {
            val folderMap = mutableMapOf<Long, Long>()
            folders.forEach { folder ->
                val existing = folderDao.allOnce().firstOrNull { it.name == folder.name }
                val id = existing?.id ?: folderDao.insert(folder.copy(id = 0))
                folderMap[folder.id] = id
            }
            val wordMap = mutableMapOf<Long, Long>()
            words.forEach { word ->
                val existing = savedDao.byTerm(word.term)
                val id = if (existing != null) existing.id else savedDao.insert(
                    word.copy(id = 0, folderId = word.folderId?.let { folderMap[it] }),
                )
                if (id > 0) wordMap[word.id] = id
            }
            senses.forEach { sense ->
                val id = wordMap[sense.savedWordId] ?: return@forEach
                contentDao.insertSense(sense.copy(id = 0, savedWordId = id))
            }
            examples.forEach { example ->
                val id = wordMap[example.savedWordId] ?: return@forEach
                contentDao.insertExample(example.copy(id = 0, savedWordId = id))
            }
            logs.forEach { log ->
                val id = wordMap[log.savedWordId] ?: return@forEach
                reviewDao.insert(log.copy(id = 0, savedWordId = id))
            }
            texts.forEach { readingDao.insert(it.copy(id = 0)) }
            stats.forEach { statDao.upsert(it) }
        }
    }

    private suspend fun bumpDaily(transform: (DailyStatEntity) -> DailyStatEntity) {
        val date = todayKey()
        val current = statDao.byDate(date) ?: DailyStatEntity(date)
        statDao.upsert(transform(current))
    }

    private fun calculateStreak(stats: List<DailyStatEntity>): Int {
        val reviewed = stats.filter { it.reviewed > 0 }.map { it.date }.toSet()
        if (reviewed.isEmpty()) return 0
        val calendar = Calendar.getInstance()
        val format = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        var streak = 0
        // Allow the streak to start yesterday if today has no reviews yet.
        if (format.format(calendar.time) !in reviewed) {
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (format.format(calendar.time) in reviewed) {
            streak++
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }
}
