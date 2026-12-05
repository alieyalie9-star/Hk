package ir.wordpath.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        SavedWordEntity::class,
        FolderEntity::class,
        UserSenseEntity::class,
        UserExampleEntity::class,
        ReviewLogEntity::class,
        ReadingTextEntity::class,
        DailyStatEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun savedWordDao(): SavedWordDao
    abstract fun folderDao(): FolderDao
    abstract fun userContentDao(): UserContentDao
    abstract fun reviewDao(): ReviewDao
    abstract fun readingDao(): ReadingDao
    abstract fun dailyStatDao(): DailyStatDao
}
