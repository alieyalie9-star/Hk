package ir.wordpath.app

import android.content.Context
import androidx.room.Room
import ir.wordpath.app.data.db.AppDatabase
import ir.wordpath.app.data.dictionary.DictionaryRepository
import ir.wordpath.app.data.repository.AssistantRepository
import ir.wordpath.app.data.repository.BackupRepository
import ir.wordpath.app.data.repository.PracticeRepository
import ir.wordpath.app.data.repository.SettingsRepository
import ir.wordpath.app.data.repository.UserRepository
import ir.wordpath.app.service.PronunciationEngine

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val database: AppDatabase = Room.databaseBuilder(
        appContext,
        AppDatabase::class.java,
        "wordpath-user.db",
    ).build()

    val dictionaryRepository = DictionaryRepository(appContext)
    val settingsRepository = SettingsRepository(appContext)
    val userRepository = UserRepository(database, dictionaryRepository, settingsRepository)
    val practiceRepository = PracticeRepository(dictionaryRepository, userRepository)
    val assistantRepository = AssistantRepository(
        dictionaryRepository,
        userRepository,
        practiceRepository,
    )
    val backupRepository = BackupRepository(
        appContext,
        userRepository,
        dictionaryRepository,
        settingsRepository,
    )
    val pronunciationEngine = PronunciationEngine(appContext)
}
