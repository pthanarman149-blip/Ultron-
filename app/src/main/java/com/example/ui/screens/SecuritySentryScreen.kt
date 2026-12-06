package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AuditUiState
import com.example.model.DeviceTelemetry

@Composable
fun SecuritySentryScreen(
    telemetry: DeviceTelemetry,
    auditState: AuditUiState,
    onRefreshTelemetry: () -> Unit,
    onToggleTorch: () -> Unit,
    onRunAudit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ramUsedFraction = if (telemetry.ramTotalMb > 0L) {
        ((telemetry.ramTotalMb - telemetry.ramAvailableMb).toFloat() / telemetry.ramTotalMb.toFloat())
            .coerceIn(0f, 1f)
    } else {
        0f
    }
    val storageUsedFraction = if (telemetry.storageTotalGb > 0f) {
        ((telemetry.storageTotalGb - telemetry.storageFreeGb) / telemetry.storageTotalGb)
            .coerceIn(0f, 1f)
    } else {
        0f
    }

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
                        text = stringResource(R.string.sentry_title),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = stringResource(R.string.sentry_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onRefreshTelemetry,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("refresh_telemetry_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.sentry_refresh_desc)
                    )
                }
            }
        }

        // Real Hardware Telemetry Row 1: Power & Memory
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryMetricCard(
                    icon = Icons.Filled.BatteryChargingFull,
                    title = "POWER CELL",
                    primaryValue = "${telemetry.batteryPercent}%",
                    subtitle = "${telemetry.chargeSource} • ${telemetry.batteryTempC}°C (${telemetry.batteryHealth})",
                    progress = (telemetry.batteryPercent / 100f).coerceIn(0f, 1f),
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricCard(
                    icon = Icons.Filled.Memory,
                    title = "MEMORY POOL",
                    primaryValue = "${telemetry.ramAvailableMb} MB",
                    subtitle = "Free of ${telemetry.ramTotalMb} MB RAM",
                    progress = ramUsedFraction,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Real Hardware Telemetry Row 2: Storage & Network
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryMetricCard(
                    icon = Icons.Filled.Storage,
                    title = "STORAGE ARRAY",
                    primaryValue = "${"%.1f".format(telemetry.storageFreeGb)} GB",
                    subtitle = "Free of ${"%.1f".format(telemetry.storageTotalGb)} GB",
                    progress = storageUsedFraction,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricCard(
                    icon = Icons.Filled.NetworkCheck,
                    title = "NETWORK LINK",
                    primaryValue = telemetry.networkType,
                    subtitle = if (telemetry.downstreamKbps > 0) {
                        "${telemetry.downstreamKbps / 1000} Mbps cap • ${if (telemetry.isMetered) "Metered" else "Unmetered"}"
                    } else {
                        if (telemetry.isMetered) "Metered link" else "Link monitored"
                    },
                    progress = null,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Security Posture & Torch Hardware Card
        item {
            OutlinedCard(
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = if (telemetry.isDeviceSecure) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                        Text(
                            text = "DEVICE POSTURE • ${telemetry.deviceModel}",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Text(
                        text = "${telemetry.androidVersion} • Security Patch: ${telemetry.securityPatch}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (telemetry.isDeviceSecure) {
                            "Screen Lock Verified (PIN / Pattern / Biometric Active) • Media Vol ${telemetry.mediaVolumePercent}%"
                        } else {
                            "Warning: No secure screen lock detected • Media Vol ${telemetry.mediaVolumePercent}%"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (telemetry.isDeviceSecure) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )

                    if (telemetry.torchSupported) {
                        OutlinedButton(
                            onClick = onToggleTorch,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("torch_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (telemetry.torchEnabled) {
                                    Icons.Filled.FlashlightOff
                                } else {
                                    Icons.Filled.FlashlightOn
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (telemetry.torchEnabled) {
                                    "Disengage Rear Torch"
                                } else {
                                    "Engage Rear Torch"
                                }
                            )
                        }
                    }
                }
            }
        }

        // Gemini AI Security Audit
        item {
            OutlinedCard(
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "ULTRON SENTRY DIAGNOSTIC",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Button(
                        onClick = onRunAudit,
                        enabled = auditState !is AuditUiState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sentry_audit_button")
                    ) {
                        if (auditState is AuditUiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Analyzing Device Telemetry…")
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.sentry_audit_btn))
                        }
                    }

                    when (auditState) {
                        is AuditUiState.Idle -> {
                            Text(
                                text = "Run an AI audit to evaluate live power, memory, storage, and security patch posture via Gemini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        is AuditUiState.Loading -> Unit
                        is AuditUiState.Error -> {
                            Text(
                                text = auditState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        is AuditUiState.Success -> {
                            val report = auditState.report
                            Surface(
                                color = when (report.riskLevel) {
                                    "ATTENTION" -> MaterialTheme.colorScheme.errorContainer
                                    "ELEVATED" -> MaterialTheme.colorScheme.secondaryContainer
                                    else -> MaterialTheme.colorScheme.tertiaryContainer
                                },
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = "STATUS: ${report.riskLevel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }

                            Text(
                                text = report.summary,
                                style = MaterialTheme.typography.bodyMedium
                            )

                            if (report.findings.isNotEmpty()) {
                                Text(
                                    text = "KEY FINDINGS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                report.findings.forEach { finding ->
                                    Text(
                                        text = "• $finding",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (report.recommendations.isNotEmpty()) {
                                Text(
                                    text = "RECOMMENDED ACTIONS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                report.recommendations.forEach { rec ->
                                    Text(
                                        text = "→ $rec",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryMetricCard(
    icon: ImageVector,
    title: String,
    primaryValue: String,
    subtitle: String,
    progress: Float?,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = primaryValue,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
