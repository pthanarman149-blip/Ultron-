package com.example.viewmodel

import android.app.Application
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiSetupRequiredException
import com.example.ai.GgufDownloadState
import com.example.ai.LocalEngineState
import com.example.ai.LocalGgufFileInfo
import com.example.ai.LocalGgufManager
import com.example.ai.ProviderRouterClient
import com.example.ai.UltronAiRepository
import com.example.data.ApiKeyVault
import com.example.data.CerebroDatabase
import com.example.data.PrometheusPluginManager
import com.example.data.UltronPreferencesRepository
import com.example.model.AccentPalette
import com.example.model.ApiProvider
import com.example.model.AuditUiState
import com.example.model.BackgroundStyle
import com.example.model.CardLook
import com.example.model.CentrepieceStyle
import com.example.model.CerebroEdge
import com.example.model.CerebroEntity
import com.example.model.CerebroRecallHit
import com.example.model.ChatMessage
import com.example.model.ChronosWorkspacePreset
import com.example.model.DeepVocalProfile
import com.example.model.DeviceActionProposal
import com.example.model.DeviceActionType
import com.example.model.DeviceTelemetry
import com.example.model.DroneSwarmReport
import com.example.model.FontLook
import com.example.model.GgufModelPreset
import com.example.model.IntelligenceMode
import com.example.model.IotDeviceNode
import com.example.model.PersonaStyle
import com.example.model.PrometheusPlugin
import com.example.model.PrometheusPluginStep
import com.example.model.ProtocolGenState
import com.example.model.ProtocolRoutine
import com.example.model.TaskAnimationCategory
import com.example.model.ThemePreset
import com.example.model.UltronPreferences
import com.example.model.WorkspaceMood
import com.example.service.SentinelStatus
import com.example.service.UltronAccessibilityService
import com.example.service.UltronSentinelService
import com.example.system.AndroidCommandDispatcher
import com.example.system.DeviceTelemetryProvider
import com.example.system.ProjectMinoritySensorManager
import com.example.system.VoiceAssistantManager
import com.example.system.VoiceState
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val TAG = "UltronViewModel"

class UltronViewModel(application: Application) : AndroidViewModel(application) {

    private val apiKeyVault = ApiKeyVault(application)
    private val routerClient = ProviderRouterClient(apiKeyVault)
    private val localGgufManager = LocalGgufManager(application)
    private val aiRepository = UltronAiRepository(routerClient, localGgufManager)
    private val prefsRepository = UltronPreferencesRepository(application)
    private val cerebroDb = CerebroDatabase(application)
    private val prometheusManager = PrometheusPluginManager(application)
    private val telemetryProvider = DeviceTelemetryProvider(application)
    private val commandDispatcher = AndroidCommandDispatcher(application)

    private var handsFreeSessionActive = false
    private var suppressNextAutoListen = false

    private val minoritySensorManager = ProjectMinoritySensorManager(
        context = application,
        onProximityWaveTrigger = {
            viewModelScope.launch {
                _activeTaskCategory.value = TaskAnimationCategory.VOICE_WAVEFORM
                startVoiceCapture()
            }
        },
        onShakeTrigger = {
            viewModelScope.launch {
                _activeTaskCategory.value = TaskAnimationCategory.IOT_GENESIS
                toggleTorchDirect()
            }
        }
    )

    private val voiceManager: VoiceAssistantManager = VoiceAssistantManager(
        context = application,
        onFinalTranscript = { transcript ->
            sendCommand(transcript, fromVoice = true)
        },
        onTtsCompleted = {
            if (handsFreeSessionActive &&
                preferences.value.handsFreeContinuousEnabled &&
                !suppressNextAutoListen
            ) {
                viewModelScope.launch {
                    kotlinx.coroutines.delay(350L)
                    if (handsFreeSessionActive && preferences.value.handsFreeContinuousEnabled) {
                        voiceManager.startListening()
                    }
                }
            }
            suppressNextAutoListen = false
        }
    )

    val preferences: StateFlow<UltronPreferences> = prefsRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UltronPreferences()
        )

    val voiceState: StateFlow<VoiceState> = voiceManager.voiceState
    val sentinelStatus: StateFlow<SentinelStatus> = UltronSentinelService.status
    val accessibilityConnected: StateFlow<Boolean> = UltronAccessibilityService.isConnected
    val connectedProviders: StateFlow<Set<ApiProvider>> = apiKeyVault.connectedProviders
    val installedLocalModels: StateFlow<List<LocalGgufFileInfo>> = localGgufManager.installedModels
    val localDownloadState: StateFlow<GgufDownloadState?> = localGgufManager.downloadState
    val localEngineState: StateFlow<LocalEngineState> = localGgufManager.engineState

    private val _torchEnabled = MutableStateFlow(false)
    val torchEnabled: StateFlow<Boolean> = _torchEnabled.asStateFlow()

    private val _telemetry = MutableStateFlow(placeholderTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                id = "welcome_ultron",
                isUser = false,
                text = "Online and at your service. Speak a command, open any app, adjust phone controls, or enable 24/7 Sentinel.",
                timestampMs = System.currentTimeMillis()
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _attachedImage = MutableStateFlow<Bitmap?>(null)
    val attachedImage: StateFlow<Bitmap?> = _attachedImage.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _auditState = MutableStateFlow<AuditUiState>(AuditUiState.Idle)
    val auditState: StateFlow<AuditUiState> = _auditState.asStateFlow()

    private val _protocolGenState = MutableStateFlow<ProtocolGenState>(ProtocolGenState.Idle)
    val protocolGenState: StateFlow<ProtocolGenState> = _protocolGenState.asStateFlow()

    private val _protocols = MutableStateFlow(defaultProtocols())
    val protocols: StateFlow<List<ProtocolRoutine>> = _protocols.asStateFlow()

    private val _activeTaskCategory = MutableStateFlow(TaskAnimationCategory.CORE_IDLE)
    val activeTaskCategory: StateFlow<TaskAnimationCategory> = _activeTaskCategory.asStateFlow()

    val prometheusPlugins: StateFlow<List<PrometheusPlugin>> = prometheusManager.plugins

    private val _cerebroEntities = MutableStateFlow<List<CerebroEntity>>(emptyList())
    val cerebroEntities: StateFlow<List<CerebroEntity>> = _cerebroEntities.asStateFlow()

    private val _cerebroEdges = MutableStateFlow<List<CerebroEdge>>(emptyList())
    val cerebroEdges: StateFlow<List<CerebroEdge>> = _cerebroEdges.asStateFlow()

    private val _cerebroRecallHits = MutableStateFlow<List<CerebroRecallHit>>(emptyList())
    val cerebroRecallHits: StateFlow<List<CerebroRecallHit>> = _cerebroRecallHits.asStateFlow()

    private val _swarmReport = MutableStateFlow<DroneSwarmReport?>(null)
    val swarmReport: StateFlow<DroneSwarmReport?> = _swarmReport.asStateFlow()

    private val _isSwarmRunning = MutableStateFlow(false)
    val isSwarmRunning: StateFlow<Boolean> = _isSwarmRunning.asStateFlow()

    val hasProximitySensor: Boolean get() = minoritySensorManager.hasProximitySensor
    val hasAccelerometer: Boolean get() = minoritySensorManager.hasAccelerometer

    private val conversationHistory = mutableListOf<Content>()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            _telemetry.value = telemetryProvider.collectSnapshot(_torchEnabled.value)
            refreshCerebroGraphInternal("")
        }
        viewModelScope.launch {
            preferences.collect { prefs ->
                voiceManager.updateVocalProfile(prefs.vocalPitch, prefs.vocalRate)
                minoritySensorManager.configure(
                    proximity = prefs.minorityProximityEnabled,
                    shake = prefs.minorityShakeEnabled
                )
            }
        }
        viewModelScope.launch {
            UltronSentinelService.backgroundTurns.collect { event ->
                val userMsg = ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = true,
                    text = event.userPrompt,
                    timestampMs = System.currentTimeMillis()
                )
                val replyMsg = ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = event.assistantReply,
                    timestampMs = System.currentTimeMillis()
                )
                _messages.value = _messages.value + userMsg + replyMsg
            }
        }
    }

    fun refreshTelemetry() {
        viewModelScope.launch(Dispatchers.IO) {
            _telemetry.value = telemetryProvider.collectSnapshot(_torchEnabled.value)
        }
    }

    private fun placeholderTelemetry(): DeviceTelemetry = DeviceTelemetry(
        batteryPercent = 100,
        isCharging = false,
        chargeSource = "Checking",
        batteryTempC = 30f,
        batteryHealth = "Optimal",
        ramAvailableMb = 2048L,
        ramTotalMb = 4096L,
        storageFreeGb = 16f,
        storageTotalGb = 64f,
        networkType = "Checking",
        isMetered = false,
        downstreamKbps = 0,
        isDeviceSecure = true,
        securityPatch = "Unknown",
        androidVersion = "Android",
        deviceModel = Build.MODEL ?: "Android",
        torchSupported = false,
        torchEnabled = false,
        mediaVolumePercent = 50,
        capturedAtMs = 0L
    )

    fun setMood(mood: WorkspaceMood) {
        viewModelScope.launch {
            prefsRepository.setActiveMood(mood)
            _statusBanner.value = "Workspace aligned to ${mood.label}."
        }
    }

    fun setPersona(style: PersonaStyle) {
        viewModelScope.launch {
            prefsRepository.setPersonaStyle(style)
            _statusBanner.value = "Persona calibrated: ${style.label}."
        }
    }

    fun setIntelligenceMode(mode: IntelligenceMode) {
        viewModelScope.launch {
            prefsRepository.setIntelligenceMode(mode)
            _statusBanner.value = "Intelligence engine set to ${mode.label}."
        }
    }

    fun setGujaratLocation(location: String) {
        val clean = location.trim().ifBlank { "Ahmedabad" }
        viewModelScope.launch {
            prefsRepository.setGujaratLocation(clean)
            _statusBanner.value = "Location set to $clean, Gujarat, India (IST)."
        }
    }

    fun downloadGgufPreset(preset: GgufModelPreset) {
        val hfToken = apiKeyVault.nextKey(ApiProvider.HUGGING_FACE)
        localGgufManager.startPresetDownload(
            preset = preset,
            hfToken = hfToken,
            onComplete = { info ->
                viewModelScope.launch {
                    prefsRepository.setActiveLocalModel(info.absolutePath, preset.displayName)
                    prefsRepository.setIntelligenceMode(IntelligenceMode.LOCAL_GGUF)
                    _statusBanner.value = "${preset.displayName} downloaded & selected for Offline GGUF mode."
                }
            },
            onError = { msg ->
                _statusBanner.value = msg
            }
        )
    }

    fun downloadCustomGgufUrl(fileName: String, url: String) {
        if (url.isBlank()) {
            _statusBanner.value = "Paste a valid Hugging Face .gguf download URL."
            return
        }
        val hfToken = apiKeyVault.nextKey(ApiProvider.HUGGING_FACE)
        localGgufManager.startUrlDownload(
            presetId = "custom_url",
            fileName = fileName.ifBlank { url.substringAfterLast('/').substringBefore('?').ifBlank { "custom-model.gguf" } },
            url = url,
            hfToken = hfToken,
            onComplete = { info ->
                viewModelScope.launch {
                    prefsRepository.setActiveLocalModel(info.absolutePath, info.fileName)
                    prefsRepository.setIntelligenceMode(IntelligenceMode.LOCAL_GGUF)
                    _statusBanner.value = "${info.fileName} downloaded & activated."
                }
            },
            onError = { msg ->
                _statusBanner.value = msg
            }
        )
    }

    fun cancelGgufDownload() {
        localGgufManager.cancelDownload()
        _statusBanner.value = "Model download cancelled."
    }

    fun importLocalGgufUri(uri: Uri) {
        viewModelScope.launch {
            localGgufManager.importFromUri(uri)
                .onSuccess { info ->
                    prefsRepository.setActiveLocalModel(info.absolutePath, info.fileName)
                    prefsRepository.setIntelligenceMode(IntelligenceMode.LOCAL_GGUF)
                    _statusBanner.value = "Imported ${info.fileName} & switched to Offline GGUF."
                }
                .onFailure { err ->
                    _statusBanner.value = err.message ?: "Could not import GGUF file."
                }
        }
    }

    fun activateLocalGguf(path: String, displayName: String) {
        viewModelScope.launch {
            prefsRepository.setActiveLocalModel(path, displayName)
            prefsRepository.setIntelligenceMode(IntelligenceMode.LOCAL_GGUF)
            _statusBanner.value = "Loading $displayName offline..."
            localGgufManager.ensureLoaded(path, displayName)
                .onSuccess {
                    _statusBanner.value = "$displayName loaded & ready offline."
                }
                .onFailure { err ->
                    _statusBanner.value = err.message ?: "Failed to load GGUF model."
                }
        }
    }

    fun unloadLocalGguf() {
        localGgufManager.unloadModel()
        _statusBanner.value = "Offline GGUF engine unloaded from RAM."
    }

    fun deleteLocalGguf(path: String) {
        viewModelScope.launch {
            localGgufManager.deleteModel(path)
            if (preferences.value.activeLocalModelPath == path) {
                prefsRepository.setActiveLocalModel("", "")
            }
            _statusBanner.value = "Deleted local GGUF model file."
        }
    }

    fun setLlamafileEndpoint(url: String) {
        viewModelScope.launch {
            prefsRepository.setLlamafileEndpoint(url)
            prefsRepository.setIntelligenceMode(IntelligenceMode.LLAMAFILE)
            _statusBanner.value = "Llamafile endpoint saved & activated."
        }
    }

    fun testLlamafileEndpoint(url: String) {
        viewModelScope.launch {
            routerClient.testLlamafileConnection(url)
                .onSuccess { msg -> _statusBanner.value = msg }
                .onFailure { err ->
                    _statusBanner.value = "Llamafile unreachable: ${err.message ?: "check server & IP"}"
                }
        }
    }

    fun setHuggingFaceCloudModel(modelId: String) {
        viewModelScope.launch {
            prefsRepository.setHuggingFaceCloudModel(modelId)
            prefsRepository.setIntelligenceMode(IntelligenceMode.HUGGING_FACE)
            _statusBanner.value = "Hugging Face model set to $modelId."
        }
    }

    fun saveApiKeys(entries: Map<ApiProvider, String>) {
        var updatedCount = 0
        entries.forEach { (provider, raw) ->
            if (raw.isNotBlank()) {
                apiKeyVault.saveKeys(provider, raw)
                updatedCount++
            }
        }
        _statusBanner.value = if (updatedCount > 0) {
            "Saved $updatedCount provider configuration(s) encrypted on device."
        } else {
            "API key preferences saved."
        }
    }

    fun removeApiProvider(provider: ApiProvider) {
        apiKeyVault.removeKeys(provider)
        _statusBanner.value = "${provider.displayName} key removed."
    }

    fun getProviderKeyCount(provider: ApiProvider): Int {
        return apiKeyVault.getKeyCount(provider)
    }

    fun toggleAutoSpeak() {
        viewModelScope.launch {
            val next = !preferences.value.autoSpeakEnabled
            prefsRepository.setAutoSpeak(next)
            if (!next) voiceManager.stopSpeaking()
        }
    }

    fun setHandsFreeContinuous(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setHandsFreeContinuous(enabled)
            if (!enabled) handsFreeSessionActive = false
            _statusBanner.value = if (enabled) {
                "Hands-free continuous voice enabled."
            } else {
                "Hands-free continuous voice paused."
            }
        }
    }

    fun setDirectVoiceNoWakeWord(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setDirectVoiceNoWake(enabled)
            _statusBanner.value = if (enabled) {
                "24/7 Direct Voice active (no wake word needed)."
            } else {
                "24/7 Wake word \"Hey Ultron\" required."
            }
        }
    }

    fun setSentinel24x7(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setSentinel24x7(enabled)
            val app = getApplication<Application>()
            if (enabled) {
                UltronSentinelService.start(app)
                _statusBanner.value = "24/7 Neural Sentinel activated."
            } else {
                UltronSentinelService.stop(app)
                _statusBanner.value = "24/7 Neural Sentinel stopped."
            }
        }
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setWakeWord(enabled)
        }
    }

    fun setStartOnBootEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setStartOnBoot(enabled)
        }
    }

    fun openAccessibilitySettings() {
        commandDispatcher.openAccessibilitySettings()
    }

    // Appearance Studio Mutations
    fun applyThemePreset(preset: ThemePreset) {
        viewModelScope.launch {
            prefsRepository.updateAppearance { cfg ->
                val accent = when (preset) {
                    ThemePreset.MODERN -> AccentPalette.CYAN
                    ThemePreset.ULTRON -> AccentPalette.CRIMSON
                    ThemePreset.IRON_MAN -> AccentPalette.GOLD
                }
                val centrepiece = when (preset) {
                    ThemePreset.MODERN -> CentrepieceStyle.PARTICLE_ORB
                    ThemePreset.ULTRON, ThemePreset.IRON_MAN -> CentrepieceStyle.ARC_REACTOR
                }
                cfg.copy(themePreset = preset, accent = accent, centrepiece = centrepiece)
            }
        }
    }

    fun setAccentPalette(accent: AccentPalette) {
        viewModelScope.launch { prefsRepository.updateAppearance { it.copy(accent = accent) } }
    }

    fun setFontLook(look: FontLook) {
        viewModelScope.launch { prefsRepository.updateAppearance { it.copy(fontLook = look) } }
    }

    fun setCardLook(look: CardLook) {
        viewModelScope.launch { prefsRepository.updateAppearance { it.copy(cardLook = look) } }
    }

    fun setCentrepiece(style: CentrepieceStyle) {
        viewModelScope.launch { prefsRepository.updateAppearance { it.copy(centrepiece = style) } }
    }

    fun setBackgroundStyle(bg: BackgroundStyle) {
        viewModelScope.launch { prefsRepository.updateAppearance { it.copy(background = bg) } }
    }

    fun setCornerRadius(dp: Int) {
        viewModelScope.launch { prefsRepository.updateAppearance { it.copy(cornerRadiusDp = dp) } }
    }

    fun setGlowIntensity(glow: Float) {
        viewModelScope.launch { prefsRepository.updateAppearance { it.copy(glowIntensity = glow) } }
    }

    fun resetAppearanceDefaults() {
        viewModelScope.launch { prefsRepository.resetAppearanceDefaults() }
    }

    // Memory & Cerebro SQLite Graph Sync
    fun addMemory(fact: String) {
        viewModelScope.launch {
            prefsRepository.addMemory(fact)
            withContext(Dispatchers.IO) {
                cerebroDb.addRecallDocument(fact.take(36), fact, "MEMORY")
                cerebroDb.upsertEntity(fact.take(28), "MEMORY", fact)
                cerebroDb.addEdge("ULTRON_CORE", fact.take(28), "REMEMBERS")
                refreshCerebroGraphInternal("")
            }
            _statusBanner.value = "Saved to Memory & Cerebro Graph."
        }
    }

    fun setTaskAnimationCategory(category: TaskAnimationCategory) {
        _activeTaskCategory.value = category
    }

    fun setDeepVocalProfile(profile: DeepVocalProfile, pitch: Float = profile.pitch, rate: Float = profile.rate) {
        viewModelScope.launch {
            _activeTaskCategory.value = TaskAnimationCategory.DEEP_VOCAL_MATRIX
            prefsRepository.setDeepVocal(profile, pitch, rate)
            voiceManager.updateVocalProfile(pitch, rate)
            _statusBanner.value = "Deep-Vocal DSP calibrated: ${profile.label}"
        }
    }

    fun testDeepVocalVoice() {
        _activeTaskCategory.value = TaskAnimationCategory.DEEP_VOCAL_MATRIX
        val name = preferences.value.personaStyle.label
        voiceManager.speak("Ultron neural link active in $name mode. Vocal telemetry calibrated and ready for your directive.")
    }

    fun applyChronosPreset(preset: ChronosWorkspacePreset) {
        viewModelScope.launch {
            _activeTaskCategory.value = TaskAnimationCategory.CHRONOS_WARP
            prefsRepository.setChronosPreset(preset)
            if (preset.muteMedia) {
                commandDispatcher.execute(DeviceActionProposal(DeviceActionType.MUTE_MEDIA, "Mute Media"))
            }
            if (preset.suggestedBrightnessPercent <= 40) {
                commandDispatcher.execute(DeviceActionProposal(DeviceActionType.BRIGHTNESS_30, "Brightness 30%"))
            } else {
                commandDispatcher.execute(DeviceActionProposal(DeviceActionType.BRIGHTNESS_80, "Brightness 80%"))
            }
            _statusBanner.value = "Project Chronos engaged: ${preset.label}."
        }
    }

    fun setMinorityGestures(proximity: Boolean, shake: Boolean) {
        viewModelScope.launch {
            prefsRepository.setMinorityGestures(proximity, shake)
            _statusBanner.value = "Project Minority gestures updated."
        }
    }

    fun refreshCerebroGraph(query: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            _activeTaskCategory.value = TaskAnimationCategory.CEREBRO_GRAPH
            refreshCerebroGraphInternal(query)
        }
    }

    private fun refreshCerebroGraphInternal(query: String) {
        _cerebroEntities.value = cerebroDb.listEntities()
        _cerebroEdges.value = cerebroDb.listEdges()
        _cerebroRecallHits.value = cerebroDb.searchRecallVector(query)
    }

    fun addCerebroNodeAndEdge(source: String, relation: String, target: String, note: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _activeTaskCategory.value = TaskAnimationCategory.CEREBRO_GRAPH
            cerebroDb.upsertEntity(source, "NODE", note.ifBlank { source })
            if (target.isNotBlank()) {
                cerebroDb.addEdge(source, target, relation.ifBlank { "RELATED_TO" })
            }
            if (note.isNotBlank()) {
                cerebroDb.addRecallDocument(source, note, "CEREBRO")
            }
            refreshCerebroGraphInternal("")
            withContext(Dispatchers.Main) {
                _statusBanner.value = "Cerebro graph updated ($source)."
            }
        }
    }

    fun savePrometheusPlugin(
        name: String,
        triggerPhrase: String,
        description: String,
        actionType: DeviceActionType,
        parameter: String?
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            _activeTaskCategory.value = TaskAnimationCategory.PROMETHEUS_FORGE
            val plugin = PrometheusPlugin(
                id = "plugin_${System.currentTimeMillis()}",
                name = name.trim().ifBlank { "Custom Macro" },
                triggerPhrase = triggerPhrase.trim().ifBlank { name.trim().lowercase() },
                description = description.trim().ifBlank { "Hot-reloaded Android plugin macro." },
                enabled = true,
                steps = listOf(PrometheusPluginStep(actionType, parameter?.takeIf { it.isNotBlank() })),
                updatedAtMs = System.currentTimeMillis()
            )
            prometheusManager.savePlugin(plugin)
            withContext(Dispatchers.Main) {
                _statusBanner.value = "Prometheus forged & hot-reloaded '${plugin.name}'."
            }
        }
    }

    fun togglePrometheusPlugin(id: String) {
        prometheusManager.togglePlugin(id)
    }

    fun deletePrometheusPlugin(id: String) {
        prometheusManager.deletePlugin(id)
        _statusBanner.value = "Plugin removed."
    }

    fun reloadPrometheusPlugins() {
        val count = prometheusManager.reloadFromDisk()
        _activeTaskCategory.value = TaskAnimationCategory.PROMETHEUS_FORGE
        _statusBanner.value = "Hot-reloaded $count Prometheus plugins from disk."
    }

    fun runPrometheusPlugin(plugin: PrometheusPlugin) {
        viewModelScope.launch {
            _activeTaskCategory.value = TaskAnimationCategory.PROMETHEUS_FORGE
            val notes = mutableListOf<String>()
            for ((idx, step) in plugin.steps.withIndex()) {
                if (idx > 0) kotlinx.coroutines.delay(500L)
                val res = runProposalInternal(
                    DeviceActionProposal(step.actionType, step.actionType.label, step.parameter)
                )
                res.resultNote?.let { notes.add(it) }
            }
            _statusBanner.value = "${plugin.name}: ${notes.joinToString(" • ").ifBlank { "Executed" }}"
        }
    }

    fun upsertIotNode(node: IotDeviceNode) {
        viewModelScope.launch {
            _activeTaskCategory.value = TaskAnimationCategory.IOT_GENESIS
            prefsRepository.upsertIotNode(node)
            _statusBanner.value = "Genesis IoT node '${node.name}' saved."
        }
    }

    fun removeIotNode(id: String) {
        viewModelScope.launch {
            prefsRepository.removeIotNode(id)
            _statusBanner.value = "IoT node deleted."
        }
    }

    fun triggerIotNode(node: IotDeviceNode) {
        viewModelScope.launch {
            _activeTaskCategory.value = TaskAnimationCategory.IOT_GENESIS
            val res = routerClient.sendIoTWebhook(node.webhookUrl, node.method, node.payloadJson)
            val msg = res.getOrElse { it.message ?: "Webhook failed" }
            prefsRepository.upsertIotNode(node.copy(lastStatus = msg))
            _statusBanner.value = "${node.name}: $msg"
        }
    }

    fun launchWebAutopilot(category: String, query: String) {
        val q = query.trim().ifBlank { "Ahmedabad to Mumbai" }
        _activeTaskCategory.value = TaskAnimationCategory.WEB_AUTOPILOT
        val url = when (category) {
            "flights" -> "https://www.google.com/travel/flights?q=${android.net.Uri.encode(q)}"
            "trains" -> "https://www.google.com/search?q=${android.net.Uri.encode("IRCTC trains $q")}"
            "maps" -> {
                val res = commandDispatcher.execute(DeviceActionProposal(DeviceActionType.NAVIGATE_TO, "Maps Navigation", q))
                _statusBanner.value = res.message
                return
            }
            "youtube" -> "https://www.youtube.com/results?search_query=${android.net.Uri.encode(q)}"
            else -> "https://www.google.com/search?q=${android.net.Uri.encode(q)}"
        }
        val res = commandDispatcher.execute(DeviceActionProposal(DeviceActionType.OPEN_URL, "Web Autopilot", url))
        _statusBanner.value = res.message
    }

    fun engageSentryLockdown() {
        viewModelScope.launch {
            _activeTaskCategory.value = TaskAnimationCategory.SENTRY_PERIMETER
            commandDispatcher.execute(DeviceActionProposal(DeviceActionType.RINGER_VIBRATE, "Ringer Vibrate"))
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getApplication<Application>().getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getApplication<Application>().getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(android.os.VibrationEffect.createOneShot(220L, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
            }
            toggleTorchDirect()
            val lockRes = commandDispatcher.execute(DeviceActionProposal(DeviceActionType.ACC_LOCK_SCREEN, "Lock Screen"))
            _statusBanner.value = "Sentry Lockdown: Vibrate armed • ${lockRes.message}"
        }
    }

    fun runDroneSwarm(goal: String) {
        val clean = goal.trim()
        if (clean.isBlank() || _isSwarmRunning.value) return
        _isSwarmRunning.value = true
        _activeTaskCategory.value = TaskAnimationCategory.DRONE_SWARM
        viewModelScope.launch {
            try {
                val prefs = preferences.value
                val report = coroutineScope {
                    val plannerDeferred = async(Dispatchers.IO) {
                        runCatching {
                            aiRepository.querySwarmAgentReply(
                                roleDirective = "You are SWARM PLANNER. Break the mission into concrete chronological execution steps.",
                                userPrompt = clean,
                                mood = prefs.activeMood,
                                persona = prefs.personaStyle,
                                intelligenceMode = prefs.intelligenceMode,
                                activeLocalModelPath = prefs.activeLocalModelPath,
                                activeLocalModelName = prefs.activeLocalModelName,
                                llamafileEndpoint = prefs.llamafileEndpoint,
                                huggingFaceModelId = prefs.huggingFaceCloudModel
                            )
                        }.getOrElse { "Planner offline: ${it.message}" }
                    }
                    val analystDeferred = async(Dispatchers.IO) {
                        runCatching {
                            aiRepository.querySwarmAgentReply(
                                roleDirective = "You are SWARM ANALYST. Identify tools, technical constraints, and optimal architecture.",
                                userPrompt = clean,
                                mood = prefs.activeMood,
                                persona = prefs.personaStyle,
                                intelligenceMode = prefs.intelligenceMode,
                                activeLocalModelPath = prefs.activeLocalModelPath,
                                activeLocalModelName = prefs.activeLocalModelName,
                                llamafileEndpoint = prefs.llamafileEndpoint,
                                huggingFaceModelId = prefs.huggingFaceCloudModel
                            )
                        }.getOrElse { "Analyst offline: ${it.message}" }
                    }
                    val criticDeferred = async(Dispatchers.IO) {
                        runCatching {
                            aiRepository.querySwarmAgentReply(
                                roleDirective = "You are SWARM CRITIC. Spot risks, edge cases, and security/performance traps.",
                                userPrompt = clean,
                                mood = prefs.activeMood,
                                persona = prefs.personaStyle,
                                intelligenceMode = prefs.intelligenceMode,
                                activeLocalModelPath = prefs.activeLocalModelPath,
                                activeLocalModelName = prefs.activeLocalModelName,
                                llamafileEndpoint = prefs.llamafileEndpoint,
                                huggingFaceModelId = prefs.huggingFaceCloudModel
                            )
                        }.getOrElse { "Critic offline: ${it.message}" }
                    }
                    DroneSwarmReport(
                        goal = clean,
                        plannerOutput = plannerDeferred.await(),
                        analystOutput = analystDeferred.await(),
                        criticOutput = criticDeferred.await(),
                        completedAtMs = System.currentTimeMillis()
                    )
                }
                _swarmReport.value = report
                _statusBanner.value = "Drone Swarm (3 parallel agents) mission complete."
            } finally {
                _isSwarmRunning.value = false
            }
        }
    }

    fun removeMemory(id: String) {
        viewModelScope.launch { prefsRepository.removeMemory(id) }
    }

    fun saveArtifact(title: String, content: String) {
        viewModelScope.launch {
            prefsRepository.saveArtifact(title, content)
            _statusBanner.value = "Saved to Artifacts."
        }
    }

    fun removeArtifact(id: String) {
        viewModelScope.launch { prefsRepository.removeArtifact(id) }
    }

    fun readClipboard(): String {
        val clipboard = getApplication<Application>()
            .getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val text = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(getApplication())?.toString()
        return text?.takeIf { it.isNotBlank() } ?: "Clipboard is currently empty."
    }

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
        val clean = content.trim()
        if (clean.isBlank()) return null
        return try {
            val matrix = QRCodeWriter().encode(clean, BarcodeFormat.QR_CODE, sizePx, sizePx)
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bmp.setPixel(x, y, if (matrix.get(x, y)) Color.BLACK else Color.WHITE)
                }
            }
            bmp
        } catch (e: Exception) {
            Log.e(TAG, "QR generation failed", e)
            null
        }
    }

    fun startVoiceCapture() {
        handsFreeSessionActive = true
        suppressNextAutoListen = false
        voiceManager.startListening()
    }

    fun stopVoiceCapture() {
        handsFreeSessionActive = false
        suppressNextAutoListen = true
        voiceManager.stopListening()
    }

    fun speakMessage(text: String) {
        suppressNextAutoListen = true
        voiceManager.speak(text)
    }

    fun stopSpeaking() {
        handsFreeSessionActive = false
        suppressNextAutoListen = true
        voiceManager.stopSpeaking()
    }

    fun clearVoiceError() {
        voiceManager.clearError()
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun attachImageFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) { decodeScaledBitmap(uri) }
                _attachedImage.value = bitmap
            } catch (e: Exception) {
                Log.e(TAG, "Failed to decode attached image", e)
                _statusBanner.value = "Could not load selected image."
            }
        }
    }

    fun clearAttachedImage() {
        _attachedImage.value = null
    }

    fun clearSession() {
        voiceManager.stopSpeaking()
        conversationHistory.clear()
        _attachedImage.value = null
        _messages.value = listOf(
            ChatMessage(
                id = "reset_${System.currentTimeMillis()}",
                isUser = false,
                text = "Session cleared. Ready for your next command.",
                timestampMs = System.currentTimeMillis()
            )
        )
    }

    fun executeQuickAction(type: DeviceActionType, param: String? = null) {
        viewModelScope.launch {
            val res = runProposalInternal(
                DeviceActionProposal(type = type, label = type.label, parameter = param)
            )
            _statusBanner.value = res.resultNote ?: "${type.label} completed."
        }
    }

    fun sendCommand(rawPrompt: String, fromVoice: Boolean = false) {
        val promptText = rawPrompt.trim()
        val image = _attachedImage.value
        if (promptText.isBlank() && image == null) return
        if (_isGenerating.value) return

        if (!fromVoice) {
            handsFreeSessionActive = false
        }

        val effectivePrompt = promptText.ifBlank { "Analyze this image and report key observations." }
        _attachedImage.value = null
        voiceManager.stopSpeaking()

        val matchedPlugin = if (image == null) prometheusManager.matchTrigger(effectivePrompt) else null
        if (matchedPlugin != null) {
            _activeTaskCategory.value = TaskAnimationCategory.PROMETHEUS_FORGE
            val pluginNote = "Executing Prometheus Plugin '${matchedPlugin.name}'..."
            val userMsg = ChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = true,
                text = effectivePrompt,
                timestampMs = System.currentTimeMillis()
            )
            val botMsg = ChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = pluginNote,
                providerLabel = "Prometheus Plugin",
                timestampMs = System.currentTimeMillis()
            )
            _messages.value = _messages.value + userMsg + botMsg
            runPrometheusPlugin(matchedPlugin)
            if (preferences.value.autoSpeakEnabled) voiceManager.speak(pluginNote)
            return
        }

        _activeTaskCategory.value = TaskAnimationCategory.NEURAL_SYNTHESIS
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = effectivePrompt,
            timestampMs = System.currentTimeMillis(),
            imagePreview = image
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val streamingPlaceholder = ChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = "",
            timestampMs = System.currentTimeMillis(),
            isStreaming = true
        )

        _messages.value = _messages.value + userMsg + streamingPlaceholder
        _isGenerating.value = true

        viewModelScope.launch {
            try {
                val currentPrefs = preferences.value
                val istFormat = java.text.SimpleDateFormat("EEE, dd MMM yyyy hh:mm:ss a", java.util.Locale.ENGLISH).apply {
                    timeZone = java.util.TimeZone.getTimeZone("Asia/Kolkata")
                }
                val istNow = istFormat.format(java.util.Date())
                val snap = telemetryProvider.collectSnapshot(_torchEnabled.value)
                _telemetry.value = snap
                val telemetrySummary =
                    "Location=${currentPrefs.gujaratLocation}, Gujarat, India; LocalTime=$istNow IST; " +
                        "Battery ${snap.batteryPercent}% (${snap.chargeSource}, ${snap.batteryTempC}C), " +
                        "RAM ${snap.ramAvailableMb}/${snap.ramTotalMb}MB free, " +
                        "Storage ${"%.1f".format(snap.storageFreeGb)}/${"%.1f".format(snap.storageTotalGb)}GB free, " +
                        "Network ${snap.networkType}, DeviceLock=${snap.isDeviceSecure}, " +
                        "AppControlActive=${accessibilityConnected.value}"

                val parsed = aiRepository.streamCommandReply(
                    userPrompt = effectivePrompt,
                    attachedImage = image,
                    history = conversationHistory.toList(),
                    mood = currentPrefs.activeMood,
                    persona = currentPrefs.personaStyle,
                    intelligenceMode = currentPrefs.intelligenceMode,
                    activeLocalModelPath = currentPrefs.activeLocalModelPath,
                    activeLocalModelName = currentPrefs.activeLocalModelName,
                    llamafileEndpoint = currentPrefs.llamafileEndpoint,
                    huggingFaceModelId = currentPrefs.huggingFaceCloudModel,
                    memories = currentPrefs.memories.map { it.text },
                    telemetrySummary = telemetrySummary,
                    onPartialText = { partial ->
                        updateAssistantMessage(assistantMsgId) { msg ->
                            msg.copy(text = partial, isStreaming = true)
                        }
                    }
                )

                val finalText = parsed.cleanText.ifBlank {
                    "Directive processed."
                }

                val executedProposals = mutableListOf<DeviceActionProposal>()
                var lockedOrPoweredOff = false
                for ((idx, prop) in parsed.actionProposals.withIndex()) {
                    if (idx > 0) kotlinx.coroutines.delay(650L)
                    if (prop.type == DeviceActionType.ACC_LOCK_SCREEN ||
                        prop.type == DeviceActionType.ACC_POWER_OFF ||
                        prop.type == DeviceActionType.ACC_RESTART
                    ) {
                        lockedOrPoweredOff = true
                    }
                    executedProposals.add(runProposalInternal(prop))
                }

                val primaryProposal = executedProposals.firstOrNull()
                updateAssistantMessage(assistantMsgId) { msg ->
                    msg.copy(
                        text = finalText,
                        actionProposal = primaryProposal,
                        chainedActions = executedProposals,
                        providerLabel = parsed.providerLabel,
                        isStreaming = false,
                        isError = false
                    )
                }

                conversationHistory.add(content("user") { text(effectivePrompt) })
                conversationHistory.add(content("model") { text(finalText) })

                if (lockedOrPoweredOff) {
                    handsFreeSessionActive = false
                    suppressNextAutoListen = true
                }

                if (currentPrefs.autoSpeakEnabled && !lockedOrPoweredOff) {
                    suppressNextAutoListen = false
                    voiceManager.speak(finalText)
                } else if (fromVoice &&
                    handsFreeSessionActive &&
                    currentPrefs.handsFreeContinuousEnabled &&
                    !lockedOrPoweredOff
                ) {
                    kotlinx.coroutines.delay(400L)
                    voiceManager.startListening()
                }
            } catch (e: AiSetupRequiredException) {
                Log.w(TAG, "AI engine setup required: ${e.message}")
                updateAssistantMessage(assistantMsgId) { msg ->
                    msg.copy(
                        text = e.message ?: "Connect an API key or download an Offline GGUF model to begin.",
                        providerLabel = "Setup Required",
                        isStreaming = false,
                        isError = false,
                        requiresSetup = true
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Command timed out after fallback attempt", e)
                updateAssistantMessage(assistantMsgId) { msg ->
                    msg.copy(
                        text = "Neural core request timed out. Check connectivity and try again.",
                        isStreaming = false,
                        isError = true
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to process AI command", e)
                updateAssistantMessage(assistantMsgId) { msg ->
                    msg.copy(
                        text = e.localizedMessage ?: "Failed to communicate with AI engine.",
                        isStreaming = false,
                        isError = true
                    )
                }
            } finally {
                _isGenerating.value = false
            }
        }
    }

    fun executeMessageAction(messageId: String) {
        val target = _messages.value.firstOrNull { it.id == messageId } ?: return
        val proposal = target.actionProposal ?: return
        viewModelScope.launch {
            val updated = runProposalInternal(proposal)
            updateAssistantMessage(messageId) { it.copy(actionProposal = updated) }
            _statusBanner.value = updated.resultNote
        }
    }

    fun executeProtocol(routine: ProtocolRoutine) {
        viewModelScope.launch {
            prefsRepository.setActiveMood(routine.mood)
            if (routine.primaryAction != DeviceActionType.NONE) {
                val res = runProposalInternal(
                    DeviceActionProposal(
                        type = routine.primaryAction,
                        label = routine.primaryAction.label,
                        parameter = routine.actionParam
                    )
                )
                _statusBanner.value = "${routine.title} active • ${res.resultNote ?: routine.mood.label}"
            } else {
                _statusBanner.value = "${routine.title} active (${routine.mood.label})."
            }
        }
    }

    fun toggleTorchDirect() {
        val next = !_torchEnabled.value
        val result = commandDispatcher.setTorch(next)
        if (result.torchState != null) {
            _torchEnabled.value = result.torchState
        }
        _statusBanner.value = result.message
        refreshTelemetry()
    }

    fun generateCustomProtocol(goalInput: String) {
        val goal = goalInput.trim()
        if (goal.isBlank()) return
        _protocolGenState.value = ProtocolGenState.Loading
        viewModelScope.launch {
            try {
                val routine = aiRepository.generateCustomProtocol(goal)
                _protocols.value = listOf(routine) + _protocols.value
                _protocolGenState.value = ProtocolGenState.Success(routine)
                _statusBanner.value = "Protocol '${routine.title}' synthesized."
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Protocol generation timed out", e)
                _protocolGenState.value = ProtocolGenState.Error("Protocol synthesis timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Protocol generation failed", e)
                _protocolGenState.value = ProtocolGenState.Error(
                    e.localizedMessage ?: "Unable to synthesize protocol."
                )
            }
        }
    }

    fun runSentryAudit() {
        val snap = telemetryProvider.collectSnapshot(_torchEnabled.value)
        _telemetry.value = snap
        _auditState.value = AuditUiState.Loading
        viewModelScope.launch {
            try {
                val report = aiRepository.generateSentryAudit(snap)
                _auditState.value = AuditUiState.Success(report)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Sentry audit timed out", e)
                _auditState.value = AuditUiState.Error("Security audit timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Sentry audit failed", e)
                _auditState.value = AuditUiState.Error(
                    e.localizedMessage ?: "Security audit failed."
                )
            }
        }
    }

    private suspend fun runProposalInternal(proposal: DeviceActionProposal): DeviceActionProposal {
        when (proposal.type) {
            DeviceActionType.SWITCH_MOOD_FOCUS -> prefsRepository.setActiveMood(WorkspaceMood.TACTICAL_FOCUS)
            DeviceActionType.SWITCH_MOOD_CODE -> prefsRepository.setActiveMood(WorkspaceMood.DEEP_CODE)
            DeviceActionType.SWITCH_MOOD_SENTRY -> prefsRepository.setActiveMood(WorkspaceMood.SENTRY_GUARD)
            DeviceActionType.SWITCH_MOOD_RELAX -> prefsRepository.setActiveMood(WorkspaceMood.RECOVERY_RELAX)
            DeviceActionType.SET_THEME_MODERN -> applyThemePreset(ThemePreset.MODERN)
            DeviceActionType.SET_THEME_IRON_MAN -> applyThemePreset(ThemePreset.IRON_MAN)
            DeviceActionType.SET_THEME_ULTRON -> applyThemePreset(ThemePreset.ULTRON)
            DeviceActionType.SET_CENTREPIECE_ORB -> setCentrepiece(CentrepieceStyle.PARTICLE_ORB)
            DeviceActionType.SET_CENTREPIECE_REACTOR -> setCentrepiece(CentrepieceStyle.ARC_REACTOR)
            DeviceActionType.SET_COLOR -> {
                val target = proposal.parameter?.lowercase().orEmpty()
                val match = AccentPalette.entries.firstOrNull {
                    it.id.contains(target) || it.label.lowercase().contains(target)
                }
                if (match != null) setAccentPalette(match)
            }
            DeviceActionType.SAVE_MEMORY -> {
                val fact = proposal.parameter.orEmpty()
                if (fact.isNotBlank()) prefsRepository.addMemory(fact)
            }
            DeviceActionType.RUN_DIAGNOSTIC -> refreshTelemetry()
            else -> Unit
        }
        val result = commandDispatcher.execute(proposal)
        if (result.torchState != null) {
            _torchEnabled.value = result.torchState
            refreshTelemetry()
        }
        return proposal.copy(
            executed = result.success,
            resultNote = result.message
        )
    }

    private fun updateAssistantMessage(
        id: String,
        transform: (ChatMessage) -> ChatMessage
    ) {
        _messages.value = _messages.value.map { msg ->
            if (msg.id == id) transform(msg) else msg
        }
    }

    private fun decodeScaledBitmap(uri: Uri): Bitmap {
        val resolver = getApplication<Application>().contentResolver
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(resolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = false
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(resolver, uri)
        }
        val maxDim = 1024
        val width = raw.width
        val height = raw.height
        if (width <= maxDim && height <= maxDim) return raw
        val scale = maxDim.toFloat() / maxOf(width, height).toFloat()
        val targetW = (width * scale).toInt().coerceAtLeast(1)
        val targetH = (height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(raw, targetW, targetH, true)
    }

    override fun onCleared() {
        super.onCleared()
        minoritySensorManager.unregisterAll()
        voiceManager.shutdown()
        cerebroDb.close()
    }

    private fun defaultProtocols(): List<ProtocolRoutine> = listOf(
        ProtocolRoutine(
            id = "proto_movie_night",
            title = "Movie night",
            description = "Dims screen to 30%, aligns calm ambient tone, and prepares media playback.",
            mood = WorkspaceMood.RECOVERY_RELAX,
            steps = listOf(
                "Set screen brightness to 30%",
                "Switch assistant to Ambient Calm",
                "Ready media playback control"
            ),
            primaryAction = DeviceActionType.BRIGHTNESS_30
        ),
        ProtocolRoutine(
            id = "proto_bedtime",
            title = "Bedtime",
            description = "Mutes media volume while keeping alarms/calls active and configures morning alarm.",
            mood = WorkspaceMood.RECOVERY_RELAX,
            steps = listOf(
                "Mute media playback volume",
                "Preserve calls and alarm ringing",
                "Open morning alarm confirmation"
            ),
            primaryAction = DeviceActionType.MUTE_MEDIA
        ),
        ProtocolRoutine(
            id = "proto_vibranium_focus",
            title = "Deep Focus Lock",
            description = "Engages Tactical Focus and launches a 25-minute Android focus timer.",
            mood = WorkspaceMood.TACTICAL_FOCUS,
            steps = listOf(
                "Engage Tactical Focus directive",
                "Launch 25-minute countdown timer",
                "Keep replies concise and actionable"
            ),
            primaryAction = DeviceActionType.SET_TIMER,
            actionParam = "1500"
        ),
        ProtocolRoutine(
            id = "proto_sentry_sweep",
            title = "Perimeter Sentry Sweep",
            description = "Refreshes live hardware, battery, network, and device lock posture.",
            mood = WorkspaceMood.SENTRY_GUARD,
            steps = listOf(
                "Engage Sentry Watch posture",
                "Capture live telemetry snapshot",
                "Prepare Gemini Security Audit"
            ),
            primaryAction = DeviceActionType.RUN_DIAGNOSTIC
        )
    )
}
