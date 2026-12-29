package com.novapayment.announcer.tts

import android.content.Context
import android.media.AudioAttributes
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import com.novapayment.announcer.data.NovaPreferences
import com.novapayment.announcer.data.VoiceDescriptor
import com.novapayment.announcer.data.VoiceGender
import com.novapayment.announcer.domain.VoiceSelector
import java.util.Locale
import java.util.UUID

data class SpeakOutcome(
    val spoken: Boolean,
    val appliedVoiceName: String?,
    val message: String
)

/**
 * Thread-safe Android TextToSpeech wrapper supporting cold-start queueing,
 * AudioAttributes respecting DND/volume, and strict Male/Female voice enforcement.
 */
class NovaTtsEngine(
    context: Context,
    private val prefs: NovaPreferences
) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    @Volatile var isReady: Boolean = false
        private set

    private var pendingSpeak: (() -> Unit)? = null

    init {
        initializeEngine()
    }

    fun initializeEngine() {
        if (tts != null) return
        tts = TextToSpeech(appContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isReady = true
            tts?.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            val task = pendingSpeak
            pendingSpeak = null
            task?.invoke()
        } else {
            isReady = false
            pendingSpeak = null
        }
    }

    fun listVoiceDescriptors(): List<VoiceDescriptor> {
        val engine = tts ?: return emptyList()
        if (!isReady) return emptyList()
        return runCatching {
            engine.voices.orEmpty()
                .distinctBy { "${it.name}|${it.locale.toLanguageTag()}" }
                .map { voice ->
                    VoiceDescriptor(
                        name = voice.name,
                        languageTag = voice.locale.toLanguageTag(),
                        isNetworkRequired = voice.isNetworkConnectionRequired,
                        features = voice.features.orEmpty()
                    )
                }
        }.getOrDefault(emptyList())
    }

    fun speakStrict(
        speechText: String,
        languagePrefix: String,
        preferredVoiceName: String,
        preferredGender: VoiceGender,
        queueFlush: Boolean = false,
        onResult: ((SpeakOutcome) -> Unit)? = null
    ) {
        if (speechText.isBlank()) {
            onResult?.invoke(SpeakOutcome(false, null, "Nothing to speak."))
            return
        }

        val runner: () -> Unit = {
            mainHandler.post {
                val engine = tts
                if (engine == null || !isReady) {
                    onResult?.invoke(
                        SpeakOutcome(false, null, "TTS engine is not ready yet. Check Android TTS settings.")
                    )
                    return@post
                }

                val descriptors = listVoiceDescriptors()
                val match = VoiceSelector.selectStrict(
                    available = descriptors,
                    languagePrefix = languagePrefix,
                    preferredVoiceName = preferredVoiceName,
                    preferredGender = preferredGender
                )

                val chosenDescriptor = match.voice
                if (chosenDescriptor == null) {
                    onResult?.invoke(SpeakOutcome(false, null, match.reason))
                    return@post
                }

                val androidVoice: Voice? = engine.voices?.firstOrNull { it.name == chosenDescriptor.name }
                if (androidVoice == null) {
                    onResult?.invoke(
                        SpeakOutcome(false, null, "Voice ${chosenDescriptor.name} is no longer available.")
                    )
                    return@post
                }

                val voiceSetResult = engine.setVoice(androidVoice)
                if (voiceSetResult != TextToSpeech.SUCCESS) {
                    onResult?.invoke(
                        SpeakOutcome(false, null, "Failed to apply voice ${androidVoice.name}.")
                    )
                    return@post
                }

                // Verify the engine actually applied the requested voice before speaking
                val verifiedVoice = engine.voice
                if (verifiedVoice != null && verifiedVoice.name != androidVoice.name) {
                    onResult?.invoke(
                        SpeakOutcome(
                            false,
                            verifiedVoice.name,
                            "TTS engine applied ${verifiedVoice.name} instead of ${androidVoice.name}."
                        )
                    )
                    return@post
                }

                engine.language = androidVoice.locale ?: Locale.forLanguageTag(
                    if (languagePrefix == "hi") "hi-IN" else "en-IN"
                )
                engine.setSpeechRate(prefs.speechRate)
                engine.setPitch(prefs.speechPitch)

                val queueMode = if (queueFlush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                val speakCode = engine.speak(
                    speechText,
                    queueMode,
                    null,
                    "nova_${UUID.randomUUID()}"
                )

                if (speakCode == TextToSpeech.SUCCESS) {
                    onResult?.invoke(
                        SpeakOutcome(true, androidVoice.name, "Spoken with ${androidVoice.name}.")
                    )
                } else {
                    onResult?.invoke(
                        SpeakOutcome(false, androidVoice.name, "Android TTS failed to queue speech.")
                    )
                }
            }
        }

        if (isReady) {
            runner()
        } else {
            pendingSpeak = runner
            initializeEngine()
        }
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        pendingSpeak = null
        isReady = false
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
