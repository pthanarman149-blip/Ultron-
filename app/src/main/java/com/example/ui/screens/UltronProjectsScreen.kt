package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CerebroEdge
import com.example.model.CerebroEntity
import com.example.model.CerebroRecallHit
import com.example.model.ChronosWorkspacePreset
import com.example.model.DeepVocalProfile
import com.example.model.DeviceActionType
import com.example.model.DeviceTelemetry
import com.example.model.DroneSwarmReport
import com.example.model.IotDeviceNode
import com.example.model.PrometheusPlugin
import com.example.model.TaskAnimationCategory
import com.example.model.UltronPreferences
import com.example.ui.components.UltronCoreOrb
import kotlin.math.cos
import kotlin.math.sin

private enum class MatrixTab(val label: String) {
    CEREBRO("Cerebro Graph"),
    CHRONOS("Chronos"),
    DEEP_VOCAL("Deep-Vocal"),
    PROMETHEUS("Prometheus"),
    SWARM("Drone Swarm"),
    GENESIS("Genesis IoT"),
    MINORITY("Minority"),
    AUTOPILOT("Autopilot"),
    SENTRY_ANIM("Sentry & HUD")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UltronProjectsScreen(
    preferences: UltronPreferences,
    telemetry: DeviceTelemetry,
    activeTaskCategory: TaskAnimationCategory,
    cerebroEntities: List<CerebroEntity>,
    cerebroEdges: List<CerebroEdge>,
    cerebroHits: List<CerebroRecallHit>,
    plugins: List<PrometheusPlugin>,
    swarmReport: DroneSwarmReport?,
    isSwarmRunning: Boolean,
    hasProximitySensor: Boolean,
    hasAccelerometer: Boolean,
    onSelectTaskCategory: (TaskAnimationCategory) -> Unit,
    onSearchCerebro: (String) -> Unit,
    onAddCerebroLink: (String, String, String, String) -> Unit,
    onApplyChronosPreset: (ChronosWorkspacePreset) -> Unit,
    onSetDeepVocal: (DeepVocalProfile, Float, Float) -> Unit,
    onTestDeepVocal: () -> Unit,
    onSavePlugin: (String, String, String, DeviceActionType, String?) -> Unit,
    onTogglePlugin: (String) -> Unit,
    onDeletePlugin: (String) -> Unit,
    onReloadPlugins: () -> Unit,
    onRunPlugin: (PrometheusPlugin) -> Unit,
    onRunSwarm: (String) -> Unit,
    onUpsertIotNode: (IotDeviceNode) -> Unit,
    onDeleteIotNode: (String) -> Unit,
    onTriggerIotNode: (IotDeviceNode) -> Unit,
    onSetMinorityGestures: (Boolean, Boolean) -> Unit,
    onLaunchAutopilot: (String, String) -> Unit,
    onEngageSentryLockdown: () -> Unit,
    onExecuteQuickAction: (DeviceActionType) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by rememberSaveable { mutableStateOf(MatrixTab.CEREBRO) }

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
                    text = "Ultron Matrix",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "9 PHONE-NATIVE ULTRON SUBSYSTEMS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("matrix_close_button")
            ) {
                Icon(imageVector = Icons.Filled.Close, contentDescription = "Close Ultron Matrix")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MatrixTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = { Text(tab.label) },
                    modifier = Modifier.testTag("matrix_tab_${tab.name.lowercase()}")
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (activeTab) {
                MatrixTab.CEREBRO -> {
                    item {
                        CerebroSection(
                            entities = cerebroEntities,
                            edges = cerebroEdges,
                            hits = cerebroHits,
                            onSearch = onSearchCerebro,
                            onAddLink = onAddCerebroLink
                        )
                    }
                }

                MatrixTab.CHRONOS -> {
                    item {
                        Text(
                            text = "PROJECT CHRONOS · WORKSPACE OVERDRIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    item {
                        OutlinedCard(
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Device Predictive Telemetry",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "RAM Free: ${telemetry.ramAvailableMb}/${telemetry.ramTotalMb} MB • Battery: ${telemetry.batteryPercent}% (${telemetry.batteryTempC}°C) • Net: ${telemetry.networkType}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    items(ChronosWorkspacePreset.entries, key = { it.id }) { preset ->
                        val active = preferences.activeChronosPreset == preset
                        OutlinedCard(
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.surfaceContainer
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(preset.label, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        preset.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { onApplyChronosPreset(preset) },
                                    modifier = Modifier.testTag("chronos_engage_${preset.id}")
                                ) {
                                    Text(if (active) "Active" else "Engage")
                                }
                            }
                        }
                    }
                }

                MatrixTab.DEEP_VOCAL -> {
                    item {
                        DeepVocalSection(
                            preferences = preferences,
                            onSetDeepVocal = onSetDeepVocal,
                            onTestDeepVocal = onTestDeepVocal
                        )
                    }
                }

                MatrixTab.PROMETHEUS -> {
                    item {
                        PrometheusSection(
                            plugins = plugins,
                            onSavePlugin = onSavePlugin,
                            onTogglePlugin = onTogglePlugin,
                            onDeletePlugin = onDeletePlugin,
                            onReloadPlugins = onReloadPlugins,
                            onRunPlugin = onRunPlugin
                        )
                    }
                }

                MatrixTab.SWARM -> {
                    item {
                        DroneSwarmSection(
                            report = swarmReport,
                            isRunning = isSwarmRunning,
                            onRunSwarm = onRunSwarm
                        )
                    }
                }

                MatrixTab.GENESIS -> {
                    item {
                        GenesisIotSection(
                            nodes = preferences.iotNodes,
                            onUpsertNode = onUpsertIotNode,
                            onDeleteNode = onDeleteIotNode,
                            onTriggerNode = onTriggerIotNode,
                            onExecuteQuickAction = onExecuteQuickAction
                        )
                    }
                }

                MatrixTab.MINORITY -> {
                    item {
                        MinoritySensorSection(
                            proximityEnabled = preferences.minorityProximityEnabled,
                            shakeEnabled = preferences.minorityShakeEnabled,
                            hasProximity = hasProximitySensor,
                            hasAccel = hasAccelerometer,
                            onSave = onSetMinorityGestures
                        )
                    }
                }

                MatrixTab.AUTOPILOT -> {
                    item {
                        WebAutopilotSection(onLaunchAutopilot = onLaunchAutopilot)
                    }
                }

                MatrixTab.SENTRY_ANIM -> {
                    item {
                        SentryAndAnimatorSection(
                            preferences = preferences,
                            activeCategory = activeTaskCategory,
                            onSelectCategory = onSelectTaskCategory,
                            onEngageSentryLockdown = onEngageSentryLockdown
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CerebroSection(
    entities: List<CerebroEntity>,
    edges: List<CerebroEdge>,
    hits: List<CerebroRecallHit>,
    onSearch: (String) -> Unit,
    onAddLink: (String, String, String, String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var sourceNode by rememberSaveable { mutableStateOf("") }
    var relationName by rememberSaveable { mutableStateOf("LINKS_TO") }
    var targetNode by rememberSaveable { mutableStateOf("") }
    var recallNote by rememberSaveable { mutableStateOf("") }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "PROJECT CEREBRO · SQLITE VECTOR KNOWLEDGE GRAPH",
            style = MaterialTheme.typography.labelSmall,
            color = primary
        )

        OutlinedCard(
            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Neural Topology (${entities.size} Entities • ${edges.size} Edges)",
                    style = MaterialTheme.typography.titleSmall
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                ) {
                    val count = entities.take(8).size
                    if (count > 0) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val r = minOf(cx, cy) * 0.70f
                        val nodePositions = mutableMapOf<String, Offset>()
                        val shown = entities.take(8)
                        shown.forEachIndexed { idx, ent ->
                            val angle = (2.0 * Math.PI * idx / count) - Math.PI / 2.0
                            val pos = if (idx == 0) Offset(cx, cy) else Offset(
                                x = cx + (cos(angle) * r).toFloat(),
                                y = cy + (sin(angle) * r).toFloat()
                            )
                            nodePositions[ent.name] = pos
                        }
                        edges.forEach { edge ->
                            val from = nodePositions[edge.sourceName]
                            val to = nodePositions[edge.targetName]
                            if (from != null && to != null) {
                                drawLine(primary.copy(alpha = 0.45f), from, to, strokeWidth = 2.dp.toPx())
                            }
                        }
                        shown.forEachIndexed { idx, ent ->
                            val pos = nodePositions[ent.name] ?: return@forEachIndexed
                            drawCircle(
                                color = if (idx == 0) tertiary else secondary.copy(alpha = 0.35f),
                                radius = if (idx == 0) 14.dp.toPx() else 10.dp.toPx(),
                                center = pos
                            )
                            drawCircle(
                                color = primary,
                                radius = if (idx == 0) 7.dp.toPx() else 5.dp.toPx(),
                                center = pos
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("L2 Cosine Vector Recall Search") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("cerebro_search_input")
            )
            Button(
                onClick = { onSearch(query) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("cerebro_search_button")
            ) {
                Text("Recall")
            }
        }

        hits.take(5).forEach { hit ->
            OutlinedCard(
                colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(hit.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Text(
                            text = "L2 ${(hit.similarityScore * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = primary
                        )
                    }
                    Text(hit.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        OutlinedCard(
            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Add Graph Entity & Edge", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = sourceNode,
                    onValueChange = { sourceNode = it },
                    label = { Text("Entity Name (e.g., Vivo Y29)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = relationName,
                        onValueChange = { relationName = it },
                        label = { Text("Relation") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetNode,
                        onValueChange = { targetNode = it },
                        label = { Text("Target Node") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = recallNote,
                    onValueChange = { recallNote = it },
                    label = { Text("Indexed Recall Note") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onAddLink(sourceNode, relationName, targetNode, recallNote)
                        sourceNode = ""
                        targetNode = ""
                        recallNote = ""
                    },
                    enabled = sourceNode.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cerebro_add_node_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Commit to SQLite Graph")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeepVocalSection(
    preferences: UltronPreferences,
    onSetDeepVocal: (DeepVocalProfile, Float, Float) -> Unit,
    onTestDeepVocal: () -> Unit
) {
    var pitch by remember(preferences.vocalPitch) { mutableFloatStateOf(preferences.vocalPitch) }
    var rate by remember(preferences.vocalRate) { mutableFloatStateOf(preferences.vocalRate) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "PROJECT DEEP-VOCAL · JAMES SPADER DSP VOCODER",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DeepVocalProfile.entries.filter { it != DeepVocalProfile.CUSTOM }.forEach { profile ->
                FilterChip(
                    selected = preferences.deepVocalProfile == profile,
                    onClick = { onSetDeepVocal(profile, profile.pitch, profile.rate) },
                    label = { Text(profile.label) },
                    modifier = Modifier.testTag("deep_vocal_${profile.id}")
                )
            }
        }

        OutlinedCard(
            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pitch Modulation: ${"%.2f".format(pitch)}x", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = pitch,
                    onValueChange = { pitch = it },
                    valueRange = 0.60f..1.35f
                )
                Text("Cadence Rate: ${"%.2f".format(rate)}x", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = rate,
                    onValueChange = { rate = it },
                    valueRange = 0.70f..1.45f
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onSetDeepVocal(DeepVocalProfile.CUSTOM, pitch, rate) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("deep_vocal_apply_button")
                    ) {
                        Text("Apply DSP")
                    }
                    Button(
                        onClick = {
                            onSetDeepVocal(DeepVocalProfile.CUSTOM, pitch, rate)
                            onTestDeepVocal()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("deep_vocal_test_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Test Voice")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrometheusSection(
    plugins: List<PrometheusPlugin>,
    onSavePlugin: (String, String, String, DeviceActionType, String?) -> Unit,
    onTogglePlugin: (String) -> Unit,
    onDeletePlugin: (String) -> Unit,
    onReloadPlugins: () -> Unit,
    onRunPlugin: (PrometheusPlugin) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var trigger by rememberSaveable { mutableStateOf("") }
    var param by rememberSaveable { mutableStateOf("") }
    var selectedAction by rememberSaveable { mutableStateOf(DeviceActionType.TOGGLE_TORCH_ON) }

    val availableActions = remember {
        listOf(
            DeviceActionType.TOGGLE_TORCH_ON,
            DeviceActionType.OPEN_CAMERA,
            DeviceActionType.OPEN_WIFI_SETTINGS,
            DeviceActionType.RINGER_VIBRATE,
            DeviceActionType.BRIGHTNESS_30,
            DeviceActionType.BRIGHTNESS_80,
            DeviceActionType.WEB_SEARCH,
            DeviceActionType.SET_TIMER
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PROJECT PROMETHEUS · HOT-RELOAD PLUGINS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            OutlinedButton(
                onClick = onReloadPlugins,
                modifier = Modifier.testTag("prometheus_reload_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("Hot Reload")
            }
        }

        OutlinedCard(
            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Forge Drop-In Android Plugin", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Plugin Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = trigger,
                    onValueChange = { trigger = it },
                    label = { Text("Voice/Chat Trigger Phrase") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    availableActions.forEach { act ->
                        FilterChip(
                            selected = selectedAction == act,
                            onClick = { selectedAction = act },
                            label = { Text(act.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = param,
                    onValueChange = { param = it },
                    label = { Text("Optional Parameter (URL / query / seconds)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onSavePlugin(name, trigger, "${selectedAction.label} macro", selectedAction, param)
                        name = ""
                        trigger = ""
                        param = ""
                    },
                    enabled = name.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("prometheus_forge_button")
                ) {
                    Text("Forge & Save JSON Plugin")
                }
            }
        }

        plugins.forEach { plugin ->
            OutlinedCard(
                colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(plugin.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Trigger: \"${plugin.triggerPhrase}\" • ${plugin.steps.size} steps",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Switch(checked = plugin.enabled, onCheckedChange = { onTogglePlugin(plugin.id) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onRunPlugin(plugin) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Run Plugin")
                        }
                        IconButton(onClick = { onDeletePlugin(plugin.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete plugin", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DroneSwarmSection(
    report: DroneSwarmReport?,
    isRunning: Boolean,
    onRunSwarm: (String) -> Unit
) {
    var goal by rememberSaveable { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "DRONE SWARM · PARALLEL MULTI-AGENT DISPATCHER",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
        OutlinedTextField(
            value = goal,
            onValueChange = { goal = it },
            label = { Text("Mission Objective (Planner + Analyst + Critic run in parallel)") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("swarm_goal_input")
        )
        Button(
            onClick = { onRunSwarm(goal) },
            enabled = !isRunning && goal.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("swarm_launch_button")
        ) {
            if (isRunning) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.size(8.dp))
                Text("Swarm Agents Executing...")
            } else {
                Icon(Icons.Filled.Hub, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("Deploy 3-Drone Swarm")
            }
        }

        if (report != null) {
            listOf(
                "AGENT 01 · TACTICAL PLANNER" to report.plannerOutput,
                "AGENT 02 · SYSTEMS ANALYST" to report.analystOutput,
                "AGENT 03 · RISK CRITIC" to report.criticOutput
            ).forEach { (title, output) ->
                OutlinedCard(
                    colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(output, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun GenesisIotSection(
    nodes: List<IotDeviceNode>,
    onUpsertNode: (IotDeviceNode) -> Unit,
    onDeleteNode: (String) -> Unit,
    onTriggerNode: (IotDeviceNode) -> Unit,
    onExecuteQuickAction: (DeviceActionType) -> Unit
) {
    var nodeName by rememberSaveable { mutableStateOf("") }
    var room by rememberSaveable { mutableStateOf("Command Room") }
    var webhookUrl by rememberSaveable { mutableStateOf("http://192.168.1.50/win&T=2") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "PROJECT GENESIS · SMART ROOM & LAN WEBHOOKS",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onExecuteQuickAction(DeviceActionType.OPEN_WIFI_SETTINGS) },
                modifier = Modifier.weight(1f)
            ) {
                Text("Wi-Fi Panel")
            }
            OutlinedButton(
                onClick = { onExecuteQuickAction(DeviceActionType.OPEN_BLUETOOTH_SETTINGS) },
                modifier = Modifier.weight(1f)
            ) {
                Text("Bluetooth")
            }
        }

        nodes.forEach { node ->
            OutlinedCard(
                colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${node.name} (${node.room})", style = MaterialTheme.typography.titleSmall)
                            Text(node.webhookUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Status: ${node.lastStatus}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { onDeleteNode(node.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete IoT node", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    Button(
                        onClick = { onTriggerNode(node) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Trigger ${node.method} Webhook")
                    }
                }
            }
        }

        OutlinedCard(
            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Add LAN Smart Device / ESP32 / Home Assistant Node", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = nodeName,
                    onValueChange = { nodeName = it },
                    label = { Text("Device Name (e.g., Ceiling Lamp)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Room") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = webhookUrl,
                    onValueChange = { webhookUrl = it },
                    label = { Text("Local HTTP / Webhook URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onUpsertNode(
                            IotDeviceNode(
                                id = "iot_${System.currentTimeMillis()}",
                                name = nodeName.trim(),
                                room = room.trim().ifBlank { "Room" },
                                webhookUrl = webhookUrl.trim()
                            )
                        )
                        nodeName = ""
                    },
                    enabled = nodeName.isNotBlank() && webhookUrl.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("genesis_add_node_button")
                ) {
                    Text("Save IoT Node")
                }
            }
        }
    }
}

@Composable
private fun MinoritySensorSection(
    proximityEnabled: Boolean,
    shakeEnabled: Boolean,
    hasProximity: Boolean,
    hasAccel: Boolean,
    onSave: (Boolean, Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "PROJECT MINORITY · PHONE TOUCHLESS GESTURE TRIGGERS",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
        OutlinedCard(
            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Air-Wave Proximity Voice Trigger", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (hasProximity) "Wave hand near earpiece to wake voice capture hands-free." else "Proximity sensor not present on device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = proximityEnabled,
                        enabled = hasProximity,
                        onCheckedChange = { onSave(it, shakeEnabled) },
                        modifier = Modifier.testTag("minority_proximity_switch")
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Kinetic Double-Shake Torch Toggle", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (hasAccel) "Shake phone twice firmly to toggle rear flashlight." else "Accelerometer unavailable.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = shakeEnabled,
                        enabled = hasAccel,
                        onCheckedChange = { onSave(proximityEnabled, it) },
                        modifier = Modifier.testTag("minority_shake_switch")
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Sensors, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Hardware sensors auto-unregister when disabled or app closes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun WebAutopilotSection(onLaunchAutopilot: (String, String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("Ahmedabad to Delhi") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "WEB AUTOPILOT · PHONE BROWSER & ROUTE LAUNCHER",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Destination, Route, or Search Query") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("autopilot_query_input")
        )
        listOf(
            "flights" to "Search Flights (Google Travel)",
            "trains" to "Search Trains / IRCTC Status",
            "maps" to "Launch Turn-by-Turn Maps Navigation",
            "youtube" to "Autopilot YouTube Search",
            "web" to "Deep Web Recon Search"
        ).forEach { (cat, label) ->
            Button(
                onClick = { onLaunchAutopilot(cat, query) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("autopilot_btn_$cat")
            ) {
                Icon(Icons.Filled.FlightTakeoff, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(label)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SentryAndAnimatorSection(
    preferences: UltronPreferences,
    activeCategory: TaskAnimationCategory,
    onSelectCategory: (TaskAnimationCategory) -> Unit,
    onEngageSentryLockdown: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "SENTRY LOCKDOWN & 60 FPS TASK ANIMATOR (11 CATEGORIES)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )

        OutlinedCard(
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sentry Perimeter Lockdown", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Arms vibrate posture, emits haptic pulse, flashes beacon torch, and locks display via Accessibility.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onEngageSentryLockdown,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sentry_lockdown_button")
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Engage Perimeter Lockdown")
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            UltronCoreOrb(
                isListening = false,
                isProcessing = activeCategory != TaskAnimationCategory.CORE_IDLE,
                isSpeaking = false,
                rmsDb = 0f,
                centrepieceStyle = preferences.appearance.centrepiece,
                taskCategory = activeCategory,
                glowIntensity = preferences.appearance.glowIntensity,
                orbSize = 154.dp,
                onClick = {}
            )
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text(activeCategory.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Text(activeCategory.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TaskAnimationCategory.entries.forEach { cat ->
                FilterChip(
                    selected = activeCategory == cat,
                    onClick = { onSelectCategory(cat) },
                    label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("animator_cat_${cat.id}")
                )
            }
        }
    }
}
