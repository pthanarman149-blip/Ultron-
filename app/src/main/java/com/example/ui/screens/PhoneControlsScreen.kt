package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.DeviceActionType
import com.example.model.DeviceTelemetry

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhoneControlsScreen(
    telemetry: DeviceTelemetry,
    accessibilityConnected: Boolean,
    onExecuteAction: (DeviceActionType, String?) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Device",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Wi-Fi, sound, battery and app control",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(imageVector = Icons.Filled.Close, contentDescription = "Close device controls")
                }
            }
        }

        // Quick Hands-Free Media & Hardware Grid (Screenshot 11)
        item {
            Text(
                text = "QUICK HARDWARE & MEDIA",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickControlTile(
                    icon = Icons.Filled.Remove,
                    label = "Volume down",
                    onClick = { onExecuteAction(DeviceActionType.VOLUME_DOWN, null) },
                    modifier = Modifier.weight(1f),
                    testTag = "ctrl_vol_down"
                )
                QuickControlTile(
                    icon = Icons.Filled.PlayArrow,
                    label = "Play / pause",
                    highlighted = true,
                    onClick = { onExecuteAction(DeviceActionType.MEDIA_PLAY_PAUSE, null) },
                    modifier = Modifier.weight(1f),
                    testTag = "ctrl_play_pause"
                )
                QuickControlTile(
                    icon = Icons.Filled.Add,
                    label = "Volume up",
                    onClick = { onExecuteAction(DeviceActionType.VOLUME_UP, null) },
                    modifier = Modifier.weight(1f),
                    testTag = "ctrl_vol_up"
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickControlTile(
                    icon = Icons.Filled.FlashlightOn,
                    label = "Flashlight on",
                    onClick = { onExecuteAction(DeviceActionType.TOGGLE_TORCH_ON, null) },
                    modifier = Modifier.weight(1f),
                    testTag = "ctrl_torch_on"
                )
                QuickControlTile(
                    icon = Icons.Filled.FlashlightOff,
                    label = "Flashlight off",
                    onClick = { onExecuteAction(DeviceActionType.TOGGLE_TORCH_OFF, null) },
                    modifier = Modifier.weight(1f),
                    testTag = "ctrl_torch_off"
                )
                QuickControlTile(
                    icon = Icons.Filled.BrightnessLow,
                    label = "Bright 30%",
                    onClick = { onExecuteAction(DeviceActionType.BRIGHTNESS_30, null) },
                    modifier = Modifier.weight(1f),
                    testTag = "ctrl_bright_30"
                )
                QuickControlTile(
                    icon = Icons.Filled.BrightnessHigh,
                    label = "Bright 80%",
                    onClick = { onExecuteAction(DeviceActionType.BRIGHTNESS_80, null) },
                    modifier = Modifier.weight(1f),
                    testTag = "ctrl_bright_80"
                )
            }
        }

        item {
            QuickControlTile(
                icon = Icons.Filled.BrightnessAuto,
                label = "Automatic brightness",
                onClick = { onExecuteAction(DeviceActionType.BRIGHTNESS_AUTO, null) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "ctrl_bright_auto"
            )
        }

        // Power & Screen Controls
        item {
            SectionLabel("POWER & SCREEN")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickControlTile(
                    icon = Icons.Filled.WbSunny,
                    label = "Wake screen",
                    onClick = { onExecuteAction(DeviceActionType.WAKE_SCREEN, null) },
                    modifier = Modifier.weight(1f),
                    testTag = "ctrl_wake_screen"
                )
                QuickControlTile(
                    icon = Icons.Filled.Lock,
                    label = "Screen off",
                    onClick = { onExecuteAction(DeviceActionType.ACC_LOCK_SCREEN, null) },
                    modifier = Modifier.weight(1f),
                    testTag = "ctrl_lock_screen"
                )
                QuickControlTile(
                    icon = Icons.Filled.PowerSettingsNew,
                    label = "Power off",
                    onClick = { onExecuteAction(DeviceActionType.ACC_POWER_OFF, null) },
                    modifier = Modifier.weight(1f),
                    testTag = "ctrl_power_off"
                )
                QuickControlTile(
                    icon = Icons.Filled.RestartAlt,
                    label = "Restart",
                    onClick = { onExecuteAction(DeviceActionType.ACC_RESTART, null) },
                    modifier = Modifier.weight(1f),
                    testTag = "ctrl_restart"
                )
            }
        }

        // Quick Launch Apps
        item {
            SectionLabel("QUICK LAUNCH APPS")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("WhatsApp", "YouTube", "Maps", "Chrome", "Spotify", "Instagram").forEach { appName ->
                    AssistChip(
                        onClick = { onExecuteAction(DeviceActionType.OPEN_APP, appName) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Apps,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(appName) }
                    )
                }
            }
        }

        // Connections
        item {
            SectionLabel("CONNECTIONS")
            OutlinedCard(
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column {
                    DeviceRowItem(
                        icon = Icons.Filled.Wifi,
                        title = "Wi-Fi",
                        statusText = telemetry.networkType,
                        statusDotColor = if (telemetry.networkType != "Offline") {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                        onClick = { onExecuteAction(DeviceActionType.OPEN_WIFI_SETTINGS, null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    DeviceRowItem(
                        icon = Icons.Filled.Bluetooth,
                        title = "Bluetooth",
                        onClick = { onExecuteAction(DeviceActionType.OPEN_BLUETOOTH_SETTINGS, null) }
                    )
                }
            }
        }

        // Sound
        item {
            SectionLabel("SOUND")
            OutlinedCard(
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column {
                    DeviceRowItem(
                        icon = Icons.AutoMirrored.Outlined.VolumeOff,
                        title = "Mute media",
                        subtitle = "Sets music and video volume to zero. Calls and alarms still ring.",
                        showExternalIcon = false,
                        onClick = { onExecuteAction(DeviceActionType.MUTE_MEDIA, null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    DeviceRowItem(
                        icon = Icons.AutoMirrored.Outlined.VolumeUp,
                        title = "Sound settings",
                        onClick = { onExecuteAction(DeviceActionType.OPEN_SOUND_SETTINGS, null) }
                    )
                }
            }
        }

        // Battery
        item {
            SectionLabel("BATTERY")
            OutlinedCard(
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                DeviceRowItem(
                    icon = Icons.Filled.BatteryStd,
                    title = "Battery settings",
                    statusText = "${telemetry.batteryPercent}%",
                    statusDotColor = MaterialTheme.colorScheme.primary,
                    onClick = { onExecuteAction(DeviceActionType.OPEN_BATTERY_SETTINGS, null) }
                )
            }
        }

        // Phone & Accessibility App Control (Screenshot 2)
        item {
            SectionLabel("PHONE & ACCESSIBILITY")
            OutlinedCard(
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column {
                    DeviceRowItem(
                        icon = Icons.Filled.PanTool,
                        title = "App control",
                        subtitle = "Lets Ultron tap, scroll, type, lock screen, and open power menu.",
                        statusText = if (accessibilityConnected) "On" else "Off",
                        statusDotColor = if (accessibilityConnected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.secondary
                        },
                        onClick = onOpenAccessibilitySettings
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    DeviceRowItem(
                        icon = Icons.Filled.PowerSettingsNew,
                        title = "System Power / Restart Menu",
                        subtitle = "Opens Android Power Off / Restart dialog via App control",
                        showExternalIcon = false,
                        onClick = { onExecuteAction(DeviceActionType.ACC_POWER_DIALOG, null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    DeviceRowItem(
                        icon = Icons.Filled.Screenshot,
                        title = "Take screenshot",
                        subtitle = "Requires App control enabled",
                        showExternalIcon = false,
                        onClick = { onExecuteAction(DeviceActionType.ACC_TAKE_SCREENSHOT, null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    DeviceRowItem(
                        icon = Icons.Filled.Notifications,
                        title = "Open notifications shade",
                        showExternalIcon = false,
                        onClick = { onExecuteAction(DeviceActionType.ACC_NOTIFICATIONS, null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    DeviceRowItem(
                        icon = Icons.Filled.Settings,
                        title = "All settings",
                        onClick = { onExecuteAction(DeviceActionType.OPEN_SETTINGS, null) }
                    )
                }
            }
        }

        item {
            Text(
                text = "Screen On/Off and Power Menu work via Accessibility App Control. Android security requires final confirmation on protected power screens.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun QuickControlTile(
    icon: ImageVector,
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    OutlinedCard(
        onClick = onClick,
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (highlighted) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
        ),
        border = BorderStroke(
            1.dp,
            if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DeviceRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    statusText: String? = null,
    statusDotColor: Color? = null,
    showExternalIcon: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (statusText != null && statusDotColor != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            if (showExternalIcon) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
