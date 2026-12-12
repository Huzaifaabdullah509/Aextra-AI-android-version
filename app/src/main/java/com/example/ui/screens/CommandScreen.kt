package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.local.AuditLogEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.EnterpriseTaskEntity
import com.example.data.local.RoutineEntity
import com.example.data.local.SvPreferences
import com.example.domain.DeviceTelemetry
import com.example.domain.EnterpriseRole
import com.example.domain.TaskAnalysis
import com.example.ui.AiStreamUiState
import com.example.ui.NavRoutes
import com.example.ui.components.HoloPanel
import com.example.ui.components.HudCenterCanvas
import com.example.ui.components.HudDataRow
import com.example.ui.components.HudFileDropZone
import com.example.ui.components.MultiAgentCompactStrip
import com.example.ui.components.MultiAgentStatusPanel
import com.example.ui.components.NetworkSparkline
import com.example.ui.components.QuickActionCardsStrip
import com.example.ui.components.ReactorMode
import com.example.ui.components.RingGauge
import com.example.ui.components.SystemLogsDashboardPanel
import com.example.ui.components.VoiceWaveformVisualizer
import com.example.system.MediaCaptureState
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalSvPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SvWarning
import com.example.voice.JarvisVoiceState
import com.example.voice.MicListenState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommandScreen(
    preferences: SvPreferences,
    telemetry: DeviceTelemetry,
    messages: List<ChatMessageEntity>,
    tasks: List<EnterpriseTaskEntity>,
    aiState: AiStreamUiState,
    voiceState: JarvisVoiceState,
    fallbackSpeechRequest: Int,
    lastAnalysis: TaskAnalysis?,
    routines: List<RoutineEntity>,
    activeAgentOverride: String?,
    muted: Boolean,
    attachedFileLabel: String?,
    briefingTitle: String?,
    briefingBody: String?,
    companionState: CompanionUiState = CompanionUiState(),
    engState: EngineeringStudioState = EngineeringStudioState(),
    auditLogs: List<AuditLogEntity> = emptyList(),
    automationLogs: List<String> = emptyList(),
    captureState: MediaCaptureState = MediaCaptureState(),
    onSelectRole: (EnterpriseRole) -> Unit,
    onSendCommand: (String) -> Unit,
    onInterrupt: () -> Unit,
    onClearChat: () -> Unit,
    onDismissError: () -> Unit,
    onToggleMute: () -> Unit,
    onStartRealTimeVoice: () -> Unit,
    onToggleContinuousVoice: () -> Unit,
    onClearVoiceError: () -> Unit,
    onToggleHudStyle: () -> Unit,
    onSetAttachment: (String?) -> Unit,
    onDismissBriefing: () -> Unit,
    onAdvanceTask: (EnterpriseTaskEntity) -> Unit,
    onToggleRoutine: (RoutineEntity) -> Unit,
    onAddRoutine: (String, String, EnterpriseRole, String) -> Unit,
    onDeleteRoutine: (Long) -> Unit,
    onSpeakMessage: (String) -> Unit = {},
    onNavigateToTab: (String) -> Unit
) {
    val context = LocalContext.current
    val pal = LocalSvPalette.current

    var inputText by remember { mutableStateOf("") }
    var showRoutinesSheet by remember { mutableStateOf(false) }
    var showRoutinesInPanel by remember { mutableStateOf(false) }
    var mobileSubTab by remember { mutableStateOf(0) } // 0 = HUD CORE, 1 = SYSTEMS & TASKS
    var voiceStatus by remember { mutableStateOf<String?>(null) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                inputText = spoken
                onSendCommand(spoken)
            }
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val name = runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && idx >= 0) cursor.getString(idx) else null
                }
            }.getOrNull() ?: uri.lastPathSegment ?: "attached_file"
            onSetAttachment(name)
        }
    }

    val launchFallbackVoice = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                "Speak to ${preferences.assistantName} (EN / Roman Urdu)"
            )
        }
        runCatching { speechLauncher.launch(intent) }.onFailure {
            voiceStatus = "Voice dictation unavailable on this device."
        }
    }

    LaunchedEffect(fallbackSpeechRequest) {
        if (fallbackSpeechRequest > 0) {
            launchFallbackVoice()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceStatus = null
            onStartRealTimeVoice()
        } else {
            voiceStatus = "Microphone permission denied. Enable in system settings."
        }
    }

    val triggerMicDictation: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            voiceStatus = null
            onStartRealTimeVoice()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val isMicListening = voiceState.listenState == MicListenState.LISTENING ||
        voiceState.listenState == MicListenState.STARTING

    val reactorMode = when {
        isMicListening -> ReactorMode.LISTENING
        voiceState.isSpeaking || aiState is AiStreamUiState.Streaming -> ReactorMode.STREAMING
        voiceState.listenState == MicListenState.PROCESSING || aiState is AiStreamUiState.Loading -> ReactorMode.THINKING
        else -> ReactorMode.IDLE
    }

    val hudStateLabel = when {
        muted -> "MUTED"
        isMicListening -> "LISTENING"
        voiceState.isSpeaking -> "SPEAKING"
        aiState is AiStreamUiState.Streaming -> "STREAMING"
        voiceState.listenState == MicListenState.PROCESSING || aiState is AiStreamUiState.Loading -> "THINKING"
        aiState is AiStreamUiState.Error -> "FAULT"
        preferences.continuousVoiceMode -> "VOICE ARMED"
        else -> "ONLINE"
    }

    val isBusy = aiState is AiStreamUiState.Loading || aiState is AiStreamUiState.Streaming || voiceState.isSpeaking
    val combinedVoiceError = voiceStatus ?: voiceState.errorMessage

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.bg)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        val isDesktopWide = maxWidth >= 840.dp

        if (isDesktopWide) {
            // ── Exact 3-Column Desktop HUD Layout from sv-ai/gui/window.py ─────
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // LEFT COLUMN (Telemetry, Network Sparkline, Status, Tasks/Routines)
                Column(
                    modifier = Modifier
                        .width(244.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SystemsTelemetryColumn(
                        preferences = preferences,
                        telemetry = telemetry,
                        muted = muted,
                        tasks = tasks,
                        routines = routines,
                        showRoutines = showRoutinesInPanel,
                        onToggleShowRoutines = { showRoutinesInPanel = !showRoutinesInPanel },
                        onAdvanceTask = onAdvanceTask,
                        onRunRoutine = { onSendCommand(it.promptToRun) },
                        onToggleRoutine = onToggleRoutine,
                        onOpenRoutinesSheet = { showRoutinesSheet = true }
                    )
                }

                // CENTER COLUMN (HUD Canvas + Role Switcher + Briefing Panel)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiveSensorPrivacyBanner(
                        isMicListening = isMicListening,
                        captureState = captureState
                    )
                    HudCenterCanvas(
                        assistantName = preferences.assistantName,
                        stateLabel = hudStateLabel,
                        mode = reactorMode,
                        hudStyle = preferences.hudStyle,
                        muted = muted,
                        micAmplitude = voiceState.micRmsNormalized,
                        partialTranscript = voiceState.partialTranscript,
                        activeAgentsCount = companionState.activeAgents.size,
                        reducedMotion = preferences.reducedMotion,
                        onToggleStyle = onToggleHudStyle
                    )

                    HudRoleBar(
                        activeRole = preferences.activeRole,
                        activeAgentOverride = activeAgentOverride,
                        onSelectRole = onSelectRole
                    )

                    AdaptiveModeHudStrip(
                        companionState = companionState,
                        onOpenCompanion = { onNavigateToTab(NavRoutes.COMPANION) }
                    )

                    QuickActionCardsStrip(
                        isListening = isMicListening,
                        onVoiceAction = triggerMicDictation,
                        onOpenSqlStudio = { onNavigateToTab(NavRoutes.STUDIO) },
                        onScanWorkspace = { onSendCommand("Aextra AI, analyze this entire repository") },
                        onCheckDeviceHealth = { onSendCommand("Phone ki battery aur storage check karo") },
                        onOpenOps = { onNavigateToTab(NavRoutes.OPS) },
                        onDailyBriefing = { onSendCommand("Brief me on today's enterprise priorities") }
                    )

                    MultiAgentStatusPanel(
                        preferences = preferences,
                        companionState = companionState,
                        engState = engState,
                        voiceState = voiceState,
                        aiState = aiState,
                        onOpenCompanion = { onNavigateToTab(NavRoutes.COMPANION) },
                        onOpenStudio = { onNavigateToTab(NavRoutes.STUDIO) }
                    )

                    SystemLogsDashboardPanel(
                        auditLogs = auditLogs,
                        automationLogs = automationLogs,
                        onOpenOpsLogs = { onNavigateToTab(NavRoutes.OPS) }
                    )

                    IntentRouteBanner(
                        analysis = lastAnalysis,
                        onNavigateToTab = onNavigateToTab
                    )

                    if (briefingTitle != null && briefingBody != null) {
                        BriefingHoloCard(
                            title = briefingTitle,
                            body = briefingBody,
                            onDismiss = onDismissBriefing
                        )
                    }
                }

                // RIGHT COLUMN (COMMUNICATIONS Log + COMMAND Input)
                Column(
                    modifier = Modifier
                        .width(340.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CommunicationsLogPanel(
                        assistantName = preferences.assistantName,
                        messages = messages,
                        aiState = aiState,
                        voiceState = voiceState,
                        reactorMode = reactorMode,
                        muted = muted,
                        continuousVoice = preferences.continuousVoiceMode,
                        voiceStatus = combinedVoiceError,
                        onDismissError = {
                            onDismissError()
                            voiceStatus = null
                            onClearVoiceError()
                        },
                        onClearChat = onClearChat,
                        onQuickPrompt = onSendCommand,
                        onSpeakMessage = onSpeakMessage,
                        modifier = Modifier.weight(1f)
                    )

                    CommandInputPanel(
                        assistantName = preferences.assistantName,
                        inputText = inputText,
                        onInputChange = { inputText = it },
                        attachedFileLabel = attachedFileLabel,
                        onPickFile = { filePickerLauncher.launch(arrayOf("*/*")) },
                        onClearFile = { onSetAttachment(null) },
                        muted = muted,
                        isListening = isMicListening,
                        continuousVoice = preferences.continuousVoiceMode,
                        isBusy = isBusy,
                        onSend = {
                            if (inputText.isNotBlank()) {
                                onSendCommand(inputText)
                                inputText = ""
                            }
                        },
                        onToggleMute = onToggleMute,
                        onToggleContinuousVoice = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!granted && !preferences.continuousVoiceMode) {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                            onToggleContinuousVoice()
                        },
                        onDictate = triggerMicDictation,
                        onInterrupt = onInterrupt
                    )
                }
            }
        } else {
            // ── Mobile Portrait HUD Layout (exact same sv-ai panels & theme) ───
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Compact HUD Sub-Switch + Quick Telemetry Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HudTabPill(
                        label = "HUD CORE",
                        selected = mobileSubTab == 0,
                        onClick = { mobileSubTab = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hud_subtab_core")
                    )
                    HudTabPill(
                        label = "SYSTEMS & TASKS",
                        selected = mobileSubTab == 1,
                        onClick = { mobileSubTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hud_subtab_systems")
                    )
                }

                if (mobileSubTab == 0) {
                    // HUD CORE: Live Sensor Indicator + Centerpiece Canvas + Role Bar + Transcript + Command Input
                    LiveSensorPrivacyBanner(
                        isMicListening = isMicListening,
                        captureState = captureState
                    )
                    HudCenterCanvas(
                        assistantName = preferences.assistantName,
                        stateLabel = hudStateLabel,
                        mode = reactorMode,
                        hudStyle = preferences.hudStyle,
                        muted = muted,
                        micAmplitude = voiceState.micRmsNormalized,
                        partialTranscript = voiceState.partialTranscript,
                        activeAgentsCount = companionState.activeAgents.size,
                        reducedMotion = preferences.reducedMotion,
                        onToggleStyle = onToggleHudStyle
                    )

                    HudRoleBar(
                        activeRole = preferences.activeRole,
                        activeAgentOverride = activeAgentOverride,
                        onSelectRole = onSelectRole
                    )

                    AdaptiveModeHudStrip(
                        companionState = companionState,
                        onOpenCompanion = { onNavigateToTab(NavRoutes.COMPANION) }
                    )

                    QuickActionCardsStrip(
                        isListening = isMicListening,
                        onVoiceAction = triggerMicDictation,
                        onOpenSqlStudio = { onNavigateToTab(NavRoutes.STUDIO) },
                        onScanWorkspace = { onSendCommand("Aextra AI, analyze this entire repository") },
                        onCheckDeviceHealth = { onSendCommand("Phone ki battery aur storage check karo") },
                        onOpenOps = { onNavigateToTab(NavRoutes.OPS) },
                        onDailyBriefing = { onSendCommand("Brief me on today's enterprise priorities") }
                    )

                    MultiAgentCompactStrip(
                        companionState = companionState,
                        engState = engState,
                        auditLogsCount = auditLogs.size,
                        onOpenSystemsTab = { mobileSubTab = 1 }
                    )

                    IntentRouteBanner(
                        analysis = lastAnalysis,
                        onNavigateToTab = onNavigateToTab
                    )

                    if (briefingTitle != null && briefingBody != null) {
                        BriefingHoloCard(
                            title = briefingTitle,
                            body = briefingBody,
                            onDismiss = onDismissBriefing
                        )
                    }

                    CommunicationsLogPanel(
                        assistantName = preferences.assistantName,
                        messages = messages,
                        aiState = aiState,
                        voiceState = voiceState,
                        reactorMode = reactorMode,
                        muted = muted,
                        continuousVoice = preferences.continuousVoiceMode,
                        voiceStatus = combinedVoiceError,
                        onDismissError = {
                            onDismissError()
                            voiceStatus = null
                            onClearVoiceError()
                        },
                        onClearChat = onClearChat,
                        onQuickPrompt = onSendCommand,
                        onSpeakMessage = onSpeakMessage,
                        modifier = Modifier.weight(1f)
                    )

                    CommandInputPanel(
                        assistantName = preferences.assistantName,
                        inputText = inputText,
                        onInputChange = { inputText = it },
                        attachedFileLabel = attachedFileLabel,
                        onPickFile = { filePickerLauncher.launch(arrayOf("*/*")) },
                        onClearFile = { onSetAttachment(null) },
                        muted = muted,
                        isListening = isMicListening,
                        continuousVoice = preferences.continuousVoiceMode,
                        isBusy = isBusy,
                        onSend = {
                            if (inputText.isNotBlank()) {
                                onSendCommand(inputText)
                                inputText = ""
                            }
                        },
                        onToggleMute = onToggleMute,
                        onToggleContinuousVoice = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!granted && !preferences.continuousVoiceMode) {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                            onToggleContinuousVoice()
                        },
                        onDictate = triggerMicDictation,
                        onInterrupt = onInterrupt
                    )
                } else {
                    // SYSTEMS & TASKS: Multi-Agent Swarm, System Logs, RingGauges, Network, Status, Tasks
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MultiAgentStatusPanel(
                            preferences = preferences,
                            companionState = companionState,
                            engState = engState,
                            voiceState = voiceState,
                            aiState = aiState,
                            onOpenCompanion = { onNavigateToTab(NavRoutes.COMPANION) },
                            onOpenStudio = { onNavigateToTab(NavRoutes.STUDIO) }
                        )

                        SystemLogsDashboardPanel(
                            auditLogs = auditLogs,
                            automationLogs = automationLogs,
                            onOpenOpsLogs = { onNavigateToTab(NavRoutes.OPS) }
                        )

                        SystemsTelemetryColumn(
                            preferences = preferences,
                            telemetry = telemetry,
                            muted = muted,
                            tasks = tasks,
                            routines = routines,
                            showRoutines = showRoutinesInPanel,
                            onToggleShowRoutines = { showRoutinesInPanel = !showRoutinesInPanel },
                            onAdvanceTask = onAdvanceTask,
                            onRunRoutine = {
                                mobileSubTab = 0
                                onSendCommand(it.promptToRun)
                            },
                            onToggleRoutine = onToggleRoutine,
                            onOpenRoutinesSheet = { showRoutinesSheet = true }
                        )
                    }
                }
            }
        }
    }

    if (showRoutinesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showRoutinesSheet = false },
            containerColor = pal.panel
        ) {
            RoutinesManagerSheet(
                preferences = preferences,
                routines = routines,
                onToggleRoutine = onToggleRoutine,
                onRunRoutineNow = { r ->
                    showRoutinesSheet = false
                    mobileSubTab = 0
                    onSendCommand(r.promptToRun)
                },
                onAddRoutine = onAddRoutine,
                onDeleteRoutine = onDeleteRoutine
            )
        }
    }
}

@Composable
private fun LiveSensorPrivacyBanner(
    isMicListening: Boolean,
    captureState: MediaCaptureState
) {
    val active = isMicListening ||
        captureState.isCapturingScreenshot ||
        captureState.isRecordingMic ||
        captureState.isRecordingScreen
    if (!active) return
    val pal = LocalSvPalette.current
    val label = buildList {
        if (isMicListening || captureState.isRecordingMic) add("LIVE MIC LISTENING")
        if (captureState.isCapturingScreenshot || captureState.isRecordingScreen) add(captureState.activeIndicatorLabel.ifBlank { "SCREEN CAPTURE ACTIVE" })
    }.joinToString(" · ")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(pal.red.copy(alpha = 0.16f))
            .border(1.dp, pal.red, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .testTag("live_sensor_privacy_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Default.Mic, contentDescription = "Active sensor indicator", tint = pal.red, modifier = Modifier.size(14.dp))
        Text(
            text = label,
            style = TextStyle(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp),
            color = pal.white,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HudTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalSvPalette.current
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) pal.pri.copy(alpha = 0.16f) else pal.panel)
            .border(
                width = 1.dp,
                color = if (selected) pal.pri else pal.border,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.4.sp
            ),
            color = if (selected) pal.pri else pal.textDim
        )
    }
}

@Composable
private fun SystemsTelemetryColumn(
    preferences: SvPreferences,
    telemetry: DeviceTelemetry,
    muted: Boolean,
    tasks: List<EnterpriseTaskEntity>,
    routines: List<RoutineEntity>,
    showRoutines: Boolean,
    onToggleShowRoutines: () -> Unit,
    onAdvanceTask: (EnterpriseTaskEntity) -> Unit,
    onRunRoutine: (RoutineEntity) -> Unit,
    onToggleRoutine: (RoutineEntity) -> Unit,
    onOpenRoutinesSheet: () -> Unit
) {
    val pal = LocalSvPalette.current

    // 1. SYSTEMS 2x2 RingGauges
    HoloPanel(title = "SYSTEMS", code = "LIVE") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            RingGauge(
                label = "CPU",
                percent = telemetry.cpuPct,
                valueText = "${telemetry.cpuPct.roundToInt()}%",
                size = 86.dp
            )
            RingGauge(
                label = "MEMORY",
                percent = telemetry.memPct,
                valueText = "${telemetry.memPct.roundToInt()}%",
                size = 86.dp
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            RingGauge(
                label = "STORAGE",
                percent = telemetry.storagePct,
                valueText = "${telemetry.storagePct.roundToInt()}%",
                size = 86.dp
            )
            RingGauge(
                label = "TEMP",
                percent = ((telemetry.tempC - 15f) / 65f * 100f).coerceIn(0f, 100f),
                valueText = "${telemetry.tempC.roundToInt()}°C",
                size = 86.dp
            )
        }
    }

    // 2. NETWORK Sparkline
    HoloPanel(
        title = "NETWORK",
        code = String.format(Locale.US, "%.1f KB/s", telemetry.netKbps)
    ) {
        NetworkSparkline(values = telemetry.netHistory)
    }

    // 3. STATUS DataRows
    HoloPanel(title = "STATUS", code = "") {
        HudDataRow("UPTIME", telemetry.uptimeFormatted, pal.green)
        HudDataRow("THREADS", telemetry.activeThreads.toString())
        HudDataRow(
            "NETWORK",
            if (telemetry.netKbps > 1f) "ACTIVE" else "STANDBY",
            if (telemetry.netKbps > 1f) pal.green else pal.pri
        )
        HudDataRow("PLATFORM", "ANDROID")
        HudDataRow("ENGINE", "GEMINI AI", pal.pri)
        HudDataRow("VOICE", if (muted) "MUTED" else if (preferences.ttsEnabled) "TTS ON" else "READY", if (muted) pal.red else pal.green)
    }

    // 4. TASKS / ROUTINES Flip Panel
    HoloPanel(
        title = if (showRoutines) "ROUTINES" else "TASKS",
        code = if (showRoutines) "${routines.size}" else "${tasks.size}",
        headerAction = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (showRoutines) "TASKS" else "ROUTINES",
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = pal.pri,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(pal.pri.copy(alpha = 0.12f))
                        .border(1.dp, pal.pri.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                        .clickable { onToggleShowRoutines() }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                if (showRoutines) {
                    Text(
                        text = "+NEW",
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = pal.acc2,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(pal.acc2.copy(alpha = 0.12f))
                            .clickable { onOpenRoutinesSheet() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    ) {
        if (showRoutines) {
            if (routines.isEmpty()) {
                Text(
                    text = "NO ROUTINES SCHEDULED",
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                    color = pal.textDim
                )
            } else {
                routines.take(5).forEach { r ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = r.title,
                                style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                color = if (r.enabled) pal.white else pal.textDim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = r.scheduleText,
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                                color = pal.pri
                            )
                        }
                        IconButton(onClick = { onRunRoutine(r) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Run Routine", tint = pal.green, modifier = Modifier.size(16.dp))
                        }
                        Switch(
                            checked = r.enabled,
                            onCheckedChange = { onToggleRoutine(r) }
                        )
                    }
                }
            }
        } else {
            if (tasks.isEmpty()) {
                Text(
                    text = "NO ACTIVE TASKS",
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                    color = pal.textDim
                )
            } else {
                tasks.take(6).forEach { t ->
                    val stateCol = when (t.state) {
                        "done", "approved" -> pal.green
                        "review" -> pal.acc2
                        "in_progress" -> pal.pri
                        else -> pal.textMed
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onAdvanceTask(t) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(stateCol)
                        )
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = t.title,
                                style = TextStyle(fontSize = 11.sp),
                                color = pal.white,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${t.assignedRole.uppercase()} · ${t.state.uppercase()}",
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                                color = stateCol
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudRoleBar(
    activeRole: EnterpriseRole,
    activeAgentOverride: String?,
    onSelectRole: (EnterpriseRole) -> Unit
) {
    val pal = LocalSvPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EnterpriseRole.entries.forEach { role ->
            val selected = activeRole == role
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (selected) pal.pri.copy(alpha = 0.16f) else pal.panel)
                    .border(1.dp, if (selected) pal.pri else pal.border, RoundedCornerShape(5.dp))
                    .clickable { onSelectRole(role) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("role_chip_${role.id}")
            ) {
                Text(
                    text = if (selected && activeAgentOverride != null) activeAgentOverride.uppercase() else role.label.uppercase(),
                    style = TextStyle(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp
                    ),
                    color = if (selected) pal.pri else pal.textMed
                )
            }
        }
    }
}

@Composable
private fun AdaptiveModeHudStrip(
    companionState: CompanionUiState,
    onOpenCompanion: () -> Unit
) {
    val pal = LocalSvPalette.current
    val signal = companionState.lastEmotionalSignal
    val highlightCol = when {
        signal?.needsSafetySupport == true -> pal.red
        signal?.suggestBreathingOrBreak == true -> SvWarning
        else -> pal.acc2
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(pal.panel2.copy(alpha = 0.85f))
            .border(1.dp, highlightCol.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .clickable { onOpenCompanion() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("adaptive_mode_hud_strip"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${companionState.activeMode.label.uppercase()} · ${companionState.activeProjectContext}",
                style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 0.8.sp),
                color = highlightCol,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Personalities: ${companionState.blendedPersonalities.joinToString(" + ") { it.label }}" +
                    if (companionState.dagNodes.size > 1) " · ${companionState.dagNodes.size} DAG" else "",
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                color = pal.textDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = "MIND ↗",
            style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp),
            color = pal.pri
        )
    }
}

@Composable
private fun IntentRouteBanner(
    analysis: TaskAnalysis?,
    onNavigateToTab: (String) -> Unit
) {
    val pal = LocalSvPalette.current
    AnimatedVisibility(visible = analysis != null && analysis.suggestedTab != "command") {
        analysis?.let { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.acc.copy(alpha = 0.14f))
                    .border(1.dp, pal.acc.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = pal.pri, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "ROUTE: ${item.taskType.uppercase()} (${item.targetAgent})",
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                    color = pal.white,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "OPEN ${item.suggestedTab.uppercase()}",
                    style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp),
                    color = pal.pri,
                    modifier = Modifier
                        .clickable { onNavigateToTab(item.suggestedTab) }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun BriefingHoloCard(
    title: String,
    body: String,
    onDismiss: () -> Unit
) {
    val pal = LocalSvPalette.current
    HoloPanel(
        title = title,
        code = "BRIEF",
        headerAction = {
            IconButton(onClick = onDismiss, modifier = Modifier.size(22.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Close Briefing", tint = pal.textDim, modifier = Modifier.size(14.dp))
            }
        }
    ) {
        Text(
            text = body,
            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp, lineHeight = 16.sp),
            color = pal.textMed
        )
    }
}

@Composable
private fun CommunicationsLogPanel(
    assistantName: String,
    messages: List<ChatMessageEntity>,
    aiState: AiStreamUiState,
    voiceState: JarvisVoiceState,
    reactorMode: ReactorMode,
    muted: Boolean,
    continuousVoice: Boolean,
    voiceStatus: String?,
    onDismissError: () -> Unit,
    onClearChat: () -> Unit,
    onQuickPrompt: (String) -> Unit,
    onSpeakMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalSvPalette.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    LaunchedEffect(messages.size, aiState, voiceState.partialTranscript) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem((messages.size - 1).coerceAtLeast(0))
        }
    }

    HoloPanel(
        title = "${assistantName.uppercase()} VOICE & CHAT",
        code = if (reactorMode == ReactorMode.LISTENING) "MIC LIVE" else if (voiceState.isSpeaking) "SPEAKING" else "LOG",
        modifier = modifier,
        headerAction = {
            if (messages.isNotEmpty()) {
                IconButton(
                    onClick = onClearChat,
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("clear_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Clear Communications Log",
                        tint = pal.textDim,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    ) {
        // Adaptive Conversational Audio Waveform Visualizer (expands during active mic/TTS/continuous mode)
        val isVoiceExpanded = reactorMode != ReactorMode.IDLE || continuousVoice || voiceState.partialTranscript.isNotBlank()
        VoiceWaveformVisualizer(
            assistantName = assistantName,
            mode = reactorMode,
            muted = muted,
            micAmplitude = voiceState.micRmsNormalized,
            partialTranscript = voiceState.partialTranscript,
            compact = !isVoiceExpanded,
            continuousVoice = continuousVoice
        )
        Spacer(Modifier.height(6.dp))

        // Quick OS & Voice Action Discovery Strip (English / Roman Urdu / Urdu)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "3D Logo" to "Create a 3D logo emblem with physics bounce",
                "Gaming FPS" to "Check 90 FPS gaming headroom and network ping",
                "Research" to "Deep research Jetpack Compose state management",
                "Storyboard" to "Create 9:16 promo reel video storyboard",
                "Battery/RAM" to "Phone ki battery aur storage check karo",
                "Repo Audit" to "SV AI, analyze this entire repository"
            ).forEach { (chipLabel, promptText) ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(pal.panel2)
                        .border(1.dp, pal.border, RoundedCornerShape(4.dp))
                        .clickable { onQuickPrompt(promptText) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = chipLabel,
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Medium),
                        color = pal.pri
                    )
                }
            }
        }

        if (aiState is AiStreamUiState.Error) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.red.copy(alpha = 0.14f))
                    .border(1.dp, pal.red.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ERR // ${aiState.message}",
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                    color = pal.red,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onDismissError) { Text("DISMISS", color = pal.white, fontSize = 10.sp) }
            }
            Spacer(Modifier.height(6.dp))
        }
        if (voiceStatus != null) {
            Text(
                text = "SYS // $voiceStatus",
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                color = pal.red,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .heightIn(min = 140.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty() && aiState !is AiStreamUiState.Streaming) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "SYS  //  NEURAL LINK READY. SELECT A DIRECTIVE OR TYPE BELOW:",
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                            color = pal.pri
                        )
                        listOf(
                            "Brief me on today's enterprise priorities",
                            "Phone ki battery aur storage check karo",
                            "Create a 3D reactor crystal scene with Blender script",
                            "Check 90 FPS gaming headroom and network ping",
                            "Deep research FastAPI SQLite concurrency",
                            "Mera naya FastAPI project plan banao"
                        ).forEach { sample ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(pal.panel2)
                                    .border(1.dp, pal.border, RoundedCornerShape(4.dp))
                                    .clickable { onQuickPrompt(sample) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("› ", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold), color = pal.pri)
                                Text(sample, style = TextStyle(fontSize = 12.sp), color = pal.textMed)
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                val tag = if (isUser) "YOU" else assistantName.uppercase()
                val tagCol = if (isUser) pal.pri else pal.acc2
                val ts = timeFmt.format(Date(msg.createdAt))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isUser) pal.pri.copy(alpha = 0.06f) else pal.panel2.copy(alpha = 0.72f))
                        .border(1.dp, if (isUser) pal.pri.copy(alpha = 0.25f) else pal.border.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isUser) "$tag · ${msg.personaId.uppercase()}" else "$tag · ${msg.modelUsed.ifBlank { "GEMINI" }}",
                            style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 1.sp),
                            color = tagCol,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = ts,
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                                color = pal.textDim
                            )
                            IconButton(
                                onClick = { clipboard.setText(AnnotatedString(msg.content)) },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy Message",
                                    tint = pal.textDim,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            if (!isUser) {
                                IconButton(
                                    onClick = { onSpeakMessage(msg.content) },
                                    modifier = Modifier
                                        .size(26.dp)
                                        .testTag("speak_message_${msg.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Speak Reply Aloud",
                                        tint = pal.acc2,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = msg.content,
                        style = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
                        color = pal.white
                    )
                }
            }

            if (voiceState.partialTranscript.isNotBlank()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(pal.green.copy(alpha = 0.09f))
                            .border(1.dp, pal.green.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "LIVE VOICE TRANSCRIPT",
                            style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp, letterSpacing = 1.sp),
                            color = pal.green
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = voiceState.partialTranscript,
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 12.sp, lineHeight = 16.sp),
                            color = pal.white
                        )
                    }
                }
            }

            if (aiState is AiStreamUiState.Loading || aiState is AiStreamUiState.Streaming) {
                item {
                    val streamTxt = if (aiState is AiStreamUiState.Streaming) aiState.text else "Synthesizing response..."
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(pal.acc.copy(alpha = 0.09f))
                            .border(1.dp, pal.pri.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "${assistantName.uppercase()} · STREAMING",
                            style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = pal.pri
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = streamTxt,
                            style = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
                            color = pal.white
                        )
                    }
                }
            }
        }

        if (messages.isNotEmpty() && aiState !is AiStreamUiState.Loading && aiState !is AiStreamUiState.Streaming) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "Explain simpler",
                    "Roman Urdu mein batao",
                    "Generate code for this",
                    "Summarize key points"
                ).forEach { chip ->
                    Text(
                        text = chip,
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                        color = pal.pri,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(pal.pri.copy(alpha = 0.10f))
                            .border(1.dp, pal.pri.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                            .clickable { onQuickPrompt(chip) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CommandInputPanel(
    assistantName: String,
    inputText: String,
    onInputChange: (String) -> Unit,
    attachedFileLabel: String?,
    onPickFile: () -> Unit,
    onClearFile: () -> Unit,
    muted: Boolean,
    isListening: Boolean,
    continuousVoice: Boolean,
    isBusy: Boolean,
    onSend: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleContinuousVoice: () -> Unit,
    onDictate: () -> Unit,
    onInterrupt: () -> Unit
) {
    val pal = LocalSvPalette.current

    HoloPanel(title = "COMMAND", code = if (isListening) "MIC LIVE" else "INPUT") {
        HudFileDropZone(
            attachedLabel = attachedFileLabel,
            onPickClick = onPickFile,
            onClearClick = onClearFile
        )

        Spacer(Modifier.height(6.dp))

        // Chamfered CommandFrame from sv-ai/gui/widgets.py
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    val cut = 8.dp.toPx()
                    val p = Path().apply {
                        moveTo(cut, 0f); lineTo(w, 0f); lineTo(w, h - cut)
                        lineTo(w - cut, h); lineTo(0f, h); lineTo(0f, cut); close()
                    }
                    drawPath(p, pal.panel2)
                    drawPath(
                        p,
                        if (isListening) pal.green else pal.pri.copy(alpha = 0.48f),
                        style = Stroke(width = if (isListening) 1.5.dp.toPx() else 1.dp.toPx())
                    )
                }
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "›",
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                color = if (isListening) pal.green else pal.pri
            )
            Spacer(Modifier.width(6.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (inputText.isEmpty()) {
                    Text(
                        text = if (isListening) "Listening live..." else "Speak or type to ${assistantName.uppercase()}...",
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 12.sp),
                        color = if (isListening) pal.green else pal.textDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = MonoFontFamily, fontSize = 12.sp, color = pal.white),
                    cursorBrush = SolidColor(pal.pri),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSend() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("command_input")
                )
            }
            IconButton(
                onClick = onDictate,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("voice_input_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Real-time Voice Command Listener",
                    tint = if (isListening) pal.green else pal.pri,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(
                onClick = onSend,
                enabled = inputText.isNotBlank() && !isBusy,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("send_command_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send Command",
                    tint = if (inputText.isNotBlank() && !isBusy) pal.pri else pal.textDim,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Real-time Listen + JARVIS Voice Mode + Interrupt bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val listenCol = if (isListening) pal.green else if (muted) pal.mutedC else pal.pri
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(listenCol.copy(alpha = if (isListening) 0.24f else 0.12f))
                    .border(1.dp, listenCol.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                    .clickable { if (muted) onToggleMute() else onDictate() }
                    .testTag("realtime_listen_button"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (muted) Icons.Default.MicOff else Icons.Default.Mic,
                    contentDescription = null,
                    tint = listenCol,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (muted) "MUTED" else if (isListening) "LISTENING" else "LISTEN",
                    style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp, letterSpacing = 1.sp),
                    color = listenCol
                )
            }

            val jarvisCol = if (continuousVoice) pal.acc2 else pal.textMed
            Row(
                modifier = Modifier
                    .weight(1.15f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (continuousVoice) pal.acc2.copy(alpha = 0.18f) else pal.panel2)
                    .border(1.dp, if (continuousVoice) pal.acc2 else pal.border, RoundedCornerShape(5.dp))
                    .clickable { onToggleContinuousVoice() }
                    .testTag("jarvis_voice_mode_button"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (continuousVoice) "VOICE LIVE: ON" else "${assistantName.uppercase()} VOICE",
                    style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp, letterSpacing = 0.9.sp),
                    color = jarvisCol,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier
                    .weight(0.95f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(pal.red.copy(alpha = if (isBusy || isListening) 0.24f else 0.10f))
                    .border(1.dp, pal.red.copy(alpha = if (isBusy || isListening) 0.9f else 0.45f), RoundedCornerShape(5.dp))
                    .clickable { onInterrupt() }
                    .testTag("interrupt_button"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Stop,
                    contentDescription = null,
                    tint = pal.red,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "STOP",
                    style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp, letterSpacing = 1.sp),
                    color = pal.red
                )
            }
        }
    }
}

@Composable
private fun RoutinesManagerSheet(
    preferences: SvPreferences,
    routines: List<RoutineEntity>,
    onToggleRoutine: (RoutineEntity) -> Unit,
    onRunRoutineNow: (RoutineEntity) -> Unit,
    onAddRoutine: (String, String, EnterpriseRole, String) -> Unit,
    onDeleteRoutine: (Long) -> Unit
) {
    val pal = LocalSvPalette.current
    var newTitle by remember { mutableStateOf("") }
    var newSchedule by remember { mutableStateOf("Daily · 09:00") }
    var newPrompt by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("ROUTINES SCHEDULER", style = MaterialTheme.typography.titleLarge, color = pal.pri)
        }

        items(routines, key = { it.id }) { routine ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = pal.panel2,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, pal.border, MaterialTheme.shapes.small)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(routine.title, style = MaterialTheme.typography.titleMedium, color = pal.white)
                        Text("${routine.scheduleText} • Role: ${routine.targetRole}", style = MaterialTheme.typography.bodySmall, color = pal.pri)
                        Text(routine.promptToRun, style = MaterialTheme.typography.bodySmall, color = pal.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onRunRoutineNow(routine) }) { Text("RUN NOW", color = pal.green) }
                            TextButton(onClick = { onDeleteRoutine(routine.id) }) { Text("REMOVE", color = pal.red) }
                        }
                    }
                    Switch(checked = routine.enabled, onCheckedChange = { onToggleRoutine(routine) })
                }
            }
        }

        item {
            HoloPanel(title = "NEW ROUTINE", code = "ADD") {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    label = { Text("Routine Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = newSchedule,
                    onValueChange = { newSchedule = it },
                    label = { Text("Schedule (e.g. Fri · 17:00)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = newPrompt,
                    onValueChange = { newPrompt = it },
                    label = { Text("Prompt to Execute") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        onAddRoutine(newTitle, newSchedule, preferences.activeRole, newPrompt)
                        newTitle = ""
                        newPrompt = ""
                    },
                    enabled = newTitle.isNotBlank() && newPrompt.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("SAVE ROUTINE")
                }
            }
        }
    }
}
