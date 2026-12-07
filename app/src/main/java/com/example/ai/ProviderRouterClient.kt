package com.example.ai

import com.example.data.ApiKeyVault
import com.example.model.ApiProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ProviderChatResult(
    val providerLabel: String,
    val text: String
)

class ProviderRouterClient(private val vault: ApiKeyVault) {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun queryPerplexity(
        systemPrompt: String,
        userPrompt: String,
        webContext: String? = null
    ): ProviderChatResult? = withContext(Dispatchers.IO) {
        val apiKey = vault.nextKey(ApiProvider.PERPLEXITY) ?: return@withContext null
        val enrichedPrompt = if (!webContext.isNullOrBlank()) {
            "$userPrompt\n\nLive web search context:\n$webContext"
        } else {
            userPrompt
        }

        val bodyJson = JSONObject().apply {
            put("model", "sonar-pro")
            put(
                "messages",
                JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "system")
                        put("content", systemPrompt)
                    })
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", enrichedPrompt)
                    })
                }
            )
            put("temperature", 0.2)
        }

        val request = Request.Builder()
            .url("https://api.perplexity.ai/chat/completions")
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Perplexity API ${response.code}: ${extractErrorMessage(raw)}")
            }
            val parsed = JSONObject(raw)
            val content = parsed.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
            val citations = parsed.optJSONArray("citations")
            val citationText = if (citations != null && citations.length() > 0) {
                val list = (0 until minOf(4, citations.length())).mapNotNull { idx ->
                    citations.optString(idx).takeIf { it.isNotBlank() }
                }
                if (list.isNotEmpty()) "\n\nSources:\n" + list.joinToString("\n") { "• $it" } else ""
            } else {
                ""
            }
            if (content.isBlank()) null else ProviderChatResult("Perplexity AI", "$content$citationText")
        }
    }

    suspend fun queryManusAgent(
        systemPrompt: String,
        userPrompt: String
    ): ProviderChatResult? = withContext(Dispatchers.IO) {
        val apiKey = vault.nextKey(ApiProvider.MANUS) ?: return@withContext null
        val combinedPrompt = "$systemPrompt\n\nCoding / AI Creation Directive:\n$userPrompt"

        val bodyJson = JSONObject().apply {
            put("prompt", combinedPrompt)
            put("agentProfile", "manus-1.6")
        }

        val request = Request.Builder()
            .url("https://api.manus.ai/v1/tasks")
            .header("API_KEY", apiKey)
            .header("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Manus API ${response.code}: ${extractErrorMessage(raw)}")
            }
            val parsed = JSONObject(raw)
            val taskId = parsed.optString("task_id", parsed.optString("id", ""))
            val taskUrl = parsed.optString("task_url", parsed.optString("share_url", ""))
            val directOutput = parsed.optString("output", parsed.optString("result", ""))

            val replyText = buildString {
                if (directOutput.isNotBlank()) {
                    appendLine(directOutput.trim())
                } else {
                    appendLine("Manus coding & creation task dispatched.")
                }
                if (taskId.isNotBlank()) appendLine("Task ID: $taskId")
                if (taskUrl.isNotBlank()) appendLine("Live Workspace: $taskUrl")
            }.trim()
            ProviderChatResult("Manus AI", replyText)
        }
    }

    suspend fun queryGoogleGeminiWithKey(
        systemPrompt: String,
        userPrompt: String,
        attachedImage: android.graphics.Bitmap? = null
    ): ProviderChatResult? = withContext(Dispatchers.IO) {
        val apiKey = vault.nextKey(ApiProvider.GOOGLE_GEMINI) ?: return@withContext null

        val userParts = JSONArray().apply {
            if (attachedImage != null) {
                val stream = java.io.ByteArrayOutputStream()
                attachedImage.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, stream)
                val base64 = android.util.Base64.encodeToString(stream.toByteArray(), android.util.Base64.NO_WRAP)
                put(JSONObject().apply {
                    put("inlineData", JSONObject().apply {
                        put("mimeType", "image/jpeg")
                        put("data", base64)
                    })
                })
            }
            put(JSONObject().apply { put("text", userPrompt) })
        }

        val bodyJson = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", systemPrompt) })
                    })
                }
            )
            put(
                "contents",
                JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "user")
                        put("parts", userParts)
                    })
                }
            )
        }

        val candidateModels = listOf(
            "gemini-3.5-flash-lite",
            "gemini-4-hydrogen",
            "gemini-2.5-flash-lite"
        )
        var lastError: IllegalStateException? = null
        val payloadBytes = bodyJson.toString().toRequestBody(jsonMediaType)

        for (modelId in candidateModels) {
            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent?key=$apiKey")
                .header("Content-Type", "application/json")
                .post(payloadBytes)
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val err = IllegalStateException("Google Gemini ($modelId) API ${response.code}: ${extractErrorMessage(raw)}")
                    lastError = err
                    if (response.code == 404) {
                        return@use
                    }
                    throw err
                }
                val parsed = JSONObject(raw)
                val text = parsed.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    .orEmpty()
                if (text.isNotBlank()) {
                    return@withContext ProviderChatResult("Gemini · $modelId", text)
                }
            }
        }
        if (lastError != null) throw lastError!!
        null
    }

    suspend fun sendIoTWebhook(endpointUrl: String, method: String = "POST", payloadJson: String? = null): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val url = endpointUrl.trim()
            require(url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) {
                "Enter a valid http:// or https:// LAN/IoT webhook URL."
            }
            val builder = Request.Builder().url(url)
            if (method.equals("GET", ignoreCase = true)) {
                builder.get()
            } else {
                val body = (payloadJson?.takeIf { it.isNotBlank() } ?: """{"source":"ultron_android","action":"toggle"}""")
                    .toRequestBody(jsonMediaType)
                builder.post(body)
            }
            client.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("IoT node responded HTTP ${resp.code}")
                }
                "Node triggered (HTTP ${resp.code})"
            }
        }
    }

    suspend fun queryOpenAiCompatible(
        provider: ApiProvider,
        systemPrompt: String,
        userPrompt: String
    ): ProviderChatResult? = withContext(Dispatchers.IO) {
        val apiKey = vault.nextKey(provider) ?: return@withContext null

        val (endpoint, modelName) = when (provider) {
            ApiProvider.GROQ ->
                "https://api.groq.com/openai/v1/chat/completions" to "llama-3.3-70b-versatile"
            ApiProvider.OPENROUTER ->
                "https://openrouter.ai/api/v1/chat/completions" to "meta-llama/llama-3.3-70b-instruct:free"
            ApiProvider.NVIDIA_NIM ->
                "https://integrate.api.nvidia.com/v1/chat/completions" to "meta/llama-3.1-70b-instruct"
            ApiProvider.MISTRAL ->
                "https://api.mistral.ai/v1/chat/completions" to "mistral-small-latest"
            else -> return@withContext null
        }

        val bodyJson = JSONObject().apply {
            put("model", modelName)
            put(
                "messages",
                JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "system")
                        put("content", systemPrompt)
                    })
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", userPrompt)
                    })
                }
            )
            put("temperature", 0.3)
        }

        val request = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("${provider.displayName} API ${response.code}: ${extractErrorMessage(raw)}")
            }
            val parsed = JSONObject(raw)
            val content = parsed.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
            if (content.isBlank()) null else ProviderChatResult(provider.displayName, content)
        }
    }

    suspend fun queryLlamafile(
        endpointUrl: String,
        systemPrompt: String,
        userPrompt: String
    ): ProviderChatResult? = withContext(Dispatchers.IO) {
        val base = endpointUrl.trim().trimEnd('/')
        if (base.isBlank()) return@withContext null
        val chatUrl = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"

        val bodyJson = JSONObject().apply {
            put("model", "LLaMA_CPP")
            put(
                "messages",
                JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "system")
                        put("content", systemPrompt)
                    })
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", userPrompt)
                    })
                }
            )
            put("temperature", 0.35)
        }

        val request = Request.Builder()
            .url(chatUrl)
            .header("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Llamafile ${response.code}: ${extractErrorMessage(raw)}")
            }
            val parsed = JSONObject(raw)
            val content = parsed.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
            if (content.isBlank()) null else ProviderChatResult("Llamafile (Local/LAN)", content)
        }
    }

    suspend fun testLlamafileConnection(endpointUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val base = endpointUrl.trim().trimEnd('/')
            val modelsUrl = if (base.endsWith("/v1")) "$base/models" else "$base/v1/models"
            val req = Request.Builder().url(modelsUrl).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("HTTP ${resp.code} from $modelsUrl")
                }
                val raw = resp.body?.string().orEmpty()
                val modelId = JSONObject(raw).optJSONArray("data")
                    ?.optJSONObject(0)
                    ?.optString("id")
                    ?.takeIf { it.isNotBlank() }
                    ?: "llamafile-model"
                "Connected to Llamafile ($modelId)"
            }
        }
    }

    suspend fun queryHuggingFace(
        modelId: String,
        systemPrompt: String,
        userPrompt: String
    ): ProviderChatResult? = withContext(Dispatchers.IO) {
        val apiKey = vault.nextKey(ApiProvider.HUGGING_FACE) ?: return@withContext null
        val targetModel = modelId.trim().ifBlank { "Qwen/Qwen3-4B-Instruct-2507" }

        val bodyJson = JSONObject().apply {
            put("model", targetModel)
            put(
                "messages",
                JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "system")
                        put("content", systemPrompt)
                    })
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", userPrompt)
                    })
                }
            )
            put("temperature", 0.35)
        }

        val request = Request.Builder()
            .url("https://router.huggingface.co/v1/chat/completions")
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Hugging Face ${response.code}: ${extractErrorMessage(raw)}")
            }
            val parsed = JSONObject(raw)
            val content = parsed.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
            if (content.isBlank()) null else ProviderChatResult("HF · ${targetModel.substringAfterLast('/')}", content)
        }
    }

    suspend fun searchWebBackup(query: String): String? = withContext(Dispatchers.IO) {
        val tavilyKey = vault.nextKey(ApiProvider.TAVILY)
        if (!tavilyKey.isNullOrBlank()) {
            try {
                val body = JSONObject().apply {
                    put("api_key", tavilyKey)
                    put("query", query)
                    put("max_results", 4)
                    put("include_answer", true)
                }
                val req = Request.Builder()
                    .url("https://api.tavily.com/search")
                    .header("Content-Type", "application/json")
                    .post(body.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val json = JSONObject(resp.body?.string().orEmpty())
                        val answer = json.optString("answer", "")
                        val results = json.optJSONArray("results")
                        val snippets = buildString {
                            if (answer.isNotBlank()) appendLine("Tavily Summary: $answer")
                            if (results != null) {
                                for (i in 0 until minOf(3, results.length())) {
                                    val r = results.optJSONObject(i) ?: continue
                                    appendLine("- ${r.optString("title")}: ${r.optString("content")} (${r.optString("url")})")
                                }
                            }
                        }.trim()
                        if (snippets.isNotBlank()) return@withContext snippets
                    }
                }
            } catch (_: Exception) {
            }
        }

        val keenableKey = vault.nextKey(ApiProvider.KEENABLE)
        if (!keenableKey.isNullOrBlank()) {
            try {
                val body = JSONObject().apply {
                    put("query", query)
                    put("limit", 4)
                }
                val req = Request.Builder()
                    .url("https://api.keenable.ai/v1/search")
                    .header("Authorization", "Bearer $keenableKey")
                    .header("Content-Type", "application/json")
                    .post(body.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val raw = resp.body?.string().orEmpty()
                        if (raw.isNotBlank()) return@withContext "Keenable Search:\n${raw.take(1500)}"
                    }
                }
            } catch (_: Exception) {
            }
        }
        null
    }

    fun hasConfiguredChatProvider(): Boolean {
        val chatProviders = listOf(
            ApiProvider.GOOGLE_GEMINI,
            ApiProvider.GROQ,
            ApiProvider.OPENROUTER,
            ApiProvider.NVIDIA_NIM,
            ApiProvider.MISTRAL,
            ApiProvider.HUGGING_FACE,
            ApiProvider.PERPLEXITY,
            ApiProvider.MANUS
        )
        return chatProviders.any { vault.getKeyCount(it) > 0 }
    }

    suspend fun queryFirstAvailableConfigured(
        systemPrompt: String,
        userPrompt: String
    ): ProviderChatResult? {
        val attempts: List<suspend () -> ProviderChatResult?> = listOf(
            { queryGoogleGeminiWithKey(systemPrompt, userPrompt) },
            { queryOpenAiCompatible(ApiProvider.GROQ, systemPrompt, userPrompt) },
            { queryOpenAiCompatible(ApiProvider.OPENROUTER, systemPrompt, userPrompt) },
            { queryOpenAiCompatible(ApiProvider.NVIDIA_NIM, systemPrompt, userPrompt) },
            { queryOpenAiCompatible(ApiProvider.MISTRAL, systemPrompt, userPrompt) },
            { queryHuggingFace("Qwen/Qwen3-4B-Instruct-2507", systemPrompt, userPrompt) },
            { queryPerplexity(systemPrompt, userPrompt) }
        )
        var lastError: Exception? = null
        for (attempt in attempts) {
            try {
                val res = attempt()
                if (res != null) return res
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                lastError = e
            }
        }
        if (lastError != null) throw lastError
        return null
    }

    private fun extractErrorMessage(raw: String): String {
        return try {
            val json = JSONObject(raw)
            json.optJSONObject("error")?.optString("message")
                ?: json.optString("message", raw.take(160))
        } catch (_: Exception) {
            raw.take(160).ifBlank { "Request failed" }
        }
    }
}
