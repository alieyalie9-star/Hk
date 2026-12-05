package ir.wordpath.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import ir.wordpath.app.AppContainer
import ir.wordpath.app.data.db.FolderEntity
import ir.wordpath.app.data.db.ReviewLogEntity
import ir.wordpath.app.data.db.SavedWordEntity
import ir.wordpath.app.data.db.UserExampleEntity
import ir.wordpath.app.data.db.UserSenseEntity
import ir.wordpath.app.data.dictionary.WordDetails
import ir.wordpath.app.data.repository.AddWordResult
import ir.wordpath.app.data.repository.AppSettings
import ir.wordpath.app.data.repository.BulkAddResult
import ir.wordpath.app.data.repository.HomeSnapshot
import ir.wordpath.app.data.repository.ProgressSnapshot
import ir.wordpath.app.domain.ExerciseQuestion
import ir.wordpath.app.domain.ExerciseType
import ir.wordpath.app.domain.LearningStatus
import ir.wordpath.app.service.TtsStatus
import ir.wordpath.app.util.normalizeEnglishWord
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(private val container: AppContainer) : ViewModel() {
    private val wordOfDay = MutableStateFlow<WordDetails?>(null)
    private val loadingWord = MutableStateFlow(true)

    data class UiState(
        val snapshot: HomeSnapshot = HomeSnapshot(),
        val word: WordDetails? = null,
        val loadingWord: Boolean = true,
        val settings: AppSettings = AppSettings(),
    )

    val state: StateFlow<UiState> = combine(
        container.userRepository.homeSnapshot,
        wordOfDay,
        loadingWord,
        container.settingsRepository.settings,
    ) { snapshot, word, loading, settings ->
        UiState(snapshot, word, loading, settings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    init {
        refreshWordOfDay()
    }

    fun refreshWordOfDay() {
        viewModelScope.launch {
            loadingWord.value = true
            wordOfDay.value = container.dictionaryRepository.wordOfTheDay()
            loadingWord.value = false
        }
    }

    fun speak(text: String) {
        viewModelScope.launch {
            val settings = container.settingsRepository.settings.first()
            container.pronunciationEngine.speak(text, settings.accent, settings.speechRate)
        }
    }
}

enum class WordFilter { ALL, FAVORITES, DUE, MASTERED }

class WordsViewModel(private val container: AppContainer) : ViewModel() {
    val allWords = container.userRepository.savedWords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val folders = container.userRepository.folders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val query = MutableStateFlow("")
    val filter = MutableStateFlow(WordFilter.ALL)
    val folderId = MutableStateFlow<Long?>(null)

    private val previews = MutableStateFlow<Map<String, String>>(emptyMap())
    val meanings: StateFlow<Map<String, String>> = previews.asStateFlow()
    private val _preview = MutableStateFlow<WordDetails?>(null)
    val preview: StateFlow<WordDetails?> = _preview.asStateFlow()

    fun previewWord(term: String) {
        if (term.isBlank()) {
            _preview.value = null
            return
        }
        viewModelScope.launch {
            _preview.value = container.dictionaryRepository.lookup(term)
        }
    }

    val filtered: StateFlow<List<SavedWordEntity>> = combine(
        allWords, query, filter, folderId,
    ) { words, text, activeFilter, folder ->
        words.filter { word ->
            val matchesQuery = text.isBlank() ||
                word.term.contains(text.trim(), ignoreCase = true) ||
                word.note.contains(text.trim(), ignoreCase = true)
            val matchesFolder = folder == null || word.folderId == folder
            val now = System.currentTimeMillis()
            val matchesFilter = when (activeFilter) {
                WordFilter.ALL -> true
                WordFilter.FAVORITES -> word.isFavorite
                WordFilter.DUE -> word.dueAt <= now
                WordFilter.MASTERED -> word.status == LearningStatus.MASTERED.persisted
            }
            matchesQuery && matchesFolder && matchesFilter
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun loadPreview(term: String) {
        if (previews.value.containsKey(term)) return
        viewModelScope.launch {
            val details = container.dictionaryRepository.lookup(term)
            val meaning = details?.persianMeanings?.firstOrNull()
                ?: "معنی در فرهنگ آفلاین موجود نیست"
            previews.update { it + (term to meaning) }
        }
    }

    fun addWord(raw: String, note: String, source: String, folderId: Long?, onResult: (String) -> Unit) {
        viewModelScope.launch {
            when (val result = container.userRepository.addWord(raw, note, source, folderId)) {
                is AddWordResult.Added -> onResult("«$raw» به لغت‌نامه اضافه شد.")
                is AddWordResult.Existing -> onResult("«$raw» از قبل در لغت‌نامه بود.")
                AddWordResult.Invalid -> onResult("کلمه معتبر نیست. یک کلمه انگلیسی وارد کن.")
            }
        }
    }

    fun addBulk(raw: String, note: String, source: String, folderId: Long?, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val result: BulkAddResult = container.userRepository.addWordsBulk(raw, note, source, folderId)
            onResult("${result.added} کلمه اضافه شد، ${result.existing} تکراری بود.")
        }
    }

    fun addFolder(name: String) {
        viewModelScope.launch { container.userRepository.createFolder(name) }
    }

    fun deleteFolder(id: Long) {
        viewModelScope.launch { container.userRepository.deleteFolder(id) }
    }

    fun toggleFavorite(word: SavedWordEntity) {
        viewModelScope.launch { container.userRepository.toggleFavorite(word.id) }
    }

    fun deleteWord(word: SavedWordEntity, onDone: (String) -> Unit) {
        viewModelScope.launch {
            container.userRepository.deleteWord(word.id)
            onDone("«${word.term}» حذف شد.")
        }
    }

    fun setStatus(word: SavedWordEntity, status: LearningStatus) {
        viewModelScope.launch { container.userRepository.setStatus(word.id, status) }
    }

    fun moveToFolder(word: SavedWordEntity, folderId: Long?) {
        viewModelScope.launch { container.userRepository.moveToFolder(word.id, folderId) }
    }
}

class WordDetailViewModel(private val container: AppContainer) : ViewModel() {
    data class UiState(
        val term: String = "",
        val details: WordDetails? = null,
        val saved: SavedWordEntity? = null,
        val userSenses: List<UserSenseEntity> = emptyList(),
        val userExamples: List<UserExampleEntity> = emptyList(),
        val loading: Boolean = true,
    )

    private val term = MutableStateFlow("")
    private val details = MutableStateFlow<WordDetails?>(null)
    private val saved = MutableStateFlow<SavedWordEntity?>(null)
    private val senses = MutableStateFlow<List<UserSenseEntity>>(emptyList())
    private val examples = MutableStateFlow<List<UserExampleEntity>>(emptyList())
    private val loading = MutableStateFlow(true)
    private var savedJob: Job? = null
    private var contentJob: Job? = null

    val state: StateFlow<UiState> = combine(
        term, details, saved, senses, examples,
    ) { currentTerm, detail, savedWord, userSenses, userExamples ->
        UiState(currentTerm, detail, savedWord, userSenses, userExamples, false)
    }.combine(loading) { base, isLoading -> base.copy(loading = isLoading) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    fun load(termValue: String) {
        val normalized = normalizeEnglishWord(termValue)
        if (term.value == normalized && details.value != null) return
        term.value = normalized
        loading.value = true
        viewModelScope.launch {
            details.value = container.dictionaryRepository.lookup(normalized)
            loading.value = false
        }
        savedJob?.cancel()
        savedJob = viewModelScope.launch {
            container.userRepository.observeSavedWord(normalized).collect { word ->
                saved.value = word
                observeContent(word?.id)
            }
        }
    }

    private fun observeContent(wordId: Long?) {
        contentJob?.cancel()
        if (wordId == null) {
            senses.value = emptyList()
            examples.value = emptyList()
            return
        }
        contentJob = viewModelScope.launch {
            combine(
                container.userRepository.observeSenses(wordId),
                container.userRepository.observeExamples(wordId),
            ) { senseList, exampleList -> senseList to exampleList }
                .collect { (senseList, exampleList) ->
                    senses.value = senseList
                    examples.value = exampleList
                }
        }
    }

    fun saveCurrent(note: String = "", source: String = "", onResult: (String) -> Unit = {}) {
        viewModelScope.launch {
            val result = container.userRepository.addWord(term.value, note, source)
            if (result is AddWordResult.Invalid) onResult("ذخیره نشد؛ کلمه معتبر نیست.")
        }
    }

    fun updateNote(note: String) {
        val word = saved.value ?: return
        viewModelScope.launch { container.userRepository.updateNote(word.id, note) }
    }

    fun toggleFavorite() {
        val word = saved.value ?: return
        viewModelScope.launch { container.userRepository.toggleFavorite(word.id) }
    }

    fun setStatus(status: LearningStatus) {
        val word = saved.value ?: return
        viewModelScope.launch { container.userRepository.setStatus(word.id, status) }
    }

    fun delete(onDone: () -> Unit) {
        val word = saved.value ?: return
        viewModelScope.launch {
            container.userRepository.deleteWord(word.id)
            onDone()
        }
    }

    fun addUserSense(persian: String, definition: String, note: String) {
        val word = saved.value ?: return
        if (persian.isBlank()) return
        viewModelScope.launch { container.userRepository.addUserSense(word.id, persian, definition, note) }
    }

    fun addUserExample(english: String, persian: String) {
        val word = saved.value ?: return
        if (english.isBlank()) return
        viewModelScope.launch { container.userRepository.addUserExample(word.id, english, persian) }
    }

    fun deleteUserSense(sense: UserSenseEntity) {
        viewModelScope.launch { container.userRepository.deleteUserSense(sense) }
    }

    fun deleteUserExample(example: UserExampleEntity) {
        viewModelScope.launch { container.userRepository.deleteUserExample(example) }
    }

    fun speak(text: String, accent: String) {
        viewModelScope.launch {
            val settings = container.settingsRepository.settings.first()
            container.pronunciationEngine.speak(text, accent, settings.speechRate)
        }
    }
}

data class PracticeAttempt(val question: ExerciseQuestion, val correct: Boolean)

data class PracticeUiState(
    val questions: List<ExerciseQuestion> = emptyList(),
    val index: Int = 0,
    val selectedIndex: Int? = null,
    val typedAnswer: String = "",
    val checked: Boolean = false,
    val lastCorrect: Boolean? = null,
    val attempts: List<PracticeAttempt> = emptyList(),
    val loading: Boolean = false,
    val active: Boolean = false,
    val showSummary: Boolean = false,
    val message: String? = null,
)

class PracticeViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(PracticeUiState())
    val state: StateFlow<PracticeUiState> = _state.asStateFlow()
    val dueCount = container.userRepository.homeSnapshot.map { it.dueToday }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val selectedTypes = MutableStateFlow(ExerciseType.all.toSet())

    fun toggleType(type: ExerciseType) {
        val current = selectedTypes.value
        selectedTypes.value = if (current.contains(type)) current - type else current + type
        if (selectedTypes.value.isEmpty()) selectedTypes.value = setOf(type)
    }

    fun start(count: Int, reviewOnly: Boolean = false) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, message = null) }
            val types = if (reviewOnly) ExerciseType.all else selectedTypes.value.toList()
            val words = if (reviewOnly) {
                container.userRepository.dueNow(count)
            } else {
                container.userRepository.allSavedOnce()
            }
            if (words.isEmpty()) {
                _state.update {
                    it.copy(
                        loading = false,
                        active = false,
                        message = "هنوز کلمه‌ای ذخیره نکرده‌ای. اول چند کلمه اضافه کن.",
                    )
                }
                return@launch
            }
            val questions = container.practiceRepository.buildSession(count, types, words)
            if (questions.isEmpty()) {
                _state.update {
                    it.copy(
                        loading = false,
                        active = false,
                        message = "برای این کلمه‌ها داده‌ی کافی در فرهنگ آفلاین نیست.",
                    )
                }
                return@launch
            }
            _state.value = PracticeUiState(
                questions = questions,
                active = true,
                loading = false,
            )
        }
    }

    fun selectOption(index: Int) {
        if (_state.value.checked) return
        _state.update { it.copy(selectedIndex = index) }
    }

    fun updateTypedAnswer(value: String) {
        if (_state.value.checked) return
        _state.update { it.copy(typedAnswer = value) }
    }

    fun checkAnswer() {
        val current = _state.value
        val question = current.questions.getOrNull(current.index) ?: return
        if (current.checked) return
        val correct = if (question.typedAnswer != null) {
            normalizeEnglishWord(current.typedAnswer) == normalizeEnglishWord(question.correctAnswer)
        } else {
            current.selectedIndex == question.correctIndex
        }
        _state.update {
            it.copy(
                checked = true,
                lastCorrect = correct,
                attempts = it.attempts + PracticeAttempt(question, correct),
            )
        }
        viewModelScope.launch {
            container.practiceRepository.recordAnswer(question, correct)
        }
    }

    fun next() {
        val current = _state.value
        if (!current.checked) return
        if (current.index + 1 >= current.questions.size) {
            _state.update { it.copy(showSummary = true) }
        } else {
            _state.update {
                it.copy(
                    index = it.index + 1,
                    selectedIndex = null,
                    typedAnswer = "",
                    checked = false,
                    lastCorrect = null,
                )
            }
        }
    }

    fun finish() {
        _state.value = PracticeUiState(message = _state.value.message)
    }

    fun speak(text: String) {
        viewModelScope.launch {
            val settings = container.settingsRepository.settings.first()
            container.pronunciationEngine.speak(text, settings.accent, settings.speechRate)
        }
    }
}

class ProgressViewModel(private val container: AppContainer) : ViewModel() {
    private val hardest = MutableStateFlow<List<SavedWordEntity>>(emptyList())
    private val logs = MutableStateFlow<List<ReviewLogEntity>>(emptyList())
    private val meanings = MutableStateFlow<Map<String, String>>(emptyMap())

    val state = combine(
        container.userRepository.progressSnapshot,
        hardest,
        logs,
        meanings,
    ) { progress, hardWords, reviewLogs, meaningMap ->
        ProgressUiState(progress, hardWords, reviewLogs, meaningMap)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressUiState())

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val hard = container.userRepository.hardest(8)
            hardest.value = hard
            logs.value = container.userRepository.recentLogs(50)
            val map = mutableMapOf<String, String>()
            hard.forEach { word ->
                val details = container.dictionaryRepository.lookup(word.term)
                map[word.term] = details?.persianMeanings?.firstOrNull()
                    ?: "معنی در فرهنگ آفلاین موجود نیست"
            }
            meanings.value = map
        }
    }
}

data class ProgressUiState(
    val progress: ProgressSnapshot = ProgressSnapshot(),
    val hardest: List<SavedWordEntity> = emptyList(),
    val logs: List<ReviewLogEntity> = emptyList(),
    val meanings: Map<String, String> = emptyMap(),
)

data class AssistantUiState(
    val comparing: String = "",
    val examplesText: String = "",
    val mistakesText: String = "",
    val conversationText: String = "",
    val loading: Boolean = false,
    val quiz: List<ExerciseQuestion> = emptyList(),
    val quizIndex: Int = 0,
    val quizSelected: Int? = null,
    val quizChecked: Boolean = false,
    val quizCorrect: Boolean? = null,
    val quizScore: Int = 0,
    val quizDone: Boolean = false,
)

class AssistantViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(AssistantUiState())
    val state: StateFlow<AssistantUiState> = _state.asStateFlow()

    fun compare(first: String, second: String) {
        if (first.isBlank() || second.isBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val text = container.assistantRepository.compareWords(first, second)
            _state.update { it.copy(comparing = text, loading = false) }
        }
    }

    fun examples(word: String) {
        if (word.isBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val text = container.assistantRepository.examplesFor(word)
            _state.update { it.copy(examplesText = text, loading = false) }
        }
    }

    fun mistakes() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val text = container.assistantRepository.mistakeReport()
            _state.update { it.copy(mistakesText = text, loading = false) }
        }
    }

    fun conversation() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val words = container.userRepository.allSavedOnce()
            val text = container.assistantRepository.conversation(words)
            _state.update { it.copy(conversationText = text, loading = false) }
        }
    }

    fun startQuiz() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, quizDone = false) }
            val words = container.userRepository.allSavedOnce()
            val questions = container.assistantRepository.miniQuiz(5, words)
                .filter { it.typedAnswer == null }
            _state.update {
                it.copy(
                    loading = false,
                    quiz = questions,
                    quizIndex = 0,
                    quizSelected = null,
                    quizChecked = false,
                    quizCorrect = null,
                    quizScore = 0,
                    quizDone = questions.isEmpty(),
                )
            }
        }
    }

    fun selectQuiz(index: Int) {
        if (_state.value.quizChecked) return
        _state.update { it.copy(quizSelected = index) }
    }

    fun checkQuiz() {
        val current = _state.value
        val question = current.quiz.getOrNull(current.quizIndex) ?: return
        if (current.quizChecked) return
        val correct = if (question.typedAnswer != null) {
            false
        } else {
            current.quizSelected == question.correctIndex
        }
        _state.update {
            it.copy(
                quizChecked = true,
                quizCorrect = correct,
                quizScore = it.quizScore + if (correct) 1 else 0,
            )
        }
        viewModelScope.launch { container.practiceRepository.recordAnswer(question, correct) }
    }

    fun nextQuiz() {
        val current = _state.value
        if (!current.quizChecked) return
        if (current.quizIndex + 1 >= current.quiz.size) {
            _state.update { it.copy(quizDone = true) }
        } else {
            _state.update {
                it.copy(
                    quizIndex = it.quizIndex + 1,
                    quizSelected = null,
                    quizChecked = false,
                    quizCorrect = null,
                )
            }
        }
    }

    fun speak(text: String) {
        viewModelScope.launch {
            val settings = container.settingsRepository.settings.first()
            container.pronunciationEngine.speak(text, settings.accent, settings.speechRate)
        }
    }
}

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    val settings = container.settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())
    val ttsStatus: StateFlow<TtsStatus> = container.pronunciationEngine.status
    private val _dictionaryCount = MutableStateFlow<Int?>(null)
    val dictionaryCount: StateFlow<Int?> = _dictionaryCount.asStateFlow()

    init {
        viewModelScope.launch {
            _dictionaryCount.value = container.dictionaryRepository.countEntries()
        }
    }

    fun setTheme(mode: String) = update { it.copy(themeMode = mode) }
    fun setDailyGoal(goal: Int) = update { it.copy(dailyGoal = goal) }
    fun setAccent(accent: String) = update { it.copy(accent = accent) }
    fun setSpeechRate(rate: Float) = update { it.copy(speechRate = rate) }
    fun setShowIpa(show: Boolean) = update { it.copy(showIpa = show) }
    fun setFontScale(scale: Float) = update { it.copy(fontScale = scale) }

    fun setReminders(enabled: Boolean, hour: Int, minute: Int) {
        update { it.copy(remindersEnabled = enabled, reminderHour = hour, reminderMinute = minute) }
        if (enabled) {
            ir.wordpath.app.service.ReminderWorker.schedule(container.appContext, hour, minute)
        } else {
            ir.wordpath.app.service.ReminderWorker.cancel(container.appContext)
        }
    }

    fun testSpeech() {
        viewModelScope.launch {
            val current = settings.first()
            container.pronunciationEngine.speak(
                "Welcome to WordPath. This is an offline pronunciation test.",
                current.accent,
                current.speechRate,
            )
        }
    }

    private fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { container.settingsRepository.update(transform) }
    }
}

data class BackupUiState(
    val message: String? = null,
    val busy: Boolean = false,
)

class BackupViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(BackupUiState())
    val state: StateFlow<BackupUiState> = _state.asStateFlow()

    fun exportJson(uri: android.net.Uri) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null) }
            val result = container.backupRepository.exportJson(uri)
            _state.update {
                it.copy(
                    busy = false,
                    message = result.fold(
                        onSuccess = { count -> "پشتیبان JSON با $count کلمه ذخیره شد." },
                        onFailure = { error -> "خطا در پشتیبان‌گیری: ${error.message}" },
                    ),
                )
            }
        }
    }

    fun exportCsv(uri: android.net.Uri) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null) }
            val result = container.backupRepository.exportCsv(uri)
            _state.update {
                it.copy(
                    busy = false,
                    message = result.fold(
                        onSuccess = { count -> "فایل CSV با $count کلمه ذخیره شد." },
                        onFailure = { error -> "خطا در خروجی CSV: ${error.message}" },
                    ),
                )
            }
        }
    }

    fun importJson(uri: android.net.Uri) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null) }
            val result = container.backupRepository.importJson(uri)
            _state.update {
                it.copy(
                    busy = false,
                    message = result.fold(
                        onSuccess = { summary ->
                            "بازیابی انجام شد: ${summary.words} کلمه، ${summary.folders} پوشه، " +
                                "${summary.texts} متن، ${summary.logs} رکورد مرور."
                        },
                        onFailure = { error -> "خطا در بازیابی: ${error.message}" },
                    ),
                )
            }
        }
    }
}

class WordPathViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(HomeViewModel::class.java) -> HomeViewModel(container)
        modelClass.isAssignableFrom(WordsViewModel::class.java) -> WordsViewModel(container)
        modelClass.isAssignableFrom(WordDetailViewModel::class.java) -> WordDetailViewModel(container)
        modelClass.isAssignableFrom(PracticeViewModel::class.java) -> PracticeViewModel(container)
        modelClass.isAssignableFrom(ProgressViewModel::class.java) -> ProgressViewModel(container)
        modelClass.isAssignableFrom(AssistantViewModel::class.java) -> AssistantViewModel(container)
        modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(container)
        modelClass.isAssignableFrom(BackupViewModel::class.java) -> BackupViewModel(container)
        modelClass.isAssignableFrom(ReadingViewModel::class.java) -> ReadingViewModel(container)
        else -> error("Unknown ViewModel ${modelClass.name}")
    } as T
}
