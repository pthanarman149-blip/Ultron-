package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.ApiProvider
import com.example.model.DeviceActionProposal
import com.example.model.DeviceActionType
import com.example.model.DeviceTelemetry
import com.example.model.IntelligenceMode
import com.example.model.PersonaStyle
import com.example.model.ProtocolRoutine
import com.example.model.SentryAuditReport
import com.example.model.WorkspaceMood
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "UltronAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class AiSetupRequiredException(message: String) : IllegalStateException(message)

data class ParsedAssistantReply(
    val cleanText: String,
    val actionProposals: List<DeviceActionProposal>,
    val providerLabel: String? = null
) {
    val actionProposal: DeviceActionProposal?
        get() = actionProposals.firstOrNull()
}

class UltronAiRepository(
    private val routerClient: ProviderRouterClient? = null,
    private val localGgufManager: LocalGgufManager? = null
) {

    private fun isFirebaseInitialized(): Boolean {
        return try {
            FirebaseApp.getInstance()
            true
        } catch (_: IllegalStateException) {
            false
        }
    }

    private val auditSchema = Schema.obj(
        properties = mapOf(
            "riskLevel" to Schema.enumeration(
                values = listOf("NOMINAL", "ELEVATED", "ATTENTION"),
                description = "Overall device health and security posture level"
            ),
            "summary" to Schema.string(description = "Two-sentence tactical summary of the device telemetry"),
            "findings" to Schema.array(
                items = Schema.string(),
                description = "Key observations derived strictly from the provided telemetry"
            ),
            "recommendations" to Schema.array(
                items = Schema.string(),
                description = "Concrete, practical Android actions the user can take"
            )
        )
    )

    private val protocolSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short 2 to 4 word codename for the protocol"),
            "description" to Schema.string(description = "One-sentence summary of what the protocol achieves"),
            "moodId" to Schema.enumeration(
                values = listOf("focus", "code", "sentry", "relax"),
                description = "Best matching workspace mood ID"
            ),
            "steps" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 concise execution steps"
            ),
            "actionType" to Schema.enumeration(
                values = listOf(
                    "SET_TIMER",
                    "SET_ALARM",
                    "OPEN_WIFI_SETTINGS",
                    "OPEN_BLUETOOTH_SETTINGS",
                    "OPEN_DISPLAY_SETTINGS",
                    "OPEN_SOUND_SETTINGS",
                    "TOGGLE_TORCH_ON",
                    "RUN_DIAGNOSTIC",
                    "NONE"
                ),
                description = "Most useful Android system action to pair with this protocol"
            ),
            "actionParam" to Schema.string(
                description = "Optional parameter such as seconds for SET_TIMER (e.g. 1500) or HH:MM for SET_ALARM",
                nullable = true
            )
        ),
        optionalProperties = listOf("actionParam")
    )

    private fun auditConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = auditSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun protocolConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = protocolSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryAuditModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = auditConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text("You are Ultron Sentry, an objective Android security and telemetry analyst. Base all findings strictly on the live telemetry JSON provided.")
            }
        )
    }

    private val fallbackAuditModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = auditConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text("You are Ultron Sentry, an objective Android security and telemetry analyst. Base all findings strictly on the live telemetry JSON provided.")
            }
        )
    }

    private val primaryProtocolModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = protocolConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text("You are Ultron Workspace Architect. Generate practical Android workflow protocols mapped to real Android capabilities.")
            }
        )
    }

    private val fallbackProtocolModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = protocolConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text("You are Ultron Workspace Architect. Generate practical Android workflow protocols mapped to real Android capabilities.")
            }
        )
    }

    private fun buildCommandSystemInstruction(
        mood: WorkspaceMood,
        persona: PersonaStyle,
        memories: List<String>,
        telemetrySummary: String
    ): String = buildString {
        appendLine("You are ULTRON AI, an autonomous voice-first personal intelligence running 24/7 on Android.")
        appendLine(persona.promptTone)
        appendLine(mood.directive)
        appendLine("Respond in the same language the user uses (English, Hinglish, Urdu, or Hindi) naturally and clearly.")
        if (memories.isNotEmpty()) {
            appendLine("Persistent user facts to remember before replying:")
            memories.forEach { appendLine("- $it") }
        }
        appendLine("Current live Android telemetry snapshot: $telemetrySummary")
        appendLine("You have direct Android phone, power, app, accessibility, media, navigation, appearance, and memory control. Whenever the user asks to perform actions, confirm briefly in 1 short sentence (ideal for voice TTS) and append one or more directive tags at the very end in exact execution order:")
        appendLine("[ACTION:WAKE_SCREEN]")
        appendLine("[ACTION:ACC_LOCK_SCREEN]")
        appendLine("[ACTION:ACC_POWER_DIALOG]")
        appendLine("[ACTION:ACC_POWER_OFF]")
        appendLine("[ACTION:ACC_RESTART]")
        appendLine("[ACTION:OPEN_APP:<app_name_e.g._WhatsApp_YouTube_Instagram_Chrome_Maps_Spotify_Gmail>]")
        appendLine("[ACTION:OPEN_CAMERA]")
        appendLine("[ACTION:OPEN_VIDEO_CAMERA]")
        appendLine("[ACTION:OPEN_GALLERY]")
        appendLine("[ACTION:OPEN_CALCULATOR]")
        appendLine("[ACTION:OPEN_CALENDAR]")
        appendLine("[ACTION:OPEN_CLOCK]")
        appendLine("[ACTION:OPEN_CONTACTS]")
        appendLine("[ACTION:OPEN_MESSAGES]")
        appendLine("[ACTION:OPEN_BROWSER]")
        appendLine("[ACTION:OPEN_SETTINGS]")
        appendLine("[ACTION:OPEN_WIFI_SETTINGS]")
        appendLine("[ACTION:OPEN_BLUETOOTH_SETTINGS]")
        appendLine("[ACTION:OPEN_DISPLAY_SETTINGS]")
        appendLine("[ACTION:OPEN_SOUND_SETTINGS]")
        appendLine("[ACTION:OPEN_BATTERY_SETTINGS]")
        appendLine("[ACTION:OPEN_HOTSPOT_SETTINGS]")
        appendLine("[ACTION:OPEN_LOCATION_SETTINGS]")
        appendLine("[ACTION:OPEN_AIRPLANE_SETTINGS]")
        appendLine("[ACTION:TOGGLE_TORCH_ON]")
        appendLine("[ACTION:TOGGLE_TORCH_OFF]")
        appendLine("[ACTION:MUTE_MEDIA]")
        appendLine("[ACTION:VOLUME_UP]")
        appendLine("[ACTION:VOLUME_DOWN]")
        appendLine("[ACTION:VOLUME_MAX]")
        appendLine("[ACTION:MEDIA_PLAY_PAUSE]")
        appendLine("[ACTION:MEDIA_NEXT]")
        appendLine("[ACTION:MEDIA_PREVIOUS]")
        appendLine("[ACTION:RINGER_NORMAL]")
        appendLine("[ACTION:RINGER_VIBRATE]")
        appendLine("[ACTION:BRIGHTNESS_30]")
        appendLine("[ACTION:BRIGHTNESS_80]")
        appendLine("[ACTION:BRIGHTNESS_AUTO]")
        appendLine("[ACTION:SET_TIMER:<seconds>]")
        appendLine("[ACTION:SET_ALARM:<HH:MM>]")
        appendLine("[ACTION:DIAL_NUMBER:<phone_number_or_empty>]")
        appendLine("[ACTION:SEND_SMS:<number_or_empty|message_body>]")
        appendLine("[ACTION:NAVIGATE_TO:<place_or_address>]")
        appendLine("[ACTION:PLAY_MEDIA_SEARCH:<song_or_video_name>]")
        appendLine("[ACTION:OPEN_URL:<https_url>]")
        appendLine("[ACTION:WEB_SEARCH:<query>]")
        appendLine("[ACTION:ACC_BACK]")
        appendLine("[ACTION:ACC_HOME]")
        appendLine("[ACTION:ACC_RECENTS]")
        appendLine("[ACTION:ACC_NOTIFICATIONS]")
        appendLine("[ACTION:ACC_QUICK_SETTINGS]")
        appendLine("[ACTION:ACC_TAKE_SCREENSHOT]")
        appendLine("[ACTION:ACC_SPLIT_SCREEN]")
        appendLine("[ACTION:ACC_SCROLL_DOWN]")
        appendLine("[ACTION:ACC_SCROLL_UP]")
        appendLine("[ACTION:ACC_SWIPE_LEFT]")
        appendLine("[ACTION:ACC_SWIPE_RIGHT]")
        appendLine("[ACTION:ACC_TAP_TEXT:<button_or_item_label>]")
        appendLine("[ACTION:ACC_LONG_PRESS_TEXT:<button_or_item_label>]")
        appendLine("[ACTION:ACC_TYPE_TEXT:<text_to_type>]")
        appendLine("[ACTION:ACC_READ_SCREEN]")
        appendLine("[ACTION:SET_THEME_MODERN]")
        appendLine("[ACTION:SET_THEME_IRON_MAN]")
        appendLine("[ACTION:SET_THEME_ULTRON]")
        appendLine("[ACTION:SET_COLOR:<cyan|blue|amber|gold|crimson|emerald|violet|magenta|orange|white>]")
        appendLine("[ACTION:SET_CENTREPIECE_ORB]")
        appendLine("[ACTION:SET_CENTREPIECE_REACTOR]")
        appendLine("[ACTION:SAVE_MEMORY:<fact_to_remember>]")
        appendLine("[ACTION:SWITCH_MOOD_FOCUS]")
        appendLine("[ACTION:SWITCH_MOOD_CODE]")
        appendLine("[ACTION:SWITCH_MOOD_SENTRY]")
        appendLine("[ACTION:SWITCH_MOOD_RELAX]")
        appendLine("[ACTION:RUN_DIAGNOSTIC]")
        appendLine("You can chain multiple [ACTION:...] tags for multi-step voice commands (e.g. [ACTION:OPEN_APP:WhatsApp] then [ACTION:ACC_TAP_TEXT:Search] then [ACTION:ACC_TYPE_TEXT:Hello]).")
        appendLine("Power guidance: Use WAKE_SCREEN to turn on/wake the display, ACC_LOCK_SCREEN to turn off/lock the screen, ACC_POWER_OFF to open the power menu and shut down, and ACC_RESTART to open the power menu and restart.")
        appendLine("For YouTube search, use [ACTION:OPEN_URL:https://www.youtube.com/results?search_query=<query>]. Never claim you lack permission when an action tag applies.")
    }

    private fun buildCompactLocalSystemInstruction(
        mood: WorkspaceMood,
        persona: PersonaStyle,
        memories: List<String>
    ): String = buildString {
        append("You are ULTRON AI on Android. ")
        append(persona.promptTone).append(' ')
        append(mood.directive).append(' ')
        append("Reply concisely and helpfully in the user's language (English/Hinglish/Hindi). ")
        if (memories.isNotEmpty()) {
            append("Memory: ").append(memories.take(3).joinToString("; ")).append(". ")
        }
        append("If the user requests a phone action, append one tag at the end such as [ACTION:TOGGLE_TORCH_ON], [ACTION:TOGGLE_TORCH_OFF], [ACTION:OPEN_CAMERA], [ACTION:OPEN_APP:<name>], [ACTION:OPEN_WIFI_SETTINGS], [ACTION:VOLUME_UP], [ACTION:VOLUME_DOWN], or [ACTION:WEB_SEARCH:<query>].")
    }

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        instruction: String
    ): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(instruction) }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamCommandReply(
        userPrompt: String,
        attachedImage: Bitmap?,
        history: List<Content>,
        mood: WorkspaceMood,
        persona: PersonaStyle,
        intelligenceMode: IntelligenceMode = IntelligenceMode.AUTO,
        activeLocalModelPath: String = "",
        activeLocalModelName: String = "",
        llamafileEndpoint: String = "http://127.0.0.1:8080/v1",
        huggingFaceModelId: String = "Qwen/Qwen3-4B-Instruct-2507",
        memories: List<String> = emptyList(),
        telemetrySummary: String,
        onPartialText: (String) -> Unit
    ): ParsedAssistantReply {
        val systemInstruction = buildCommandSystemInstruction(
            mood = mood,
            persona = persona,
            memories = memories,
            telemetrySummary = telemetrySummary
        )

        val compactLocalInstruction = buildCompactLocalSystemInstruction(
            mood = mood,
            persona = persona,
            memories = memories
        )

        val resolvedLocalModel = if (localGgufManager != null) {
            val installed = localGgufManager.installedModels.value
            val exact = if (activeLocalModelPath.isNotBlank() && java.io.File(activeLocalModelPath).exists()) {
                activeLocalModelPath to activeLocalModelName.ifBlank { java.io.File(activeLocalModelPath).name }
            } else {
                val first = installed.firstOrNull()
                if (first != null) first.absolutePath to first.fileName else null
            }
            exact
        } else {
            null
        }

        if (attachedImage == null && intelligenceMode == IntelligenceMode.LOCAL_GGUF && localGgufManager != null) {
            if (resolvedLocalModel == null) {
                return ParsedAssistantReply(
                    cleanText = "No offline GGUF model is downloaded yet. Open Menu → GGUF & Offline AI to download Qwen3-1.7B / Qwen3-4B or pick a .gguf file.",
                    actionProposals = emptyList(),
                    providerLabel = "Offline GGUF"
                )
            }
            val (localPath, localName) = resolvedLocalModel
            val localReply = localGgufManager.generateReply(
                modelPath = localPath,
                modelName = localName,
                systemPrompt = compactLocalInstruction,
                userPrompt = userPrompt,
                onPartialText = { partial -> onPartialText(stripActionTagForDisplay(partial)) }
            )
            return parseActionFromReply(
                localReply,
                providerLabel = "Offline GGUF ($localName)"
            )
        }

        var enrichedUserPrompt = userPrompt

        if (attachedImage != null && routerClient != null &&
            (intelligenceMode == IntelligenceMode.GEMINI || intelligenceMode == IntelligenceMode.AUTO || !isFirebaseInitialized())
        ) {
            try {
                val visionRes = routerClient.queryGoogleGeminiWithKey(systemInstruction, userPrompt, attachedImage)
                if (visionRes != null) {
                    onPartialText(stripActionTagForDisplay(visionRes.text))
                    return parseActionFromReply(visionRes.text, providerLabel = visionRes.providerLabel)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isFirebaseInitialized()) throw e
                Log.w(TAG, "User Gemini vision key failed, falling back to Firebase if ready", e)
            }
        }

        if (attachedImage == null && routerClient != null) {
            val sysForProvider = if (intelligenceMode == IntelligenceMode.LLAMAFILE) {
                compactLocalInstruction
            } else {
                systemInstruction
            }
            val routed = tryRouteExternalProvider(
                userPrompt = userPrompt,
                systemInstruction = sysForProvider,
                intelligenceMode = intelligenceMode,
                llamafileEndpoint = llamafileEndpoint,
                huggingFaceModelId = huggingFaceModelId,
                router = routerClient
            )
            if (routed != null) {
                onPartialText(stripActionTagForDisplay(routed.text))
                return parseActionFromReply(routed.text, providerLabel = routed.providerLabel)
            }

            // If Perplexity wasn't used, enrich research queries with Tavily / Keenable web backup
            if (isResearchQuery(userPrompt) || intelligenceMode == IntelligenceMode.PERPLEXITY_RESEARCH) {
                val webContext = try {
                    routerClient.searchWebBackup(userPrompt)
                } catch (_: Exception) {
                    null
                }
                if (!webContext.isNullOrBlank()) {
                    enrichedUserPrompt = "$userPrompt\n\nLive Web Search Backup Context:\n$webContext"
                }
            }
        }

        // In Auto mode, fall back to an already-downloaded local GGUF model on phone if no cloud API key answered
        if (attachedImage == null &&
            intelligenceMode == IntelligenceMode.AUTO &&
            resolvedLocalModel != null &&
            localGgufManager != null
        ) {
            val (localPath, localName) = resolvedLocalModel
            val localReply = localGgufManager.generateReply(
                modelPath = localPath,
                modelName = localName,
                systemPrompt = compactLocalInstruction,
                userPrompt = userPrompt,
                onPartialText = { partial -> onPartialText(stripActionTagForDisplay(partial)) }
            )
            return parseActionFromReply(
                localReply,
                providerLabel = "Offline GGUF ($localName)"
            )
        }

        if (!isFirebaseInitialized()) {
            throw AiSetupRequiredException(
                "No AI engine connected yet on this APK.\n\n" +
                    "• Tap 'API Keys' below to paste a free Google Gemini, Groq, OpenRouter, or Hugging Face key.\n" +
                    "• Or tap 'Offline GGUF AI' to download Qwen3-1.7B / Qwen3-4B and chat 100% offline with zero API keys."
            )
        }

        val primary by lazy {
            createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemInstruction)
        }
        val fallback by lazy {
            createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemInstruction)
        }

        val inputContent = content("user") {
            if (attachedImage != null) {
                image(attachedImage)
            }
            text(enrichedUserPrompt)
        }

        val rawResponse = runWithFallback(primary = primary, fallback = fallback) { model ->
            val chat = model.startChat(history = history)
            val accumulated = StringBuilder()
            chat.sendMessageStream(inputContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(stripActionTagForDisplay(accumulated.toString()))
                }
            }
            accumulated.toString()
        }

        return parseActionFromReply(rawResponse, providerLabel = "Gemini AI")
    }

    private suspend fun tryRouteExternalProvider(
        userPrompt: String,
        systemInstruction: String,
        intelligenceMode: IntelligenceMode,
        llamafileEndpoint: String,
        huggingFaceModelId: String,
        router: ProviderRouterClient
    ): ProviderChatResult? {
        return when (intelligenceMode) {
            IntelligenceMode.LOCAL_GGUF -> null
            IntelligenceMode.LLAMAFILE -> {
                router.queryLlamafile(llamafileEndpoint, systemInstruction, userPrompt)
                    ?: throw AiSetupRequiredException("Enter a valid Llamafile server URL in Menu → GGUF & Offline AI.")
            }
            IntelligenceMode.HUGGING_FACE -> {
                router.queryHuggingFace(huggingFaceModelId, systemInstruction, userPrompt)
                    ?: throw AiSetupRequiredException("Add your Hugging Face token in Settings → API Keys to use Hugging Face Cloud.")
            }
            IntelligenceMode.PERPLEXITY_RESEARCH -> {
                router.queryPerplexity(systemInstruction, userPrompt)
                    ?: throw AiSetupRequiredException("Add your Perplexity API key in Settings → API Keys to use Perplexity Research.")
            }
            IntelligenceMode.MANUS_CODING -> {
                router.queryManusAgent(systemInstruction, userPrompt)
                    ?: throw AiSetupRequiredException("Add your Manus API key in Settings → API Keys to use Manus Coding.")
            }
            IntelligenceMode.GROQ_FAST -> {
                router.queryOpenAiCompatible(ApiProvider.GROQ, systemInstruction, userPrompt)
                    ?: throw AiSetupRequiredException("Add your free Groq API key in Settings → API Keys to use Groq Fast.")
            }
            IntelligenceMode.EXTRA_PROVIDERS -> {
                router.queryOpenAiCompatible(ApiProvider.OPENROUTER, systemInstruction, userPrompt)
                    ?: router.queryOpenAiCompatible(ApiProvider.NVIDIA_NIM, systemInstruction, userPrompt)
                    ?: router.queryOpenAiCompatible(ApiProvider.MISTRAL, systemInstruction, userPrompt)
                    ?: throw AiSetupRequiredException("Add an OpenRouter, NVIDIA NIM, or Mistral key in Settings → API Keys.")
            }
            IntelligenceMode.GEMINI -> {
                val userKeyReply = router.queryGoogleGeminiWithKey(systemInstruction, userPrompt)
                if (userKeyReply != null) {
                    userKeyReply
                } else if (isFirebaseInitialized()) {
                    null
                } else {
                    throw AiSetupRequiredException("Add your free Google Gemini API key in Settings → API Keys (or switch to Offline GGUF).")
                }
            }
            IntelligenceMode.AUTO -> {
                val orderedAttempts: List<suspend () -> ProviderChatResult?> = when {
                    isResearchQuery(userPrompt) -> listOf(
                        { router.queryPerplexity(systemInstruction, userPrompt) },
                        { router.queryGoogleGeminiWithKey(systemInstruction, userPrompt) },
                        { router.queryOpenAiCompatible(ApiProvider.GROQ, systemInstruction, userPrompt) },
                        { router.queryOpenAiCompatible(ApiProvider.OPENROUTER, systemInstruction, userPrompt) },
                        { router.queryHuggingFace(huggingFaceModelId, systemInstruction, userPrompt) },
                        { router.queryOpenAiCompatible(ApiProvider.NVIDIA_NIM, systemInstruction, userPrompt) },
                        { router.queryOpenAiCompatible(ApiProvider.MISTRAL, systemInstruction, userPrompt) }
                    )
                    isCodingOrCreationQuery(userPrompt) -> listOf(
                        { router.queryManusAgent(systemInstruction, userPrompt) },
                        { router.queryGoogleGeminiWithKey(systemInstruction, userPrompt) },
                        { router.queryOpenAiCompatible(ApiProvider.GROQ, systemInstruction, userPrompt) },
                        { router.queryOpenAiCompatible(ApiProvider.OPENROUTER, systemInstruction, userPrompt) },
                        { router.queryOpenAiCompatible(ApiProvider.NVIDIA_NIM, systemInstruction, userPrompt) },
                        { router.queryOpenAiCompatible(ApiProvider.MISTRAL, systemInstruction, userPrompt) },
                        { router.queryHuggingFace(huggingFaceModelId, systemInstruction, userPrompt) }
                    )
                    else -> listOf(
                        { router.queryGoogleGeminiWithKey(systemInstruction, userPrompt) },
                        { router.queryOpenAiCompatible(ApiProvider.GROQ, systemInstruction, userPrompt) },
                        { router.queryOpenAiCompatible(ApiProvider.OPENROUTER, systemInstruction, userPrompt) },
                        { router.queryOpenAiCompatible(ApiProvider.NVIDIA_NIM, systemInstruction, userPrompt) },
                        { router.queryOpenAiCompatible(ApiProvider.MISTRAL, systemInstruction, userPrompt) },
                        { router.queryHuggingFace(huggingFaceModelId, systemInstruction, userPrompt) },
                        { router.queryPerplexity(systemInstruction, userPrompt) },
                        { router.queryManusAgent(systemInstruction, userPrompt) }
                    )
                }

                var lastProviderError: Exception? = null
                for (attempt in orderedAttempts) {
                    try {
                        val result = attempt()
                        if (result != null) return result
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Provider attempt failed in AUTO mode; trying next configured provider", e)
                        lastProviderError = e
                    }
                }
                if (lastProviderError != null && !isFirebaseInitialized()) {
                    throw lastProviderError
                }
                null
            }
        }
    }

    private fun isResearchQuery(prompt: String): Boolean {
        val lower = prompt.lowercase()
        val keywords = listOf(
            "research", "perplexity", "protelixy", "latest", "news", "source", "sources",
            "citation", "fact check", "compare", "deep dive", "search web", "web search",
            "current price", "today news", "recharch"
        )
        return keywords.any { lower.contains(it) }
    }

    private fun isCodingOrCreationQuery(prompt: String): Boolean {
        val lower = prompt.lowercase()
        val keywords = listOf(
            "manus", "coding", "code ", "write code", "kotlin", "python", "java",
            "javascript", "typescript", "html", "css", "sql", "script", "debug",
            "fix bug", "create app", "build app", "ai create", "create ai", "build ai",
            "develop", "algorithm", "function"
        )
        return keywords.any { lower.contains(it) }
    }

    suspend fun generateSentryAudit(telemetry: DeviceTelemetry): SentryAuditReport {
        val prompt = buildString {
            appendLine("Analyze this real-time Android device telemetry snapshot and produce a structured Sentry audit:")
            appendLine("Device: ${telemetry.deviceModel} (${telemetry.androidVersion})")
            appendLine("Security Patch: ${telemetry.securityPatch}")
            appendLine("Screen Lock Active: ${telemetry.isDeviceSecure}")
            appendLine("Battery: ${telemetry.batteryPercent}% (${telemetry.chargeSource}, health=${telemetry.batteryHealth}, temp=${telemetry.batteryTempC}C)")
            appendLine("Memory: ${telemetry.ramAvailableMb}MB free of ${telemetry.ramTotalMb}MB total")
            appendLine("Storage: ${"%.1f".format(telemetry.storageFreeGb)}GB free of ${"%.1f".format(telemetry.storageTotalGb)}GB total")
            appendLine("Network: ${telemetry.networkType}, metered=${telemetry.isMetered}, downstream=${telemetry.downstreamKbps}Kbps")
            appendLine("Media Volume: ${telemetry.mediaVolumePercent}%")
        }

        val jsonString = if (isFirebaseInitialized()) {
            runWithFallback(primary = primaryAuditModel, fallback = fallbackAuditModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
        } else {
            val sys = "You are Ultron Sentry. Return ONLY valid raw JSON (no markdown fences) with keys: riskLevel (NOMINAL|ELEVATED|ATTENTION), summary (string), findings (string array), recommendations (string array)."
            val fallbackRes = routerClient?.queryFirstAvailableConfigured(sys, prompt)
                ?: throw AiSetupRequiredException("Connect an API key (Gemini/Groq/OpenRouter) in Settings → API Keys to run AI Security Audits.")
            extractJsonObject(fallbackRes.text)
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Sentry model returned an empty response.")
        }

        val json = JSONObject(jsonString)
        val riskLevel = json.optString("riskLevel", "NOMINAL")
        val summary = json.optString("summary", "Telemetry analysis completed.")
        val findingsArr = json.optJSONArray("findings")
        val findings = if (findingsArr != null) {
            (0 until findingsArr.length()).mapNotNull { idx ->
                findingsArr.optString(idx).takeIf { it.isNotBlank() }
            }
        } else {
            emptyList()
        }
        val recArr = json.optJSONArray("recommendations")
        val recommendations = if (recArr != null) {
            (0 until recArr.length()).mapNotNull { idx ->
                recArr.optString(idx).takeIf { it.isNotBlank() }
            }
        } else {
            emptyList()
        }

        return SentryAuditReport(
            riskLevel = riskLevel,
            summary = summary,
            findings = findings,
            recommendations = recommendations
        )
    }

    suspend fun generateCustomProtocol(goal: String): ProtocolRoutine {
        val prompt = "Create a practical Android workspace automation protocol for this user goal: \"$goal\""
        val jsonString = if (isFirebaseInitialized()) {
            runWithFallback(primary = primaryProtocolModel, fallback = fallbackProtocolModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
        } else {
            val sys = "You are Ultron Workspace Architect. Return ONLY valid raw JSON (no markdown fences) with keys: title (string), description (string), moodId (focus|code|sentry|relax), steps (string array), actionType (SET_TIMER|SET_ALARM|OPEN_WIFI_SETTINGS|OPEN_BLUETOOTH_SETTINGS|OPEN_DISPLAY_SETTINGS|OPEN_SOUND_SETTINGS|TOGGLE_TORCH_ON|RUN_DIAGNOSTIC|NONE), actionParam (string or null)."
            val fallbackRes = routerClient?.queryFirstAvailableConfigured(sys, prompt)
                ?: throw AiSetupRequiredException("Connect an API key (Gemini/Groq/OpenRouter) in Settings → API Keys to generate custom protocols.")
            extractJsonObject(fallbackRes.text)
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Protocol generator returned an empty response.")
        }

        val json = JSONObject(jsonString)
        val title = json.optString("title", "Custom Protocol")
        val description = json.optString("description", goal)
        val moodId = json.optString("moodId", "focus")
        val mood = WorkspaceMood.entries.firstOrNull { it.id == moodId } ?: WorkspaceMood.TACTICAL_FOCUS
        val stepsArr = json.optJSONArray("steps")
        val steps = if (stepsArr != null) {
            (0 until stepsArr.length()).mapNotNull { idx ->
                stepsArr.optString(idx).takeIf { it.isNotBlank() }
            }
        } else {
            listOf("Activate $title workspace posture", "Review system notifications")
        }
        val actionStr = json.optString("actionType", "NONE")
        val actionType = DeviceActionType.entries.firstOrNull { it.name == actionStr } ?: DeviceActionType.NONE
        val actionParam = if (json.isNull("actionParam")) null else json.optString("actionParam").takeIf { it.isNotBlank() }

        return ProtocolRoutine(
            id = "custom_${System.currentTimeMillis()}",
            title = title,
            description = description,
            mood = mood,
            steps = steps,
            primaryAction = actionType,
            actionParam = actionParam,
            isCustom = true
        )
    }

    suspend fun querySwarmAgentReply(
        roleDirective: String,
        userPrompt: String,
        mood: WorkspaceMood,
        persona: PersonaStyle,
        intelligenceMode: IntelligenceMode,
        activeLocalModelPath: String,
        activeLocalModelName: String,
        llamafileEndpoint: String,
        huggingFaceModelId: String
    ): String {
        val sys = "${persona.promptTone} ${mood.directive} $roleDirective Keep response crisp and high-signal (3-5 bullet points)."
        if (intelligenceMode == IntelligenceMode.LOCAL_GGUF && localGgufManager != null) {
            val targetPath = activeLocalModelPath.takeIf { it.isNotBlank() && java.io.File(it).exists() }
                ?: localGgufManager.installedModels.value.firstOrNull()?.absolutePath
                ?: throw AiSetupRequiredException("Download an Offline GGUF model or configure an API key for Drone Swarm.")
            val targetName = activeLocalModelName.ifBlank { java.io.File(targetPath).name }
            return localGgufManager.generateReply(
                modelPath = targetPath,
                modelName = targetName,
                systemPrompt = sys,
                userPrompt = userPrompt,
                onPartialText = {}
            )
        }
        if (routerClient != null) {
            val routed = try {
                tryRouteExternalProvider(
                    userPrompt = userPrompt,
                    systemInstruction = sys,
                    intelligenceMode = intelligenceMode,
                    llamafileEndpoint = llamafileEndpoint,
                    huggingFaceModelId = huggingFaceModelId,
                    router = routerClient
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isFirebaseInitialized()) throw e
                null
            }
            if (routed != null) return routed.text
        }
        if (isFirebaseInitialized()) {
            val model = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sys)
            return withTimeout(FALLBACK_TIMEOUT_MS) {
                val res = model.generateContent(userPrompt)
                res.text.orEmpty()
            }.ifBlank { "Swarm agent returned no output." }
        }
        throw AiSetupRequiredException("Configure an API key (Gemini/Groq/OpenRouter) or Offline GGUF for Drone Swarm.")
    }

    private fun extractJsonObject(raw: String): String {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        return if (start >= 0 && end > start) raw.substring(start, end + 1) else raw.trim()
    }

    private fun stripActionTagForDisplay(text: String): String {
        return text
            .replace(Regex("\\[ACTION:[^\\]]*\\]"), "")
            .replace(Regex("\\[ACTION:[^\\]]*$"), "")
            .trimEnd()
    }

    private fun parseActionFromReply(
        rawText: String,
        providerLabel: String? = null
    ): ParsedAssistantReply {
        val tagRegex = Regex("\\[ACTION:([A-Z0-9_]+)(?::([^\\]]+))?\\]")
        val matches = tagRegex.findAll(rawText).toList()
        if (matches.isEmpty()) {
            return ParsedAssistantReply(
                cleanText = rawText.trim(),
                actionProposals = emptyList(),
                providerLabel = providerLabel
            )
        }
        val clean = tagRegex.replace(rawText, "").trim()
        val proposals = matches.mapNotNull { match ->
            val typeName = match.groupValues[1]
            val param = match.groupValues.getOrNull(2)?.trim()?.takeIf { it.isNotBlank() }
            val actionType = DeviceActionType.entries.firstOrNull { it.name == typeName } ?: DeviceActionType.NONE
            if (actionType == DeviceActionType.NONE) {
                null
            } else {
                val label = when {
                    param != null && actionType == DeviceActionType.SET_TIMER -> "Timer (${param}s)"
                    param != null && actionType == DeviceActionType.SET_ALARM -> "Alarm ($param)"
                    param != null && actionType == DeviceActionType.OPEN_APP -> "Open $param"
                    else -> actionType.label
                }
                DeviceActionProposal(type = actionType, label = label, parameter = param)
            }
        }
        return ParsedAssistantReply(
            cleanText = clean,
            actionProposals = proposals,
            providerLabel = providerLabel
        )
    }
}
