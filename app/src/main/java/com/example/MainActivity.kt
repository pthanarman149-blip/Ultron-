package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.model.ApiProvider
import com.example.service.UltronSentinelService
import com.example.ui.components.UltronBackgroundCanvas
import com.example.ui.screens.ApiKeysScreen
import com.example.ui.screens.AppearanceScreen
import com.example.ui.screens.ArtifactsScreen
import com.example.ui.screens.ConversationScreen
import com.example.ui.screens.HomeHubScreen
import com.example.ui.screens.IdeasScreen
import com.example.ui.screens.LocalModelsScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.MenuDestination
import com.example.ui.screens.PhoneControlsScreen
import com.example.ui.screens.SecuritySentryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SkillsScreen
import com.example.ui.screens.UltronMenuSheet
import com.example.ui.screens.UltronProjectsScreen
import com.example.ui.screens.WorkspaceProtocolsScreen
import com.example.ui.theme.UltronTheme
import com.example.viewmodel.UltronViewModel

const val ROUTE_HOME = "home"
const val ROUTE_CHAT = "chat"
const val ROUTE_ULTRON_MATRIX = "ultron_matrix"
const val ROUTE_MEMORY = "memory"
const val ROUTE_SKILLS = "skills"
const val ROUTE_IDEAS = "ideas"
const val ROUTE_ARTIFACTS = "artifacts"
const val ROUTE_PROTOCOLS = "protocols"
const val ROUTE_SENTRY = "sentry"
const val ROUTE_PHONE_CONTROLS = "phone_controls"
const val ROUTE_LOCAL_MODELS = "local_models"
const val ROUTE_APPEARANCE = "appearance"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_API_KEYS = "api_keys"

private data class RailDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    private var launchVoiceRequested by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or ViewModel creation.
        configureAppCheck(this, intent)

        launchVoiceRequested = intent?.getBooleanExtra(UltronSentinelService.EXTRA_START_VOICE, false) == true
        if (launchVoiceRequested && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
            setTurnScreenOn(true)
            setShowWhenLocked(true)
        }

        // STEP 2: Enable edge-to-edge display and compose UI.
        enableEdgeToEdge()
        setContent {
            UltronAppRoot(
                launchVoiceRequested = launchVoiceRequested,
                onVoiceRequestConsumed = { launchVoiceRequested = false }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(UltronSentinelService.EXTRA_START_VOICE, false)) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
                setTurnScreenOn(true)
                setShowWhenLocked(true)
            }
            launchVoiceRequested = true
        }
    }
}

@Composable
fun UltronAppRoot(
    launchVoiceRequested: Boolean = false,
    onVoiceRequestConsumed: () -> Unit = {},
    viewModel: UltronViewModel = viewModel()
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val sentinelStatus by viewModel.sentinelStatus.collectAsStateWithLifecycle()
    val accessibilityConnected by viewModel.accessibilityConnected.collectAsStateWithLifecycle()
    val connectedProviders by viewModel.connectedProviders.collectAsStateWithLifecycle()
    val installedLocalModels by viewModel.installedLocalModels.collectAsStateWithLifecycle()
    val localDownloadState by viewModel.localDownloadState.collectAsStateWithLifecycle()
    val localEngineState by viewModel.localEngineState.collectAsStateWithLifecycle()
    val torchEnabled by viewModel.torchEnabled.collectAsStateWithLifecycle()
    val attachedImage by viewModel.attachedImage.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val protocols by viewModel.protocols.collectAsStateWithLifecycle()
    val protocolGenState by viewModel.protocolGenState.collectAsStateWithLifecycle()
    val auditState by viewModel.auditState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val activeTaskCategory by viewModel.activeTaskCategory.collectAsStateWithLifecycle()
    val cerebroEntities by viewModel.cerebroEntities.collectAsStateWithLifecycle()
    val cerebroEdges by viewModel.cerebroEdges.collectAsStateWithLifecycle()
    val cerebroRecallHits by viewModel.cerebroRecallHits.collectAsStateWithLifecycle()
    val prometheusPlugins by viewModel.prometheusPlugins.collectAsStateWithLifecycle()
    val swarmReport by viewModel.swarmReport.collectAsStateWithLifecycle()
    val isSwarmRunning by viewModel.isSwarmRunning.collectAsStateWithLifecycle()

    LaunchedEffect(launchVoiceRequested) {
        if (launchVoiceRequested) {
            onVoiceRequestConsumed()
            viewModel.startVoiceCapture()
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

    var showMenuSheet by remember { mutableStateOf(false) }

    val navigateTo: (String) -> Unit = { route ->
        if (route == ROUTE_SENTRY || route == ROUTE_PHONE_CONTROLS) {
            viewModel.refreshTelemetry()
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val pushSubRoute: (String) -> Unit = { route ->
        if (route == ROUTE_SENTRY || route == ROUTE_PHONE_CONTROLS) {
            viewModel.refreshTelemetry()
        }
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    val railDestinations = remember {
        listOf(
            RailDestination(ROUTE_HOME, "Core", Icons.Filled.Hub, Icons.Outlined.Hub),
            RailDestination(ROUTE_PROTOCOLS, "Protocols", Icons.Filled.Tune, Icons.Outlined.Tune),
            RailDestination(ROUTE_PHONE_CONTROLS, "Device", Icons.Filled.PowerSettingsNew, Icons.Outlined.PowerSettingsNew),
            RailDestination(ROUTE_SENTRY, "Sentry", Icons.Filled.Security, Icons.Outlined.Security)
        )
    }

    UltronTheme(
        activeMood = preferences.activeMood,
        appearance = preferences.appearance
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Box(modifier = Modifier.fillMaxSize()) {
                UltronBackgroundCanvas(
                    style = preferences.appearance.background,
                    glowIntensity = preferences.appearance.glowIntensity
                )

                Scaffold(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    contentWindowInsets = WindowInsets.systemBars,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .windowInsetsPadding(WindowInsets.ime.exclude(WindowInsets.navigationBars))
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = androidx.compose.ui.graphics.Color.Transparent
                            ) {
                                railDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTo(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label) }
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_HOME,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 880.dp)
                            ) {
                                composable(ROUTE_HOME) {
                                    HomeHubScreen(
                                        preferences = preferences,
                                        voiceState = voiceState,
                                        sentinelStatus = sentinelStatus,
                                        accessibilityConnected = accessibilityConnected,
                                        isGenerating = isGenerating,
                                        torchEnabled = torchEnabled,
                                        activeTaskCategory = activeTaskCategory,
                                        protocols = protocols,
                                        attachedImage = attachedImage,
                                        onOpenMenu = { showMenuSheet = true },
                                        onOpenSettings = { navigateTo(ROUTE_SETTINGS) },
                                        onOpenChat = { navigateTo(ROUTE_CHAT) },
                                        onOpenMatrix = { navigateTo(ROUTE_ULTRON_MATRIX) },
                                        onToggleAutoSpeak = viewModel::toggleAutoSpeak,
                                        onToggleHandsFree = {
                                            viewModel.setHandsFreeContinuous(!preferences.handsFreeContinuousEnabled)
                                        },
                                        onEnableAccessibility = viewModel::openAccessibilitySettings,
                                        onToggleSentinel24x7 = viewModel::setSentinel24x7,
                                        onToggleVoice = {
                                            if (voiceState.isListening) viewModel.stopVoiceCapture()
                                            else viewModel.startVoiceCapture()
                                        },
                                        onSendCommand = { viewModel.sendCommand(it) },
                                        onExecuteProtocol = viewModel::executeProtocol,
                                        onQuickAction = { viewModel.executeQuickAction(it) },
                                        onAttachImage = viewModel::attachImageFromUri,
                                        onClearAttachedImage = viewModel::clearAttachedImage,
                                        onDismissVoiceError = viewModel::clearVoiceError,
                                        onSelectGujaratLocation = viewModel::setGujaratLocation
                                    )
                                }

                                composable(ROUTE_CHAT) {
                                    ConversationScreen(
                                        messages = messages,
                                        isGenerating = isGenerating,
                                        voiceState = voiceState,
                                        handsFreeEnabled = preferences.handsFreeContinuousEnabled,
                                        attachedImage = attachedImage,
                                        onClose = { navController.popBackStack(ROUTE_HOME, false) },
                                        onOpenMemory = { navigateTo(ROUTE_MEMORY) },
                                        onResetSession = viewModel::clearSession,
                                        onToggleHandsFree = {
                                            viewModel.setHandsFreeContinuous(!preferences.handsFreeContinuousEnabled)
                                        },
                                        onSendCommand = { viewModel.sendCommand(it) },
                                        onToggleVoice = {
                                            if (voiceState.isListening) viewModel.stopVoiceCapture()
                                            else viewModel.startVoiceCapture()
                                        },
                                        onAttachImage = viewModel::attachImageFromUri,
                                        onClearAttachedImage = viewModel::clearAttachedImage,
                                        onExecuteMessageAction = viewModel::executeMessageAction,
                                        onSpeakMessage = viewModel::speakMessage,
                                        onStopSpeaking = viewModel::stopSpeaking,
                                        onSaveArtifact = viewModel::saveArtifact,
                                        onOpenApiKeys = { pushSubRoute(ROUTE_API_KEYS) },
                                        onOpenLocalModels = { pushSubRoute(ROUTE_LOCAL_MODELS) }
                                    )
                                }

                                composable(ROUTE_ULTRON_MATRIX) {
                                    UltronProjectsScreen(
                                        preferences = preferences,
                                        telemetry = telemetry,
                                        activeTaskCategory = activeTaskCategory,
                                        cerebroEntities = cerebroEntities,
                                        cerebroEdges = cerebroEdges,
                                        cerebroHits = cerebroRecallHits,
                                        plugins = prometheusPlugins,
                                        swarmReport = swarmReport,
                                        isSwarmRunning = isSwarmRunning,
                                        hasProximitySensor = viewModel.hasProximitySensor,
                                        hasAccelerometer = viewModel.hasAccelerometer,
                                        onSelectTaskCategory = viewModel::setTaskAnimationCategory,
                                        onSearchCerebro = viewModel::refreshCerebroGraph,
                                        onAddCerebroLink = viewModel::addCerebroNodeAndEdge,
                                        onApplyChronosPreset = viewModel::applyChronosPreset,
                                        onSetDeepVocal = viewModel::setDeepVocalProfile,
                                        onTestDeepVocal = viewModel::testDeepVocalVoice,
                                        onSavePlugin = viewModel::savePrometheusPlugin,
                                        onTogglePlugin = viewModel::togglePrometheusPlugin,
                                        onDeletePlugin = viewModel::deletePrometheusPlugin,
                                        onReloadPlugins = viewModel::reloadPrometheusPlugins,
                                        onRunPlugin = viewModel::runPrometheusPlugin,
                                        onRunSwarm = viewModel::runDroneSwarm,
                                        onUpsertIotNode = viewModel::upsertIotNode,
                                        onDeleteIotNode = viewModel::removeIotNode,
                                        onTriggerIotNode = viewModel::triggerIotNode,
                                        onSetMinorityGestures = viewModel::setMinorityGestures,
                                        onLaunchAutopilot = viewModel::launchWebAutopilot,
                                        onEngageSentryLockdown = viewModel::engageSentryLockdown,
                                        onExecuteQuickAction = { viewModel.executeQuickAction(it) },
                                        onClose = { navController.popBackStack() }
                                    )
                                }

                                composable(ROUTE_MEMORY) {
                                    MemoryScreen(
                                        memories = preferences.memories,
                                        onAddMemory = viewModel::addMemory,
                                        onRemoveMemory = viewModel::removeMemory,
                                        onClose = { navController.popBackStack() }
                                    )
                                }

                                composable(ROUTE_SKILLS) {
                                    SkillsScreen(
                                        onReadClipboard = viewModel::readClipboard,
                                        onGenerateQr = { viewModel.generateQrBitmap(it) },
                                        onAskUltron = { prompt ->
                                            viewModel.sendCommand(prompt)
                                            navigateTo(ROUTE_CHAT)
                                        },
                                        onExecuteAction = { viewModel.executeQuickAction(it) },
                                        onClose = { navController.popBackStack() }
                                    )
                                }

                                composable(ROUTE_IDEAS) {
                                    IdeasScreen(
                                        onRunIdea = { cmd ->
                                            viewModel.sendCommand(cmd)
                                            navigateTo(ROUTE_CHAT)
                                        },
                                        onClose = { navController.popBackStack() }
                                    )
                                }

                                composable(ROUTE_ARTIFACTS) {
                                    ArtifactsScreen(
                                        artifacts = preferences.artifacts,
                                        onRemoveArtifact = viewModel::removeArtifact,
                                        onClose = { navController.popBackStack() }
                                    )
                                }

                                composable(ROUTE_PROTOCOLS) {
                                    WorkspaceProtocolsScreen(
                                        activeMood = preferences.activeMood,
                                        protocols = protocols,
                                        protocolGenState = protocolGenState,
                                        onSelectMood = viewModel::setMood,
                                        onExecuteProtocol = viewModel::executeProtocol,
                                        onGenerateProtocol = viewModel::generateCustomProtocol
                                    )
                                }

                                composable(ROUTE_SENTRY) {
                                    SecuritySentryScreen(
                                        telemetry = telemetry,
                                        auditState = auditState,
                                        onRefreshTelemetry = viewModel::refreshTelemetry,
                                        onToggleTorch = viewModel::toggleTorchDirect,
                                        onRunAudit = viewModel::runSentryAudit
                                    )
                                }

                                composable(ROUTE_PHONE_CONTROLS) {
                                    PhoneControlsScreen(
                                        telemetry = telemetry,
                                        accessibilityConnected = accessibilityConnected,
                                        onExecuteAction = { type, param -> viewModel.executeQuickAction(type, param) },
                                        onOpenAccessibilitySettings = viewModel::openAccessibilitySettings,
                                        onClose = { navController.popBackStack() }
                                    )
                                }

                                composable(ROUTE_APPEARANCE) {
                                    AppearanceScreen(
                                        config = preferences.appearance,
                                        onSelectThemePreset = viewModel::applyThemePreset,
                                        onSelectAccent = viewModel::setAccentPalette,
                                        onSelectFontLook = viewModel::setFontLook,
                                        onSelectCardLook = viewModel::setCardLook,
                                        onSelectCentrepiece = viewModel::setCentrepiece,
                                        onSelectBackground = viewModel::setBackgroundStyle,
                                        onChangeCornerRadius = viewModel::setCornerRadius,
                                        onChangeGlow = viewModel::setGlowIntensity,
                                        onResetDefaults = viewModel::resetAppearanceDefaults,
                                        onDone = { navController.popBackStack() }
                                    )
                                }

                                composable(ROUTE_SETTINGS) {
                                    SettingsScreen(
                                        preferences = preferences,
                                        sentinelStatus = sentinelStatus,
                                        accessibilityConnected = accessibilityConnected,
                                        connectedProviderCount = connectedProviders.size,
                                        onToggleSentinel24x7 = viewModel::setSentinel24x7,
                                        onToggleWakeWord = viewModel::setWakeWordEnabled,
                                        onToggleDirectVoiceNoWake = viewModel::setDirectVoiceNoWakeWord,
                                        onToggleHandsFree = viewModel::setHandsFreeContinuous,
                                        onToggleStartOnBoot = viewModel::setStartOnBootEnabled,
                                        onToggleSpokenReplies = viewModel::toggleAutoSpeak,
                                        onTestVoice = viewModel::testDeepVocalVoice,
                                        onSelectIntelligenceMode = viewModel::setIntelligenceMode,
                                        onSelectPersona = viewModel::setPersona,
                                        onSelectMood = viewModel::setMood,
                                        onOpenApiKeys = { pushSubRoute(ROUTE_API_KEYS) },
                                        onOpenLocalModels = { pushSubRoute(ROUTE_LOCAL_MODELS) },
                                        onOpenDevices = { pushSubRoute(ROUTE_PHONE_CONTROLS) },
                                        onOpenAccessibilitySettings = viewModel::openAccessibilitySettings,
                                        onOpenAppearance = { pushSubRoute(ROUTE_APPEARANCE) },
                                        onClose = { navController.popBackStack() }
                                    )
                                }

                                composable(ROUTE_LOCAL_MODELS) {
                                    LocalModelsScreen(
                                        preferences = preferences,
                                        installedModels = installedLocalModels,
                                        downloadState = localDownloadState,
                                        engineState = localEngineState,
                                        hasHfToken = connectedProviders.contains(ApiProvider.HUGGING_FACE),
                                        onDownloadPreset = viewModel::downloadGgufPreset,
                                        onDownloadCustomUrl = viewModel::downloadCustomGgufUrl,
                                        onCancelDownload = viewModel::cancelGgufDownload,
                                        onImportGgufUri = viewModel::importLocalGgufUri,
                                        onActivateLocalModel = viewModel::activateLocalGguf,
                                        onUnloadLocalModel = viewModel::unloadLocalGguf,
                                        onDeleteLocalModel = viewModel::deleteLocalGguf,
                                        onSaveLlamafileEndpoint = viewModel::setLlamafileEndpoint,
                                        onTestLlamafileEndpoint = viewModel::testLlamafileEndpoint,
                                        onSelectHfCloudModel = viewModel::setHuggingFaceCloudModel,
                                        onOpenApiKeys = { pushSubRoute(ROUTE_API_KEYS) },
                                        onClose = { navController.popBackStack() }
                                    )
                                }

                                composable(ROUTE_API_KEYS) {
                                    ApiKeysScreen(
                                        connectedProviders = connectedProviders,
                                        keyCountFor = viewModel::getProviderKeyCount,
                                        onSaveChanges = viewModel::saveApiKeys,
                                        onRemoveProvider = viewModel::removeApiProvider,
                                        onBackToSettings = { navController.popBackStack() },
                                        onClose = { navController.popBackStack(ROUTE_HOME, false) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showMenuSheet) {
                UltronMenuSheet(
                    spokenRepliesEnabled = preferences.autoSpeakEnabled,
                    onToggleSpokenReplies = viewModel::toggleAutoSpeak,
                    onSelectDestination = { dest ->
                        showMenuSheet = false
                        val route = when (dest) {
                            MenuDestination.CHAT -> ROUTE_CHAT
                            MenuDestination.ULTRON_MATRIX -> ROUTE_ULTRON_MATRIX
                            MenuDestination.MEMORY -> ROUTE_MEMORY
                            MenuDestination.SKILLS -> ROUTE_SKILLS
                            MenuDestination.IDEAS -> ROUTE_IDEAS
                            MenuDestination.ARTIFACTS -> ROUTE_ARTIFACTS
                            MenuDestination.PROTOCOLS -> ROUTE_PROTOCOLS
                            MenuDestination.SENTRY -> ROUTE_SENTRY
                            MenuDestination.PHONE_CONTROLS -> ROUTE_PHONE_CONTROLS
                            MenuDestination.LOCAL_MODELS -> ROUTE_LOCAL_MODELS
                            MenuDestination.APPEARANCE -> ROUTE_APPEARANCE
                            MenuDestination.SETTINGS -> ROUTE_SETTINGS
                        }
                        navigateTo(route)
                    },
                    onDismiss = { showMenuSheet = false }
                )
            }
        }
    }
}
