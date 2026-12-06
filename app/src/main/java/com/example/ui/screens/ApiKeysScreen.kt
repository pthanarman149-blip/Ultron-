package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ApiProvider
import com.example.ui.theme.AmberSecondary

@Composable
fun ApiKeysScreen(
    connectedProviders: Set<ApiProvider>,
    keyCountFor: (ApiProvider) -> Int,
    onSaveChanges: (Map<ApiProvider, String>) -> Unit,
    onRemoveProvider: (ApiProvider) -> Unit,
    onBackToSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val draftInputs = remember { mutableStateMapOf<ApiProvider, String>() }

    Column(modifier = modifier.fillMaxSize()) {
        // Top Bar: < Settings ... X
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onBackToSettings)
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .testTag("api_keys_back_settings")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Back to Settings",
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("api_keys_close_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close API Keys"
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            // Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "API Keys",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Credentials for model providers. Encrypted on this phone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Keys stay on this device. A saved key is never shown again; paste a new one to replace it.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Section 1: CHAT AND VOICE
            item {
                SectionLabel("CHAT AND VOICE")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedCard(
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column {
                        ProviderKeyBlock(
                            provider = ApiProvider.GROQ,
                            isConnected = connectedProviders.contains(ApiProvider.GROQ),
                            keyCount = keyCountFor(ApiProvider.GROQ),
                            draftValue = draftInputs[ApiProvider.GROQ].orEmpty(),
                            onValueChange = { draftInputs[ApiProvider.GROQ] = it },
                            onRemove = {
                                draftInputs.remove(ApiProvider.GROQ)
                                onRemoveProvider(ApiProvider.GROQ)
                            }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        ProviderKeyBlock(
                            provider = ApiProvider.GOOGLE_GEMINI,
                            isConnected = connectedProviders.contains(ApiProvider.GOOGLE_GEMINI),
                            keyCount = keyCountFor(ApiProvider.GOOGLE_GEMINI),
                            draftValue = draftInputs[ApiProvider.GOOGLE_GEMINI].orEmpty(),
                            onValueChange = { draftInputs[ApiProvider.GOOGLE_GEMINI] = it },
                            onRemove = {
                                draftInputs.remove(ApiProvider.GOOGLE_GEMINI)
                                onRemoveProvider(ApiProvider.GOOGLE_GEMINI)
                            },
                            extraStatusNote = "Built-in Gemini AI Logic stays active automatically even if no custom key is pasted."
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        Text(
                            text = "Free-tier limits count per key. Paste several, one per line, and Ultron rotates through them.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            // Section 2: RESEARCH & CODING / AI CREATION
            item {
                SectionLabel("RESEARCH & CODING / AI CREATION")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedCard(
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column {
                        ProviderKeyBlock(
                            provider = ApiProvider.PERPLEXITY,
                            isConnected = connectedProviders.contains(ApiProvider.PERPLEXITY),
                            keyCount = keyCountFor(ApiProvider.PERPLEXITY),
                            draftValue = draftInputs[ApiProvider.PERPLEXITY].orEmpty(),
                            onValueChange = { draftInputs[ApiProvider.PERPLEXITY] = it },
                            onRemove = {
                                draftInputs.remove(ApiProvider.PERPLEXITY)
                                onRemoveProvider(ApiProvider.PERPLEXITY)
                            }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        ProviderKeyBlock(
                            provider = ApiProvider.MANUS,
                            isConnected = connectedProviders.contains(ApiProvider.MANUS),
                            keyCount = keyCountFor(ApiProvider.MANUS),
                            draftValue = draftInputs[ApiProvider.MANUS].orEmpty(),
                            onValueChange = { draftInputs[ApiProvider.MANUS] = it },
                            onRemove = {
                                draftInputs.remove(ApiProvider.MANUS)
                                onRemoveProvider(ApiProvider.MANUS)
                            }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        Text(
                            text = "In Auto mode, research queries route to Perplexity AI (with citations) and coding or AI creation prompts route to Manus AI or Gemini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            // Section 3: EXTRA FREE PROVIDERS
            item {
                SectionLabel("EXTRA FREE PROVIDERS")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedCard(
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column {
                        ProviderKeyBlock(
                            provider = ApiProvider.OPENROUTER,
                            isConnected = connectedProviders.contains(ApiProvider.OPENROUTER),
                            keyCount = keyCountFor(ApiProvider.OPENROUTER),
                            draftValue = draftInputs[ApiProvider.OPENROUTER].orEmpty(),
                            onValueChange = { draftInputs[ApiProvider.OPENROUTER] = it },
                            onRemove = {
                                draftInputs.remove(ApiProvider.OPENROUTER)
                                onRemoveProvider(ApiProvider.OPENROUTER)
                            },
                            showSubtitle = false
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        ProviderKeyBlock(
                            provider = ApiProvider.NVIDIA_NIM,
                            isConnected = connectedProviders.contains(ApiProvider.NVIDIA_NIM),
                            keyCount = keyCountFor(ApiProvider.NVIDIA_NIM),
                            draftValue = draftInputs[ApiProvider.NVIDIA_NIM].orEmpty(),
                            onValueChange = { draftInputs[ApiProvider.NVIDIA_NIM] = it },
                            onRemove = {
                                draftInputs.remove(ApiProvider.NVIDIA_NIM)
                                onRemoveProvider(ApiProvider.NVIDIA_NIM)
                            },
                            showSubtitle = false
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        ProviderKeyBlock(
                            provider = ApiProvider.MISTRAL,
                            isConnected = connectedProviders.contains(ApiProvider.MISTRAL),
                            keyCount = keyCountFor(ApiProvider.MISTRAL),
                            draftValue = draftInputs[ApiProvider.MISTRAL].orEmpty(),
                            onValueChange = { draftInputs[ApiProvider.MISTRAL] = it },
                            onRemove = {
                                draftInputs.remove(ApiProvider.MISTRAL)
                                onRemoveProvider(ApiProvider.MISTRAL)
                            },
                            showSubtitle = false
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "More free quota. Their free models are found and ranked alongside Gemini and Groq.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                color = AmberSecondary.copy(alpha = 0.08f),
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = AmberSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Whatever a fallback answers includes what's on screen during a phone task. Mistral's free tier trains on the data it's sent.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AmberSecondary.copy(alpha = 0.95f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 4: OPEN-SOURCE GGUF & HUGGING FACE
            item {
                SectionLabel("OPEN-SOURCE GGUF & HUGGING FACE")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedCard(
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column {
                        ProviderKeyBlock(
                            provider = ApiProvider.HUGGING_FACE,
                            isConnected = connectedProviders.contains(ApiProvider.HUGGING_FACE),
                            keyCount = keyCountFor(ApiProvider.HUGGING_FACE),
                            draftValue = draftInputs[ApiProvider.HUGGING_FACE].orEmpty(),
                            onValueChange = { draftInputs[ApiProvider.HUGGING_FACE] = it },
                            onRemove = {
                                draftInputs.remove(ApiProvider.HUGGING_FACE)
                                onRemoveProvider(ApiProvider.HUGGING_FACE)
                            },
                            extraStatusNote = "Optional for offline GGUF downloads; required only for HF Cloud Inference Router."
                        )
                    }
                }
            }

            // Section 5: WEB SEARCH BACKUP
            item {
                SectionLabel("WEB SEARCH BACKUP")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedCard(
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column {
                        ProviderKeyBlock(
                            provider = ApiProvider.TAVILY,
                            isConnected = connectedProviders.contains(ApiProvider.TAVILY),
                            keyCount = keyCountFor(ApiProvider.TAVILY),
                            draftValue = draftInputs[ApiProvider.TAVILY].orEmpty(),
                            onValueChange = { draftInputs[ApiProvider.TAVILY] = it },
                            onRemove = {
                                draftInputs.remove(ApiProvider.TAVILY)
                                onRemoveProvider(ApiProvider.TAVILY)
                            }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        ProviderKeyBlock(
                            provider = ApiProvider.KEENABLE,
                            isConnected = connectedProviders.contains(ApiProvider.KEENABLE),
                            keyCount = keyCountFor(ApiProvider.KEENABLE),
                            draftValue = draftInputs[ApiProvider.KEENABLE].orEmpty(),
                            onValueChange = { draftInputs[ApiProvider.KEENABLE] = it },
                            onRemove = {
                                draftInputs.remove(ApiProvider.KEENABLE)
                                onRemoveProvider(ApiProvider.KEENABLE)
                            }
                        )
                    }
                }
            }
        }

        // Bottom Save Bar
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
            tonalElevation = 2.dp
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            onSaveChanges(draftInputs.toMap())
                            draftInputs.clear()
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("api_keys_save_button")
                    ) {
                        Text(
                            text = "Save changes",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun ProviderKeyBlock(
    provider: ApiProvider,
    isConnected: Boolean,
    keyCount: Int,
    draftValue: String,
    onValueChange: (String) -> Unit,
    onRemove: () -> Unit,
    showSubtitle: Boolean = true,
    extraStatusNote: String? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = provider.displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (isConnected) MaterialTheme.colorScheme.primary
                                else Color.Transparent
                            )
                    ) {
                        if (!isConnected) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
                            )
                        }
                    }
                    Text(
                        text = when {
                            isConnected && keyCount > 1 -> "Connected ($keyCount keys)"
                            isConnected -> "Connected"
                            else -> "Not set"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isConnected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                if (isConnected) {
                    OutlinedButton(
                        onClick = onRemove,
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.testTag("remove_key_${provider.id}")
                    ) {
                        Text(
                            text = "Remove",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (showSubtitle) {
            Text(
                text = provider.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (!extraStatusNote.isNullOrBlank()) {
            Text(
                text = extraStatusNote,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
            )
        }

        OutlinedTextField(
            value = draftValue,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = if (isConnected) {
                        "Saved. Paste a new key to replace it"
                    } else {
                        provider.placeholder
                    },
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            },
            minLines = 2,
            maxLines = 4,
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                unfocusedContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            ),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_key_${provider.id}")
        )
    }
}
