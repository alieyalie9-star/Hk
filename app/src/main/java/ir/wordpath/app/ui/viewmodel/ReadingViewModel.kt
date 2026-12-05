package ir.wordpath.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.wordpath.app.AppContainer
import ir.wordpath.app.data.db.ReadingTextEntity
import ir.wordpath.app.data.dictionary.WordDetails
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReadingEditor(
    val id: Long? = null,
    val title: String = "",
    val content: String = "",
)

data class WordLookup(
    val term: String,
    val details: WordDetails? = null,
    val loading: Boolean = false,
)

class ReadingViewModel(private val container: AppContainer) : ViewModel() {
    val texts: StateFlow<List<ReadingTextEntity>> = container.userRepository.readingTexts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _editor = MutableStateFlow<ReadingEditor?>(null)
    val editor: StateFlow<ReadingEditor?> = _editor.asStateFlow()

    private val _lookup = MutableStateFlow<WordLookup?>(null)
    val lookup: StateFlow<WordLookup?> = _lookup.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun openEditor(id: Long?) {
        if (id == null) {
            _editor.value = ReadingEditor()
            return
        }
        viewModelScope.launch {
            val text = container.userRepository.readingText(id)
            if (text != null) {
                _editor.value = ReadingEditor(text.id, text.title, text.content)
            }
        }
    }

    fun updateEditor(title: String, content: String) {
        _editor.value = (_editor.value ?: ReadingEditor()).copy(title = title, content = content)
    }

    fun closeEditor() {
        _editor.value = null
    }

    fun saveEditor(onSaved: (String) -> Unit) {
        val editor = _editor.value ?: return
        if (editor.content.isBlank()) {
            onSaved("متن خالی است.")
            return
        }
        viewModelScope.launch {
            if (editor.id == null) {
                container.userRepository.addReadingText(editor.title, editor.content)
                onSaved("متن ذخیره شد.")
            } else {
                container.userRepository.updateReadingText(editor.id, editor.title, editor.content)
                onSaved("تغییرات متن ذخیره شد.")
            }
            _editor.value = null
        }
    }

    fun deleteText(id: Long) {
        viewModelScope.launch { container.userRepository.deleteReadingText(id) }
    }

    fun lookupWord(term: String) {
        _lookup.value = WordLookup(term, null, true)
        viewModelScope.launch {
            val details = container.dictionaryRepository.lookup(term)
            _lookup.value = WordLookup(term, details, false)
        }
    }

    fun closeLookup() {
        _lookup.value = null
    }

    fun saveWord(term: String) {
        viewModelScope.launch {
            val result = container.userRepository.addWord(term, source = "متن‌خوانی")
            _message.value = if (result is ir.wordpath.app.data.repository.AddWordResult.Existing) {
                "«$term» از قبل ذخیره شده بود."
            } else {
                "«$term» به لغت‌نامه اضافه شد."
            }
        }
    }

    fun markKnown(term: String) {
        viewModelScope.launch {
            container.userRepository.markKnown(term)
            _message.value = "«$term» به عنوان یادگرفته‌شده علامت خورد."
        }
    }

    fun speak(text: String) {
        viewModelScope.launch {
            val settings = container.settingsRepository.settings.first()
            container.pronunciationEngine.speak(text, settings.accent, settings.speechRate)
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
