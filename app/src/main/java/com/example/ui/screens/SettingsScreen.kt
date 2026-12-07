package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.IntelligenceMode
import com.example.model.PersonaStyle
import com.example.model.UltronPreferences
import com.example.model.WorkspaceMood
import com.example.service.SentinelStatus
import com.example.ui.theme.AmberSecondary

private enum class SettingsSubSheet {
    VOICE,
    INTELLIGENCE
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: UltronPreferences,
    sentinelStatus: SentinelStatus,
    accessibilityConnected: Boolean,
    connectedProviderCount: Int,
    onToggleSentinel24x7: (Boolean) -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onToggleDirectVoiceNoWake: (Boolean) -> Unit,
    onToggleHandsFree: (Boolean) -> Unit,
    onToggleStartOnBoot: (Boolean) -> Unit,
    onToggleSpokenReplies: () -> Unit,
    onTestVoice: () -> Unit = {},
    onSelectIntelligenceMode: (IntelligenceMode) -> Unit,
    onSelectPersona: (PersonaStyle) -> Unit,
    onSelectMood: (WorkspaceMood) -> Unit,
    onOpenApiKeys: () -> Unit,
    onOpenLocalModels: () -> Unit,
    onOpenDevices: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenAppearance: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var advancedExpanded by rememberSaveable { mutableStateOf(false) }
    var activeSubSheet by remember { mutableStateOf<SettingsSubSheet?>(null) }

    BackHandler(enabled = activeSubSheet != null) {
        activeSubSheet = null
    }

    val sentinelPermsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val micOk = results[Manifest.permission.RECORD_AUDIO]
            ?: (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED)
        if (micOk) {
            onToggleSentinel24x7(true)
        }
    }

    val requestAndEnableSentinel: (Boolean) -> Unit = { enable ->
        if (!enable) {
            onToggleSentinel24x7(false)
        } else {
            val needed = buildList {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) !=
                    PackageManager.PERMISSION_GRANTED
                ) {
                    add(Manifest.permission.RECORD_AUDIO)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED
                ) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            if (needed.isEmpty()) {
                onToggleSentinel24x7(true)
            } else {
                sentinelPermsLauncher.launch(needed.toTypedArray())
            }
        }
    }

    val query = searchQuery.trim()
    val matchesVoice = query.isBlank() ||
        "voice wake word direct 24/7 sentinel tts hands-free boot".contains(query, ignoreCase = true)
    val matchesApiKeys = query.isBlank() ||
        "api keys gemini perplexity protelixy manus groq openrouter nvidia mistral tavily keenable hugging face".contains(query, ignoreCase = true)
    val matchesLocalModels = query.isBlank() ||
        "gguf offline local qwen llamafile huggingface mistral".contains(query, ignoreCase = true)
    val matchesIntelligence = query.isBlank() ||
        "intelligence auto gemini perplexity manus coding research persona mood gguf llamafile".contains(query, ignoreCase = true)
    val matchesDevices = query.isBlank() ||
        "devices app control accessibility power phone".contains(query, ignoreCase = true)
    val matchesInterface = query.isBlank() ||
        "interface appearance theme orb reactor colors".contains(query, ignoreCase = true)

    val voiceStatusLabel = when {
        preferences.directVoiceNoWakeWord && (sentinelStatus.isRunning || preferences.sentinel24x7Enabled) ->
            "24/7 Direct on"
        preferences.wakeWordEnabled -> "Wake word on"
        else -> "Off"
    }
    val voiceActive = preferences.wakeWordEnabled || preferences.directVoiceNoWakeWord || sentinelStatus.isRunning

    Column(modifier = modifier.fillMaxSize()) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("settings_close_button")
            ) {
                Icon(imageVector = Icons.Filled.Close, contentDescription = "Close settings")
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            // Search box
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    placeholder = { Text("Search settings...") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f),
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_search_input")
                )
            }

            // Primary Settings Rows Card (Screenshot 174306)
            if (matchesVoice || matchesApiKeys || matchesLocalModels || matchesIntelligence || matchesDevices || matchesInterface) {
                item {
                    OutlinedCard(
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column {
                            var needsDivider = false

                            if (matchesVoice) {
                                SettingsHubRow(
                                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                                    title = "Voice",
                                    statusText = voiceStatusLabel,
                                    statusHighlight = voiceActive,
                                    onClick = { activeSubSheet = SettingsSubSheet.VOICE },
                                    testTag = "settings_row_voice"
                                )
                                needsDivider = true
                            }

                            if (matchesApiKeys) {
                                if (needsDivider) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                }
                                SettingsHubRow(
                                    icon = Icons.Filled.VpnKey,
                                    title = "API Keys",
                                    statusText = "$connectedProviderCount connected",
                                    statusHighlight = connectedProviderCount > 0,
                                    onClick = onOpenApiKeys,
                                    testTag = "settings_row_api_keys"
                                )
                                needsDivider = true
                            }

                            if (matchesIntelligence) {
                                if (needsDivider) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                }
                                SettingsHubRow(
                                    icon = Icons.Filled.AutoAwesome,
                                    title = "Intelligence",
                                    statusText = preferences.intelligenceMode.label,
                                    statusHighlight = true,
                                    onClick = { activeSubSheet = SettingsSubSheet.INTELLIGENCE },
                                    testTag = "settings_row_intelligence"
                                )
                                needsDivider = true
                            }

                            if (matchesLocalModels) {
                                if (needsDivider) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                }
                                SettingsHubRow(
                                    icon = Icons.Filled.Memory,
                                    title = "GGUF & Offline AI",
                                    statusText = preferences.activeLocalModelName.ifBlank { "Qwen3 / Llamafile" },
                                    statusHighlight = preferences.activeLocalModelPath.isNotBlank(),
                                    onClick = onOpenLocalModels,
                                    testTag = "settings_row_local_models"
                                )
                                needsDivider = true
                            }

                            if (matchesDevices) {
                                if (needsDivider) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                }
                                SettingsHubRow(
                                    icon = Icons.Filled.PhoneAndroid,
                                    title = "Devices",
                                    statusText = if (accessibilityConnected) "App control on" else "App control off",
                                    statusHighlight = accessibilityConnected,
                                    statusIsAmber = !accessibilityConnected,
                                    onClick = onOpenDevices,
                                    testTag = "settings_row_devices"
                                )
                                needsDivider = true
                            }

                            if (matchesInterface) {
                                if (needsDivider) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                }
                                SettingsHubRow(
                                    icon = Icons.Filled.DashboardCustomize,
                                    title = "Interface",
                                    statusText = preferences.appearance.themePreset.label,
                                    statusHighlight = false,
                                    onClick = onOpenAppearance,
                                    testTag = "settings_row_interface"
                                )
                            }
                        }
                    }
                }
            }

            // Collapsible Advanced Card
            item {
                val showAdvanced = advancedExpanded || query.isNotBlank()
                OutlinedCard(
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { advancedExpanded = !advancedExpanded }
                                .minimumInteractiveComponentSize()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("settings_advanced_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Advanced",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = if (showAdvanced) {
                                    Icons.Filled.KeyboardArrowUp
                                } else {
                                    Icons.Filled.KeyboardArrowDown
                                },
                                contentDescription = if (showAdvanced) "Collapse Advanced" else "Expand Advanced",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(visible = showAdvanced) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                                SettingsSwitchItem(
                                    title = "Run 24/7 in background",
                                    subtitle = if (sentinelStatus.isRunning) {
                                        "Active: ${sentinelStatus.statusText}"
                                    } else {
                                        "Persistent foreground service with voice command listening."
                                    },
                                    checked = sentinelStatus.isRunning || preferences.sentinel24x7Enabled,
                                    onCheckedChange = requestAndEnableSentinel,
                                    testTag = "settings_sentinel_switch"
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                                SettingsSwitchItem(
                                    title = "Wake word (\"Hey Ultron\")",
                                    subtitle = "Listen for wake word in 24/7 background mode.",
                                    checked = preferences.wakeWordEnabled,
                                    onCheckedChange = onToggleWakeWord
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                                SettingsSwitchItem(
                                    title = "Direct 24/7 voice (no wake word)",
                                    subtitle = "Execute every spoken command directly without wake phrase.",
                                    checked = preferences.directVoiceNoWakeWord,
                                    onCheckedChange = onToggleDirectVoiceNoWake,
                                    testTag = "settings_direct_voice_switch"
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                                SettingsSwitchItem(
                                    title = "Hands-free auto-listen",
                                    subtitle = "Automatically resume listening after Ultron finishes speaking.",
                                    checked = preferences.handsFreeContinuousEnabled,
                                    onCheckedChange = onToggleHandsFree,
                                    testTag = "settings_hands_free_switch"
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                                SettingsSwitchItem(
                                    title = "Auto-start on phone boot",
                                    subtitle = "Resume 24/7 Sentinel automatically after restart.",
                                    checked = preferences.startOnBootEnabled,
                                    onCheckedChange = onToggleStartOnBoot
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                                SettingsSwitchItem(
                                    title = "Spoken replies (TTS)",
                                    subtitle = "Read Ultron responses aloud.",
                                    checked = preferences.autoSpeakEnabled,
                                    onCheckedChange = { onToggleSpokenReplies() }
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onOpenAccessibilitySettings)
                                        .minimumInteractiveComponentSize()
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PanTool,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("App control (Accessibility)", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = if (accessibilityConnected) {
                                                "Connected — tap, type, scroll & power dialog active."
                                            } else {
                                                "Off — Tap to enable Ultron AI in Accessibility Settings."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                                Text("Persona", style = MaterialTheme.typography.labelMedium)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    PersonaStyle.entries.forEach { style ->
                                        FilterChip(
                                            selected = preferences.personaStyle == style,
                                            onClick = { onSelectPersona(style) },
                                            label = { Text(style.label, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }

                                Text("Workspace Mood", style = MaterialTheme.typography.labelMedium)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    WorkspaceMood.entries.forEach { mood ->
                                        FilterChip(
                                            selected = preferences.activeMood == mood,
                                            onClick = { onSelectMood(mood) },
                                            label = { Text(mood.label, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }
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
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onClose,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_save_changes_button")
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

    if (activeSubSheet == SettingsSubSheet.VOICE) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeSubSheet = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Voice & 24/7 Sentinel", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Control wake word, direct no-wake-word hands-free listening, and spoken replies.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                SettingsSwitchItem(
                    title = "Run 24/7 in background",
                    subtitle = if (sentinelStatus.isRunning) {
                        "Active: ${sentinelStatus.statusText}"
                    } else {
                        "Always-on notification service."
                    },
                    checked = sentinelStatus.isRunning || preferences.sentinel24x7Enabled,
                    onCheckedChange = requestAndEnableSentinel
                )
                SettingsSwitchItem(
                    title = "Wake word (\"Hey Ultron\")",
                    subtitle = "Respond when you say Hey Ultron.",
                    checked = preferences.wakeWordEnabled,
                    onCheckedChange = onToggleWakeWord
                )
                SettingsSwitchItem(
                    title = "Direct 24/7 voice (no wake word)",
                    subtitle = "Run every spoken command directly without saying wake phrase.",
                    checked = preferences.directVoiceNoWakeWord,
                    onCheckedChange = onToggleDirectVoiceNoWake
                )
                SettingsSwitchItem(
                    title = "Hands-free auto-listen",
                    subtitle = "Auto-open mic again right after Ultron answers.",
                    checked = preferences.handsFreeContinuousEnabled,
                    onCheckedChange = onToggleHandsFree
                )
                SettingsSwitchItem(
                    title = "Auto-start on phone boot",
                    subtitle = "Restart 24/7 Sentinel on reboot.",
                    checked = preferences.startOnBootEnabled,
                    onCheckedChange = onToggleStartOnBoot
                )
                SettingsSwitchItem(
                    title = "Spoken replies (TTS)",
                    subtitle = "Speak Ultron answers aloud.",
                    checked = preferences.autoSpeakEnabled,
                    onCheckedChange = { onToggleSpokenReplies() }
                )
                OutlinedButton(
                    onClick = onTestVoice,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_test_voice_button")
                ) {
                    Text("Test Deep-Vocal Voice Output")
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (activeSubSheet == SettingsSubSheet.INTELLIGENCE) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeSubSheet = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Intelligence Engine", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Choose how Ultron routes research (Perplexity), coding & AI creation (Manus / Gemini), and fast chat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                IntelligenceMode.entries.forEach { mode ->
                    val selected = preferences.intelligenceMode == mode
                    OutlinedCard(
                        onClick = { onSelectIntelligenceMode(mode) },
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            }
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = mode.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        activeSubSheet = null
                        onOpenApiKeys()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Configure API Keys ($connectedProviderCount connected)")
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SettingsHubRow(
    icon: ImageVector,
    title: String,
    statusText: String,
    statusHighlight: Boolean,
    statusIsAmber: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(horizontal = 16.dp, vertical = 15.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (statusHighlight || statusIsAmber) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (statusIsAmber) AmberSecondary
                            else MaterialTheme.colorScheme.primary
                        )
                )
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = when {
                    statusHighlight -> MaterialTheme.colorScheme.primary
                    statusIsAmber -> AmberSecondary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SettingsSwitchItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}
