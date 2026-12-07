package com.example.ai

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.GgufModelPreset
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import org.nehuatl.llamacpp.LlamaHelper
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

data class LocalGgufFileInfo(
    val fileName: String,
    val absolutePath: String,
    val sizeBytes: Long
)

data class GgufDownloadState(
    val presetId: String,
    val fileName: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val statusText: String
) {
    val progressFraction: Float?
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null
}

sealed interface LocalEngineState {
    data object Idle : LocalEngineState
    data class Loading(val modelName: String) : LocalEngineState
    data class Ready(val modelName: String, val modelPath: String) : LocalEngineState
    data class Error(val message: String) : LocalEngineState
}

private class ActivePrediction(
    val deferred: CompletableDeferred<String> = CompletableDeferred(),
    val onPartialText: (String) -> Unit
) {
    val buffer = StringBuilder()
}

class LocalGgufManager(context: Context) {

    private val appContext = context.applicationContext
    private val modelsDir: File = File(appContext.filesDir, "gguf_models").apply { mkdirs() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val engineMutex = Mutex()

    private val llmEvents = MutableSharedFlow<LlamaHelper.LLMEvent>(
        extraBufferCapacity = 256,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    private val llamaHelper by lazy {
        LlamaHelper(
            contentResolver = appContext.contentResolver,
            scope = scope,
            sharedFlow = llmEvents
        )
    }

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val _installedModels = MutableStateFlow<List<LocalGgufFileInfo>>(emptyList())
    val installedModels: StateFlow<List<LocalGgufFileInfo>> = _installedModels.asStateFlow()

    private val _downloadState = MutableStateFlow<GgufDownloadState?>(null)
    val downloadState: StateFlow<GgufDownloadState?> = _downloadState.asStateFlow()

    private val _engineState = MutableStateFlow<LocalEngineState>(LocalEngineState.Idle)
    val engineState: StateFlow<LocalEngineState> = _engineState.asStateFlow()

    private var activeDownloadJob: Job? = null
    private var loadedModelPath: String? = null
    private val activePredictionRef = AtomicReference<ActivePrediction?>(null)
    private val loadingSignalRef = AtomicReference<CompletableDeferred<Unit>?>(null)

    init {
        refreshInstalledModels()
        // Persistent collector prevents race conditions between llamaHelper.predict() and Flow subscription
        scope.launch {
            llmEvents.collect { event ->
                when (event) {
                    is LlamaHelper.LLMEvent.Ongoing -> {
                        val pred = activePredictionRef.get()
                        if (pred != null) {
                            pred.buffer.append(event.word)
                            val cleaned = cleanLocalOutput(pred.buffer.toString())
                            if (cleaned.isNotBlank()) {
                                pred.onPartialText(cleaned)
                            }
                        }
                    }
                    is LlamaHelper.LLMEvent.Done -> {
                        val pred = activePredictionRef.getAndSet(null)
                        if (pred != null && !pred.deferred.isCompleted) {
                            pred.deferred.complete(cleanLocalOutput(pred.buffer.toString()))
                        }
                    }
                    is LlamaHelper.LLMEvent.Error -> {
                        val err = IllegalStateException(event.message.ifBlank { "Local GGUF engine error." })
                        loadingSignalRef.getAndSet(null)?.let { sig ->
                            if (!sig.isCompleted) sig.completeExceptionally(err)
                        }
                        activePredictionRef.getAndSet(null)?.let { pred ->
                            if (!pred.deferred.isCompleted) pred.deferred.completeExceptionally(err)
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    fun refreshInstalledModels() {
        val files = modelsDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".gguf", ignoreCase = true) && it.length() > 0L }
            ?.sortedByDescending { it.lastModified() }
            ?.map {
                LocalGgufFileInfo(
                    fileName = it.name,
                    absolutePath = it.absolutePath,
                    sizeBytes = it.length()
                )
            }
            .orEmpty()
        _installedModels.value = files
    }

    fun startPresetDownload(
        preset: GgufModelPreset,
        hfToken: String? = null,
        onComplete: (LocalGgufFileInfo) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        startUrlDownload(
            presetId = preset.id,
            fileName = preset.fileName,
            url = preset.downloadUrl,
            hfToken = hfToken,
            onComplete = onComplete,
            onError = onError
        )
    }

    fun startUrlDownload(
        presetId: String,
        fileName: String,
        url: String,
        hfToken: String? = null,
        onComplete: (LocalGgufFileInfo) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        activeDownloadJob?.cancel()
        val safeName = fileName.trim().let { if (it.endsWith(".gguf", true)) it else "$it.gguf" }
        activeDownloadJob = scope.launch {
            val partFile = File(modelsDir, "$safeName.part")
            val finalFile = File(modelsDir, safeName)
            try {
                _downloadState.value = GgufDownloadState(
                    presetId = presetId,
                    fileName = safeName,
                    downloadedBytes = 0L,
                    totalBytes = -1L,
                    statusText = "Connecting to Hugging Face..."
                )

                val reqBuilder = Request.Builder().url(url.trim())
                if (!hfToken.isNullOrBlank()) {
                    reqBuilder.header("Authorization", "Bearer ${hfToken.trim()}")
                }

                downloadClient.newCall(reqBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Download failed (HTTP ${response.code}). Check URL or HF token.")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty download stream.")
                    val total = body.contentLength()
                    var downloaded = 0L
                    var lastReportMs = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(partFile).use { output ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastReportMs >= 250L) {
                                    lastReportMs = now
                                    _downloadState.value = GgufDownloadState(
                                        presetId = presetId,
                                        fileName = safeName,
                                        downloadedBytes = downloaded,
                                        totalBytes = total,
                                        statusText = "Downloading $safeName..."
                                    )
                                }
                            }
                        }
                    }

                    if (!isValidGgufBinary(partFile)) {
                        partFile.delete()
                        throw IllegalStateException("Downloaded file is not a valid GGUF binary (may require Hugging Face token).")
                    }

                    if (finalFile.exists()) finalFile.delete()
                    if (!partFile.renameTo(finalFile)) {
                        partFile.copyTo(finalFile, overwrite = true)
                        partFile.delete()
                    }
                    refreshInstalledModels()
                    _downloadState.value = null
                    onComplete(
                        LocalGgufFileInfo(
                            fileName = finalFile.name,
                            absolutePath = finalFile.absolutePath,
                            sizeBytes = finalFile.length()
                        )
                    )
                }
            } catch (e: Exception) {
                partFile.delete()
                _downloadState.value = null
                if (e !is kotlinx.coroutines.CancellationException) {
                    onError(e.message ?: "Model download failed.")
                }
            }
        }
    }

    fun cancelDownload() {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
        _downloadState.value = null
    }

    suspend fun importFromUri(uri: Uri): Result<LocalGgufFileInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = resolveFileName(uri) ?: "custom_model_${System.currentTimeMillis()}.gguf"
            val safeName = if (fileName.endsWith(".gguf", true)) fileName else "$fileName.gguf"
            val dest = File(modelsDir, safeName)
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            } ?: throw IllegalStateException("Unable to read selected GGUF file.")
            if (!isValidGgufBinary(dest)) {
                dest.delete()
                throw IllegalStateException("Selected file does not have a valid GGUF header.")
            }
            refreshInstalledModels()
            LocalGgufFileInfo(
                fileName = dest.name,
                absolutePath = dest.absolutePath,
                sizeBytes = dest.length()
            )
        }
    }

    fun deleteModel(absolutePath: String) {
        if (loadedModelPath == absolutePath) {
            unloadModel()
        }
        runCatching { File(absolutePath).delete() }
        refreshInstalledModels()
    }

    suspend fun ensureLoaded(modelPath: String, displayName: String): Result<Unit> = engineMutex.withLock {
        ensureLoadedLocked(modelPath, displayName)
    }

    private suspend fun ensureLoadedLocked(modelPath: String, displayName: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (loadedModelPath == modelPath && _engineState.value is LocalEngineState.Ready) {
            return@withContext Result.success(Unit)
        }
        val file = File(modelPath)
        if (!file.exists() || file.length() <= 0L) {
            val err = "GGUF model file not found. Download or pick a .gguf file first."
            _engineState.value = LocalEngineState.Error(err)
            return@withContext Result.failure(IllegalStateException(err))
        }
        if (!isValidGgufBinary(file)) {
            val err = "Model file '${file.name}' is corrupted or incomplete (missing GGUF header). Please delete and re-download."
            _engineState.value = LocalEngineState.Error(err)
            return@withContext Result.failure(IllegalStateException(err))
        }

        _engineState.value = LocalEngineState.Loading(displayName)
        runCatching {
            if (loadedModelPath != null) {
                runCatching { llamaHelper.release() }
                loadedModelPath = null
            }
            val loadedSignal = CompletableDeferred<Unit>()
            loadingSignalRef.set(loadedSignal)
            llamaHelper.load(
                path = modelPath,
                contextLength = 2048
            ) { _ ->
                loadingSignalRef.getAndSet(null)
                if (!loadedSignal.isCompleted) {
                    loadedSignal.complete(Unit)
                }
            }
            withTimeout(120_000L) {
                loadedSignal.await()
            }
            loadedModelPath = modelPath
            _engineState.value = LocalEngineState.Ready(displayName, modelPath)
        }.onFailure { err ->
            loadingSignalRef.set(null)
            _engineState.value = LocalEngineState.Error(err.message ?: "Failed to load GGUF model.")
        }
    }

    fun unloadModel() {
        activePredictionRef.getAndSet(null)?.let { pred ->
            if (!pred.deferred.isCompleted) pred.deferred.cancel()
        }
        runCatching { llamaHelper.release() }
        loadedModelPath = null
        _engineState.value = LocalEngineState.Idle
    }

    suspend fun generateReply(
        modelPath: String,
        modelName: String,
        systemPrompt: String,
        userPrompt: String,
        onPartialText: (String) -> Unit
    ): String = engineMutex.withLock {
        withContext(Dispatchers.IO) {
            ensureLoadedLocked(modelPath, modelName).getOrThrow()

            val chatMlPrompt = buildString {
                append("<|im_start|>system\n")
                append(systemPrompt.trim())
                append("\n/no_think\n<|im_end|>\n")
                append("<|im_start|>user\n")
                append(userPrompt.trim())
                append("\n<|im_end|>\n")
                append("<|im_start|>assistant\n")
            }

            val prediction = ActivePrediction(onPartialText = onPartialText)
            activePredictionRef.set(prediction)
            onPartialText("Generating offline reply on device...")

            try {
                llamaHelper.predict(chatMlPrompt)
                val finalOutput = withTimeout(120_000L) {
                    prediction.deferred.await()
                }
                finalOutput.ifBlank {
                    "Offline model ($modelName) finished with empty output. Try a shorter prompt or Qwen3-1.7B."
                }
            } catch (e: Exception) {
                activePredictionRef.compareAndSet(prediction, null)
                throw e
            }
        }
    }

    private fun isValidGgufBinary(file: File): Boolean {
        if (!file.exists() || file.length() < 1024L) return false
        return try {
            val header = ByteArray(4)
            FileInputStream(file).use { it.read(header) }
            header[0] == 'G'.code.toByte() &&
                header[1] == 'G'.code.toByte() &&
                header[2] == 'U'.code.toByte() &&
                header[3] == 'F'.code.toByte()
        } catch (_: Exception) {
            false
        }
    }

    private fun cleanLocalOutput(raw: String): String {
        var cleaned = raw
            .replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "")
        val openThinkIdx = cleaned.indexOf("<think>", ignoreCase = true)
        if (openThinkIdx >= 0) {
            cleaned = cleaned.substring(0, openThinkIdx)
        }
        return cleaned
            .replace("<|im_end|>", "")
            .replace("<|im_start|>", "")
            .replace("<|endoftext|>", "")
            .trim()
    }

    private fun resolveFileName(uri: Uri): String? {
        appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIdx >= 0 && cursor.moveToFirst()) {
                return cursor.getString(nameIdx)
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }
}
