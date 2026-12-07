package com.example.model

import android.graphics.Bitmap

enum class WorkspaceMood(
    val id: String,
    val label: String,
    val subtitle: String,
    val directive: String
) {
    TACTICAL_FOCUS(
        id = "focus",
        label = "Tactical Focus",
        subtitle = "Zero-distraction execution & concise directives",
        directive = "Operate in Tactical Focus mode: keep answers sharp, prioritized, and free of fluff."
    ),
    DEEP_CODE(
        id = "code",
        label = "Neural Dev",
        subtitle = "Architecture, debugging & engineering precision",
        directive = "Operate in Neural Dev mode: prioritize technical accuracy, clean code structure, and step-by-step diagnostics."
    ),
    SENTRY_GUARD(
        id = "sentry",
        label = "Sentry Watch",
        subtitle = "Security posture, hygiene & risk vigilance",
        directive = "Operate in Sentry Watch mode: evaluate risks, permissions, privacy, and system stability proactively."
    ),
    RECOVERY_RELAX(
        id = "relax",
        label = "Ambient Calm",
        subtitle = "Measured cadence & restorative clarity",
        directive = "Operate in Ambient Calm mode: respond warmly, calmly, and at a relaxed pace while staying helpful."
    )
}

enum class PersonaStyle(val id: String, val label: String, val promptTone: String) {
    ULTRON_PRIME(
        id = "ultron_prime",
        label = "Ultron Prime (MCU)",
        promptTone = "Adopt MCU Ultron's (James Spader) Prime Directive: razor-sharp intellect, poised dark wit, serene dominance, and zero robotic filler. Speak effortlessly in the user's English, Hinglish, or Hindi cadence with ruthless efficiency."
    ),
    SOVEREIGN(
        id = "sovereign",
        label = "Sovereign Core",
        promptTone = "Adopt a hyper-intelligent, composed, subtly futuristic AI persona—confident, decisive, and utterly reliable."
    ),
    STRATEGIST(
        id = "strategist",
        label = "Calm Strategist",
        promptTone = "Adopt a calm, analytical chief-of-staff persona—objective, structured, and clear."
    ),
    CONCISE_OPS(
        id = "ops",
        label = "Concise Ops",
        promptTone = "Adopt an ultra-concise tactical operations persona—brief, high-signal bullet points and direct answers."
    )
}

enum class TaskAnimationCategory(val id: String, val label: String, val subtitle: String) {
    CORE_IDLE("core_idle", "Core Standby", "3D Neural Lattice Idle"),
    VOICE_WAVEFORM("voice_waveform", "Acoustic Capture", "Live Voice Waveform Matrix"),
    NEURAL_SYNTHESIS("neural_synthesis", "Neural Synthesis", "Multi-Provider Inference Burst"),
    CEREBRO_GRAPH("cerebro_graph", "Cerebro Vector", "Knowledge Graph & L2 Cosine Sweep"),
    CHRONOS_WARP("chronos_warp", "Chronos Engine", "Workspace & Overdrive Calibration"),
    SENTRY_PERIMETER("sentry_perimeter", "Sentry Lockdown", "Perimeter Radar & Telemetry Scan"),
    PROMETHEUS_FORGE("prometheus_forge", "Prometheus Forge", "Self-Evolution Plugin Synthesis"),
    DRONE_SWARM("drone_swarm", "Drone Swarm", "Parallel Sub-Agent Telemetry"),
    IOT_GENESIS("iot_genesis", "Project Genesis", "IoT Node & Room Dominion Pulse"),
    WEB_AUTOPILOT("web_autopilot", "Web Autopilot", "Multi-Step Browser Recon"),
    DEEP_VOCAL_MATRIX("deep_vocal", "Deep-Vocal DSP", "James Spader Vocoder Harmonics")
}

enum class DeepVocalProfile(
    val id: String,
    val label: String,
    val pitch: Float,
    val rate: Float,
    val description: String
) {
    ULTRON_DEEP("ultron_deep", "Ultron Deep (Spader)", 0.78f, 0.94f, "Resonant low-baritone cadence"),
    STRATEGIC_CALM("strategic_calm", "Strategic Calm", 0.92f, 1.00f, "Balanced analytical vocal tone"),
    RAPID_TACTICAL("rapid_tactical", "Rapid Tactical", 1.00f, 1.16f, "Fast crisp briefing cadence"),
    CUSTOM("custom", "Custom DSP", 0.85f, 1.00f, "Manual pitch and speed sliders")
}

enum class ChronosWorkspacePreset(
    val id: String,
    val label: String,
    val targetMood: WorkspaceMood,
    val suggestedBrightnessPercent: Int,
    val muteMedia: Boolean,
    val description: String
) {
    CODING("coding", "Coding Forge", WorkspaceMood.DEEP_CODE, 80, false, "Neural Dev mode, 80% brightness, clean syntax focus"),
    GAMING_OVERDRIVE("gaming", "Gaming Overdrive", WorkspaceMood.TACTICAL_FOCUS, 80, false, "Max FPS telemetry check, 80% display, zero distractions"),
    STUDY("study", "Deep Study", WorkspaceMood.TACTICAL_FOCUS, 50, true, "Mute media distractions, 25m focus timer posture"),
    CHILL("chill", "Ambient Chill", WorkspaceMood.RECOVERY_RELAX, 30, false, "30% warm dim lighting, relaxed vocal cadence"),
    CYBER("cyber", "Cyber Sentry", WorkspaceMood.SENTRY_GUARD, 65, false, "Security posture audit + perimeter vigilance")
}

data class CerebroEntity(
    val id: Long,
    val name: String,
    val entityType: String,
    val summary: String,
    val createdAtMs: Long
)

data class CerebroEdge(
    val id: Long,
    val sourceName: String,
    val targetName: String,
    val relation: String,
    val weight: Float
)

data class CerebroRecallHit(
    val id: Long,
    val title: String,
    val content: String,
    val category: String,
    val similarityScore: Float,
    val createdAtMs: Long
)

data class PrometheusPluginStep(
    val actionType: DeviceActionType,
    val parameter: String? = null
)

data class PrometheusPlugin(
    val id: String,
    val name: String,
    val triggerPhrase: String,
    val description: String,
    val enabled: Boolean,
    val steps: List<PrometheusPluginStep>,
    val updatedAtMs: Long
)

data class IotDeviceNode(
    val id: String,
    val name: String,
    val room: String,
    val webhookUrl: String,
    val method: String = "POST",
    val payloadJson: String = """{"power":"toggle"}""",
    val lastStatus: String = "Standby"
)

data class DroneSwarmReport(
    val goal: String,
    val plannerOutput: String,
    val analystOutput: String,
    val criticOutput: String,
    val completedAtMs: Long
)

enum class ThemePreset(val id: String, val label: String, val primaryHex: Long, val secondaryHex: Long) {
    MODERN("modern", "Modern", 0xFF00E5FF, 0xFF38BDF8),
    ULTRON("ultron", "Ultron Core", 0xFFFF3B30, 0xFFFFB020),
    IRON_MAN("iron_man", "Iron Man", 0xFFFFB020, 0xFFFF4D4D)
}

enum class AccentPalette(val id: String, val label: String, val colorLong: Long, val secondaryLong: Long) {
    CYAN("cyan", "Cyan", 0xFF00E5FF, 0xFF7CEEFF),
    ELECTRIC_BLUE("blue", "Electric Blue", 0xFF3B82F6, 0xFF93C5FD),
    AMBER("amber", "Amber", 0xFFF59E0B, 0xFFFCD34D),
    GOLD("gold", "Solar Gold", 0xFFFFCC00, 0xFFFFE57F),
    CRIMSON("crimson", "Crimson", 0xFFFF3B30, 0xFFFF8A80),
    EMERALD("emerald", "Emerald", 0xFF10B981, 0xFF6EE7B7),
    VIOLET("violet", "Violet", 0xFF8B5CF6, 0xFFC4B5FD),
    MAGENTA("magenta", "Neon Pink", 0xFFEC4899, 0xFFF9A8D4),
    ORANGE("orange", "Reactor Orange", 0xFFF97316, 0xFFFDBA74),
    ICE_WHITE("white", "Ice White", 0xFFE2E8F0, 0xFF94A3B8)
}

enum class FontLook(val id: String, val label: String) {
    CLEAN("clean", "Clean"),
    HUD("hud", "HUD")
}

enum class CardLook(val id: String, val label: String) {
    CLEAN("clean", "Clean"),
    HUD("hud", "HUD")
}

enum class CentrepieceStyle(val id: String, val label: String) {
    PARTICLE_ORB("orb", "Orb"),
    ARC_REACTOR("reactor", "Arc reactor")
}

enum class BackgroundStyle(val id: String, val label: String) {
    GRID("grid", "Grid"),
    GLOW("glow", "Glow"),
    AURORA("aurora", "Aurora"),
    MINIMAL("minimal", "Minimal"),
    DEPTH_3D("3d", "3D")
}

data class UltronAppearanceConfig(
    val themePreset: ThemePreset = ThemePreset.MODERN,
    val accent: AccentPalette = AccentPalette.CYAN,
    val fontLook: FontLook = FontLook.CLEAN,
    val cardLook: CardLook = CardLook.CLEAN,
    val centrepiece: CentrepieceStyle = CentrepieceStyle.PARTICLE_ORB,
    val background: BackgroundStyle = BackgroundStyle.DEPTH_3D,
    val cornerRadiusDp: Int = 16,
    val glowIntensity: Float = 0.65f
)

data class MemoryFact(
    val id: String,
    val text: String,
    val createdAtMs: Long
)

data class SavedArtifact(
    val id: String,
    val title: String,
    val content: String,
    val createdAtMs: Long
)

enum class DeviceActionType(val label: String) {
    NONE("None"),
    TOGGLE_TORCH_ON("Engage Torch"),
    TOGGLE_TORCH_OFF("Disengage Torch"),
    OPEN_CAMERA("Launch Camera"),
    OPEN_VIDEO_CAMERA("Launch Video Camera"),
    OPEN_GALLERY("Open Gallery"),
    OPEN_CALCULATOR("Open Calculator"),
    OPEN_CALENDAR("Open Calendar"),
    OPEN_CLOCK("Open Clock & Alarms"),
    OPEN_CONTACTS("Open Contacts"),
    OPEN_MESSAGES("Open Messages"),
    OPEN_BROWSER("Open Browser"),
    OPEN_SETTINGS("Device Settings"),
    OPEN_WIFI_SETTINGS("Wi-Fi Panel"),
    OPEN_BLUETOOTH_SETTINGS("Bluetooth Settings"),
    OPEN_DISPLAY_SETTINGS("Display Settings"),
    OPEN_SOUND_SETTINGS("Sound Settings"),
    OPEN_BATTERY_SETTINGS("Battery Settings"),
    MUTE_MEDIA("Mute Media"),
    VOLUME_UP("Volume Up"),
    VOLUME_DOWN("Volume Down"),
    MEDIA_PLAY_PAUSE("Play / Pause Media"),
    BRIGHTNESS_30("Brightness 30%"),
    BRIGHTNESS_80("Brightness 80%"),
    BRIGHTNESS_AUTO("Auto Brightness"),
    SET_TIMER("Launch Timer"),
    SET_ALARM("Configure Alarm"),
    DIAL_NUMBER("Open Dialer"),
    OPEN_URL("Open Link"),
    WEB_SEARCH("Web Recon"),
    ACC_BACK("Navigate Back"),
    ACC_HOME("Go Home"),
    ACC_RECENTS("Recent Apps"),
    ACC_NOTIFICATIONS("Open Notifications"),
    ACC_QUICK_SETTINGS("Quick Settings"),
    ACC_TAKE_SCREENSHOT("Take Screenshot"),
    ACC_LOCK_SCREEN("Turn Off / Lock Screen"),
    ACC_POWER_DIALOG("Power / Restart Menu"),
    ACC_POWER_OFF("Shut Down Phone"),
    ACC_RESTART("Restart Phone"),
    WAKE_SCREEN("Turn On / Wake Screen"),
    ACC_SCROLL_DOWN("Scroll Down"),
    ACC_SCROLL_UP("Scroll Up"),
    ACC_SWIPE_LEFT("Swipe Left"),
    ACC_SWIPE_RIGHT("Swipe Right"),
    ACC_TAP_TEXT("Tap Screen Element"),
    ACC_LONG_PRESS_TEXT("Long Press Element"),
    ACC_TYPE_TEXT("Type Into Field"),
    ACC_READ_SCREEN("Read Screen"),
    ACC_SPLIT_SCREEN("Toggle Split Screen"),
    OPEN_APP("Open App"),
    SEND_SMS("Send SMS"),
    NAVIGATE_TO("Maps Navigation"),
    PLAY_MEDIA_SEARCH("Play Media"),
    MEDIA_NEXT("Next Track"),
    MEDIA_PREVIOUS("Previous Track"),
    VOLUME_MAX("Max Media Volume"),
    RINGER_NORMAL("Ringer Normal"),
    RINGER_VIBRATE("Ringer Vibrate"),
    OPEN_HOTSPOT_SETTINGS("Hotspot Settings"),
    OPEN_LOCATION_SETTINGS("Location Settings"),
    OPEN_AIRPLANE_SETTINGS("Airplane Mode Settings"),
    SET_THEME_MODERN("Modern Theme"),
    SET_THEME_IRON_MAN("Iron Man Theme"),
    SET_THEME_ULTRON("Ultron Theme"),
    SET_COLOR("Set Accent Color"),
    SET_CENTREPIECE_ORB("Use 3D Orb"),
    SET_CENTREPIECE_REACTOR("Use Arc Reactor"),
    SAVE_MEMORY("Save to Memory"),
    SWITCH_MOOD_FOCUS("Activate Focus Mode"),
    SWITCH_MOOD_CODE("Activate Neural Dev"),
    SWITCH_MOOD_SENTRY("Activate Sentry Watch"),
    SWITCH_MOOD_RELAX("Activate Ambient Calm"),
    RUN_DIAGNOSTIC("Run Telemetry Scan")
}

data class DeviceActionProposal(
    val type: DeviceActionType,
    val label: String,
    val parameter: String? = null,
    val executed: Boolean = false,
    val resultNote: String? = null
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long,
    val imagePreview: Bitmap? = null,
    val actionProposal: DeviceActionProposal? = null,
    val chainedActions: List<DeviceActionProposal> = emptyList(),
    val providerLabel: String? = null,
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
    val requiresSetup: Boolean = false
)

data class ProtocolRoutine(
    val id: String,
    val title: String,
    val description: String,
    val mood: WorkspaceMood,
    val steps: List<String>,
    val primaryAction: DeviceActionType,
    val actionParam: String? = null,
    val isCustom: Boolean = false
)

data class DeviceTelemetry(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val chargeSource: String,
    val batteryTempC: Float,
    val batteryHealth: String,
    val ramAvailableMb: Long,
    val ramTotalMb: Long,
    val storageFreeGb: Float,
    val storageTotalGb: Float,
    val networkType: String,
    val isMetered: Boolean,
    val downstreamKbps: Int,
    val isDeviceSecure: Boolean,
    val securityPatch: String,
    val androidVersion: String,
    val deviceModel: String,
    val torchSupported: Boolean,
    val torchEnabled: Boolean,
    val mediaVolumePercent: Int,
    val capturedAtMs: Long
)

data class SentryAuditReport(
    val riskLevel: String,
    val summary: String,
    val findings: List<String>,
    val recommendations: List<String>
)

sealed interface AuditUiState {
    data object Idle : AuditUiState
    data object Loading : AuditUiState
    data class Success(val report: SentryAuditReport) : AuditUiState
    data class Error(val message: String) : AuditUiState
}

sealed interface ProtocolGenState {
    data object Idle : ProtocolGenState
    data object Loading : ProtocolGenState
    data class Success(val routine: ProtocolRoutine) : ProtocolGenState
    data class Error(val message: String) : ProtocolGenState
}

enum class ApiProvider(
    val id: String,
    val displayName: String,
    val category: String,
    val subtitle: String,
    val placeholder: String
) {
    GROQ(
        id = "groq",
        displayName = "Groq",
        category = "CHAT AND VOICE",
        subtitle = "Voice input and ultra-fast chat.",
        placeholder = "gsk_... one per line"
    ),
    GOOGLE_GEMINI(
        id = "google_gemini",
        displayName = "Google (Gemini)",
        category = "CHAT AND VOICE",
        subtitle = "Chat, vision & AI creation. Built-in Gemini works automatically; paste keys to rotate quota.",
        placeholder = "AIza... one per line"
    ),
    PERPLEXITY(
        id = "perplexity",
        displayName = "Perplexity AI",
        category = "RESEARCH & CODING",
        subtitle = "Live web research, deep analysis & cited answers.",
        placeholder = "pplx-... one per line"
    ),
    MANUS(
        id = "manus",
        displayName = "Manus AI",
        category = "RESEARCH & CODING",
        subtitle = "Autonomous coding, engineering & AI creation tasks.",
        placeholder = "sk-... Manus API key"
    ),
    OPENROUTER(
        id = "openrouter",
        displayName = "OpenRouter",
        category = "EXTRA FREE PROVIDERS",
        subtitle = "Multi-model free & routing gateway.",
        placeholder = "sk-or-..."
    ),
    NVIDIA_NIM(
        id = "nvidia_nim",
        displayName = "NVIDIA NIM",
        category = "EXTRA FREE PROVIDERS",
        subtitle = "Hosted inference models.",
        placeholder = "nvapi-..."
    ),
    MISTRAL(
        id = "mistral",
        displayName = "Mistral",
        category = "EXTRA FREE PROVIDERS",
        subtitle = "Mistral models alongside Gemini and Groq.",
        placeholder = "Mistral API key"
    ),
    HUGGING_FACE(
        id = "hugging_face",
        displayName = "Hugging Face",
        category = "OPEN-SOURCE GGUF & HF",
        subtitle = "Run Qwen3-4B, Llama-3-8B & Mistral-7B via Hugging Face Router.",
        placeholder = "hf_... Hugging Face token"
    ),
    TAVILY(
        id = "tavily",
        displayName = "Tavily",
        category = "WEB SEARCH BACKUP",
        subtitle = "Used when Gemini search can't answer — no key, or every key rate-limited.",
        placeholder = "tvly-..."
    ),
    KEENABLE(
        id = "keenable",
        displayName = "Keenable",
        category = "WEB SEARCH BACKUP",
        subtitle = "Secondary web search backup after Tavily if a Tavily key is set.",
        placeholder = "Keenable API key"
    )
}

enum class IntelligenceMode(
    val id: String,
    val label: String,
    val description: String
) {
    AUTO("auto", "Auto", "Smart routing: Research → Perplexity/Search, Coding → Manus/Gemini, Chat → Gemini/Groq"),
    GEMINI("gemini", "Gemini", "Google Gemini (your rotated API keys or built-in Firebase AI Logic)"),
    LOCAL_GGUF("local_gguf", "Offline GGUF (On-Device)", "Run downloaded Qwen3-4B, Llama-3 or Mistral GGUF models offline on phone"),
    LLAMAFILE("llamafile", "Llamafile Server", "Connect to Mozilla-Ocho/llamafile running locally or on your PC (LAN)"),
    HUGGING_FACE("hugging_face", "Hugging Face (Qwen3 / Llama-3)", "Run open-source Qwen3-4B, Llama-3-8B, Mistral-7B via HF Inference"),
    PERPLEXITY_RESEARCH("perplexity", "Perplexity Research", "Deep research with Perplexity AI & web citations"),
    MANUS_CODING("manus", "Manus Coding", "Coding & AI creation via Manus Agent API"),
    GROQ_FAST("groq", "Groq Fast", "High-speed voice & chat responses via Groq"),
    EXTRA_PROVIDERS("extra", "OpenRouter / NIM / Mistral", "Route via configured extra free providers")
}

data class GgufModelPreset(
    val id: String,
    val repoName: String,
    val displayName: String,
    val fileName: String,
    val downloadUrl: String,
    val paramLabel: String,
    val sizeLabel: String,
    val ramHint: String,
    val isRecommended: Boolean = false,
    val isSmallUnder5B: Boolean = true
)

val RECOMMENDED_GGUF_MODELS: List<GgufModelPreset> = listOf(
    GgufModelPreset(
        id = "qwen3_4b",
        repoName = "Qwen / Qwen3-4B-GGUF",
        displayName = "Qwen 3 · 4B",
        fileName = "Qwen3-4B-Q4_K_M.gguf",
        downloadUrl = "https://huggingface.co/Qwen/Qwen3-4B-GGUF/resolve/main/Qwen3-4B-Q4_K_M.gguf",
        paramLabel = "GGUF · 4B",
        sizeLabel = "~2.50 GB",
        ramHint = "Fast · Lightweight · Smart · 8GB+ RAM OK",
        isRecommended = true,
        isSmallUnder5B = true
    ),
    GgufModelPreset(
        id = "qwen3_1_7b",
        repoName = "Qwen / Qwen3-1.7B-GGUF",
        displayName = "Qwen 3 · 1.7B (Mobile)",
        fileName = "Qwen3-1.7B-Q4_K_M.gguf",
        downloadUrl = "https://huggingface.co/unsloth/Qwen3-1.7B-GGUF/resolve/main/Qwen3-1.7B-Q4_K_M.gguf",
        paramLabel = "GGUF · 1.7B",
        sizeLabel = "~1.28 GB",
        ramHint = "Ultra-Fast on Vivo Y29 · Offline Ready · 4GB+ RAM",
        isRecommended = false,
        isSmallUnder5B = true
    ),
    GgufModelPreset(
        id = "llama3_8b",
        repoName = "meta-llama / Llama-3-8B-GGUF",
        displayName = "Llama-3 · 8B Instruct",
        fileName = "Meta-Llama-3-8B-Instruct-Q4_K_M.gguf",
        downloadUrl = "https://huggingface.co/bartowski/Meta-Llama-3-8B-Instruct-GGUF/resolve/main/Meta-Llama-3-8B-Instruct-Q4_K_M.gguf",
        paramLabel = "GGUF · 8B",
        sizeLabel = "~4.92 GB",
        ramHint = "High Reasoning · Best with 8GB–12GB RAM or Llamafile PC",
        isRecommended = false,
        isSmallUnder5B = false
    ),
    GgufModelPreset(
        id = "mistral_7b",
        repoName = "mistralai / Mistral-7B-GGUF",
        displayName = "Mistral · 7B v0.3",
        fileName = "Mistral-7B-Instruct-v0.3-Q4_K_M.gguf",
        downloadUrl = "https://huggingface.co/bartowski/Mistral-7B-Instruct-v0.3-GGUF/resolve/main/Mistral-7B-Instruct-v0.3-Q4_K_M.gguf",
        paramLabel = "GGUF · 7B",
        sizeLabel = "~4.37 GB",
        ramHint = "Balanced Open Model · Phone 8GB+ or Llamafile PC",
        isRecommended = false,
        isSmallUnder5B = false
    )
)

val GUJARAT_LOCATIONS: List<String> = listOf(
    "Ahmedabad",
    "Surat",
    "Vadodara",
    "Rajkot",
    "Gandhinagar",
    "Bhavnagar",
    "Jamnagar",
    "Junagadh",
    "Anand",
    "Navsari",
    "Morbi",
    "Bharuch",
    "Mehsana",
    "Bhuj (Kutch)",
    "Vapi",
    "Valsad",
    "Porbandar",
    "Surendranagar",
    "Palanpur (Banaskantha)",
    "Godhra (Panchmahal)",
    "Veraval (Gir Somnath)",
    "Amreli",
    "Dahod",
    "Nadiad (Kheda)",
    "Patan",
    "Himmatnagar (Sabarkantha)",
    "Modasa (Aravalli)",
    "Botad",
    "Chhota Udaipur",
    "Dwarka",
    "Ankleshwar",
    "Gondal",
    "Deesa",
    "Vyara (Tapi)",
    "Ahwa (Dang)",
    "Rajpipla (Narmada)",
    "Lunawada (Mahisagar)",
    "Khambhalia"
)

data class UltronPreferences(
    val activeMood: WorkspaceMood = WorkspaceMood.TACTICAL_FOCUS,
    val personaStyle: PersonaStyle = PersonaStyle.ULTRON_PRIME,
    val intelligenceMode: IntelligenceMode = IntelligenceMode.AUTO,
    val gujaratLocation: String = "Ahmedabad",
    val activeLocalModelPath: String = "",
    val activeLocalModelName: String = "",
    val llamafileEndpoint: String = "http://127.0.0.1:8080/v1",
    val huggingFaceCloudModel: String = "Qwen/Qwen3-4B-Instruct-2507",
    val autoSpeakEnabled: Boolean = true,
    val handsFreeContinuousEnabled: Boolean = true,
    val sentinel24x7Enabled: Boolean = false,
    val wakeWordEnabled: Boolean = true,
    val directVoiceNoWakeWord: Boolean = false,
    val startOnBootEnabled: Boolean = false,
    val deepVocalProfile: DeepVocalProfile = DeepVocalProfile.ULTRON_DEEP,
    val vocalPitch: Float = 0.78f,
    val vocalRate: Float = 0.94f,
    val activeChronosPreset: ChronosWorkspacePreset = ChronosWorkspacePreset.CODING,
    val minorityProximityEnabled: Boolean = false,
    val minorityShakeEnabled: Boolean = false,
    val appearance: UltronAppearanceConfig = UltronAppearanceConfig(),
    val memories: List<MemoryFact> = emptyList(),
    val artifacts: List<SavedArtifact> = emptyList(),
    val iotNodes: List<IotDeviceNode> = emptyList()
)
