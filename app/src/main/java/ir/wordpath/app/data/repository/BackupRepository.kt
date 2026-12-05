package ir.wordpath.app.data.repository

import android.content.Context
import android.net.Uri
import ir.wordpath.app.data.db.DailyStatEntity
import ir.wordpath.app.data.db.FolderEntity
import ir.wordpath.app.data.db.ReadingTextEntity
import ir.wordpath.app.data.db.ReviewLogEntity
import ir.wordpath.app.data.db.SavedWordEntity
import ir.wordpath.app.data.db.UserExampleEntity
import ir.wordpath.app.data.db.UserSenseEntity
import ir.wordpath.app.data.dictionary.DictionaryRepository
import ir.wordpath.app.util.formatPersianDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ImportSummary(
    val words: Int,
    val folders: Int,
    val senses: Int,
    val examples: Int,
    val logs: Int,
    val texts: Int,
)

class BackupRepository(
    private val context: Context,
    private val userRepository: UserRepository,
    private val dictionary: DictionaryRepository,
    private val settingsRepository: SettingsRepository,
) {

    fun suggestedFileName(extension: String): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
        return "wordpath-backup-$stamp.$extension"
    }

    suspend fun exportJson(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val words = userRepository.allSavedOnce()
            val folders = userRepository.allFoldersOnce()
            val senses = userRepository.allSensesOnce()
            val examples = userRepository.allExamplesOnce()
            val logs = userRepository.allLogsOnce()
            val texts = userRepository.allReadingOnce()
            val stats = userRepository.allStatsOnce()
            val settings = settingsRepository.settings.first()

            val root = JSONObject()
            root.put("app", "WordPath")
            root.put("format", 1)
            root.put("exportedAt", System.currentTimeMillis())
            root.put("exportedAtLabel", formatPersianDate(System.currentTimeMillis()))
            root.put("settings", JSONObject().apply {
                put("themeMode", settings.themeMode)
                put("dailyGoal", settings.dailyGoal)
                put("accent", settings.accent)
                put("speechRate", settings.speechRate.toDouble())
                put("remindersEnabled", settings.remindersEnabled)
                put("reminderHour", settings.reminderHour)
                put("reminderMinute", settings.reminderMinute)
                put("showIpa", settings.showIpa)
            })
            root.put("words", JSONArray().apply {
                words.forEach { word ->
                    put(JSONObject().apply {
                        put("id", word.id)
                        put("term", word.term)
                        put("note", word.note)
                        put("source", word.source)
                        put("folderId", word.folderId ?: JSONObject.NULL)
                        put("isFavorite", word.isFavorite)
                        put("status", word.status)
                        put("addedAt", word.addedAt)
                        put("updatedAt", word.updatedAt)
                        put("repetitions", word.repetitions)
                        put("intervalDays", word.intervalDays)
                        put("easeFactor", word.easeFactor)
                        put("dueAt", word.dueAt)
                        put("lapses", word.lapses)
                        put("correctCount", word.correctCount)
                        put("wrongCount", word.wrongCount)
                        put("lastReviewedAt", word.lastReviewedAt ?: JSONObject.NULL)
                    })
                }
            })
            root.put("folders", JSONArray().apply {
                folders.forEach { folder ->
                    put(JSONObject().apply {
                        put("id", folder.id)
                        put("name", folder.name)
                        put("createdAt", folder.createdAt)
                    })
                }
            })
            root.put("userSenses", JSONArray().apply {
                senses.forEach { sense ->
                    put(JSONObject().apply {
                        put("id", sense.id)
                        put("savedWordId", sense.savedWordId)
                        put("persian", sense.persian)
                        put("englishDefinition", sense.englishDefinition)
                        put("note", sense.note)
                        put("createdAt", sense.createdAt)
                    })
                }
            })
            root.put("userExamples", JSONArray().apply {
                examples.forEach { example ->
                    put(JSONObject().apply {
                        put("id", example.id)
                        put("savedWordId", example.savedWordId)
                        put("english", example.english)
                        put("persian", example.persian)
                        put("createdAt", example.createdAt)
                    })
                }
            })
            root.put("reviewLogs", JSONArray().apply {
                logs.forEach { log ->
                    put(JSONObject().apply {
                        put("id", log.id)
                        put("savedWordId", log.savedWordId)
                        put("reviewedAt", log.reviewedAt)
                        put("quality", log.quality)
                        put("mode", log.mode)
                        put("correct", log.correct)
                    })
                }
            })
            root.put("readingTexts", JSONArray().apply {
                texts.forEach { text ->
                    put(JSONObject().apply {
                        put("id", text.id)
                        put("title", text.title)
                        put("content", text.content)
                        put("createdAt", text.createdAt)
                        put("updatedAt", text.updatedAt)
                    })
                }
            })
            root.put("dailyStats", JSONArray().apply {
                stats.forEach { stat ->
                    put(JSONObject().apply {
                        put("date", stat.date)
                        put("reviewed", stat.reviewed)
                        put("added", stat.added)
                        put("correct", stat.correct)
                        put("wrong", stat.wrong)
                    })
                }
            })

            val output = context.contentResolver.openOutputStream(uri)
                ?: error("نمی‌توان فایل پشتیبان را نوشت")
            output.bufferedWriter(Charsets.UTF_8).use { it.write(root.toString(2)) }
            words.size
        }
    }

    suspend fun exportCsv(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val words = userRepository.allSavedOnce()
            val folders = userRepository.allFoldersOnce().associateBy { it.id }
            val builder = StringBuilder()
            builder.append('\uFEFF')
            builder.append("term,persian,status,folder,favorite,note,source,added_at,repetitions,interval_days,due_at,wrong_count\n")
            words.forEach { word ->
                val meaning = dictionary.lookup(word.term)?.persianMeanings?.firstOrNull().orEmpty()
                builder.append(csv(word.term)).append(',')
                    .append(csv(meaning)).append(',')
                    .append(csv(word.status)).append(',')
                    .append(csv(word.folderId?.let { folders[it]?.name }.orEmpty())).append(',')
                    .append(word.isFavorite).append(',')
                    .append(csv(word.note)).append(',')
                    .append(csv(word.source)).append(',')
                    .append(csv(formatPersianDate(word.addedAt))).append(',')
                    .append(word.repetitions).append(',')
                    .append(word.intervalDays).append(',')
                    .append(csv(formatPersianDate(word.dueAt))).append(',')
                    .append(word.wrongCount).append('\n')
            }
            val output = context.contentResolver.openOutputStream(uri)
                ?: error("نمی‌توان فایل CSV را نوشت")
            output.bufferedWriter(Charsets.UTF_8).use { it.write(builder.toString()) }
            words.size
        }
    }

    suspend fun importJson(uri: Uri): Result<ImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: error("فایل پشتیبان خوانده نشد")
            val root = JSONObject(text)
            require(root.optString("app") == "WordPath") { "این فایل پشتیبان WordPath نیست" }
            val wordsArray = root.optJSONArray("words") ?: JSONArray()
            val words = mutableListOf<SavedWordEntity>()
            for (i in 0 until wordsArray.length()) {
                val item = wordsArray.getJSONObject(i)
                val term = item.optString("term").trim()
                if (term.isBlank()) continue
                words += SavedWordEntity(
                    id = item.optLong("id"),
                    term = term,
                    note = item.optString("note"),
                    source = item.optString("source"),
                    folderId = if (item.isNull("folderId")) null else item.optLong("folderId"),
                    isFavorite = item.optBoolean("isFavorite"),
                    status = item.optString("status", "NEW"),
                    addedAt = item.optLong("addedAt", System.currentTimeMillis()),
                    updatedAt = item.optLong("updatedAt", System.currentTimeMillis()),
                    repetitions = item.optInt("repetitions"),
                    intervalDays = item.optInt("intervalDays"),
                    easeFactor = item.optDouble("easeFactor", 2.5),
                    dueAt = item.optLong("dueAt", System.currentTimeMillis()),
                    lapses = item.optInt("lapses"),
                    correctCount = item.optInt("correctCount"),
                    wrongCount = item.optInt("wrongCount"),
                    lastReviewedAt = if (item.isNull("lastReviewedAt")) null else item.optLong("lastReviewedAt"),
                )
            }
            val foldersArray = root.optJSONArray("folders") ?: JSONArray()
            val folders = mutableListOf<FolderEntity>()
            for (i in 0 until foldersArray.length()) {
                val item = foldersArray.getJSONObject(i)
                val name = item.optString("name").trim()
                if (name.isNotBlank()) {
                    folders += FolderEntity(
                        id = item.optLong("id"),
                        name = name,
                        createdAt = item.optLong("createdAt", System.currentTimeMillis()),
                    )
                }
            }
            val sensesArray = root.optJSONArray("userSenses") ?: JSONArray()
            val senses = mutableListOf<UserSenseEntity>()
            for (i in 0 until sensesArray.length()) {
                val item = sensesArray.getJSONObject(i)
                senses += UserSenseEntity(
                    id = item.optLong("id"),
                    savedWordId = item.optLong("savedWordId"),
                    persian = item.optString("persian"),
                    englishDefinition = item.optString("englishDefinition"),
                    note = item.optString("note"),
                    createdAt = item.optLong("createdAt", System.currentTimeMillis()),
                )
            }
            val examplesArray = root.optJSONArray("userExamples") ?: JSONArray()
            val examples = mutableListOf<UserExampleEntity>()
            for (i in 0 until examplesArray.length()) {
                val item = examplesArray.getJSONObject(i)
                examples += UserExampleEntity(
                    id = item.optLong("id"),
                    savedWordId = item.optLong("savedWordId"),
                    english = item.optString("english"),
                    persian = item.optString("persian"),
                    createdAt = item.optLong("createdAt", System.currentTimeMillis()),
                )
            }
            val logsArray = root.optJSONArray("reviewLogs") ?: JSONArray()
            val logs = mutableListOf<ReviewLogEntity>()
            for (i in 0 until logsArray.length()) {
                val item = logsArray.getJSONObject(i)
                logs += ReviewLogEntity(
                    id = item.optLong("id"),
                    savedWordId = item.optLong("savedWordId"),
                    reviewedAt = item.optLong("reviewedAt", System.currentTimeMillis()),
                    quality = item.optInt("quality"),
                    mode = item.optString("mode", "review"),
                    correct = item.optBoolean("correct"),
                )
            }
            val textsArray = root.optJSONArray("readingTexts") ?: JSONArray()
            val texts = mutableListOf<ReadingTextEntity>()
            for (i in 0 until textsArray.length()) {
                val item = textsArray.getJSONObject(i)
                texts += ReadingTextEntity(
                    id = item.optLong("id"),
                    title = item.optString("title", "متن بدون عنوان"),
                    content = item.optString("content"),
                    createdAt = item.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = item.optLong("updatedAt", System.currentTimeMillis()),
                )
            }
            val statsArray = root.optJSONArray("dailyStats") ?: JSONArray()
            val stats = mutableListOf<DailyStatEntity>()
            for (i in 0 until statsArray.length()) {
                val item = statsArray.getJSONObject(i)
                stats += DailyStatEntity(
                    date = item.optString("date"),
                    reviewed = item.optInt("reviewed"),
                    added = item.optInt("added"),
                    correct = item.optInt("correct"),
                    wrong = item.optInt("wrong"),
                )
            }
            userRepository.importData(words, folders, senses, examples, logs, texts, stats)
            root.optJSONObject("settings")?.let { settings ->
                settingsRepository.update { current ->
                    current.copy(
                        themeMode = settings.optString("themeMode", current.themeMode),
                        dailyGoal = settings.optInt("dailyGoal", current.dailyGoal),
                        accent = settings.optString("accent", current.accent),
                        speechRate = settings.optDouble("speechRate", current.speechRate.toDouble()).toFloat(),
                        remindersEnabled = settings.optBoolean("remindersEnabled", current.remindersEnabled),
                        reminderHour = settings.optInt("reminderHour", current.reminderHour),
                        reminderMinute = settings.optInt("reminderMinute", current.reminderMinute),
                        showIpa = settings.optBoolean("showIpa", current.showIpa),
                    )
                }
            }
            ImportSummary(
                words = words.size,
                folders = folders.size,
                senses = senses.size,
                examples = examples.size,
                logs = logs.size,
                texts = texts.size,
            )
        }
    }

    private fun csv(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return "\"$clean\""
    }
}
