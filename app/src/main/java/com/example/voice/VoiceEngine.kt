package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.data.local.VoiceGenderOption
import com.example.data.local.VoiceLocaleOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

private const val TAG = "VoiceEngine"

enum class VoiceState {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING
}

class VoiceEngine(private val context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var currentLocale: VoiceLocaleOption = VoiceLocaleOption.ENGLISH
    private var currentGender: VoiceGenderOption = VoiceGenderOption.FEMALE

    private val _voiceState = MutableStateFlow(VoiceState.IDLE)
    val voiceState: StateFlow<VoiceState> = _voiceState.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    private var onFinalTranscript: ((String) -> Unit)? = null

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true
                    applyTtsVoiceProfile()
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _voiceState.value = VoiceState.SPEAKING
                        }

                        override fun onDone(utteranceId: String?) {
                            if (_voiceState.value == VoiceState.SPEAKING) {
                                _voiceState.value = VoiceState.IDLE
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            if (_voiceState.value == VoiceState.SPEAKING) {
                                _voiceState.value = VoiceState.IDLE
                            }
                        }
                    })
                } else {
                    Log.w(TAG, "TTS initialization status: $status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TextToSpeech", e)
        }
    }

    fun setLocale(option: VoiceLocaleOption) {
        currentLocale = option
        if (ttsReady) {
            applyTtsVoiceProfile()
        }
    }

    fun setVoiceGender(option: VoiceGenderOption) {
        currentGender = option
        if (ttsReady) {
            applyTtsVoiceProfile()
        }
    }

    private fun applyTtsVoiceProfile() {
        val engine = tts ?: return
        val targetLocale = when (currentLocale) {
            VoiceLocaleOption.NEPALI -> Locale("ne", "NP")
            VoiceLocaleOption.HINDI -> Locale("hi", "IN")
            VoiceLocaleOption.JAPANESE -> Locale.JAPAN
            VoiceLocaleOption.ENGLISH, VoiceLocaleOption.AUTO -> Locale.US
        }
        val res = engine.setLanguage(targetLocale)
        val effectiveLocale = if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.US)
            Locale.US
        } else {
            targetLocale
        }

        if (currentGender == VoiceGenderOption.FEMALE) {
            val femaleVoice = selectBestFemaleVoice(engine, effectiveLocale)
            if (femaleVoice != null) {
                engine.voice = femaleVoice
                Log.d(TAG, "Selected female TTS voice: ${femaleVoice.name}")
            }
            // Bright, natural feminine pitch and crisp conversational pacing
            engine.setPitch(1.18f)
            engine.setSpeechRate(1.06f)
        } else {
            engine.defaultVoice?.let { engine.voice = it }
            engine.setPitch(1.0f)
            engine.setSpeechRate(1.03f)
        }
    }

    private fun selectBestFemaleVoice(engine: TextToSpeech, targetLocale: Locale): Voice? {
        val allVoices = try {
            engine.voices.orEmpty()
        } catch (_: Exception) {
            emptySet()
        }
        if (allVoices.isEmpty()) return null

        val lang = targetLocale.language.lowercase(Locale.ROOT)
        val femaleHints = listOf(
            "female", "woman", "girl", "-f-", "_f_",
            "sfg", "tpf", "iob", "iog", "sfs", "npa", "vfg"
        )
        val maleHints = listOf("male", "man", "-m-", "_m_", "iom", "tpd", "iod", "iol")

        return allVoices
            .filter { it.locale.language.equals(lang, ignoreCase = true) }
            .maxByOrNull { voice ->
                val name = voice.name.lowercase(Locale.ROOT)
                val features = voice.features?.joinToString(" ")?.lowercase(Locale.ROOT).orEmpty()
                var score = 0
                if (voice.locale.country.equals(targetLocale.country, ignoreCase = true)) score += 10
                if (femaleHints.any { it in name || it in features }) score += 50
                if (maleHints.any { it in name } && "female" !in name) score -= 40
                if (!voice.isNetworkConnectionRequired) score += 5
                if (voice.quality >= Voice.QUALITY_HIGH) score += 8
                score
            }
    }

    fun isRecognitionAvailable(): Boolean = try {
        SpeechRecognizer.isRecognitionAvailable(context)
    } catch (_: Exception) {
        false
    }

    fun startListening(preferOffline: Boolean = false, onResult: (String) -> Unit) {
        onFinalTranscript = onResult
        _voiceError.value = null
        mainHandler.post {
            stopSpeakingInternal()
            if (!isRecognitionAvailable()) {
                _voiceError.value = "Speech recognition service is unavailable on this device."
                _voiceState.value = VoiceState.IDLE
                return@post
            }

            try {
                speechRecognizer?.destroy()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            _voiceState.value = VoiceState.LISTENING
                            _partialTranscript.value = ""
                        }

                        override fun onBeginningOfSpeech() {}

                        override fun onRmsChanged(rmsdB: Float) {
                            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                            _rmsLevel.value = normalized
                        }

                        override fun onBufferReceived(buffer: ByteArray?) {}

                        override fun onEndOfSpeech() {
                            _rmsLevel.value = 0f
                            if (_voiceState.value == VoiceState.LISTENING) {
                                _voiceState.value = VoiceState.PROCESSING
                            }
                        }

                        override fun onError(error: Int) {
                            _rmsLevel.value = 0f
                            val msg = when (error) {
                                SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap the orb to try again."
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
                                SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error."
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                                SpeechRecognizer.ERROR_NETWORK,
                                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Voice engine needs offline speech pack or internet. You can also type below."
                                else -> "Voice recognition interrupted (code $error)."
                            }
                            _voiceError.value = msg
                            _voiceState.value = VoiceState.IDLE
                        }

                        override fun onResults(results: Bundle?) {
                            _rmsLevel.value = 0f
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val best = matches?.firstOrNull()?.trim().orEmpty()
                            _partialTranscript.value = ""
                            if (best.isNotBlank()) {
                                _voiceState.value = VoiceState.PROCESSING
                                onFinalTranscript?.invoke(best)
                            } else {
                                _voiceState.value = VoiceState.IDLE
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val partial = partialResults
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()
                                .orEmpty()
                            if (partial.isNotBlank()) {
                                _partialTranscript.value = partial
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                }

                val langTag = when (currentLocale) {
                    VoiceLocaleOption.NEPALI -> "ne-NP"
                    VoiceLocaleOption.HINDI -> "hi-IN"
                    VoiceLocaleOption.JAPANESE -> "ja-JP"
                    VoiceLocaleOption.ENGLISH -> "en-US"
                    VoiceLocaleOption.AUTO -> Locale.getDefault().toLanguageTag()
                }
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                    // Fast endpointing so Siri-like responses trigger quickly when user finishes speaking
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1100L)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 900L)
                    if (preferOffline) {
                        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                    }
                }
                speechRecognizer?.startListening(intent)
                _voiceState.value = VoiceState.LISTENING
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start listening", e)
                _voiceError.value = "Could not start voice listener: ${e.localizedMessage}"
                _voiceState.value = VoiceState.IDLE
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            _rmsLevel.value = 0f
            try {
                speechRecognizer?.stopListening()
            } catch (_: Exception) {
            }
            if (_voiceState.value == VoiceState.LISTENING) {
                _voiceState.value = VoiceState.IDLE
            }
        }
    }

    fun speak(text: String) {
        if (text.isBlank()) return
        mainHandler.post {
            if (!ttsReady) return@post
            val clean = text
                .replace(Regex("[*_`#>]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(1200)
            val params = Bundle()
            tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, params, "dark_gpt_${System.currentTimeMillis()}")
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            stopSpeakingInternal()
        }
    }

    private fun stopSpeakingInternal() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        if (_voiceState.value == VoiceState.SPEAKING) {
            _voiceState.value = VoiceState.IDLE
        }
    }

    fun setProcessing() {
        _voiceState.value = VoiceState.PROCESSING
    }

    fun setIdle() {
        if (_voiceState.value != VoiceState.SPEAKING) {
            _voiceState.value = VoiceState.IDLE
        }
    }

    fun clearError() {
        _voiceError.value = null
    }

    fun release() {
        mainHandler.post {
            try {
                speechRecognizer?.destroy()
                speechRecognizer = null
                tts?.stop()
                tts?.shutdown()
                tts = null
            } catch (_: Exception) {
            }
        }
    }
}
