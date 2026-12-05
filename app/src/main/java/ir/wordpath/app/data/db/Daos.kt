package ir.wordpath.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedWordDao {
    @Query("SELECT * FROM saved_words ORDER BY isFavorite DESC, addedAt DESC")
    fun observeAll(): Flow<List<SavedWordEntity>>

    @Query("SELECT * FROM saved_words WHERE dueAt <= :now ORDER BY (wrongCount * 2 + lapses) DESC, dueAt ASC")
    fun observeDue(now: Long): Flow<List<SavedWordEntity>>

    @Query("SELECT * FROM saved_words WHERE dueAt <= :now ORDER BY (wrongCount * 2 + lapses) DESC, dueAt ASC LIMIT :limit")
    suspend fun dueNow(now: Long, limit: Int): List<SavedWordEntity>

    @Query("SELECT * FROM saved_words ORDER BY dueAt ASC")
    suspend fun allOnce(): List<SavedWordEntity>

    @Query("SELECT * FROM saved_words WHERE term = :term LIMIT 1")
    suspend fun byTerm(term: String): SavedWordEntity?

    @Query("SELECT * FROM saved_words WHERE term = :term LIMIT 1")
    fun observeByTerm(term: String): Flow<SavedWordEntity?>

    @Query("SELECT * FROM saved_words WHERE id = :id LIMIT 1")
    suspend fun byId(id: Long): SavedWordEntity?

    @Query("SELECT * FROM saved_words WHERE folderId = :folderId ORDER BY addedAt DESC")
    fun observeByFolder(folderId: Long): Flow<List<SavedWordEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(word: SavedWordEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(words: List<SavedWordEntity>)

    @Update
    suspend fun update(word: SavedWordEntity)

    @Query("DELETE FROM saved_words WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM saved_words")
    fun observeTotal(): Flow<Int>

    @Query("SELECT COUNT(*) FROM saved_words WHERE status = :status")
    fun observeCountByStatus(status: String): Flow<Int>

    @Query("SELECT status AS status, COUNT(*) AS count FROM saved_words GROUP BY status")
    fun observeStatusCounts(): Flow<List<StatusCount>>

    @Query("SELECT COUNT(*) FROM saved_words WHERE dueAt <= :now")
    fun observeDueCount(now: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM saved_words WHERE addedAt >= :from")
    fun observeAddedSince(from: Long): Flow<Int>

    @Query("SELECT * FROM saved_words WHERE wrongCount > 0 ORDER BY wrongCount DESC, lapses DESC LIMIT :limit")
    suspend fun hardestWords(limit: Int): List<SavedWordEntity>

    @Query("SELECT * FROM saved_words WHERE status = 'MASTERED' ORDER BY updatedAt DESC LIMIT :limit")
    suspend fun masteredWords(limit: Int): List<SavedWordEntity>
}

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY name COLLATE NOCASE")
    suspend fun allOnce(): List<FolderEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(folder: FolderEntity): Long

    @Query("UPDATE folders SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE saved_words SET folderId = NULL WHERE folderId = :folderId")
    suspend fun clearFolder(folderId: Long)
}

@Dao
interface UserContentDao {
    @Query("SELECT * FROM user_senses WHERE savedWordId = :wordId ORDER BY createdAt")
    fun observeSenses(wordId: Long): Flow<List<UserSenseEntity>>

    @Query("SELECT * FROM user_senses WHERE savedWordId = :wordId ORDER BY createdAt")
    suspend fun sensesOnce(wordId: Long): List<UserSenseEntity>

    @Query("SELECT * FROM user_examples WHERE savedWordId = :wordId ORDER BY createdAt")
    fun observeExamples(wordId: Long): Flow<List<UserExampleEntity>>

    @Query("SELECT * FROM user_examples WHERE savedWordId = :wordId ORDER BY createdAt")
    suspend fun examplesOnce(wordId: Long): List<UserExampleEntity>

    @Query("SELECT * FROM user_senses")
    suspend fun allSensesOnce(): List<UserSenseEntity>

    @Query("SELECT * FROM user_examples")
    suspend fun allExamplesOnce(): List<UserExampleEntity>

    @Insert
    suspend fun insertSense(sense: UserSenseEntity): Long

    @Insert
    suspend fun insertExample(example: UserExampleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSenses(senses: List<UserSenseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamples(examples: List<UserExampleEntity>)

    @Delete
    suspend fun deleteSense(sense: UserSenseEntity)

    @Delete
    suspend fun deleteExample(example: UserExampleEntity)
}

@Dao
interface ReviewDao {
    @Insert
    suspend fun insert(log: ReviewLogEntity)

    @Query("SELECT * FROM review_logs WHERE reviewedAt >= :from ORDER BY reviewedAt DESC")
    fun observeSince(from: Long): Flow<List<ReviewLogEntity>>

    @Query("SELECT * FROM review_logs ORDER BY reviewedAt DESC LIMIT :limit")
    suspend fun recent(limit: Int): List<ReviewLogEntity>

    @Query("SELECT * FROM review_logs")
    suspend fun allOnce(): List<ReviewLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<ReviewLogEntity>)

    @Query("SELECT COUNT(*) FROM review_logs WHERE reviewedAt >= :from")
    fun observeCountSince(from: Long): Flow<Int>
}

@Dao
interface ReadingDao {
    @Query("SELECT * FROM reading_texts ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ReadingTextEntity>>

    @Query("SELECT * FROM reading_texts WHERE id = :id LIMIT 1")
    suspend fun byId(id: Long): ReadingTextEntity?

    @Query("SELECT * FROM reading_texts ORDER BY updatedAt DESC")
    suspend fun allOnce(): List<ReadingTextEntity>

    @Insert
    suspend fun insert(text: ReadingTextEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(texts: List<ReadingTextEntity>)

    @Query("UPDATE reading_texts SET title = :title, content = :content, updatedAt = :now WHERE id = :id")
    suspend fun update(id: Long, title: String, content: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM reading_texts WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface DailyStatDao {
    @Query("SELECT * FROM daily_stats WHERE date = :date LIMIT 1")
    suspend fun byDate(date: String): DailyStatEntity?

    @Query("SELECT * FROM daily_stats WHERE date >= :from ORDER BY date")
    fun observeSince(from: String): Flow<List<DailyStatEntity>>

    @Query("SELECT * FROM daily_stats ORDER BY date")
    suspend fun allOnce(): List<DailyStatEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stat: DailyStatEntity)
}
