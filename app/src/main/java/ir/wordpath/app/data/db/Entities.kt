package ir.wordpath.app.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "saved_words",
    indices = [
        Index(value = ["term"], unique = true),
        Index(value = ["dueAt"]),
        Index(value = ["folderId"]),
        Index(value = ["status"]),
    ],
)
data class SavedWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val term: String,
    val note: String = "",
    val source: String = "",
    val folderId: Long? = null,
    val isFavorite: Boolean = false,
    val status: String = "NEW",
    val addedAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val repetitions: Int = 0,
    val intervalDays: Int = 0,
    val easeFactor: Double = 2.5,
    val dueAt: Long = System.currentTimeMillis(),
    val lapses: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val lastReviewedAt: Long? = null,
)

@Entity(tableName = "folders", indices = [Index(value = ["name"], unique = true)])
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "user_senses", indices = [Index(value = ["savedWordId"])])
data class UserSenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val savedWordId: Long,
    val persian: String,
    val englishDefinition: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "user_examples", indices = [Index(value = ["savedWordId"])])
data class UserExampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val savedWordId: Long,
    val english: String,
    val persian: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "review_logs", indices = [Index(value = ["savedWordId"]), Index(value = ["reviewedAt"])])
data class ReviewLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val savedWordId: Long,
    val reviewedAt: Long = System.currentTimeMillis(),
    val quality: Int,
    val mode: String,
    val correct: Boolean,
)

@Entity(tableName = "reading_texts")
data class ReadingTextEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "daily_stats")
data class DailyStatEntity(
    @PrimaryKey val date: String,
    val reviewed: Int = 0,
    val added: Int = 0,
    val correct: Int = 0,
    val wrong: Int = 0,
)

data class StatusCount(val status: String, val count: Int)
