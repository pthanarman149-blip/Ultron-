package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

enum class MenuDestination {
    CHAT,
    ULTRON_MATRIX,
    MEMORY,
    SKILLS,
    IDEAS,
    ARTIFACTS,
    PROTOCOLS,
    SENTRY,
    PHONE_CONTROLS,
    LOCAL_MODELS,
    APPEARANCE,
    SETTINGS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UltronMenuSheet(
    spokenRepliesEnabled: Boolean,
    onToggleSpokenReplies: () -> Unit,
    onSelectDestination: (MenuDestination) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Menu",
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Filled.Close, contentDescription = "Close menu")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            MenuRow(
                icon = Icons.AutoMirrored.Outlined.Chat,
                title = "Chat",
                subtitle = null,
                onClick = { onSelectDestination(MenuDestination.CHAT) },
                testTag = "menu_chat"
            )
            MenuRow(
                icon = Icons.Outlined.AutoAwesome,
                title = "Ultron Matrix (9 Projects)",
                subtitle = "Cerebro Graph, Chronos, Deep-Vocal, Prometheus, Swarm & IoT",
                onClick = { onSelectDestination(MenuDestination.ULTRON_MATRIX) },
                testTag = "menu_ultron_matrix"
            )
            MenuRow(
                icon = Icons.Outlined.Psychology,
                title = "Memory",
                subtitle = null,
                onClick = { onSelectDestination(MenuDestination.MEMORY) },
                testTag = "menu_memory"
            )
            MenuRow(
                icon = Icons.Outlined.AutoAwesome,
                title = "Skills",
                subtitle = "QR code, clipboard & screen tools",
                onClick = { onSelectDestination(MenuDestination.SKILLS) },
                testTag = "menu_skills"
            )
            MenuRow(
                icon = Icons.Outlined.Lightbulb,
                title = "Ideas",
                subtitle = "Things you can ask",
                onClick = { onSelectDestination(MenuDestination.IDEAS) },
                testTag = "menu_ideas"
            )
            MenuRow(
                icon = Icons.Outlined.Description,
                title = "Artifacts",
                subtitle = "Pages, documents, code",
                onClick = { onSelectDestination(MenuDestination.ARTIFACTS) },
                testTag = "menu_artifacts"
            )
            MenuRow(
                icon = Icons.Outlined.Tune,
                title = "Protocols",
                subtitle = "Workspace modes & chained routines",
                onClick = { onSelectDestination(MenuDestination.PROTOCOLS) },
                testTag = "menu_protocols"
            )
            MenuRow(
                icon = Icons.Outlined.Security,
                title = "Sentry & Tasks",
                subtitle = "Live telemetry & 24/7 audit",
                onClick = { onSelectDestination(MenuDestination.SENTRY) },
                testTag = "menu_sentry"
            )
            MenuRow(
                icon = Icons.Outlined.PowerSettingsNew,
                title = "Phone controls",
                subtitle = "Wi-Fi, sound, brightness & app control",
                onClick = { onSelectDestination(MenuDestination.PHONE_CONTROLS) },
                testTag = "menu_phone_controls"
            )
            MenuRow(
                icon = Icons.Outlined.Memory,
                title = "GGUF & Offline AI",
                subtitle = "Qwen3-4B, Llama-3, Mistral & Llamafile",
                onClick = { onSelectDestination(MenuDestination.LOCAL_MODELS) },
                testTag = "menu_local_models"
            )
            MenuRow(
                icon = Icons.Outlined.Palette,
                title = "Appearance",
                subtitle = "Orb, Arc Reactor, colors & HUD",
                onClick = { onSelectDestination(MenuDestination.APPEARANCE) },
                testTag = "menu_appearance"
            )
            MenuRow(
                icon = Icons.Outlined.Settings,
                title = "Settings",
                subtitle = "24/7 Sentinel, wake word & persona",
                onClick = { onSelectDestination(MenuDestination.SETTINGS) },
                testTag = "menu_settings"
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                modifier = Modifier.padding(vertical = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleSpokenReplies() }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Spoken replies",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = spokenRepliesEnabled,
                    onCheckedChange = { onToggleSpokenReplies() }
                )
            }
        }
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
