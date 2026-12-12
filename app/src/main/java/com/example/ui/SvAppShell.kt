package com.example.ui

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.system.SvFloatingOverlayController
import com.example.ui.components.FloatingAiOrbBubble
import com.example.ui.components.FloatingAssistantWindow
import com.example.ui.components.FloatingMiniWindowsLayer
import com.example.ui.components.HoloPanel
import com.example.ui.components.HudDataRow
import com.example.ui.components.HudHeaderBar
import com.example.ui.components.HudStatusStrip
import com.example.ui.components.QuickCommandPaletteOverlay
import com.example.ui.screens.CommandScreen
import com.example.ui.screens.CompanionScreen
import com.example.ui.screens.CreativeScreen
import com.example.ui.screens.DeviceOpsScreen
import com.example.ui.screens.EnterpriseScreen
import com.example.ui.screens.FullScreenCompanionOverlay
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalSvPalette
import com.example.ui.theme.MonoFontFamily
import java.util.Locale
import kotlin.math.roundToInt

object NavRoutes {
    const val COMMAND = "command"
    const val COMPANION = "companion"
    const val OPS = "ops"
    const val ENTERPRISE = "enterprise"
    const val STUDIO = "studio"
    const val CREATIVE = "creative"
    const val TOOLS = "tools"
}

private data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navItems = listOf(
    NavTabItem(NavRoutes.COMMAND, "HUD", Icons.Filled.Terminal, Icons.Outlined.Terminal),
    NavTabItem(NavRoutes.COMPANION, "Mind", Icons.Filled.Psychology, Icons.Outlined.Psychology),
    NavTabItem(NavRoutes.OPS, "Ops", Icons.Filled.Devices, Icons.Outlined.Devices),
    NavTabItem(NavRoutes.ENTERPRISE, "Work", Icons.Filled.BusinessCenter, Icons.Outlined.BusinessCenter),
    NavTabItem(NavRoutes.STUDIO, "Studio", Icons.Filled.Build, Icons.Outlined.Build),
    NavTabItem(NavRoutes.CREATIVE, "Art", Icons.Filled.Brush, Icons.Outlined.Brush),
    NavTabItem(NavRoutes.TOOLS, "Tools", Icons.Filled.Tune, Icons.Outlined.Tune)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SvAppShell(viewModel: SvMainViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val pal = LocalSvPalette.current

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val chatAiState by viewModel.chatAiState.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val fallbackSpeechRequest by viewModel.fallbackSpeechRequest.collectAsStateWithLifecycle()
    val lastAnalysis by viewModel.lastAnalysis.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val activeAgentOverride by viewModel.activeAgentOverride.collectAsStateWithLifecycle()
    val muted by viewModel.muted.collectAsStateWithLifecycle()
    val attachedFileLabel by viewModel.attachedFileLabel.collectAsStateWithLifecycle()
    val briefingTitle by viewModel.briefingTitle.collectAsStateWithLifecycle()
    val briefingBody by viewModel.briefingBody.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val approvals by viewModel.approvals.collectAsStateWithLifecycle()
    val sops by viewModel.sops.collectAsStateWithLifecycle()
    val collabMessages by viewModel.collabMessages.collectAsStateWithLifecycle()
    val collabNote by viewModel.collabNote.collectAsStateWithLifecycle()
    val sqlState by viewModel.sqlState.collectAsStateWithLifecycle()
    val codeGenState by viewModel.codeGenState.collectAsStateWithLifecycle()
    val timelineClips by viewModel.timelineClips.collectAsStateWithLifecycle()
    val mediaAssets by viewModel.mediaAssets.collectAsStateWithLifecycle()
    val studioJobs by viewModel.studioJobs.collectAsStateWithLifecycle()
    val projectMemory by viewModel.projectMemory.collectAsStateWithLifecycle()
    val engState by viewModel.engineeringState.collectAsStateWithLifecycle()
    val localRouterState by viewModel.localRouterState.collectAsStateWithLifecycle()
    val briefState by viewModel.briefGenState.collectAsStateWithLifecycle()
    val imageGenState by viewModel.imageGenState.collectAsStateWithLifecycle()
    val systemOpsState by viewModel.systemOpsState.collectAsStateWithLifecycle()
    val accessibilitySnapshot by viewModel.accessibilitySnapshot.collectAsStateWithLifecycle()
    val bridgedNotifications by viewModel.bridgedNotifications.collectAsStateWithLifecycle()
    val pairedDevices by viewModel.pairedDevices.collectAsStateWithLifecycle()
    val backgroundJobs by viewModel.backgroundJobs.collectAsStateWithLifecycle()
    val voiceLogs by viewModel.voiceLogs.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val companionState by viewModel.companionState.collectAsStateWithLifecycle()
    val companionMemory by viewModel.companionMemory.collectAsStateWithLifecycle()
    val wellbeingEntries by viewModel.wellbeingEntries.collectAsStateWithLifecycle()
    val projectContexts by viewModel.projectContexts.collectAsStateWithLifecycle()
    val ambientPreset by viewModel.ambientPreset.collectAsStateWithLifecycle()
    val captureState by viewModel.captureState.collectAsStateWithLifecycle()
    val lastComputerUseResult by viewModel.lastComputerUseResult.collectAsStateWithLifecycle()
    val gamingReport by viewModel.gamingReport.collectAsStateWithLifecycle()
    val researchReport by viewModel.researchReport.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val activity = LocalActivity.current
    var showSetupDrawer by remember { mutableStateOf(false) }
    var showControlsDrawer by remember { mutableStateOf(false) }
    var floatingWindowOpen by remember { mutableStateOf(false) }
    var floatingWindowMinimized by remember { mutableStateOf(false) }
    var companionOverlayOpen by remember { mutableStateOf(false) }
    var companionDisplayMode by remember { mutableStateOf(CompanionDisplayMode.ORB_ONLY) }
    var commandPaletteVisible by remember { mutableStateOf(false) }
    var openMiniWindows by remember { mutableStateOf<List<MiniWindowInstance>>(emptyList()) }
    var nextZOrder by remember { androidx.compose.runtime.mutableIntStateOf(1) }

    val pendingApprovalsCount = approvals.count { it.decision == "pending" } +
        if (systemOpsState.pendingPrivilegedOp != null) 1 else 0
    val (orbState, progressPct) = remember(
        voiceState.listenState,
        voiceState.isSpeaking,
        chatAiState,
        companionState.dagNodes,
        engState.isRunning,
        pendingApprovalsCount,
        voiceState.errorMessage
    ) {
        OrbStateResolver.resolve(
            listenState = voiceState.listenState,
            isSpeaking = voiceState.isSpeaking,
            aiState = chatAiState,
            dagNodes = companionState.dagNodes,
            engineeringBusy = engState.isRunning,
            pendingApprovalsCount = pendingApprovalsCount,
            hasVoiceError = !voiceState.errorMessage.isNullOrBlank()
        )
    }

    val openOrFocusMiniWindow: (MiniWindowKind) -> Unit = { kind ->
        val z = nextZOrder++
        val existing = openMiniWindows.firstOrNull { it.kind == kind }
        openMiniWindows = if (existing != null) {
            openMiniWindows.map {
                if (it.kind == kind) it.copy(isMinimized = false, zOrder = z) else it
            }
        } else {
            val offsetStep = (openMiniWindows.size % 5) * 18f
            openMiniWindows + MiniWindowInstance(
                kind = kind,
                offsetX = 16f + offsetStep,
                offsetY = 58f + offsetStep,
                zOrder = z
            )
        }
    }

    val navigateToTab: (String) -> Unit = { route ->
        val validRoute = if (navItems.any { it.route == route }) route else NavRoutes.COMMAND
        navController.navigate(validRoute) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    val mod = keyEvent.isCtrlPressed || keyEvent.isMetaPressed
                    when {
                        mod && keyEvent.key == Key.K -> {
                            commandPaletteVisible = !commandPaletteVisible
                            true
                        }
                        mod && keyEvent.isShiftPressed && keyEvent.key == Key.C -> {
                            companionOverlayOpen = !companionOverlayOpen
                            true
                        }
                        keyEvent.key == Key.Escape && (commandPaletteVisible || companionOverlayOpen) -> {
                            commandPaletteVisible = false
                            companionOverlayOpen = false
                            true
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = pal.bg,
            topBar = {
                HudHeaderBar(
                    assistantName = preferences.assistantName,
                    protocolText = "MARK LVII",
                    onOpenSetup = { showSetupDrawer = true },
                    onOpenControls = { showControlsDrawer = true },
                    onOpenPalette = { commandPaletteVisible = true },
                    onOpenCompanionMode = { companionOverlayOpen = true }
                )
            },
            bottomBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HudStatusStrip(
                        engineLabel = "GEMINI AI",
                        micLive = !muted,
                        protocolLabel = "MARK LVII"
                    )
                    if (!useRail) {
                        NavigationBar(
                            containerColor = pal.panel,
                            tonalElevation = 0.dp
                        ) {
                            navItems.forEach { item ->
                                val selected = currentDest?.hierarchy?.any { it.route == item.route } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label, maxLines = 1, fontSize = 9.sp) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = pal.pri,
                                        selectedTextColor = pal.pri,
                                        indicatorColor = pal.pri.copy(alpha = 0.16f),
                                        unselectedIconColor = pal.textDim,
                                        unselectedTextColor = pal.textDim
                                    ),
                                    modifier = Modifier.testTag("nav_${item.route}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = pal.panel) {
                        navItems.forEach { item ->
                            val selected = currentDest?.hierarchy?.any { it.route == item.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, fontSize = 10.sp) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = pal.pri,
                                    selectedTextColor = pal.pri,
                                    indicatorColor = pal.pri.copy(alpha = 0.16f),
                                    unselectedIconColor = pal.textDim,
                                    unselectedTextColor = pal.textDim
                                ),
                                modifier = Modifier.testTag("rail_${item.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = NavRoutes.COMMAND,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(NavRoutes.COMMAND) {
                        CommandScreen(
                            preferences = preferences,
                            telemetry = telemetry,
                            messages = messages,
                            tasks = tasks,
                            aiState = chatAiState,
                            voiceState = voiceState,
                            fallbackSpeechRequest = fallbackSpeechRequest,
                            lastAnalysis = lastAnalysis,
                            routines = routines,
                            activeAgentOverride = activeAgentOverride,
                            muted = muted,
                            attachedFileLabel = attachedFileLabel,
                            briefingTitle = briefingTitle,
                            briefingBody = briefingBody,
                            companionState = companionState,
                            engState = engState,
                            auditLogs = auditLogs,
                            automationLogs = systemOpsState.automationLog,
                            captureState = captureState,
                            onSelectRole = viewModel::selectRole,
                            onSendCommand = viewModel::sendCommand,
                            onInterrupt = viewModel::interruptCommand,
                            onClearChat = viewModel::clearChatHistory,
                            onDismissError = viewModel::dismissChatError,
                            onToggleMute = viewModel::toggleMute,
                            onStartRealTimeVoice = viewModel::startRealTimeVoiceListener,
                            onToggleContinuousVoice = viewModel::toggleContinuousVoiceMode,
                            onClearVoiceError = viewModel::clearVoiceError,
                            onToggleHudStyle = viewModel::toggleHudStyle,
                            onSetAttachment = viewModel::setAttachment,
                            onDismissBriefing = viewModel::dismissBriefing,
                            onAdvanceTask = viewModel::advanceEnterpriseTask,
                            onToggleRoutine = viewModel::toggleRoutine,
                            onAddRoutine = viewModel::addRoutine,
                            onDeleteRoutine = viewModel::deleteRoutine,
                            onSpeakMessage = viewModel::speakMessage,
                            onNavigateToTab = navigateToTab
                        )
                    }
                    composable(NavRoutes.COMPANION) {
                        CompanionScreen(
                            preferences = preferences,
                            companionState = companionState,
                            hardwareProfile = systemOpsState.hardwareProfile,
                            ambientPreset = ambientPreset,
                            companionMemories = companionMemory,
                            wellbeingEntries = wellbeingEntries,
                            projectContexts = projectContexts,
                            tasks = tasks,
                            onSetOverrides = viewModel::setAdaptiveOverrides,
                            onSetSupportPreference = viewModel::setSupportPreference,
                            onPauseResumeDagNode = viewModel::pauseResumeDagNode,
                            onCancelDagNode = viewModel::cancelDagNode,
                            onPrioritizeDagNode = viewModel::prioritizeDagNode,
                            onSelectProjectContext = viewModel::selectProjectContext,
                            onGenerateProactiveBriefing = viewModel::generateProactiveBriefing,
                            onSimplifyWorkload = viewModel::simplifyWorkload,
                            onToggleAmbient = viewModel::toggleAmbientPreset,
                            onRecordWellbeing = viewModel::recordWellbeingEntry,
                            onDeleteWellbeing = viewModel::deleteWellbeingEntry,
                            onApproveMemorySuggestion = viewModel::approveMemorySuggestion,
                            onDismissMemorySuggestion = viewModel::dismissMemorySuggestion,
                            onSaveMemoryItem = viewModel::saveCompanionMemoryItem,
                            onUpdateMemoryItem = viewModel::updateCompanionMemoryItem,
                            onDeleteMemoryItem = viewModel::deleteCompanionMemoryItem,
                            onWipeMemoryCategory = viewModel::wipeCompanionMemoryCategory,
                            onToggleMemoryCategory = viewModel::toggleMemoryCategoryAllowed,
                            onExportMemory = viewModel::exportCompanionMemoryJson,
                            onDismissExport = viewModel::dismissExportedMemoryJson,
                            onSaveVoicePrivacySettings = viewModel::saveVoicePrivacySettings
                        )
                    }
                    composable(NavRoutes.OPS) {
                        DeviceOpsScreen(
                            preferences = preferences,
                            opsState = systemOpsState,
                            voiceState = voiceState,
                            accessibilitySnapshot = accessibilitySnapshot,
                            bridgedNotifications = bridgedNotifications,
                            pairedDevices = pairedDevices,
                            backgroundJobs = backgroundJobs,
                            voiceLogs = voiceLogs,
                            auditLogs = auditLogs,
                            onRefreshOps = viewModel::refreshSystemOps,
                            onLaunchApp = viewModel::launchInstalledApp,
                            onOpenSettings = viewModel::openDeviceSettings,
                            onMediaControl = viewModel::controlMedia,
                            onInspectFiles = viewModel::inspectAuthorizedFiles,
                            onOrganizeFiles = viewModel::organizeAuthorizedFiles,
                            onPairDevice = viewModel::pairNewDevice,
                            onToggleDeviceAuth = viewModel::toggleDeviceAuthorization,
                            onDeleteDevice = viewModel::deletePairedDevice,
                            onProbeDevice = viewModel::probePairedDevice,
                            onApprovePrivilegedOp = viewModel::approvePendingPrivilegedOp,
                            onDenyPrivilegedOp = viewModel::denyPendingPrivilegedOp,
                            onToggleJobPause = viewModel::toggleBackgroundJobPause,
                            onRetryJob = viewModel::retryBackgroundJob,
                            onCancelJob = viewModel::cancelBackgroundJob,
                            onSetVoiceOpsConfig = viewModel::setVoiceOpsConfig,
                            onSetSecurityConfig = viewModel::setSecurityConfig,
                            onSelectAudioInput = viewModel::selectAudioInput,
                            onSelectAudioOutput = viewModel::selectAudioOutput,
                            onAccessibilityGlobalAction = viewModel::performAccessibilityAction,
                            onRunMobileAutomationTap = viewModel::runMobileAutomationTap,
                            onRunMobileAutomationTapById = viewModel::runMobileAutomationTapById,
                            onRunMobileAutomationInput = viewModel::runMobileAutomationInput,
                            onRunMobileAutomationMacro = viewModel::runMobileAutomationMacro,
                            onSyncCompanionContext = viewModel::syncCompanionContextToDevice,
                            onExecuteAdbShell = viewModel::executeAdbShellCommand,
                            onOpenValidatedUrl = viewModel::openValidatedIntentUrl,
                            captureState = captureState,
                            lastComputerUseResult = lastComputerUseResult,
                            gamingReport = gamingReport,
                            onExecuteComputerUse = viewModel::executeComputerUseAction,
                            onCaptureScreenSnapshot = viewModel::captureActivityWindowSnapshot,
                            onRunGamingDiagnostics = viewModel::runGamingDiagnostics,
                            onSendCaptureToEditor = { path ->
                                viewModel.sendCaptureImageToEditor(path)
                                navigateToTab(NavRoutes.CREATIVE)
                            },
                            onSetFloatingInterfaceSettings = viewModel::setFloatingInterfaceSettings,
                            onSyncDesktopOverlay = viewModel::syncDesktopOverlayToDevice,
                            onExportDesktopScript = viewModel::exportDesktopCompanionScript
                        )
                    }
                    composable(NavRoutes.ENTERPRISE) {
                        EnterpriseScreen(
                            activeRole = preferences.activeRole,
                            tasks = tasks,
                            approvals = approvals,
                            sops = sops,
                            collabMessages = collabMessages,
                            collabNote = collabNote,
                            onRunWorkflow = viewModel::runEndToEndWorkflow,
                            onAddTask = viewModel::addEnterpriseTask,
                            onAdvanceTask = viewModel::advanceEnterpriseTask,
                            onDeleteTask = viewModel::deleteEnterpriseTask,
                            onDecideApproval = viewModel::decideApproval,
                            onToggleSopStep = viewModel::toggleSopStep,
                            onPostCollabMessage = viewModel::postCollabMessage,
                            onSaveCollabNote = viewModel::saveCollabNote
                        )
                    }
                    composable(NavRoutes.STUDIO) {
                        StudioScreen(
                            sqlState = sqlState,
                            codeGenState = codeGenState,
                            timelineClips = timelineClips,
                            engState = engState,
                            routerState = localRouterState,
                            projectMemory = projectMemory,
                            onSwitchDatabase = viewModel::switchDatabase,
                            onCreateDatabase = viewModel::createNewDatabase,
                            onDeleteDatabase = viewModel::deleteCustomDatabase,
                            onSeedSqlPreset = viewModel::seedSqlPreset,
                            onSelectSqlTable = viewModel::selectSqlTable,
                            onRunSqlQuery = viewModel::runSqlQuery,
                            onCreateSqlTable = viewModel::createSqlTable,
                            onDropSelectedSqlTable = viewModel::dropSelectedSqlTable,
                            onInsertSqlRow = viewModel::insertRowIntoSelectedTable,
                            onUpdateSqlRow = viewModel::updateRowInSelectedTable,
                            onDeleteSqlRow = viewModel::deleteRowFromSelectedTable,
                            onGenerateErd = viewModel::generateErd,
                            onAiDraftSql = viewModel::askAiToDraftSql,
                            onGenerateCode = viewModel::generateFullStackCode,
                            onSaveProjectFiles = viewModel::exportScaffoldToDevice,
                            onAddClip = viewModel::addTimelineClip,
                            onUpdateClip = viewModel::updateTimelineClip,
                            onDeleteClip = viewModel::deleteTimelineClip,
                            onSelectEngProject = viewModel::selectEngineeringProject,
                            onCreateEngProject = viewModel::createEngineeringProject,
                            onRescanEngWorkspace = { viewModel.refreshEngineeringWorkspace() },
                            onOpenEngFile = viewModel::openWorkspaceFile,
                            onRunEngDirective = viewModel::runEngineeringDirective,
                            onApproveEngPatches = viewModel::approveAndApplyPendingPatches,
                            onRejectEngPatches = viewModel::rejectPendingPatches,
                            onRollbackEngCheckpoint = viewModel::rollbackWorkspaceCheckpoint,
                            onRunEngShell = viewModel::runSafeWorkspaceShell,
                            onProbeLocalRuntimes = viewModel::probeLocalModels,
                            onSaveRouterConfig = viewModel::updateLocalRouterConfig,
                            onAutoBuildStoryboard = viewModel::autoBuildVideoStoryboard,
                            onExportEdl = viewModel::exportVideoTimelineEdl,
                            onSpeakVoiceOver = viewModel::speakMessage
                        )
                    }
                    composable(NavRoutes.CREATIVE) {
                        CreativeScreen(
                            briefState = briefState,
                            imageGenState = imageGenState,
                            mediaAssets = mediaAssets,
                            onGenerateBrief = viewModel::generateDesignBrief,
                            onGenerateImage = viewModel::generateCreativeImage,
                            onToggleFavorite = viewModel::toggleMediaFavorite,
                            onDeleteAsset = viewModel::deleteMediaAsset,
                            onSendToTimeline = { asset ->
                                viewModel.sendMediaAssetToTimeline(asset)
                                navigateToTab(NavRoutes.STUDIO)
                            },
                            onEditCurrentBitmap = viewModel::editCreativeImage,
                            onEditMediaAsset = viewModel::editMediaAssetById,
                            onExport3DScene = viewModel::export3DScene
                        )
                    }
                    composable(NavRoutes.TOOLS) {
                        ToolsScreen(
                            preferences = preferences,
                            studioJobs = studioJobs,
                            onToggleDarkTheme = viewModel::toggleDarkTheme,
                            onActivateAgent = { agentId, role ->
                                viewModel.activateAgent(agentId, role)
                                navigateToTab(NavRoutes.COMMAND)
                            },
                            onAiDeepSummarise = viewModel::aiDeepSummarise,
                            onImplementResearchDirective = { directive ->
                                viewModel.runEngineeringDirective(directive)
                                navigateToTab(NavRoutes.STUDIO)
                            },
                            externalResearchReport = researchReport,
                            onRunResearchTopic = viewModel::runResearchTopic
                        )
                    }
                }
            }
        }

        // Layer 2: Multi-Window Draggable/Resizable Floating Mini-Panels
        if (!companionOverlayOpen) {
            FloatingMiniWindowsLayer(
                windows = openMiniWindows,
                maxWidthDp = maxWidth,
                maxHeightDp = maxHeight,
                preferences = preferences,
                orbState = orbState,
                progressPct = progressPct,
                aiState = chatAiState,
                voiceState = voiceState,
                muted = muted,
                telemetry = telemetry,
                hardwareProfile = systemOpsState.hardwareProfile,
                messages = messages,
                tasks = tasks,
                backgroundJobs = backgroundJobs,
                approvals = approvals,
                pendingPrivilegedOp = systemOpsState.pendingPrivilegedOp,
                companionState = companionState,
                engState = engState,
                notifications = bridgedNotifications,
                collabNote = collabNote,
                companionMemory = companionMemory,
                imageGenState = imageGenState,
                mediaAssets = mediaAssets,
                projectContexts = projectContexts,
                onBringToFront = { kind ->
                    val z = nextZOrder++
                    openMiniWindows = openMiniWindows.map { if (it.kind == kind) it.copy(zOrder = z) else it }
                },
                onMoveWindow = { kind, dx, dy ->
                    openMiniWindows = openMiniWindows.map {
                        if (it.kind == kind) it.copy(offsetX = (it.offsetX + dx).coerceAtLeast(8f), offsetY = (it.offsetY + dy).coerceAtLeast(16f)) else it
                    }
                },
                onResizeWindow = { kind, dw, dh ->
                    openMiniWindows = openMiniWindows.map {
                        if (it.kind == kind) it.copy(widthDp = (it.widthDp + dw).coerceIn(220f, 520f), heightDp = (it.heightDp + dh).coerceIn(180f, 540f)) else it
                    }
                },
                onToggleMinimize = { kind ->
                    openMiniWindows = openMiniWindows.map {
                        if (it.kind == kind) it.copy(isMinimized = !it.isMinimized) else it
                    }
                },
                onToggleMaximize = { kind ->
                    openMiniWindows = openMiniWindows.map {
                        if (it.kind == kind) it.copy(isMaximized = !it.isMaximized, isMinimized = false) else it
                    }
                },
                onCloseWindow = { kind ->
                    openMiniWindows = openMiniWindows.filterNot { it.kind == kind }
                },
                onSendCommand = viewModel::sendCommand,
                onStartVoice = viewModel::startRealTimeVoiceListener,
                onToggleMute = viewModel::toggleMute,
                onAdvanceTask = viewModel::advanceEnterpriseTask,
                onDecideApproval = viewModel::decideApproval,
                onApprovePrivilegedOp = viewModel::approvePendingPrivilegedOp,
                onDenyPrivilegedOp = viewModel::denyPendingPrivilegedOp,
                onSaveQuickNote = viewModel::saveQuickWorkspaceNote,
                onSelectProjectContext = viewModel::selectProjectContext
            )

            // Layer 3: Expandable, Draggable, Resizable Floating Assistant Window
            FloatingAssistantWindow(
                visible = floatingWindowOpen && !floatingWindowMinimized,
                maxWidthDp = maxWidth,
                maxHeightDp = maxHeight,
                preferences = preferences,
                orbState = orbState,
                progressPct = progressPct,
                voiceState = voiceState,
                aiState = chatAiState,
                companionState = companionState,
                engState = engState,
                messages = messages,
                tasks = tasks,
                approvals = approvals,
                pendingPrivilegedOp = systemOpsState.pendingPrivilegedOp,
                onSendCommand = viewModel::sendCommand,
                onStartVoice = viewModel::startRealTimeVoiceListener,
                onInterrupt = viewModel::interruptCommand,
                onMinimize = { floatingWindowMinimized = true },
                onClose = {
                    floatingWindowOpen = false
                    floatingWindowMinimized = false
                },
                onEnterCompanion = {
                    floatingWindowOpen = false
                    companionOverlayOpen = true
                },
                onOpenPalette = { commandPaletteVisible = true },
                onOpenMiniWindow = openOrFocusMiniWindow,
                onDecideApproval = viewModel::decideApproval,
                onApprovePrivilegedOp = viewModel::approvePendingPrivilegedOp,
                onDenyPrivilegedOp = viewModel::denyPendingPrivilegedOp
            )

            // Layer 4: Draggable 8-State Floating Particle AI Orb
            if (preferences.floatingOrbEnabled) {
                FloatingAiOrbBubble(
                    maxWidthDp = maxWidth,
                    maxHeightDp = maxHeight,
                    preferences = preferences,
                    orbState = orbState,
                    progressPct = progressPct,
                    micAmplitude = voiceState.micRmsNormalized,
                    runningAgentsCount = companionState.dagNodes.count { it.status.equals("RUNNING", ignoreCase = true) }
                        .coerceAtLeast(if (engState.isRunning) 1 else 0),
                    pendingApprovalsCount = pendingApprovalsCount,
                    isWindowMinimized = floatingWindowOpen && floatingWindowMinimized,
                    onTapOrb = {
                        if (!floatingWindowOpen) {
                            floatingWindowOpen = true
                            floatingWindowMinimized = false
                        } else if (floatingWindowMinimized) {
                            floatingWindowMinimized = false
                        } else {
                            floatingWindowOpen = false
                        }
                    },
                    onDoubleTapOrb = { companionOverlayOpen = true },
                    onStartVoice = viewModel::startRealTimeVoiceListener,
                    onOpenPalette = { commandPaletteVisible = true },
                    onOpenMiniWindow = openOrFocusMiniWindow,
                    onCycleOrbSize = {
                        val nextSize = when {
                            preferences.floatingOrbSizeDp < 58 -> 62
                            preferences.floatingOrbSizeDp < 78 -> 84
                            else -> 50
                        }
                        viewModel.setFloatingInterfaceSettings(orbSizeDp = nextSize)
                    },
                    onCycleOpacity = {
                        val nextOp = when {
                            preferences.floatingOrbOpacity > 0.88f -> 0.72f
                            preferences.floatingOrbOpacity > 0.62f -> 0.50f
                            else -> 0.96f
                        }
                        viewModel.setFloatingInterfaceSettings(orbOpacity = nextOp)
                    },
                    onToggleReducedMotion = {
                        viewModel.setFloatingInterfaceSettings(reducedMotion = !preferences.reducedMotion)
                    },
                    onHideOrb = {
                        viewModel.setFloatingInterfaceSettings(orbEnabled = false)
                    },
                    onLaunchSystemBubble = {
                        if (SvFloatingOverlayController.canDrawOverlays(context)) {
                            SvFloatingOverlayController.startOverlay(context)
                        } else {
                            SvFloatingOverlayController.openOverlayPermissionSettings(context)
                        }
                    }
                )
            }
        }

        // Layer 5: Global Quick Command Palette (Ctrl+K)
        QuickCommandPaletteOverlay(
            visible = commandPaletteVisible,
            onDismiss = { commandPaletteVisible = false },
            onStartVoice = viewModel::startRealTimeVoiceListener,
            onEnterCompanion = { companionOverlayOpen = true },
            onNavigateToTab = navigateToTab,
            onOpenMiniWindow = openOrFocusMiniWindow,
            onSendCommand = viewModel::sendCommand,
            onCaptureScreen = { viewModel.captureActivityWindowSnapshot(activity) },
            onLaunchSystemOverlay = {
                if (SvFloatingOverlayController.canDrawOverlays(context)) {
                    if (SvLiveStateBus.snapshot.value.serviceRunning) {
                        SvFloatingOverlayController.stopOverlay(context)
                    } else {
                        SvFloatingOverlayController.startOverlay(context)
                    }
                } else {
                    SvFloatingOverlayController.openOverlayPermissionSettings(context)
                }
            }
        )

        // Layer 6: Immersive Full-Screen Companion Mode
        if (companionOverlayOpen) {
            FullScreenCompanionOverlay(
                preferences = preferences,
                displayMode = companionDisplayMode,
                orbState = orbState,
                progressPct = progressPct,
                voiceState = voiceState,
                aiState = chatAiState,
                muted = muted,
                companionState = companionState,
                messages = messages,
                tasks = tasks,
                projectContexts = projectContexts,
                onChangeDisplayMode = { companionDisplayMode = it },
                onSendCommand = viewModel::sendCommand,
                onStartVoice = viewModel::startRealTimeVoiceListener,
                onToggleMute = viewModel::toggleMute,
                onToggleContinuousVoice = viewModel::toggleContinuousVoiceMode,
                onInterrupt = viewModel::interruptCommand,
                onSelectProjectContext = viewModel::selectProjectContext,
                onOpenPalette = { commandPaletteVisible = true },
                onExit = { companionOverlayOpen = false }
            )
        }
    }

    // ── SETUP Drawer (sv-ai/gui/window.py _toggle_setup_drawer) ────────────
    if (showSetupDrawer) {
        ModalBottomSheet(
            onDismissRequest = { showSetupDrawer = false },
            containerColor = pal.panel
        ) {
            var assistantInput by remember(preferences.assistantName) { mutableStateOf(preferences.assistantName) }
            var userInput by remember(preferences.userName) { mutableStateOf(preferences.userName) }
            var hexInput by remember(preferences.accentHex) { mutableStateOf(preferences.accentHex) }

            val swatches = listOf(
                "#00D4FF" to "Cyan",
                "#A855F7" to "Violet",
                "#00FF88" to "Emerald",
                "#E879F9" to "Magenta",
                "#FF3355" to "Crimson",
                "#FFB020" to "Amber"
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HoloPanel(title = "CUSTOMISE ASSISTANT", code = "HUD THEME") {
                    OutlinedTextField(
                        value = assistantInput,
                        onValueChange = { assistantInput = it },
                        label = { Text("Assistant Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = userInput,
                        onValueChange = { userInput = it },
                        label = { Text("Your Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "PRIMARY HUD HUE",
                        style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 10.sp, letterSpacing = 1.2.sp),
                        color = pal.textDim
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        swatches.forEach { (hex, label) ->
                            val swatchColor = Color(android.graphics.Color.parseColor(hex))
                            val selected = hexInput.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) Color.White else pal.border,
                                        shape = CircleShape
                                    )
                                    .clickable { hexInput = hex }
                                    .testTag("swatch_$label")
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { hexInput = it },
                        label = { Text("Hex Accent (#RRGGBB)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    ControlToggleRow(
                        title = "Dark Cosmic Theme",
                        subtitle = "Switch between Deep Navy Dark HUD and Bright Light Workspace",
                        checked = preferences.darkTheme,
                        onToggle = { viewModel.toggleDarkTheme() }
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            viewModel.setCustomization(assistantInput, userInput, hexInput)
                            showSetupDrawer = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apply_setup_button")
                    ) {
                        Text("APPLY HUD THEME & IDENTITY")
                    }
                }

                HoloPanel(title = "EXECUTIVE BRIEFING & MEMORY", code = "SYS") {
                    HudDataRow("MESSAGES LOGGED", messages.size.toString())
                    HudDataRow("ENTERPRISE TASKS", tasks.size.toString())
                    HudDataRow("PENDING APPROVALS", approvals.count { it.decision == "pending" }.toString())
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            val pendingCount = approvals.count { it.decision == "pending" }
                            val activeTasks = tasks.count { it.state != "done" }
                            viewModel.openBriefing(
                                title = "EXECUTIVE BRIEFING",
                                body = "ROLE: ${preferences.activeRole.label.uppercase()}\n" +
                                    "ACTIVE TASKS: $activeTasks  |  PENDING APPROVALS: $pendingCount\n" +
                                    "SYSTEM LOAD: CPU ${telemetry.cpuPct.toInt()}%  ·  MEM ${telemetry.memPct.toInt()}%  ·  TEMP ${telemetry.tempC.toInt()}°C\n" +
                                    "ENGINES: Gemini AI Logic (Cloud) + SQLite Studio + Offline Tools ONLINE"
                            )
                            showSetupDrawer = false
                            navigateToTab(NavRoutes.COMMAND)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("PIN BRIEFING TO HUD CENTERPIECE")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // ── CONTROLS Drawer (sv-ai/gui/window.py _toggle_controls_drawer) ──────
    if (showControlsDrawer) {
        ModalBottomSheet(
            onDismissRequest = { showControlsDrawer = false },
            containerColor = pal.panel
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HoloPanel(title = "HUD & JARVIS VOICE CONTROLS", code = "LIVE") {
                    ControlToggleRow(
                        title = "JARVIS Continuous Voice Mode",
                        subtitle = "Hands-free TTS replies + auto-listen after response",
                        checked = preferences.continuousVoiceMode,
                        onToggle = { viewModel.toggleContinuousVoiceMode() }
                    )
                    ControlToggleRow(
                        title = "Spoken TTS Output",
                        subtitle = "Read aloud Gemini replies using JARVIS vocal profile",
                        checked = preferences.ttsEnabled,
                        onToggle = { viewModel.toggleTts() }
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "VOCAL PITCH (${String.format(Locale.US, "%.2fx", preferences.jarvisVoicePitch)})",
                        style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 10.sp, letterSpacing = 1.sp),
                        color = pal.pri
                    )
                    Slider(
                        value = preferences.jarvisVoicePitch,
                        onValueChange = { viewModel.setJarvisVoicePitch(it) },
                        valueRange = 0.72f..1.15f
                    )
                    OutlinedButton(
                        onClick = { viewModel.speakJarvisTestGreeting() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("TEST JARVIS AUDIO FEEDBACK", color = pal.pri)
                    }
                    Spacer(Modifier.height(6.dp))
                    ControlToggleRow(
                        title = "Holographic Avatar Face",
                        subtitle = "Switch centerpiece between 3D Reactor Core and Holo Face",
                        checked = preferences.hudStyle == "face",
                        onToggle = { viewModel.toggleHudStyle() }
                    )
                    ControlToggleRow(
                        title = "Mute Audio / Mic",
                        subtitle = "Suppresses spoken TTS and cancels active mic",
                        checked = muted,
                        onToggle = { viewModel.toggleMute() }
                    )
                    ControlToggleRow(
                        title = "Wake-Word Gate ('Hey ${preferences.assistantName}')",
                        subtitle = "Require wake prefix on incoming commands",
                        checked = preferences.wakeWordGated,
                        onToggle = { viewModel.toggleWakeWord() }
                    )
                    ControlToggleRow(
                        title = "Quiet Hours (${preferences.quietHoursWindow})",
                        subtitle = "Pause automatic voice output overnight",
                        checked = preferences.quietHoursEnabled,
                        onToggle = { viewModel.toggleQuietHours() }
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            viewModel.interruptCommand()
                            showControlsDrawer = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("INTERRUPT ACTIVE AI & VOICE", color = pal.red)
                    }
                }

                HoloPanel(title = "FLOATING ORB & MINI-WINDOWS", code = "OVERLAY") {
                    ControlToggleRow(
                        title = "Show Floating AI Orb",
                        subtitle = "Draggable particle orb (Tap: Window, 2xTap: Companion, Hold: Menu)",
                        checked = preferences.floatingOrbEnabled,
                        onToggle = { viewModel.setFloatingInterfaceSettings(orbEnabled = !preferences.floatingOrbEnabled) }
                    )
                    ControlToggleRow(
                        title = "Reduced-Motion Accessibility",
                        subtitle = "Soften orbital spin & transition motion for sensitive hardware/eyes",
                        checked = preferences.reducedMotion,
                        onToggle = { viewModel.setFloatingInterfaceSettings(reducedMotion = !preferences.reducedMotion) }
                    )
                    Text(
                        text = "ORB SIZE (${preferences.floatingOrbSizeDp}dp)",
                        style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 10.sp, letterSpacing = 1.sp),
                        color = pal.pri
                    )
                    Slider(
                        value = preferences.floatingOrbSizeDp.toFloat(),
                        onValueChange = { viewModel.setFloatingInterfaceSettings(orbSizeDp = it.roundToInt()) },
                        valueRange = 44f..104f
                    )
                    Text(
                        text = "ORB OPACITY (${(preferences.floatingOrbOpacity * 100).roundToInt()}%)",
                        style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 10.sp, letterSpacing = 1.sp),
                        color = pal.pri
                    )
                    Slider(
                        value = preferences.floatingOrbOpacity,
                        onValueChange = { viewModel.setFloatingInterfaceSettings(orbOpacity = it) },
                        valueRange = 0.35f..1.0f
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MiniWindowKind.entries.forEach { kind ->
                            OutlinedButton(onClick = {
                                openOrFocusMiniWindow(kind)
                                showControlsDrawer = false
                            }) {
                                Text(kind.shortTag, fontSize = 10.sp, color = pal.pri)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            showControlsDrawer = false
                            companionOverlayOpen = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("OPEN FULL-SCREEN COMPANION MODE", color = pal.acc2)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ControlToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    val pal = LocalSvPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = pal.white, fontSize = 14.sp)
            Text(subtitle, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.textDim)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}
