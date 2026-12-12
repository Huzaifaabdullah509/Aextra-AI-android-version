package com.example.voice

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

enum class MicListenState { IDLE, STARTING, LISTENING, PROCESSING }

enum class VoiceLanguageProfile(val id: String, val label: String, val bcp47: String?) {
    AUTO("auto", "Auto (EN / Roman Urdu)", null),
    ENGLISH_US("en-US", "English (US)", "en-US"),
    ENGLISH_UK("en-GB", "English (JARVIS UK)", "en-GB"),
    URDU_PK("ur-PK", "Urdu / Roman Urdu (ur-PK)", "ur-PK");

    companion object {
        fun fromId(id: String): VoiceLanguageProfile = entries.firstOrNull { it.id == id } ?: AUTO
    }
}

data class AudioDeviceSummary(
    val id: Int,
    val name: String,
    val isInput: Boolean,
    val typeLabel: String
)

data class WakeParseResult(
    val wakeMatched: Boolean,
    val isStopInterrupt: Boolean,
    val normalizedCommand: String
)

data class JarvisVoiceState(
    val listenState: MicListenState = MicListenState.IDLE,
    val partialTranscript: String = "",
    val micRmsNormalized: Float = 0f,
    val isSpeaking: Boolean = false,
    val ttsReady: Boolean = false,
    val recognizerAvailable: Boolean = true,
    val onDeviceRecognizerAvailable: Boolean = false,
    val languageProfile: VoiceLanguageProfile = VoiceLanguageProfile.AUTO,
    val preferOfflineSpeech: Boolean = true,
    val noiseSuppression: Boolean = true,
    val micSensitivity: Float = 0.7f,
    val wakeWordPhrase: String = "hey sv",
    val inputDevices: List<AudioDeviceSummary> = emptyList(),
    val outputDevices: List<AudioDeviceSummary> = emptyList(),
    val activeInputLabel: String = "Default Microphone",
    val activeOutputLabel: String = "Default Speaker",
    val errorMessage: String? = null
)

/**
 * Real-time offline-capable SpeechRecognizer + JARVIS-tuned TextToSpeech controller.
 * Supports EN / Urdu / Roman Urdu, wake-word parsing, interrupt stop phrases,
 * noise gate sensitivity, and Android AudioManager input/output device inspection.
 */
class JarvisVoiceEngine(
    context: Context,
    private val onFinalTranscript: (String) -> Unit,
    private val onSpeechCycleDone: () -> Unit,
    private val onFallbackIntentNeeded: () -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _state = MutableStateFlow(
        JarvisVoiceState(
            recognizerAvailable = SpeechRecognizer.isRecognitionAvailable(appContext),
            onDeviceRecognizerAvailable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
            } else {
                false
            }
        )
    )
    val state: StateFlow<JarvisVoiceState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null

    init {
        initTts()
        refreshAudioDevices()
    }

    fun updateVoiceConfig(
        languageProfile: VoiceLanguageProfile,
        preferOfflineSpeech: Boolean,
        noiseSuppression: Boolean,
        micSensitivity: Float,
        wakeWordPhrase: String
    ) {
        _state.value = _state.value.copy(
            languageProfile = languageProfile,
            preferOfflineSpeech = preferOfflineSpeech,
            noiseSuppression = noiseSuppression,
            micSensitivity = micSensitivity.coerceIn(0.1f, 1.0f),
            wakeWordPhrase = wakeWordPhrase.trim().lowercase().ifEmpty { "hey sv" }
        )
        applyTtsLanguage(languageProfile)
    }

    fun refreshAudioDevices() {
        val am = audioManager ?: return
        val inputs = am.getDevices(AudioManager.GET_DEVICES_INPUTS).map { dev ->
            AudioDeviceSummary(
                id = dev.id,
                name = dev.productName?.toString()?.takeIf { it.isNotBlank() } ?: mapDeviceType(dev.type),
                isInput = true,
                typeLabel = mapDeviceType(dev.type)
            )
        }
        val outputs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { dev ->
            AudioDeviceSummary(
                id = dev.id,
                name = dev.productName?.toString()?.takeIf { it.isNotBlank() } ?: mapDeviceType(dev.type),
                isInput = false,
                typeLabel = mapDeviceType(dev.type)
            )
        }
        _state.value = _state.value.copy(
            inputDevices = inputs,
            outputDevices = outputs,
            activeInputLabel = inputs.firstOrNull()?.let { "${it.name} (${it.typeLabel})" } ?: "Built-in Mic",
            activeOutputLabel = outputs.firstOrNull()?.let { "${it.name} (${it.typeLabel})" } ?: "Device Speaker"
        )
    }

    fun selectOutputDevice(device: AudioDeviceSummary) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = audioManager ?: return
            val target = am.availableCommunicationDevices.firstOrNull { it.id == device.id }
            if (target != null) {
                am.setCommunicationDevice(target)
            }
        }
        _state.value = _state.value.copy(activeOutputLabel = "${device.name} (${device.typeLabel})")
    }

    fun selectInputLabel(device: AudioDeviceSummary) {
        _state.value = _state.value.copy(activeInputLabel = "${device.name} (${device.typeLabel})")
    }

    private fun initTts() {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                applyTtsLanguage(_state.value.languageProfile)
                engine.setPitch(0.88f)
                engine.setSpeechRate(1.02f)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _state.value = _state.value.copy(isSpeaking = true)
                    }

                    override fun onDone(utteranceId: String?) {
                        _state.value = _state.value.copy(isSpeaking = false)
                        mainHandler.post { onSpeechCycleDone() }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.value = _state.value.copy(isSpeaking = false)
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        _state.value = _state.value.copy(isSpeaking = false)
                    }
                })
                _state.value = _state.value.copy(ttsReady = true)
            }
        }
    }

    private fun applyTtsLanguage(profile: VoiceLanguageProfile) {
        val engine = tts ?: return
        val preferred = when (profile) {
            VoiceLanguageProfile.URDU_PK -> Locale.forLanguageTag("ur-PK")
            VoiceLanguageProfile.ENGLISH_US -> Locale.US
            VoiceLanguageProfile.ENGLISH_UK, VoiceLanguageProfile.AUTO -> Locale.UK
        }
        val res = engine.setLanguage(preferred)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            val uk = engine.setLanguage(Locale.UK)
            if (uk == TextToSpeech.LANG_MISSING_DATA || uk == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.US)
            }
        }
    }

    fun startListening() {
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                _state.value = _state.value.copy(
                    recognizerAvailable = false,
                    errorMessage = "Inline speech service unavailable; launching system voice sheet."
                )
                onFallbackIntentNeeded()
                return@post
            }

            stopSpeakingInternal()

            runCatching {
                ensureRecognizer()
                val cur = _state.value
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
                    if (cur.preferOfflineSpeech) {
                        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                    }
                    cur.languageProfile.bcp47?.let { tag ->
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, tag)
                    }
                }
                _state.value = _state.value.copy(
                    listenState = MicListenState.STARTING,
                    partialTranscript = "",
                    micRmsNormalized = 0.08f,
                    errorMessage = null
                )
                speechRecognizer?.startListening(intent)
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    listenState = MicListenState.IDLE,
                    micRmsNormalized = 0f,
                    errorMessage = err.localizedMessage ?: "Failed to start voice listener."
                )
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            runCatching { speechRecognizer?.stopListening() }
            _state.value = _state.value.copy(
                listenState = MicListenState.IDLE,
                micRmsNormalized = 0f
            )
        }
    }

    fun speakJarvis(rawText: String, pitch: Float = 0.88f, rate: Float = 1.02f) {
        val clean = sanitizeForSpeech(rawText)
        if (clean.isBlank()) return
        mainHandler.post {
            val engine = tts ?: return@post
            if (!_state.value.ttsReady) return@post
            engine.setPitch(pitch.coerceIn(0.65f, 1.35f))
            engine.setSpeechRate(rate.coerceIn(0.75f, 1.4f))
            val uid = "jarvis_${UUID.randomUUID()}"
            _state.value = _state.value.copy(isSpeaking = true)
            engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, uid)
        }
    }

    fun stopSpeaking() {
        mainHandler.post { stopSpeakingInternal() }
    }

    fun interruptAll() {
        mainHandler.post {
            stopSpeakingInternal()
            runCatching { speechRecognizer?.cancel() }
            _state.value = _state.value.copy(
                listenState = MicListenState.IDLE,
                partialTranscript = "",
                micRmsNormalized = 0f,
                isSpeaking = false
            )
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun destroy() {
        mainHandler.post {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching { audioManager?.clearCommunicationDevice() }
            }
            runCatching {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            }
            speechRecognizer = null
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
            tts = null
        }
    }

    private fun stopSpeakingInternal() {
        runCatching { tts?.stop() }
        _state.value = _state.value.copy(isSpeaking = false)
    }

    private fun ensureRecognizer() {
        if (speechRecognizer != null) return
        val recognizer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            _state.value.preferOfflineSpeech &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
        ) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
        } else {
            SpeechRecognizer.createSpeechRecognizer(appContext)
        }
        speechRecognizer = recognizer.apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(
                        listenState = MicListenState.LISTENING,
                        errorMessage = null
                    )
                }

                override fun onBeginningOfSpeech() {
                    _state.value = _state.value.copy(listenState = MicListenState.LISTENING)
                }

                override fun onRmsChanged(rmsdB: Float) {
                    val cur = _state.value
                    val rawNorm = ((rmsdB + 2f) / 12f).coerceIn(0.02f, 1f) * cur.micSensitivity
                    val gated = if (cur.noiseSuppression && rawNorm < 0.14f) 0.03f else rawNorm.coerceIn(0.03f, 1f)
                    _state.value = cur.copy(micRmsNormalized = gated)
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _state.value = _state.value.copy(
                        listenState = MicListenState.PROCESSING,
                        micRmsNormalized = 0.15f
                    )
                }

                override fun onError(error: Int) {
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Speech service network error (offline pack missing?)."
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> null
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Voice engine busy; try again."
                        else -> "Voice listener paused (code $error)."
                    }
                    _state.value = _state.value.copy(
                        listenState = MicListenState.IDLE,
                        micRmsNormalized = 0f,
                        errorMessage = msg
                    )
                }

                override fun onResults(results: Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    _state.value = _state.value.copy(
                        listenState = MicListenState.IDLE,
                        partialTranscript = "",
                        micRmsNormalized = 0f,
                        errorMessage = null
                    )
                    if (text.isNotEmpty()) {
                        onFinalTranscript(text)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotEmpty()) {
                        _state.value = _state.value.copy(partialTranscript = partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
        }
    }

    private fun sanitizeForSpeech(text: String): String {
        return text
            .replace(Regex("```[\\s\\S]*?```"), " code block omitted. ")
            .replace(Regex("[*#_`~>|]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(500)
    }

    private fun mapDeviceType(type: Int): String = when (type) {
        AudioDeviceInfo.TYPE_BUILTIN_MIC -> "Built-in Mic"
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Speaker"
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth"
        AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Wired"
        AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> "USB Audio"
        else -> "Audio"
    }

    companion object {
        fun parseWakeAndInterrupt(raw: String, configuredWake: String = "hey sv"): WakeParseResult {
            val trimmed = raw.trim()
            val low = trimmed.lowercase()
            val stopPhrases = setOf("stop", "cancel", "ruk jao", "sv ruk jao", "sv ai stop", "aextra ruk jao", "aextra stop", "band karo")
            if (low in stopPhrases || low.startsWith("sv, ruk jao") || low.startsWith("sv ruk jao") || low.startsWith("aextra, ruk jao") || low.startsWith("aextra ruk jao")) {
                return WakeParseResult(wakeMatched = true, isStopInterrupt = true, normalizedCommand = trimmed)
            }

            val wakeCandidates = listOf(configuredWake.lowercase(), "hey aextra", "aextra ai", "aextra", "hey sv", "sv ai", "hey jarvis", "jarvis")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()

            for (w in wakeCandidates) {
                if (low == w) {
                    return WakeParseResult(wakeMatched = true, isStopInterrupt = false, normalizedCommand = "Report system status")
                }
                if (low.startsWith("$w,") || low.startsWith("$w ")) {
                    val remainder = trimmed.drop(w.length).trimStart(',', ' ', ':')
                    return WakeParseResult(
                        wakeMatched = true,
                        isStopInterrupt = false,
                        normalizedCommand = remainder.ifEmpty { "Report system status" }
                    )
                }
            }
            return WakeParseResult(wakeMatched = false, isStopInterrupt = false, normalizedCommand = trimmed)
        }
    }
}
