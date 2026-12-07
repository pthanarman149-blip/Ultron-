package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.ai.LocalGgufManager
import com.example.ai.ProviderRouterClient
import com.example.ai.UltronAiRepository
import com.example.data.ApiKeyVault
import com.example.data.UltronPreferencesRepository
import com.example.model.DeviceActionProposal
import com.example.model.DeviceActionType
import com.example.system.AndroidCommandDispatcher
import com.example.system.DeviceTelemetryProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

data class SentinelStatus(
    val isRunning: Boolean = false,
    val wakeWordActive: Boolean = false,
    val directCommandWindowActive: Boolean = false,
    val lastHeard: String = "",
    val statusText: String = "Standby"
)

data class BackgroundTurnEvent(
    val userPrompt: String,
    val assistantReply: String,
    val actionNote: String? = null
)

class UltronSentinelService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var prefsRepository: UltronPreferencesRepository
    private lateinit var apiKeyVault: ApiKeyVault
    private lateinit var commandDispatcher: AndroidCommandDispatcher
    private lateinit var telemetryProvider: DeviceTelemetryProvider
    private lateinit var aiRepository: UltronAiRepository

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false
    private var torchState = false
    private var isBusy = false
    private var isTtsSpeaking = false
    private var isListeningActive = false
    private var consecutiveAudioErrors = 0
    private var consecutiveIdleTimeouts = 0
    private var lastNotificationText = ""
    private var wakeEnabled = true
    private var directVoiceNoWakeWord = false
    private var activeSessionUntilMs = 0L

    override fun onCreate() {
        super.onCreate()
        prefsRepository = UltronPreferencesRepository(this)
        apiKeyVault = ApiKeyVault(this)
        aiRepository = UltronAiRepository(ProviderRouterClient(apiKeyVault), LocalGgufManager(this))
        commandDispatcher = AndroidCommandDispatcher(this)
        telemetryProvider = DeviceTelemetryProvider(this)

        createNotificationChannel()
        startAsForeground("24/7 Neural Sentinel standing by")
        mainHandler.post { initTts() }

        serviceScope.launch {
            prefsRepository.preferencesFlow.collect { prefs ->
                wakeEnabled = prefs.wakeWordEnabled
                directVoiceNoWakeWord = prefs.directVoiceNoWakeWord
                if ((wakeEnabled || directVoiceNoWakeWord) &&
                    consecutiveAudioErrors < 3 &&
                    !isBusy &&
                    !isTtsSpeaking &&
                    !isListeningActive &&
                    !foregroundMicBusy.value
                ) {
                    scheduleNextListen(700L)
                } else if (!wakeEnabled && !directVoiceNoWakeWord) {
                    stopSpeechLoop()
                    updateNotification("24/7 Sentinel active (Manual trigger)")
                }
            }
        }

        serviceScope.launch {
            foregroundMicBusy.collect { busy ->
                if (busy) {
                    stopSpeechLoop()
                } else if ((wakeEnabled || directVoiceNoWakeWord) &&
                    consecutiveAudioErrors < 3 &&
                    !isBusy &&
                    !isTtsSpeaking
                ) {
                    scheduleNextListen(700L)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_SERVICE -> {
                serviceScope.launch {
                    prefsRepository.setSentinel24x7(false)
                    stopSelf()
                }
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_TORCH -> {
                val res = commandDispatcher.setTorch(!torchState)
                if (res.torchState != null) torchState = res.torchState
                updateNotification(res.message)
                return START_STICKY
            }
            ACTION_TRIGGER_LISTEN -> {
                consecutiveAudioErrors = 0
                activeSessionUntilMs = System.currentTimeMillis() + 20_000L
                scheduleNextListen(150L)
                return START_STICKY
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        stopSpeechLoop()
        try {
            textToSpeech?.stop()
            textToSpeech?.shutdown()
        } catch (_: Exception) {
        }
        _status.value = SentinelStatus(isRunning = false, statusText = "Offline")
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun initTts() {
        textToSpeech = TextToSpeech(applicationContext) { code ->
            if (code == TextToSpeech.SUCCESS) {
                textToSpeech?.apply {
                    setAudioAttributes(
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    val candidates = listOf(Locale("en", "IN"), Locale.US, Locale.ENGLISH, Locale.getDefault())
                    language = candidates.firstOrNull { locale ->
                        runCatching { isLanguageAvailable(locale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED) >= TextToSpeech.LANG_AVAILABLE
                    } ?: Locale.getDefault()
                    setPitch(0.80f)
                    setSpeechRate(0.96f)
                    setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            isTtsSpeaking = true
                        }

                        override fun onDone(utteranceId: String?) {
                            isTtsSpeaking = false
                            if (!isBusy && !foregroundMicBusy.value && (wakeEnabled || directVoiceNoWakeWord)) {
                                scheduleNextListen(450L)
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            isTtsSpeaking = false
                        }
                    })
                }
                ttsReady = true
            }
        }
    }

    private fun speak(text: String) {
        if (!ttsReady) return
        val clean = text.replace(Regex("[*`#_~\\[\\]]"), " ").replace(Regex("\\s+"), " ").trim()
        if (clean.isNotBlank()) {
            isTtsSpeaking = true
            val params = Bundle().apply {
                putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, android.media.AudioManager.STREAM_MUSIC)
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            }
            textToSpeech?.speak(clean, TextToSpeech.QUEUE_FLUSH, params, UUID.randomUUID().toString())
        }
    }

    private fun startAsForeground(subtitle: String) {
        val notification = buildNotification(subtitle)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        _status.value = SentinelStatus(
            isRunning = true,
            wakeWordActive = wakeEnabled || directVoiceNoWakeWord,
            directCommandWindowActive = System.currentTimeMillis() < activeSessionUntilMs,
            statusText = subtitle
        )
    }

    private fun updateNotification(subtitle: String) {
        if (subtitle != lastNotificationText) {
            lastNotificationText = subtitle
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.notify(NOTIFICATION_ID, buildNotification(subtitle))
        }
        _status.value = _status.value.copy(
            isRunning = true,
            wakeWordActive = (wakeEnabled || directVoiceNoWakeWord) && consecutiveAudioErrors < 3,
            directCommandWindowActive = System.currentTimeMillis() < activeSessionUntilMs,
            statusText = subtitle
        )
    }

    private fun buildNotification(subtitle: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val speakIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, UltronSentinelService::class.java).apply {
                action = ACTION_TRIGGER_LISTEN
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val torchIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, UltronSentinelService::class.java).apply {
                action = ACTION_TOGGLE_TORCH
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            3,
            Intent(this, UltronSentinelService::class.java).apply {
                action = ACTION_STOP_SERVICE
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Ultron 24/7 Sentinel")
            .setContentText(subtitle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Speak", speakIntent)
            .addAction(0, "Torch", torchIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Ultron 24/7 Sentinel",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Always-on voice wake word and background phone control"
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    private fun scheduleNextListen(delayMs: Long) {
        mainHandler.removeCallbacks(listenRunnable)
        if ((!wakeEnabled && !directVoiceNoWakeWord) || isBusy || isTtsSpeaking || foregroundMicBusy.value) {
            return
        }
        mainHandler.postDelayed(listenRunnable, delayMs)
    }

    private val listenRunnable = Runnable {
        startWakeListeningCycle()
    }

    private fun stopSpeechLoop() {
        mainHandler.removeCallbacks(listenRunnable)
        isListeningActive = false
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
    }

    private fun startWakeListeningCycle() {
        if ((!wakeEnabled && !directVoiceNoWakeWord) || isBusy || isTtsSpeaking || isListeningActive || foregroundMicBusy.value) {
            return
        }
        val hasMic = ContextCompat.checkSelfPermission(
            this,
            android.Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic || !SpeechRecognizer.isRecognitionAvailable(this)) {
            updateNotification("24/7 Standby • Tap Speak in notification")
            return
        }

        try {
            speechRecognizer?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            speechRecognizer = recognizer
            isListeningActive = true
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    val label = when {
                        directVoiceNoWakeWord -> "24/7 Direct Voice active • Listening…"
                        System.currentTimeMillis() < activeSessionUntilMs -> "Follow-up window active • Speak command…"
                        else -> "Listening for \"Hey Ultron\"…"
                    }
                    updateNotification(label)
                }

                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() {
                    isListeningActive = false
                }

                override fun onError(error: Int) {
                    isListeningActive = false
                    if (error == SpeechRecognizer.ERROR_AUDIO ||
                        error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ||
                        error == SpeechRecognizer.ERROR_CLIENT
                    ) {
                        consecutiveAudioErrors++
                    } else if (error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                    ) {
                        consecutiveAudioErrors = 0
                        consecutiveIdleTimeouts = (consecutiveIdleTimeouts + 1).coerceAtMost(4)
                    }

                    if (consecutiveAudioErrors >= 3) {
                        updateNotification("24/7 Standby • Tap Speak to issue command")
                    } else {
                        val backoffMs = 1500L + (consecutiveIdleTimeouts * 650L)
                        scheduleNextListen(backoffMs)
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListeningActive = false
                    consecutiveAudioErrors = 0
                    consecutiveIdleTimeouts = 0
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (spoken.isNotBlank()) {
                        handleWakePhrase(spoken)
                    } else {
                        scheduleNextListen(900L)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            recognizer.startListening(intent)
        } catch (e: Exception) {
            isListeningActive = false
            Log.w(TAG, "Wake loop start skipped", e)
            updateNotification("24/7 Standby • Tap Speak")
        }
    }

    private fun handleWakePhrase(spoken: String) {
        val lower = spoken.lowercase()
        val wakeTriggers = listOf("hey ultron", "ok ultron", "ultron", "hey jarvis", "jarvis")
        val matched = wakeTriggers.firstOrNull { lower.contains(it) }
        val inFollowUpWindow = System.currentTimeMillis() < activeSessionUntilMs

        if (matched == null && !directVoiceNoWakeWord && !inFollowUpWindow) {
            scheduleNextListen(350L)
            return
        }

        // Wake the phone display automatically if asleep when user calls Ultron
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (pm != null && !pm.isInteractive) {
            commandDispatcher.wakeScreen()
        }

        val command = if (matched != null) {
            val idx = lower.indexOf(matched)
            val afterWake = spoken.substring(idx + matched.length).trim()
            if (afterWake.isBlank()) {
                activeSessionUntilMs = System.currentTimeMillis() + 18_000L
                _status.value = _status.value.copy(
                    lastHeard = spoken,
                    directCommandWindowActive = true
                )
                updateNotification("Yes, listening for command…")
                speak("Yes, I'm listening.")
                return
            }
            afterWake
        } else {
            spoken
        }

        activeSessionUntilMs = System.currentTimeMillis() + 18_000L
        _status.value = _status.value.copy(lastHeard = command, directCommandWindowActive = true)
        processBackgroundCommand(command)
    }

    private fun processBackgroundCommand(command: String) {
        isBusy = true
        updateNotification("Executing: $command")
        serviceScope.launch {
            try {
                val prefs = prefsRepository.preferencesFlow.first()
                val istFormat = java.text.SimpleDateFormat("EEE, dd MMM yyyy hh:mm:ss a", java.util.Locale.ENGLISH).apply {
                    timeZone = java.util.TimeZone.getTimeZone("Asia/Kolkata")
                }
                val istNow = istFormat.format(java.util.Date())
                val snap = telemetryProvider.collectSnapshot(torchState)
                val telemetrySummary =
                    "Location=${prefs.gujaratLocation}, Gujarat, India, LocalTime=$istNow IST, " +
                        "Battery ${snap.batteryPercent}%, RAM ${snap.ramAvailableMb}/${snap.ramTotalMb}MB, Network ${snap.networkType}"

                val reply = aiRepository.streamCommandReply(
                    userPrompt = command,
                    attachedImage = null,
                    history = emptyList(),
                    mood = prefs.activeMood,
                    persona = prefs.personaStyle,
                    intelligenceMode = prefs.intelligenceMode,
                    activeLocalModelPath = prefs.activeLocalModelPath,
                    activeLocalModelName = prefs.activeLocalModelName,
                    llamafileEndpoint = prefs.llamafileEndpoint,
                    huggingFaceModelId = prefs.huggingFaceCloudModel,
                    memories = prefs.memories.map { it.text },
                    telemetrySummary = telemetrySummary,
                    onPartialText = {}
                )

                val notes = mutableListOf<String>()
                var lockedScreen = false
                for ((index, proposal) in reply.actionProposals.withIndex()) {
                    if (index > 0) delay(650L)
                    if (proposal.type == DeviceActionType.ACC_LOCK_SCREEN) {
                        lockedScreen = true
                    }
                    notes.add(executeActionInBackground(proposal))
                }
                val actionNote = notes.takeIf { it.isNotEmpty() }?.joinToString(" • ")

                val speakOut = reply.cleanText.ifBlank { actionNote ?: "Command executed." }
                if (prefs.autoSpeakEnabled && !lockedScreen) {
                    speak(speakOut)
                }
                _backgroundTurns.tryEmit(
                    BackgroundTurnEvent(
                        userPrompt = command,
                        assistantReply = speakOut,
                        actionNote = actionNote
                    )
                )
                updateNotification("Done: ${actionNote ?: speakOut.take(40)}")
            } catch (e: Exception) {
                Log.e(TAG, "Background command failed", e)
                updateNotification("Error: ${e.localizedMessage ?: "Command failed"}")
            } finally {
                isBusy = false
                if (!isTtsSpeaking) {
                    scheduleNextListen(900L)
                }
            }
        }
    }

    private suspend fun executeActionInBackground(proposal: DeviceActionProposal): String {
        return when (proposal.type) {
            DeviceActionType.SAVE_MEMORY -> {
                val fact = proposal.parameter.orEmpty()
                if (fact.isNotBlank()) prefsRepository.addMemory(fact)
                "Saved to Memory."
            }
            else -> {
                val res = commandDispatcher.execute(proposal)
                if (res.torchState != null) torchState = res.torchState
                res.message
            }
        }
    }

    companion object {
        private const val TAG = "UltronSentinelService"
        private const val CHANNEL_ID = "ultron_sentinel_channel"
        private const val NOTIFICATION_ID = 4047

        const val ACTION_STOP_SERVICE = "com.example.action.STOP_SENTINEL"
        const val ACTION_TOGGLE_TORCH = "com.example.action.TOGGLE_TORCH"
        const val ACTION_TRIGGER_LISTEN = "com.example.action.TRIGGER_LISTEN"
        const val EXTRA_START_VOICE = "extra_start_voice"

        private val foregroundMicBusy = MutableStateFlow(false)

        fun setForegroundMicBusy(busy: Boolean) {
            foregroundMicBusy.value = busy
        }

        private val _status = MutableStateFlow(SentinelStatus())
        val status: StateFlow<SentinelStatus> = _status.asStateFlow()

        private val _backgroundTurns = MutableSharedFlow<BackgroundTurnEvent>(extraBufferCapacity = 16)
        val backgroundTurns: SharedFlow<BackgroundTurnEvent> = _backgroundTurns.asSharedFlow()

        fun start(context: Context) {
            val intent = Intent(context, UltronSentinelService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, UltronSentinelService::class.java))
        }
    }
}
