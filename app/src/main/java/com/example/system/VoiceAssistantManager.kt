package com.example.system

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
import com.example.service.UltronSentinelService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class VoiceState(
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val partialTranscript: String = "",
    val rmsDb: Float = 0f,
    val ttsReady: Boolean = false,
    val speechAvailable: Boolean = false,
    val statusError: String? = null
)

class VoiceAssistantManager(
    private val context: Context,
    private val onFinalTranscript: (String) -> Unit,
    private val onTtsCompleted: () -> Unit = {}
) {
    private val _voiceState = MutableStateFlow(VoiceState(speechAvailable = true))
    val voiceState: StateFlow<VoiceState> = _voiceState.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var consecutiveAudioErrors = 0

    init {
        mainHandler.post {
            val available = try {
                SpeechRecognizer.isRecognitionAvailable(context)
            } catch (_: Exception) {
                false
            }
            _voiceState.value = _voiceState.value.copy(speechAvailable = available)
            initTts()
        }
    }

    private fun initTts() {
        textToSpeech = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                textToSpeech?.apply {
                    val indianEnglish = Locale("en", "IN")
                    val targetLocale = if (isLanguageAvailable(indianEnglish) >= TextToSpeech.LANG_AVAILABLE) {
                        indianEnglish
                    } else {
                        Locale.US
                    }
                    language = targetLocale
                    setPitch(0.92f)
                    setSpeechRate(1.04f)
                    setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _voiceState.value = _voiceState.value.copy(isSpeaking = true)
                        }

                        override fun onDone(utteranceId: String?) {
                            _voiceState.value = _voiceState.value.copy(isSpeaking = false)
                            UltronSentinelService.setForegroundMicBusy(false)
                            mainHandler.post { onTtsCompleted() }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _voiceState.value = _voiceState.value.copy(isSpeaking = false)
                            UltronSentinelService.setForegroundMicBusy(false)
                        }
                    })
                }
                _voiceState.value = _voiceState.value.copy(ttsReady = true)
            }
        }
    }

    fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _voiceState.value = _voiceState.value.copy(
                isListening = false,
                statusError = "Speech recognition service is unavailable on this device."
            )
            return
        }

        stopSpeaking()
        UltronSentinelService.setForegroundMicBusy(true)

        mainHandler.post {
            try {
                speechRecognizer?.destroy()
                val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
                speechRecognizer = recognizer

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _voiceState.value = _voiceState.value.copy(
                            isListening = true,
                            partialTranscript = "",
                            statusError = null
                        )
                    }

                    override fun onBeginningOfSpeech() = Unit

                    override fun onRmsChanged(rmsdB: Float) {
                        _voiceState.value = _voiceState.value.copy(rmsDb = rmsdB.coerceAtLeast(0f))
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        _voiceState.value = _voiceState.value.copy(isListening = false, rmsDb = 0f)
                    }

                    override fun onError(error: Int) {
                        UltronSentinelService.setForegroundMicBusy(false)
                        if (error == SpeechRecognizer.ERROR_AUDIO ||
                            error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS
                        ) {
                            consecutiveAudioErrors++
                        } else {
                            consecutiveAudioErrors = 0
                        }
                        val errorMsg = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Microphone audio unavailable here. Tap Speak when ready."
                            SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap the orb to speak again."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out. Tap the orb to speak again."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "Speech service network error."
                            else -> "Voice capture paused. Tap the orb to speak."
                        }
                        _voiceState.value = _voiceState.value.copy(
                            isListening = false,
                            rmsDb = 0f,
                            partialTranscript = "",
                            statusError = errorMsg
                        )
                    }

                    override fun onResults(results: Bundle?) {
                        consecutiveAudioErrors = 0
                        UltronSentinelService.setForegroundMicBusy(false)
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val transcript = matches?.firstOrNull()?.trim().orEmpty()
                        _voiceState.value = _voiceState.value.copy(
                            isListening = false,
                            rmsDb = 0f,
                            partialTranscript = ""
                        )
                        if (transcript.isNotEmpty()) {
                            onFinalTranscript(transcript)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            _voiceState.value = _voiceState.value.copy(partialTranscript = partial)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                recognizer.startListening(intent)
            } catch (e: Exception) {
                UltronSentinelService.setForegroundMicBusy(false)
                _voiceState.value = _voiceState.value.copy(
                    isListening = false,
                    statusError = e.localizedMessage ?: "Failed to start voice recognition."
                )
            }
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        UltronSentinelService.setForegroundMicBusy(false)
        _voiceState.value = _voiceState.value.copy(isListening = false, rmsDb = 0f)
    }

    fun speak(text: String) {
        val tts = textToSpeech ?: return
        if (!_voiceState.value.ttsReady) return
        val cleanText = text
            .replace(Regex("[*`#_~]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleanText.isBlank()) return
        UltronSentinelService.setForegroundMicBusy(true)
        tts.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun stopSpeaking() {
        try {
            textToSpeech?.stop()
        } catch (_: Exception) {
        }
        UltronSentinelService.setForegroundMicBusy(false)
        _voiceState.value = _voiceState.value.copy(isSpeaking = false)
    }

    fun clearError() {
        _voiceState.value = _voiceState.value.copy(statusError = null)
    }

    fun shutdown() {
        mainHandler.removeCallbacksAndMessages(null)
        UltronSentinelService.setForegroundMicBusy(false)
        try {
            speechRecognizer?.destroy()
            speechRecognizer = null
        } catch (_: Exception) {
        }
        try {
            textToSpeech?.stop()
            textToSpeech?.shutdown()
            textToSpeech = null
        } catch (_: Exception) {
        }
    }
}
