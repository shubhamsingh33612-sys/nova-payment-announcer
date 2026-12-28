package com.nova.paymentannouncer.tts

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class TtsUiState(
    val isReady: Boolean = false,
    val isInitializing: Boolean = true,
    val isSpeaking: Boolean = false,
    val hindiAvailable: Boolean = false,
    val selectedVoiceName: String = "Checking voices…",
    val isFemaleVoiceSelected: Boolean = false,
    val availableHindiVoices: List<HindiVoiceOption> = emptyList(),
    val enginePackage: String? = null,
    val lastError: String? = null
)

data class HindiVoiceOption(
    val id: String,
    val displayLabel: String,
    val isLikelyFemale: Boolean,
    val requiresNetwork: Boolean
)

/**
 * Manages Android Text-to-Speech initialization, Hindi (hi-IN) female voice selection,
 * audio focus ducking, speech rate, announcement volume, and safe queuing when the
 * screen is locked or app UI is closed.
 */
class HindiTtsManager(private val context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var tts: TextToSpeech? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var pendingUtterances: MutableList<PendingSpeech> = mutableListOf()
    private val utteranceCallbacks: MutableMap<String, () -> Unit> = mutableMapOf()
    private var activeUtteranceCount = 0

    private val _state = MutableStateFlow(TtsUiState())
    val state: StateFlow<TtsUiState> = _state.asStateFlow()

    private var preferredVoiceId: String? = null
    private var preferFemaleVoice: Boolean = true
    private var speechRate: Float = DEFAULT_SPEECH_RATE
    private var volume: Float = DEFAULT_VOLUME

    private val paymentAudioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private data class PendingSpeech(
        val text: String,
        val rate: Float,
        val vol: Float,
        val onDone: (() -> Unit)?
    )

    init {
        initializeEngine()
    }

    fun initializeEngine() {
        mainHandler.post {
            _state.value = _state.value.copy(isInitializing = true, lastError = null)
            releaseTtsOnly()
            tts = TextToSpeech(appContext, this)
        }
    }

    override fun onInit(status: Int) {
        val engine = tts
        if (status != TextToSpeech.SUCCESS || engine == null) {
            _state.value = _state.value.copy(
                isReady = false,
                isInitializing = false,
                hindiAvailable = false,
                selectedVoiceName = "TTS unavailable",
                lastError = "Android Text-to-Speech engine failed to initialize. Check system TTS settings."
            )
            val failed = pendingUtterances.toList()
            pendingUtterances.clear()
            failed.forEach { it.onDone?.invoke() }
            return
        }

        engine.setAudioAttributes(paymentAudioAttributes)
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                mainHandler.post {
                    activeUtteranceCount++
                    _state.value = _state.value.copy(isSpeaking = true, lastError = null)
                }
            }

            override fun onDone(utteranceId: String?) {
                finishUtterance(utteranceId)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post {
                    _state.value = _state.value.copy(
                        lastError = "Could not play voice announcement."
                    )
                }
                finishUtterance(utteranceId)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                mainHandler.post {
                    _state.value = _state.value.copy(
                        lastError = "Speech error (code $errorCode). Ensure Hindi voice data is installed."
                    )
                }
                finishUtterance(utteranceId)
            }
        })

        val hindiLocale = Locale("hi", "IN")
        val langResult = engine.setLanguage(hindiLocale)
        val hindiSupported = langResult != TextToSpeech.LANG_MISSING_DATA &&
            langResult != TextToSpeech.LANG_NOT_SUPPORTED

        val voices = collectHindiVoices(engine)
        val chosen = resolveVoice(voices, engine)

        if (chosen != null) {
            engine.voice = chosen
        } else if (hindiSupported) {
            engine.language = hindiLocale
        }

        engine.setSpeechRate(speechRate.coerceIn(MIN_SPEECH_RATE, MAX_SPEECH_RATE))

        val options = voices.map { v ->
            HindiVoiceOption(
                id = v.name,
                displayLabel = formatVoiceLabel(v),
                isLikelyFemale = isLikelyFemaleVoice(v),
                requiresNetwork = v.isNetworkConnectionRequired
            )
        }

        val effectiveVoice = chosen ?: engine.voice
        _state.value = TtsUiState(
            isReady = true,
            isInitializing = false,
            isSpeaking = false,
            hindiAvailable = hindiSupported || voices.isNotEmpty(),
            selectedVoiceName = effectiveVoice?.let { formatVoiceLabel(it) }
                ?: if (hindiSupported) "Hindi (System default)" else "Hindi voice missing",
            isFemaleVoiceSelected = effectiveVoice?.let { isLikelyFemaleVoice(it) } ?: false,
            availableHindiVoices = options,
            enginePackage = engine.defaultEngine,
            lastError = if (!hindiSupported && voices.isEmpty()) {
                "Hindi (hi-IN) voice pack is not installed on this device."
            } else {
                null
            }
        )

        flushPendingUtterances()
    }

    fun updatePreferences(
        volume: Float,
        speechRate: Float,
        preferFemale: Boolean,
        preferredVoiceId: String?
    ) {
        this.volume = volume.coerceIn(MIN_VOLUME, MAX_VOLUME)
        this.speechRate = speechRate.coerceIn(MIN_SPEECH_RATE, MAX_SPEECH_RATE)
        this.preferFemaleVoice = preferFemale
        this.preferredVoiceId = preferredVoiceId

        mainHandler.post {
            val engine = tts ?: return@post
            if (!_state.value.isReady) return@post

            engine.setSpeechRate(this.speechRate)
            val voices = collectHindiVoices(engine)
            val chosen = resolveVoice(voices, engine)
            if (chosen != null) {
                engine.voice = chosen
                _state.value = _state.value.copy(
                    selectedVoiceName = formatVoiceLabel(chosen),
                    isFemaleVoiceSelected = isLikelyFemaleVoice(chosen)
                )
            }
        }
    }

    fun speakTestSound(onComplete: (() -> Unit)? = null) {
        speak(
            text = HindiAmountFormatter.buildTestAnnouncement(),
            flushQueue = true,
            onDone = onComplete
        )
    }

    fun speak(
        text: String,
        flushQueue: Boolean = false,
        onDone: (() -> Unit)? = null
    ) {
        if (text.isBlank()) return
        val currentRate = speechRate
        val currentVol = volume

        mainHandler.post {
            val engine = tts
            if (engine == null || !_state.value.isReady) {
                pendingUtterances.add(PendingSpeech(text, currentRate, currentVol, onDone))
                if (engine == null) initializeEngine()
                return@post
            }

            requestAudioFocus()
            engine.setSpeechRate(currentRate)

            val utteranceId = "nova_${UUID.randomUUID()}"
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, currentVol)
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            }

            if (flushQueue) {
                val flushed = utteranceCallbacks.values.toList()
                utteranceCallbacks.clear()
                flushed.forEach { it() }
            }
            if (onDone != null) {
                utteranceCallbacks[utteranceId] = onDone
            }

            val queueMode = if (flushQueue) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val result = engine.speak(text, queueMode, params, utteranceId)
            if (result == TextToSpeech.ERROR) {
                utteranceCallbacks.remove(utteranceId)
                abandonAudioFocus()
                _state.value = _state.value.copy(
                    lastError = "Unable to queue announcement on TTS engine."
                )
                onDone?.invoke()
            }
        }
    }

    fun stop() {
        mainHandler.post {
            tts?.stop()
            val pending = utteranceCallbacks.values.toList()
            utteranceCallbacks.clear()
            pending.forEach { it() }
            activeUtteranceCount = 0
            abandonAudioFocus()
            _state.value = _state.value.copy(isSpeaking = false)
        }
    }

    fun shutdown() {
        mainHandler.post {
            pendingUtterances.clear()
            val pending = utteranceCallbacks.values.toList()
            utteranceCallbacks.clear()
            pending.forEach { it() }
            abandonAudioFocus()
            releaseTtsOnly()
            _state.value = _state.value.copy(isReady = false, isSpeaking = false)
        }
    }

    private fun releaseTtsOnly() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
            // Safe cleanup across OEM TTS implementations
        }
        tts = null
    }

    private fun flushPendingUtterances() {
        val queued = pendingUtterances.toList()
        pendingUtterances.clear()
        queued.forEach { item ->
            speak(item.text, flushQueue = false, onDone = item.onDone)
        }
    }

    private fun finishUtterance(utteranceId: String?) {
        mainHandler.post {
            utteranceId?.let { utteranceCallbacks.remove(it)?.invoke() }
            activeUtteranceCount = (activeUtteranceCount - 1).coerceAtLeast(0)
            if (activeUtteranceCount == 0) {
                abandonAudioFocus()
                _state.value = _state.value.copy(isSpeaking = false)
            }
        }
    }

    private fun requestAudioFocus() {
        if (audioFocusRequest == null) {
            audioFocusRequest = AudioFocusRequest.Builder(
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            )
                .setAudioAttributes(paymentAudioAttributes)
                .setAcceptsDelayedFocusGain(false)
                .setWillPauseWhenDucked(false)
                .setOnAudioFocusChangeListener { /* Ducking handled by OS */ }
                .build()
        }
        audioFocusRequest?.let { audioManager.requestAudioFocus(it) }
    }

    private fun abandonAudioFocus() {
        audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
    }

    private fun collectHindiVoices(engine: TextToSpeech): List<Voice> {
        val allVoices = try {
            engine.voices ?: emptySet()
        } catch (_: Exception) {
            emptySet()
        }
        return allVoices
            .filter { voice ->
                voice.locale.language.equals("hi", ignoreCase = true) ||
                    voice.name.lowercase(Locale.ROOT).startsWith("hi-")
            }
            .sortedWith(
                compareByDescending<Voice> { isLikelyFemaleVoice(it) }
                    .thenBy { it.isNetworkConnectionRequired }
                    .thenBy { it.name }
            )
    }

    private fun resolveVoice(hindiVoices: List<Voice>, engine: TextToSpeech): Voice? {
        if (hindiVoices.isEmpty()) return null

        // 1. Honor explicit user-picked voice if still installed
        preferredVoiceId?.let { id ->
            hindiVoices.firstOrNull { it.name == id }?.let { return it }
        }

        // 2. Prefer offline Hindi female voice when female preference is enabled
        if (preferFemaleVoice) {
            hindiVoices.firstOrNull { isLikelyFemaleVoice(it) && !it.isNetworkConnectionRequired }
                ?.let { return it }
            hindiVoices.firstOrNull { isLikelyFemaleVoice(it) }
                ?.let { return it }
        }

        // 3. Fall back to offline Hindi voice, then any Hindi voice, then engine default
        return hindiVoices.firstOrNull { !it.isNetworkConnectionRequired }
            ?: hindiVoices.firstOrNull()
            ?: engine.voice
    }

    companion object {
        const val MIN_VOLUME = 0.2f
        const val MAX_VOLUME = 1.0f
        const val DEFAULT_VOLUME = 0.9f

        const val MIN_SPEECH_RATE = 0.6f
        const val MAX_SPEECH_RATE = 1.5f
        const val DEFAULT_SPEECH_RATE = 0.95f

        /**
         * Heuristic check for female Hindi voices across Google Speech Services, Samsung TTS,
         * and standard Android voice naming conventions. Always falls back gracefully if
         * gender metadata is not exposed by the installed engine.
         */
        fun isLikelyFemaleVoice(voice: Voice): Boolean {
            val lower = voice.name.lowercase(Locale.ROOT)
            val featureFemale = voice.features?.any {
                it.contains("female", ignoreCase = true)
            } == true
            if (featureFemale) return true
            if (lower.contains("female")) return true
            if (lower.contains("male") && !lower.contains("female")) return false

            // Known Google Speech Services Hindi voice IDs (subject to engine updates):
            // hia, hie, hid commonly map to female Hindi voices; hib, hic commonly male.
            val googleFemaleTokens = listOf("-hia-", "-hid-", "-hie-", "#hindi_f", "hi_in_f")
            return googleFemaleTokens.any { lower.contains(it) }
        }

        fun formatVoiceLabel(voice: Voice): String {
            val region = if (voice.locale.country.equals("IN", ignoreCase = true)) {
                "Hindi (India)"
            } else {
                "Hindi"
            }
            val gender = if (isLikelyFemaleVoice(voice)) "Female" else "Standard"
            val mode = if (voice.isNetworkConnectionRequired) "Online" else "Offline"
            val shortCode = voice.name.substringAfterLast("-").take(8)
            return "$region · $gender · $mode ($shortCode)"
        }
    }
}
