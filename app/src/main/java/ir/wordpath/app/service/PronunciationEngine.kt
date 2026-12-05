package ir.wordpath.app.service

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class TtsStatus(
    val ready: Boolean = false,
    val engineLabel: String? = null,
    val offlineUs: Boolean? = null,
    val offlineUk: Boolean? = null,
    val languageAvailableUs: Boolean = false,
    val languageAvailableUk: Boolean = false,
    val error: String? = null,
)

/**
 * Thin, honest wrapper around the device TTS engine.
 *
 * Android TTS itself does not guarantee offline operation, so the status
 * exposes whether an installed, non-network English voice exists. The app also
 * ships without the INTERNET permission, which means a network-only voice
 * cannot fetch audio while WordPath is speaking.
 */
class PronunciationEngine(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var pendingText: String? = null
    private var pendingAccent: String = "US"
    private var pendingRate: Float = 1.0f

    private val _status = MutableStateFlow(TtsStatus())
    val status: StateFlow<TtsStatus> = _status.asStateFlow()

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext, this)
        }.onFailure {
            _status.value = TtsStatus(error = it.message)
        }
    }

    override fun onInit(initStatus: Int) {
        val engine = tts
        if (initStatus != TextToSpeech.SUCCESS || engine == null) {
            _status.value = TtsStatus(error = "موتور تلفظ دستگاه در دسترس نیست")
            return
        }
        val usAvailable = runCatching {
            engine.isLanguageAvailable(Locale.US) >= TextToSpeech.LANG_AVAILABLE
        }.getOrDefault(false)
        val ukAvailable = runCatching {
            engine.isLanguageAvailable(Locale.UK) >= TextToSpeech.LANG_AVAILABLE
        }.getOrDefault(false)
        val engineName = runCatching {
            engine.engines.firstOrNull { it.name == engine.defaultEngine }?.label
                ?: engine.defaultEngine
        }.getOrNull()
        _status.value = TtsStatus(
            ready = true,
            engineLabel = engineName,
            offlineUs = offlineVoice(Locale.US),
            offlineUk = offlineVoice(Locale.UK),
            languageAvailableUs = usAvailable,
            languageAvailableUk = ukAvailable,
        )
        pendingText?.let { text ->
            speak(text, pendingAccent, pendingRate)
            pendingText = null
        }
    }

    fun speak(text: String, accent: String = "US", rate: Float = 1.0f) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        val engine = tts
        if (engine == null || !_status.value.ready) {
            pendingText = cleaned
            pendingAccent = accent
            pendingRate = rate
            return
        }
        val locale = if (accent.equals("UK", ignoreCase = true)) Locale.UK else Locale.US
        runCatching {
            engine.language = locale
            bestVoice(locale)?.let { engine.voice = it }
            engine.setSpeechRate(rate.coerceIn(0.5f, 1.6f))
            engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "wp-${UUID.randomUUID()}")
        }
    }

    fun stop() {
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        runCatching { tts?.shutdown() }
        tts = null
    }

    private fun bestVoice(locale: Locale): Voice? {
        val voices = runCatching { tts?.voices }.getOrNull() ?: return null
        val sameLocale = voices.filter {
            it.locale.language == locale.language &&
                (it.locale.country.isEmpty() || it.locale.country == locale.country)
        }
        val offline = sameLocale.firstOrNull {
            !it.isNetworkConnectionRequired &&
                !it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
        }
        return offline ?: sameLocale.firstOrNull()
    }

    private fun offlineVoice(locale: Locale): Boolean? {
        val voices = runCatching { tts?.voices }.getOrNull() ?: return null
        val matching = voices.filter {
            it.locale.language == locale.language &&
                (it.locale.country.isEmpty() || it.locale.country == locale.country)
        }
        if (matching.isEmpty()) return false
        return matching.any {
            !it.isNetworkConnectionRequired &&
                !it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
        }
    }
}
