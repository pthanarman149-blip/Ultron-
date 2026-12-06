package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.GgufDownloadState
import com.example.ai.LocalEngineState
import com.example.ai.LocalGgufFileInfo
import com.example.model.GgufModelPreset
import com.example.model.IntelligenceMode
import com.example.model.RECOMMENDED_GGUF_MODELS
import com.example.model.UltronPreferences

private enum class ModelFilterTab(val label: String) {
    ALL("All Models"),
    SMALL_5B("Small (<5B)"),
    LLAMAFILE("Llamafile"),
    HF_CLOUD("HF Cloud")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LocalModelsScreen(
    preferences: UltronPreferences,
    installedModels: List<LocalGgufFileInfo>,
    downloadState: GgufDownloadState?,
    engineState: LocalEngineState,
    hasHfToken: Boolean,
    onDownloadPreset: (GgufModelPreset) -> Unit,
    onDownloadCustomUrl: (String, String) -> Unit,
    onCancelDownload: () -> Unit,
    onImportGgufUri: (Uri) -> Unit,
    onActivateLocalModel: (String, String) -> Unit,
    onUnloadLocalModel: () -> Unit,
    onDeleteLocalModel: (String) -> Unit,
    onSaveLlamafileEndpoint: (String) -> Unit,
    onTestLlamafileEndpoint: (String) -> Unit,
    onSelectHfCloudModel: (String) -> Unit,
    onOpenApiKeys: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableStateOf(ModelFilterTab.ALL) }
    var llamafileUrlInput by rememberSaveable(preferences.llamafileEndpoint) {
        mutableStateOf(preferences.llamafileEndpoint)
    }
    var customGgufUrl by rememberSaveable { mutableStateOf("") }
    var customHfModel by rememberSaveable(preferences.huggingFaceCloudModel) {
        mutableStateOf(preferences.huggingFaceCloudModel)
    }

    val ggufFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportGgufUri(uri)
        }
    }

    val displayedPresets = remember(selectedTab) {
        when (selectedTab) {
            ModelFilterTab.SMALL_5B -> RECOMMENDED_GGUF_MODELS.filter { it.isSmallUnder5B }
            ModelFilterTab.ALL -> RECOMMENDED_GGUF_MODELS
            else -> emptyList()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "GGUF & Offline AI",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Qwen3-4B · Llama-3 · Mistral · Llamafile",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("local_models_close_button")
            ) {
                Icon(imageVector = Icons.Filled.Close, contentDescription = "Close GGUF Models")
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            // Engine & Active Mode Status Card
            item {
                OutlinedCard(
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Memory,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Active Engine: ${preferences.intelligenceMode.label}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        val statusLine = when (engineState) {
                            is LocalEngineState.Ready -> "Loaded in RAM: ${engineState.modelName} (Offline Ready)"
                            is LocalEngineState.Loading -> "Loading ${engineState.modelName} into memory..."
                            is LocalEngineState.Error -> "Offline engine notice: ${engineState.message}"
                            LocalEngineState.Idle -> if (preferences.activeLocalModelName.isNotBlank()) {
                                "Selected GGUF: ${preferences.activeLocalModelName} (auto-loads on first prompt)"
                            } else {
                                "No local GGUF loaded yet. Download Qwen3-1.7B / Qwen3-4B or connect Llamafile."
                            }
                        }
                        Text(
                            text = statusLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (engineState is LocalEngineState.Ready) {
                            OutlinedButton(
                                onClick = onUnloadLocalModel,
                                modifier = Modifier.testTag("unload_gguf_button")
                            ) {
                                Text("Unload Model from RAM")
                            }
                        }
                    }
                }
            }

            // Active Download Progress Banner
            if (downloadState != null) {
                item {
                    OutlinedCard(
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = downloadState.statusText,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(onClick = onCancelDownload) {
                                    Text("Cancel")
                                }
                            }
                            val frac = downloadState.progressFraction
                            if (frac != null) {
                                LinearProgressIndicator(
                                    progress = { frac },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "${formatMb(downloadState.downloadedBytes)} / ${formatMb(downloadState.totalBytes)} (${(frac * 100).toInt()}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                Text(
                                    text = "${formatMb(downloadState.downloadedBytes)} downloaded...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Filter Tabs (GGUF | Small <5B | Llamafile | HF Cloud)
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ModelFilterTab.entries.forEach { tab ->
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("gguf_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            // Hugging Face GGUF Catalog Cards
            if (displayedPresets.isNotEmpty()) {
                item {
                    Text(
                        text = "HUGGING FACE GGUF MODELS (OFFLINE ON-DEVICE)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                items(displayedPresets, key = { it.id }) { preset ->
                    val localFile = installedModels.firstOrNull {
                        it.fileName.equals(preset.fileName, ignoreCase = true)
                    }
                    val isSelected = localFile != null &&
                        preferences.activeLocalModelPath == localFile.absolutePath &&
                        preferences.intelligenceMode == IntelligenceMode.LOCAL_GGUF

                    OutlinedCard(
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = if (preset.isRecommended || isSelected) {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            }
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected || preset.isRecommended) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.outline
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = preset.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (preset.isRecommended) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Text(
                                                    text = "RECOMMENDED",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = preset.repoName,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${preset.paramLabel} · ${preset.sizeLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Text(
                                text = preset.ramHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (localFile != null) {
                                    Button(
                                        onClick = { onActivateLocalModel(localFile.absolutePath, preset.displayName) },
                                        colors = if (isSelected) {
                                            ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.primary
                                            )
                                        } else {
                                            ButtonDefaults.buttonColors()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("activate_${preset.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(if (isSelected) "Active (Offline)" else "Load & Use Offline")
                                    }
                                    IconButton(
                                        onClick = { onDeleteLocalModel(localFile.absolutePath) },
                                        modifier = Modifier.testTag("delete_${preset.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete model file",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                } else {
                                    Button(
                                        onClick = { onDownloadPreset(preset) },
                                        enabled = downloadState == null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("download_${preset.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Download,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Download ${preset.sizeLabel}")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pick .gguf from Phone Storage + Custom URL
            if (selectedTab == ModelFilterTab.ALL || selectedTab == ModelFilterTab.SMALL_5B) {
                item {
                    OutlinedCard(
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Storage,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Import Local .gguf or Paste Hugging Face URL",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            OutlinedButton(
                                onClick = { ggufFilePicker.launch(arrayOf("*/*")) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pick_gguf_file_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Pick .gguf file from phone storage")
                            }

                            OutlinedTextField(
                                value = customGgufUrl,
                                onValueChange = { customGgufUrl = it },
                                label = { Text("Direct Hugging Face .gguf URL") },
                                placeholder = { Text("https://huggingface.co/.../resolve/main/model.gguf") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = {
                                    onDownloadCustomUrl("", customGgufUrl)
                                    customGgufUrl = ""
                                },
                                enabled = downloadState == null && customGgufUrl.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Download Custom GGUF")
                            }

                            if (installedModels.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                Text(
                                    text = "Downloaded Files (${installedModels.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                installedModels.forEach { file ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = file.fileName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = formatMb(file.sizeBytes),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onActivateLocalModel(file.absolutePath, file.fileName) }
                                        ) {
                                            Text("Use")
                                        }
                                        IconButton(onClick = { onDeleteLocalModel(file.absolutePath) }) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Llamafile Server Card (Mozilla-Ocho/llamafile)
            if (selectedTab == ModelFilterTab.ALL || selectedTab == ModelFilterTab.LLAMAFILE) {
                item {
                    OutlinedCard(
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (preferences.intelligenceMode == IntelligenceMode.LLAMAFILE) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Mozilla-Ocho / llamafile Runner",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Run llamafile on PC/laptop (`--host 0.0.0.0 --port 8080`) or Termux on phone and enter its local URL below (no API key needed).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = llamafileUrlInput,
                                onValueChange = { llamafileUrlInput = it },
                                label = { Text("Llamafile Server URL (/v1)") },
                                placeholder = { Text("http://192.168.1.10:8080/v1") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("llamafile_url_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onTestLlamafileEndpoint(llamafileUrlInput) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("test_llamafile_button")
                                ) {
                                    Text("Test Ping")
                                }
                                Button(
                                    onClick = { onSaveLlamafileEndpoint(llamafileUrlInput) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("save_llamafile_button")
                                ) {
                                    Text("Use Llamafile")
                                }
                            }
                        }
                    }
                }
            }

            // Hugging Face Cloud Inference Router (Instant Qwen3-4B / Llama-3 / Mistral)
            if (selectedTab == ModelFilterTab.ALL || selectedTab == ModelFilterTab.HF_CLOUD) {
                item {
                    OutlinedCard(
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (preferences.intelligenceMode == IntelligenceMode.HUGGING_FACE) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Hugging Face Cloud (Qwen3 / Llama-3)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (hasHfToken) "HF Token Connected" else "Needs HF Token",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (hasHfToken) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    }
                                )
                            }
                            Text(
                                text = "Run Qwen3-4B, Llama-3-8B, or Mistral-7B immediately via Hugging Face without downloading gigabytes on phone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val cloudPresets = listOf(
                                "Qwen/Qwen3-4B-Instruct-2507" to "Qwen3 4B",
                                "meta-llama/Llama-3.1-8B-Instruct" to "Llama-3 8B",
                                "mistralai/Mistral-7B-Instruct-v0.3" to "Mistral 7B"
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                cloudPresets.forEach { (id, label) ->
                                    FilterChip(
                                        selected = customHfModel.equals(id, ignoreCase = true),
                                        onClick = { customHfModel = id },
                                        label = { Text(label) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = customHfModel,
                                onValueChange = { customHfModel = it },
                                label = { Text("Hugging Face Model ID") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onOpenApiKeys,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (hasHfToken) "Update HF Token" else "Add HF Token")
                                }
                                Button(
                                    onClick = { onSelectHfCloudModel(customHfModel) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Use HF Cloud")
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

private fun formatMb(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        "${"%.2f".format(mb / 1024.0)} GB"
    } else {
        "${"%.1f".format(mb)} MB"
    }
}
