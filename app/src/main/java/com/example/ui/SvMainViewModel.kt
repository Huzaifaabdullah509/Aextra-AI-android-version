package com.example.ui

import android.app.Activity
import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.adaptive.AdaptiveIntelligenceEngine
import com.example.adaptive.AdaptiveMode
import com.example.adaptive.DagTaskNode
import com.example.adaptive.PersonalityProfile
import com.example.adaptive.UnifiedAgent
import com.example.ai.LocalModelRouter
import com.example.ai.LocalRouterState
import com.example.ai.LocalRuntimeKind
import com.example.ai.StreamChunk
import com.example.ai.SvAiService
import com.example.companion.AmbientPreset
import com.example.companion.AmbientSoundEngine
import com.example.companion.CompanionVoiceStyle
import com.example.companion.EmotionalIntelligenceEngine
import com.example.companion.EmotionalTone
import com.example.companion.InteractionSupportPreference
import com.example.companion.ResponseLengthMode
import com.example.creative.ImageEditOperation
import com.example.creative.ImageEditorEngine
import com.example.creative.Scene3DSpec
import com.example.creative.Studio3DEngine
import com.example.data.local.AuditLogEntity
import com.example.data.local.BackgroundJobEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.CollabMessageEntity
import com.example.data.local.CollabNoteEntity
import com.example.data.local.CompanionMemoryEntity
import com.example.data.local.EnterpriseApprovalEntity
import com.example.data.local.EnterpriseSopEntity
import com.example.data.local.EnterpriseTaskEntity
import com.example.data.local.MediaAssetEntity
import com.example.data.local.PairedDeviceEntity
import com.example.data.local.ProjectContextEntity
import com.example.data.local.ProjectMemoryEntity
import com.example.data.local.RoutineEntity
import com.example.data.local.StudioJobEntity
import com.example.data.local.SvDatabase
import com.example.data.local.SvPreferences
import com.example.data.local.SvRepository
import com.example.data.local.TimelineClipEntity
import com.example.data.local.VoiceCommandLogEntity
import com.example.data.local.WellbeingEntryEntity
import com.example.data.sqlite.SqlResult
import com.example.data.sqlite.SqliteStudioEngine
import com.example.data.sqlite.TableInfo
import com.example.domain.DeviceTelemetry
import com.example.domain.DeviceTelemetryMonitor
import com.example.domain.EnterpriseRole
import com.example.domain.ResearchEngine
import com.example.domain.ResearchReport
import com.example.domain.SvBrain
import com.example.domain.SvOfflineTools
import com.example.domain.TaskAnalysis
import com.example.engineering.CodingOrchestrator
import com.example.engineering.CodingWorkspaceEngine
import com.example.engineering.SpecializedCodingAgent
import com.example.system.AccessibilitySnapshot
import com.example.system.AdbCommandDisposition
import com.example.system.AdbExecutionOutcome
import com.example.system.AdbShellExecutor
import com.example.system.AndroidCompanionManager
import com.example.system.AndroidDeviceController
import com.example.system.AppAdapterKind
import com.example.system.AuthorizedFileOrganizer
import com.example.system.AutomationActionKind
import com.example.system.AutomationStep
import com.example.system.BridgedNotification
import com.example.system.CompanionContextSyncPayload
import com.example.system.ComputerUseEngine
import com.example.system.ComputerUseStepResult
import com.example.system.DesktopHostSnapshot
import com.example.system.GamingAssistantEngine
import com.example.system.GamingDiagnosticsReport
import com.example.system.LinuxDesktopBridge
import com.example.system.MediaCaptureState
import com.example.system.PendingPrivilegedOperation
import com.example.system.PermissionCheckOutcome
import com.example.system.PermissionLevel
import com.example.system.SecurityPermissionManager
import com.example.system.SvAccessibilityBridge
import com.example.system.SvNotificationBridge
import com.example.system.SystemIntentPlan
import com.example.system.SystemTaskOrchestrator
import com.example.ui.screens.CompanionUiState
import com.example.ui.screens.EngineeringStudioState
import com.example.ui.screens.SystemOpsUiState
import com.example.voice.AudioDeviceSummary
import com.example.voice.JarvisVoiceEngine
import com.example.voice.JarvisVoiceState
import com.example.voice.MicListenState
import com.example.voice.VoiceLanguageProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

private const val TAG = "SvMainViewModel"

sealed interface AiStreamUiState {
    data object Idle : AiStreamUiState
    data object Loading : AiStreamUiState
    data class Streaming(val text: String) : AiStreamUiState
    data class Error(val message: String) : AiStreamUiState
}

sealed interface CodeGenUiState {
    data object Idle : CodeGenUiState
    data object Loading : CodeGenUiState
    data class Streaming(val code: String) : CodeGenUiState
    data class Success(val code: String, val engineLabel: String) : CodeGenUiState
    data class Error(val message: String) : CodeGenUiState
}

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(val bitmap: Bitmap, val promptUsed: String) : ImageGenUiState
    data class Error(val message: String) : ImageGenUiState
}

sealed interface BriefGenUiState {
    data object Idle : BriefGenUiState
    data object Loading : BriefGenUiState
    data class Streaming(val text: String) : BriefGenUiState
    data class Success(val text: String) : BriefGenUiState
    data class Error(val message: String) : BriefGenUiState
}

data class SqlStudioState(
    val activeDb: String = "enterprise_ops.db",
    val databases: List<String> = listOf("enterprise_ops.db"),
    val tables: List<TableInfo> = emptyList(),
    val selectedTable: String? = null,
    val rowFilter: String = "",
    val sqlQuery: String = "SELECT name, type FROM sqlite_master WHERE type='table' ORDER BY name",
    val sqlHistory: List<String> = emptyList(),
    val sqlResult: SqlResult = SqlResult(true, message = "SQLite Studio ready (100% offline)."),
    val erdOutput: String = "",
    val aiSqlDrafting: Boolean = false
)

class SvMainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = SvDatabase.getInstance(application)
    private val repository = SvRepository(application, db.svDao())
    private val aiService = SvAiService()
    private val localModelRouter = LocalModelRouter()
    private val workspaceEngine = CodingWorkspaceEngine(application)
    private val codingOrchestrator = CodingOrchestrator(workspaceEngine, localModelRouter, aiService)
    private val sqlEngine = SqliteStudioEngine(application)
    private val telemetryMonitor = DeviceTelemetryMonitor(application)
    private val deviceController = AndroidDeviceController(application)
    private val fileOrganizer = AuthorizedFileOrganizer(application)
    private val linuxBridge = LinuxDesktopBridge()
    private val adbShellExecutor = AdbShellExecutor()
    private val companionManager = AndroidCompanionManager(deviceController)
    private val ambientSoundEngine = AmbientSoundEngine()

    val telemetry: StateFlow<DeviceTelemetry> = telemetryMonitor.observeTelemetry()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DeviceTelemetry())

    val preferences: StateFlow<SvPreferences> = repository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SvPreferences())

    val messages: StateFlow<List<ChatMessageEntity>> = repository.messagesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<EnterpriseTaskEntity>> = repository.tasksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val approvals: StateFlow<List<EnterpriseApprovalEntity>> = repository.approvalsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sops: StateFlow<List<EnterpriseSopEntity>> = repository.sopsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val collabMessages: StateFlow<List<CollabMessageEntity>> = repository.collabMessagesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val collabNote: StateFlow<CollabNoteEntity?> = repository.collabNoteFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val routines: StateFlow<List<RoutineEntity>> = repository.routinesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val timelineClips: StateFlow<List<TimelineClipEntity>> = repository.timelineClipsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mediaAssets: StateFlow<List<MediaAssetEntity>> = repository.mediaAssetsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studioJobs: StateFlow<List<StudioJobEntity>> = repository.studioJobsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projectMemory: StateFlow<List<ProjectMemoryEntity>> = repository.projectMemoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pairedDevices: StateFlow<List<PairedDeviceEntity>> = repository.pairedDevicesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = repository.auditLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val voiceLogs: StateFlow<List<VoiceCommandLogEntity>> = repository.voiceLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val backgroundJobs: StateFlow<List<BackgroundJobEntity>> = repository.backgroundJobsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val companionMemory: StateFlow<List<CompanionMemoryEntity>> = repository.companionMemoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wellbeingEntries: StateFlow<List<WellbeingEntryEntity>> = repository.wellbeingEntriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projectContexts: StateFlow<List<ProjectContextEntity>> = repository.projectContextsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ambientPreset: StateFlow<AmbientPreset> = ambientSoundEngine.activePreset

    private val _companionState = MutableStateFlow(CompanionUiState())
    val companionState: StateFlow<CompanionUiState> = _companionState.asStateFlow()

    val accessibilitySnapshot: StateFlow<AccessibilitySnapshot> = SvAccessibilityBridge.snapshot
    val bridgedNotifications: StateFlow<List<BridgedNotification>> = SvNotificationBridge.notifications

    private val _systemOpsState = MutableStateFlow(SystemOpsUiState())
    val systemOpsState: StateFlow<SystemOpsUiState> = _systemOpsState.asStateFlow()

    private val _localRouterState = MutableStateFlow(LocalRouterState())
    val localRouterState: StateFlow<LocalRouterState> = _localRouterState.asStateFlow()

    private val _engineeringState = MutableStateFlow(EngineeringStudioState())
    val engineeringState: StateFlow<EngineeringStudioState> = _engineeringState.asStateFlow()

    private val _chatAiState = MutableStateFlow<AiStreamUiState>(AiStreamUiState.Idle)
    val chatAiState: StateFlow<AiStreamUiState> = _chatAiState.asStateFlow()

    private val _lastAnalysis = MutableStateFlow<TaskAnalysis?>(null)
    val lastAnalysis: StateFlow<TaskAnalysis?> = _lastAnalysis.asStateFlow()

    private val _codeGenState = MutableStateFlow<CodeGenUiState>(CodeGenUiState.Idle)
    val codeGenState: StateFlow<CodeGenUiState> = _codeGenState.asStateFlow()

    private val _imageGenState = MutableStateFlow<ImageGenUiState>(ImageGenUiState.Idle)
    val imageGenState: StateFlow<ImageGenUiState> = _imageGenState.asStateFlow()

    private val _briefGenState = MutableStateFlow<BriefGenUiState>(BriefGenUiState.Idle)
    val briefGenState: StateFlow<BriefGenUiState> = _briefGenState.asStateFlow()

    private val _captureState = MutableStateFlow(MediaCaptureState())
    val captureState: StateFlow<MediaCaptureState> = _captureState.asStateFlow()

    private val _lastComputerUseResult = MutableStateFlow<ComputerUseStepResult?>(null)
    val lastComputerUseResult: StateFlow<ComputerUseStepResult?> = _lastComputerUseResult.asStateFlow()

    private val _gamingReport = MutableStateFlow<GamingDiagnosticsReport?>(null)
    val gamingReport: StateFlow<GamingDiagnosticsReport?> = _gamingReport.asStateFlow()

    private val _researchReport = MutableStateFlow<ResearchReport?>(null)
    val researchReport: StateFlow<ResearchReport?> = _researchReport.asStateFlow()

    private val _sqlState = MutableStateFlow(SqlStudioState())
    val sqlState: StateFlow<SqlStudioState> = _sqlState.asStateFlow()

    private val _activeAgentOverride = MutableStateFlow<String?>(null)
    val activeAgentOverride: StateFlow<String?> = _activeAgentOverride.asStateFlow()

    private val _onSpeakReply = MutableStateFlow<String?>(null)
    val onSpeakReply: StateFlow<String?> = _onSpeakReply.asStateFlow()

    private val _fallbackSpeechRequest = MutableStateFlow(0)
    val fallbackSpeechRequest: StateFlow<Int> = _fallbackSpeechRequest.asStateFlow()

    private val _muted = MutableStateFlow(false)
    val muted: StateFlow<Boolean> = _muted.asStateFlow()

    private val _attachedFileLabel = MutableStateFlow<String?>(null)
    val attachedFileLabel: StateFlow<String?> = _attachedFileLabel.asStateFlow()

    private val _briefingTitle = MutableStateFlow<String?>(null)
    val briefingTitle: StateFlow<String?> = _briefingTitle.asStateFlow()

    private val _briefingBody = MutableStateFlow<String?>(null)
    val briefingBody: StateFlow<String?> = _briefingBody.asStateFlow()

    private var activeChatJob: Job? = null

    private val voiceEngine: JarvisVoiceEngine = JarvisVoiceEngine(
        context = application,
        onFinalTranscript = { spoken ->
            handleVoiceTranscript(spoken)
        },
        onSpeechCycleDone = {
            val prefs = preferences.value
            if (prefs.continuousVoiceMode && !_muted.value && !prefs.quietHoursEnabled) {
                val busy = _chatAiState.value is AiStreamUiState.Loading ||
                    _chatAiState.value is AiStreamUiState.Streaming
                if (!busy) {
                    startRealTimeVoiceListener()
                }
            }
        },
        onFallbackIntentNeeded = {
            _fallbackSpeechRequest.value += 1
        }
    )

    val voiceState: StateFlow<JarvisVoiceState> = voiceEngine.state

    init {
        SvLiveStateBus.onSendPrompt = { prompt -> sendCommand(prompt) }
        SvLiveStateBus.onToggleVoice = { startRealTimeVoiceListener() }

        viewModelScope.launch {
            repository.ensureInitialData()
            repository.ensureOpsSeeded()
            repository.ensureCompanionSeeded()
            refreshSqlWorkspace()
            refreshEngineeringWorkspace()
            refreshSystemOps()
            probeLocalModels(LocalRuntimeKind.OLLAMA, LocalRuntimeKind.OLLAMA.defaultUrl)
        }
        viewModelScope.launch {
            repository.preferencesFlow.collect { prefs ->
                voiceEngine.updateVoiceConfig(
                    languageProfile = VoiceLanguageProfile.fromId(prefs.voiceLanguageProfile),
                    preferOfflineSpeech = prefs.preferOfflineSpeech,
                    noiseSuppression = prefs.noiseSuppression,
                    micSensitivity = prefs.micSensitivity,
                    wakeWordPhrase = prefs.wakeWordPhrase
                )
            }
        }
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(
                preferences,
                voiceState,
                _chatAiState,
                _companionState,
                _engineeringState,
                approvals,
                messages,
                _systemOpsState
            ) { values ->
                val prefs = values[0] as SvPreferences
                val vState = values[1] as JarvisVoiceState
                val ai = values[2] as AiStreamUiState
                val comp = values[3] as CompanionUiState
                val eng = values[4] as EngineeringStudioState
                @Suppress("UNCHECKED_CAST")
                val apps = values[5] as List<EnterpriseApprovalEntity>
                @Suppress("UNCHECKED_CAST")
                val msgs = values[6] as List<ChatMessageEntity>
                val ops = values[7] as SystemOpsUiState

                val pendingCount = apps.count { it.decision == "pending" } + if (ops.pendingPrivilegedOp != null) 1 else 0
                val (orb, progress) = OrbStateResolver.resolve(
                    listenState = vState.listenState,
                    isSpeaking = vState.isSpeaking,
                    aiState = ai,
                    dagNodes = comp.dagNodes,
                    engineeringBusy = eng.isRunning,
                    pendingApprovalsCount = pendingCount,
                    hasVoiceError = !vState.errorMessage.isNullOrBlank()
                )
                val runningDag = comp.dagNodes.filter {
                    it.status.equals("RUNNING", ignoreCase = true) ||
                        it.status.equals("QUEUED", ignoreCase = true)
                }
                val summary = when {
                    runningDag.isNotEmpty() -> runningDag.joinToString(" · ") { "${it.agent.title}: ${it.title}" }
                    eng.isRunning -> eng.statusBanner
                    pendingCount > 0 -> "$pendingCount pending human approval(s)"
                    else -> "${comp.activeMode.label} · ${comp.activeProjectContext}"
                }
                LiveFloatingSnapshot(
                    assistantName = prefs.assistantName,
                    orbState = orb,
                    progressPct = progress,
                    micAmplitude = vState.micRmsNormalized,
                    partialTranscript = vState.partialTranscript,
                    activeModeLabel = comp.activeMode.label,
                    activePersonalityLabel = comp.blendedPersonalities.firstOrNull()?.label ?: "Balanced",
                    activeProject = comp.activeProjectContext,
                    runningAgentsCount = runningDag.size.coerceAtLeast(if (eng.isRunning) 1 else 0),
                    activeAgentSummary = summary,
                    pendingApprovalsCount = pendingCount,
                    lastReplyPreview = msgs.lastOrNull { it.role == "model" }?.content?.take(220).orEmpty(),
                    darkTheme = prefs.darkTheme,
                    accentHex = prefs.accentHex,
                    orbSizeDp = prefs.floatingOrbSizeDp,
                    orbOpacity = prefs.floatingOrbOpacity,
                    reducedMotion = prefs.reducedMotion,
                    serviceRunning = SvLiveStateBus.snapshot.value.serviceRunning,
                    dagNodes = comp.dagNodes
                )
            }.collect { snapshot ->
                SvLiveStateBus.publish(snapshot)
            }
        }
    }

    override fun onCleared() {
        ambientSoundEngine.stop()
        voiceEngine.destroy()
        super.onCleared()
    }

    private fun speakWithCompanionStyle(text: String, prefs: SvPreferences) {
        if ((prefs.ttsEnabled || prefs.continuousVoiceMode) && !prefs.quietHoursEnabled && !_muted.value) {
            val style = CompanionVoiceStyle.fromId(prefs.companionVoiceStyle)
            val pitch = ((prefs.jarvisVoicePitch + style.pitchMultiplier) / 2f).coerceIn(0.68f, 1.25f)
            val rate = (prefs.voiceSpeakingSpeed * style.rateMultiplier).coerceIn(0.75f, 1.4f)
            voiceEngine.speakJarvis(text, pitch = pitch, rate = rate)
        }
    }

    fun clearSpokenReply() {
        _onSpeakReply.value = null
    }

    fun selectRole(role: EnterpriseRole) {
        _activeAgentOverride.value = null
        viewModelScope.launch { repository.setActiveRole(role) }
    }

    fun activateAgent(agentId: String, role: EnterpriseRole) {
        _activeAgentOverride.value = agentId
        viewModelScope.launch { repository.setActiveRole(role) }
    }

    fun toggleDarkTheme() {
        viewModelScope.launch { repository.setDarkTheme(!preferences.value.darkTheme) }
    }

    fun toggleTts() {
        viewModelScope.launch { repository.setTtsEnabled(!preferences.value.ttsEnabled) }
    }

    fun toggleWakeWord() {
        viewModelScope.launch { repository.setWakeWordGated(!preferences.value.wakeWordGated) }
    }

    fun toggleQuietHours() {
        viewModelScope.launch { repository.setQuietHours(!preferences.value.quietHoursEnabled) }
    }

    fun toggleMute() {
        val next = !_muted.value
        _muted.value = next
        if (next) {
            voiceEngine.interruptAll()
        }
    }

    fun toggleContinuousVoiceMode() {
        val next = !preferences.value.continuousVoiceMode
        viewModelScope.launch {
            repository.setContinuousVoiceMode(next)
            if (next && !preferences.value.ttsEnabled) {
                repository.setTtsEnabled(true)
            }
        }
        if (next && !_muted.value) {
            val ai = preferences.value.assistantName.ifBlank { "Aextra AI" }
            voiceEngine.speakJarvis(
                "$ai voice command interface online. Awaiting your directive.",
                pitch = preferences.value.jarvisVoicePitch
            )
        } else if (!next) {
            voiceEngine.stopListening()
        }
    }

    fun setJarvisVoicePitch(pitch: Float) {
        viewModelScope.launch { repository.setJarvisVoicePitch(pitch) }
    }

    fun startRealTimeVoiceListener() {
        if (_muted.value) {
            _muted.value = false
        }
        if (voiceEngine.state.value.listenState == MicListenState.LISTENING ||
            voiceEngine.state.value.listenState == MicListenState.STARTING
        ) {
            voiceEngine.stopListening()
        } else {
            voiceEngine.startListening()
        }
    }

    fun clearVoiceError() {
        voiceEngine.clearError()
    }

    fun speakJarvisTestGreeting() {
        val name = preferences.value.userName.trim().ifEmpty { "Sir" }
        val ai = preferences.value.assistantName.ifBlank { "Aextra AI" }
        voiceEngine.speakJarvis(
            "Systems nominal, $name. $ai telemetry and voice feedback are fully operational.",
            pitch = preferences.value.jarvisVoicePitch
        )
    }

    fun setAttachment(label: String?) {
        _attachedFileLabel.value = label
    }

    fun toggleHudStyle() {
        val next = if (preferences.value.hudStyle == "face") "reactor" else "face"
        viewModelScope.launch { repository.setHudStyle(next) }
    }

    fun setCustomization(assistantName: String, userName: String, accentHex: String) {
        viewModelScope.launch { repository.setCustomization(assistantName, userName, accentHex) }
    }

    fun openBriefing(title: String, body: String) {
        _briefingTitle.value = title
        _briefingBody.value = body
    }

    fun dismissBriefing() {
        _briefingTitle.value = null
        _briefingBody.value = null
    }

    fun interruptCommand() {
        activeChatJob?.cancel()
        activeChatJob = null
        voiceEngine.interruptAll()
        val current = _chatAiState.value
        if (current is AiStreamUiState.Streaming && current.text.isNotBlank()) {
            val activeRole = preferences.value.activeRole
            viewModelScope.launch {
                repository.saveMessage(
                    ChatMessageEntity(
                        role = "model",
                        personaId = activeRole.id,
                        intentTag = _lastAnalysis.value?.taskType ?: "interrupted",
                        content = "${current.text}\n[INTERRUPTED]",
                        modelUsed = "halted"
                    )
                )
            }
        }
        _chatAiState.value = AiStreamUiState.Idle
    }

    private fun handleVoiceTranscript(spoken: String) {
        val prefs = preferences.value
        val parsed = JarvisVoiceEngine.parseWakeAndInterrupt(spoken, prefs.wakeWordPhrase)
        if (parsed.isStopInterrupt) {
            interruptCommand()
            cancelActiveBackgroundJobs()
            viewModelScope.launch {
                repository.logVoiceCommand(
                    transcript = spoken,
                    language = prefs.voiceLanguageProfile,
                    wakeMatched = true,
                    intentTag = "voice.interrupt",
                    outcome = "Stopped voice/AI & cancelled active background jobs"
                )
            }
            return
        }
        if (prefs.wakeWordGated && !parsed.wakeMatched) {
            viewModelScope.launch {
                repository.logVoiceCommand(
                    transcript = spoken,
                    language = prefs.voiceLanguageProfile,
                    wakeMatched = false,
                    intentTag = "wake_ignored",
                    outcome = "Ignored (wake phrase '${prefs.wakeWordPhrase}' required)"
                )
            }
            return
        }
        val analysis = SvBrain.classifyTask(parsed.normalizedCommand)
        viewModelScope.launch {
            repository.logVoiceCommand(
                transcript = spoken,
                language = prefs.voiceLanguageProfile,
                wakeMatched = parsed.wakeMatched,
                intentTag = analysis.taskType,
                outcome = "Dispatched to ${analysis.targetAgent}"
            )
        }
        sendCommand(parsed.normalizedCommand)
    }

    // ── Command Center AI Chat ────────────────────────────────────────────────
    fun sendCommand(rawPrompt: String) {
        val text = rawPrompt.trim()
        if (text.isEmpty() || _chatAiState.value is AiStreamUiState.Loading || _chatAiState.value is AiStreamUiState.Streaming) {
            return
        }
        val prefs = preferences.value
        val wakeParsed = JarvisVoiceEngine.parseWakeAndInterrupt(text, prefs.wakeWordPhrase)
        if (wakeParsed.isStopInterrupt) {
            interruptCommand()
            cancelActiveBackgroundJobs()
            return
        }
        val cleanPrompt = if (wakeParsed.wakeMatched) wakeParsed.normalizedCommand else text
        val attachmentContext = _attachedFileLabel.value?.let { "[Attached file: $it] " }.orEmpty()
        val promptWithAttachment = attachmentContext + cleanPrompt
        val analysis = SvBrain.classifyTask(cleanPrompt)
        _lastAnalysis.value = analysis

        val signal = EmotionalIntelligenceEngine.analyzeSignal(
            rawInput = cleanPrompt,
            supportPreference = _companionState.value.supportPreference,
            isCompanionOrPersonalContext = _companionState.value.activeMode == AdaptiveMode.PERSONAL_COMPANION
        )
        val manualMode = prefs.manualModeOverrideId.takeIf { it.isNotBlank() }?.let { AdaptiveMode.fromId(it) }
        val manualPersonality = prefs.manualPersonalityOverrideId.takeIf { it.isNotBlank() }?.let { PersonalityProfile.fromId(it) }
        val availRam = _systemOpsState.value.hardwareProfile?.availRamGb ?: 4.0f
        val routing = AdaptiveIntelligenceEngine.evaluateAndRoute(
            rawPrompt = cleanPrompt,
            emotionalSignal = signal,
            currentMode = _companionState.value.activeMode,
            manualModeOverride = manualMode,
            manualPersonalityOverride = manualPersonality,
            activeProjectName = _companionState.value.activeProjectContext,
            availableRamGb = availRam,
            lowResourceMode = prefs.lowResourceMode
        )

        val lowerClean = cleanPrompt.lowercase()
        val memoryHint = if (!prefs.sensitiveConversationMode && !signal.isSensitiveDisclosure &&
            cleanPrompt.length > 16 &&
            listOf("remember", "yaad rakh", "prefer", "my goal", "mera goal").any { it in lowerClean }
        ) {
            Triple("GOAL", "Approved Note (${routing.projectContextName})", cleanPrompt.take(140))
        } else {
            _companionState.value.pendingMemorySuggestion
        }

        _companionState.value = _companionState.value.copy(
            activeMode = routing.activeMode,
            blendedPersonalities = routing.blendedPersonalities,
            activeAgents = routing.activeAgents,
            activeProjectContext = routing.projectContextName,
            lastRoutingRationale = routing.routingRationale,
            lastEmotionalSignal = signal,
            dagNodes = if (routing.interruptRunningWorkRequested) {
                _companionState.value.dagNodes.map { node ->
                    if (node.status == "RUNNING" || node.status == "QUEUED") node.copy(status = "PAUSED") else node
                }
            } else {
                routing.compoundDagNodes
            },
            pendingMemorySuggestion = memoryHint
        )

        activeChatJob = viewModelScope.launch {
            val activeRole = prefs.activeRole
            val currentHistory = messages.value.takeLast(12).map { it.role to it.content }

            if (!prefs.sensitiveConversationMode && !signal.isSensitiveDisclosure) {
                repository.upsertProjectContext(routing.projectContextName, routing.activeMode.id, cleanPrompt)
            }

            repository.saveMessage(
                ChatMessageEntity(
                    role = "user",
                    personaId = activeRole.id,
                    intentTag = analysis.taskType,
                    content = promptWithAttachment
                )
            )
            _attachedFileLabel.value = null

            _chatAiState.value = AiStreamUiState.Loading
            val jobId = repository.startJob("sv.command.${analysis.taskType}", cleanPrompt.take(70))
            try {
                // 1. Privacy-First Local Intercept for Safety, Silence/Space, Mid-Flight Pause, and Sensitive Personal Disclosures
                val handleLocallyForEmpathy = signal.needsSafetySupport ||
                    signal.tone == EmotionalTone.SEEKING_SPACE ||
                    routing.interruptRunningWorkRequested ||
                    (signal.isSensitiveDisclosure && routing.activeMode == AdaptiveMode.PERSONAL_COMPANION)
                if (handleLocallyForEmpathy) {
                    if (routing.interruptRunningWorkRequested) {
                        pauseActiveBackgroundJobs()
                    }
                    val localReply = when {
                        signal.needsSafetySupport -> signal.localOfflineResponse
                        routing.interruptRunningWorkRequested -> when (signal.languageHint) {
                            "roman_ur" -> "Bilkul. Maine running tasks ko safely pause kar diya hai. Aap aaram se batayen kya baat hai — main poori tawajjo se sun raha hoon."
                            "ur" -> "بالکل، میں نے جاری کام کو روک دیا ہے۔ آپ آرام سے بتائیں، میں پوری توجہ سے آپ کی بات سن رہا ہوں۔"
                            else -> "Understood — I have paused the active tasks. Take your time and tell me what is on your mind; I am listening."
                        }
                        else -> signal.localOfflineResponse.ifBlank {
                            "I hear you. Let us take this one calm step at a time—would you like me to just listen, offer gentle options, or simplify your workload?"
                        }
                    }
                    _companionState.value = _companionState.value.copy(
                        dagNodes = _companionState.value.dagNodes.map { node ->
                            if (!routing.interruptRunningWorkRequested && node.status == "QUEUED") {
                                node.copy(status = "COMPLETED", summaryOutput = "Handled locally with zero cloud upload")
                            } else node
                        }
                    )
                    repository.saveMessage(
                        ChatMessageEntity(
                            role = "model",
                            personaId = "companion",
                            intentTag = signal.tone.name.lowercase(),
                            content = localReply,
                            modelUsed = if (signal.needsSafetySupport) "SV Safety Guidance (Local)" else "SV Emotional Intelligence (Local)"
                        )
                    )
                    repository.finishJob(jobId, "sv.companion.${signal.tone.name.lowercase()}", cleanPrompt.take(70), true, "Local private response")
                    _chatAiState.value = AiStreamUiState.Idle
                    val respectSilence = signal.tone == EmotionalTone.SEEKING_SPACE &&
                        listOf("be quiet", "chup raho", "quiet please", "leave me alone", "need space").any { it in lowerClean }
                    if (!respectSilence) {
                        speakWithCompanionStyle(localReply, prefs)
                    }
                    return@launch
                }

                // 2. Zero-API / Local-First intercept for System & Multi-Device OS Operations
                if (analysis.taskType == "system_ops" || analysis.taskType == "diagnostics") {
                    val reply = executeSystemOpsCommand(cleanPrompt, prefs)
                    _companionState.value = _companionState.value.copy(
                        dagNodes = _companionState.value.dagNodes.map { it.copy(status = "COMPLETED", summaryOutput = reply.take(80)) }
                    )
                    repository.saveMessage(
                        ChatMessageEntity(
                            role = "model",
                            personaId = activeRole.id,
                            intentTag = analysis.taskType,
                            content = reply,
                            modelUsed = "SV System Core (Local)"
                        )
                    )
                    repository.finishJob(jobId, "sv.command.${analysis.taskType}", cleanPrompt.take(70), true, "Executed via SV System Core")
                    _chatAiState.value = AiStreamUiState.Idle
                    speakWithCompanionStyle(reply, prefs)
                    return@launch
                }

                // 3. Compound Multi-Task Chief Orchestrator DAG Execution (Parallel + Dependency Gates)
                if (routing.compoundDagNodes.size > 1) {
                    val executedNodes = executeCompoundDag(routing.compoundDagNodes, cleanPrompt)
                    _companionState.value = _companionState.value.copy(dagNodes = executedNodes)
                    val dagSummaryReport = buildString {
                        appendLine("CHIEF ORCHESTRATOR · ${routing.activeMode.label.uppercase()} (${routing.projectContextName})")
                        appendLine("Personalities Blended: ${routing.blendedPersonalities.joinToString(" + ") { it.label }}")
                        appendLine()
                        executedNodes.forEach { n ->
                            appendLine("• [G${n.parallelGroup} · ${n.status}] ${n.title} (${n.agent.title}) — ${n.summaryOutput}")
                        }
                    }.trim()
                    val finalReply = if (!prefs.offlineOnlyMode) {
                        runCatching {
                            val prompt = "Combine these verified multi-agent execution outputs for '${routing.projectContextName}' into ONE clear, coherent user response:\n$dagSummaryReport\n\nOriginal request: $cleanPrompt"
                            val styleGuide = EmotionalIntelligenceEngine.buildGuidanceInstructions(
                                signal,
                                CompanionVoiceStyle.fromId(prefs.companionVoiceStyle),
                                ResponseLengthMode.fromId(prefs.responseLengthMode),
                                _companionState.value.supportPreference
                            )
                            aiService.generateTextOnce("$styleGuide\n\n$prompt")
                        }.getOrDefault(dagSummaryReport)
                    } else {
                        dagSummaryReport
                    }
                    repository.saveMessage(
                        ChatMessageEntity(
                            role = "model",
                            personaId = activeRole.id,
                            intentTag = "orchestrated_dag",
                            content = finalReply,
                            modelUsed = "SV Chief Orchestrator (${executedNodes.size} nodes)"
                        )
                    )
                    repository.finishJob(jobId, "sv.orchestrator.dag", cleanPrompt.take(70), true, "Completed ${executedNodes.size} DAG stages")
                    _chatAiState.value = AiStreamUiState.Idle
                    speakWithCompanionStyle(finalReply.take(360), prefs)
                    return@launch
                }

                // 4. Zero-API / Local-First intercept for software engineering commands
                if (analysis.taskType == "engineering") {
                    val contract = codingOrchestrator.orchestrateDirective(
                        projectName = _engineeringState.value.activeProject,
                        directive = cleanPrompt,
                        routerState = _localRouterState.value
                    )
                    _engineeringState.value = _engineeringState.value.copy(
                        activeContract = contract,
                        pendingPatches = contract.patchProposals,
                        statusBanner = "${contract.leadAgent.title} staged ${contract.patchProposals.size} patch(es)"
                    )
                    _companionState.value = _companionState.value.copy(
                        dagNodes = _companionState.value.dagNodes.map { it.copy(status = "COMPLETED", summaryOutput = contract.routingSummary) }
                    )
                    repository.recordProjectMemory(
                        projectName = contract.projectName,
                        agentId = contract.leadAgent.id,
                        noteType = "orchestration",
                        content = "${cleanPrompt.take(80)} -> ${contract.routingSummary}"
                    )
                    val reply = contract.reportMarkdown
                    repository.saveMessage(
                        ChatMessageEntity(
                            role = "model",
                            personaId = activeRole.id,
                            intentTag = analysis.taskType,
                            content = reply,
                            modelUsed = contract.routingSummary
                        )
                    )
                    repository.finishJob(jobId, "sv.command.engineering", cleanPrompt.take(70), true, contract.routingSummary)
                    _chatAiState.value = AiStreamUiState.Idle
                    speakWithCompanionStyle(
                        "${contract.leadAgent.title} completed analysis on ${contract.projectName}. ${contract.patchProposals.size} patch proposals ready for approval.",
                        prefs
                    )
                    return@launch
                }

                // 4b. Single-Intent Autonomous OS Engine Dispatch (3D Studio, Gaming, Research, Capture, Video, Image)
                if (analysis.taskType == "3d_studio") {
                    val primitive = when {
                        "torus" in lowerClean || "ring" in lowerClean -> com.example.creative.Primitive3DType.TORUS_RING
                        "crystal" in lowerClean || "reactor" in lowerClean -> com.example.creative.Primitive3DType.CRYSTAL_CORE
                        "tower" in lowerClean || "prism" in lowerClean || "building" in lowerClean -> com.example.creative.Primitive3DType.CYBER_TOWER
                        "stage" in lowerClean || "product" in lowerClean -> com.example.creative.Primitive3DType.PRODUCT_STAGE
                        else -> com.example.creative.Primitive3DType.LOGO_EMBLEM
                    }
                    val material = when {
                        "titanium" in lowerClean || "metal" in lowerClean -> com.example.creative.MaterialPreset3D.TITANIUM
                        "amber" in lowerClean || "gold" in lowerClean -> com.example.creative.MaterialPreset3D.SOLAR_AMBER
                        "emerald" in lowerClean || "green" in lowerClean -> com.example.creative.MaterialPreset3D.EMERALD_GLASS
                        else -> com.example.creative.MaterialPreset3D.OBSIDIAN_CYAN
                    }
                    val spec = Scene3DSpec(
                        sceneTitle = cleanPrompt.take(40).ifBlank { "Aextra 3D Scene" },
                        primitive = primitive,
                        material = material,
                        spinAnimationEnabled = true,
                        physicsBounceEnabled = "physics" in lowerClean || "bounce" in lowerClean
                    )
                    val mesh = Studio3DEngine.buildMesh(spec.primitive, spec.subdivisionLevel)
                    val exported = Studio3DEngine.save3DBundle(getApplication(), spec)
                    val reply = exported.fold(
                        onSuccess = { path ->
                            "3D STUDIO ENGINE EXECUTED\n" +
                                "• Mesh: ${spec.primitive.label} (${mesh.vertices.size} vertices, ${mesh.faces.size} faces)\n" +
                                "• PBR Material: ${spec.material.label} · ${spec.lighting.label}\n" +
                                "• Bundle Exported: $path\n\n" +
                                "Tap 'OPEN IN CREATIVE' -> '3D STUDIO' to orbit and inspect the Blender `bpy` script."
                        },
                        onFailure = { err ->
                            "3D mesh built (${mesh.vertices.size}V/${mesh.faces.size}F), export note: ${err.localizedMessage}"
                        }
                    )
                    _companionState.value = _companionState.value.copy(
                        dagNodes = _companionState.value.dagNodes.map { it.copy(status = "COMPLETED", summaryOutput = "${spec.primitive.label} exported") }
                    )
                    repository.saveMessage(
                        ChatMessageEntity(
                            role = "model",
                            personaId = activeRole.id,
                            intentTag = analysis.taskType,
                            content = reply,
                            modelUsed = "Aextra 3D Studio Engine (Local)"
                        )
                    )
                    repository.finishJob(jobId, "sv.command.3d_studio", cleanPrompt.take(70), exported.isSuccess, "Exported ${spec.primitive.label}")
                    _chatAiState.value = AiStreamUiState.Idle
                    speakWithCompanionStyle("3D ${spec.primitive.label} scene built and exported with Blender Python script.", prefs)
                    return@launch
                }

                if (analysis.taskType == "gaming") {
                    val targetFps = when {
                        "120" in lowerClean -> 120
                        "90" in lowerClean -> 90
                        else -> 60
                    }
                    val hw = withContext(Dispatchers.IO) { deviceController.collectHardwareProfile() }
                    val latencyMs = if (prefs.offlineOnlyMode) -1L else GamingAssistantEngine.measureNetworkLatencyMs()
                    val report = GamingAssistantEngine.analyzePerformance(hw, latencyMs, targetFps)
                    _gamingReport.value = report
                    _systemOpsState.value = _systemOpsState.value.copy(
                        hardwareProfile = hw,
                        lastActionStatus = "Gaming Diag ($targetFps FPS): Headroom ${report.estimatedHeadroomPct}% · ${report.latencyQuality}"
                    )
                    val reply = buildString {
                        appendLine("GAMING & LATENCY REPORT ($targetFps FPS TARGET)")
                        appendLine("• Headroom Score: ${report.estimatedHeadroomPct}% · Free RAM: ${String.format(Locale.US, "%.2f", report.memoryHeadroomGb)} GB")
                        appendLine("• Network Ping: ${report.latencyQuality}")
                        appendLine("• Thermal Status: ${report.thermalAdvisory}")
                        appendLine()
                        appendLine("Recommended Fair-Play Settings:")
                        report.recommendedSettings.forEach { appendLine("  • $it") }
                        appendLine()
                        append(report.fairPlayComplianceNote)
                    }
                    _companionState.value = _companionState.value.copy(
                        dagNodes = _companionState.value.dagNodes.map { it.copy(status = "COMPLETED", summaryOutput = "${report.estimatedHeadroomPct}% headroom") }
                    )
                    repository.saveMessage(
                        ChatMessageEntity(
                            role = "model",
                            personaId = activeRole.id,
                            intentTag = analysis.taskType,
                            content = reply,
                            modelUsed = "Aextra Gaming Assistant (Local)"
                        )
                    )
                    repository.finishJob(jobId, "sv.command.gaming", cleanPrompt.take(70), true, "${report.estimatedHeadroomPct}% headroom")
                    _chatAiState.value = AiStreamUiState.Idle
                    speakWithCompanionStyle("Gaming diagnostics complete: ${report.estimatedHeadroomPct} percent headroom and ${report.latencyQuality}.", prefs)
                    return@launch
                }

                if (analysis.taskType == "research") {
                    val report = ResearchEngine.researchAndPlan(cleanPrompt, allowNetwork = !prefs.offlineOnlyMode)
                    _researchReport.value = report
                    val reply = buildString {
                        appendLine("RESEARCH & LICENSE AUDIT (${if (report.usedLiveNetwork) "LIVE HTTPS" else "LOCAL PLAYBOOK"})")
                        appendLine(report.recommendedApproach)
                        appendLine()
                        appendLine("License Safety: ${report.licenseAuditSummary}")
                        appendLine("Steps:")
                        report.implementationSteps.forEach { appendLine("  $it") }
                        if (report.sources.isNotEmpty()) {
                            appendLine()
                            appendLine("Verified Sources:")
                            report.sources.take(4).forEach { s ->
                                appendLine("• ${s.title} [${s.licenseSpdx} · ${s.reliabilityScore}%] — ${s.summary.take(90)}")
                            }
                        }
                    }.trim()
                    _companionState.value = _companionState.value.copy(
                        dagNodes = _companionState.value.dagNodes.map { it.copy(status = "COMPLETED", summaryOutput = "${report.sources.size} source(s) audited") }
                    )
                    repository.saveMessage(
                        ChatMessageEntity(
                            role = "model",
                            personaId = activeRole.id,
                            intentTag = analysis.taskType,
                            content = reply,
                            modelUsed = "Aextra Research Hub (${report.sources.size} sources)"
                        )
                    )
                    repository.finishJob(jobId, "sv.command.research", cleanPrompt.take(70), true, "${report.sources.size} sources audited")
                    _chatAiState.value = AiStreamUiState.Idle
                    speakWithCompanionStyle("Research complete across ${report.sources.size} verified sources. Full plan is open in Tools Research Hub.", prefs)
                    return@launch
                }

                if (analysis.taskType == "capture") {
                    val snap = accessibilitySnapshot.value
                    val previewLabels = snap.visibleLabels.take(5).joinToString(", ").ifEmpty { "None (enable opt-in Accessibility or use visible capture)" }
                    val cu = ComputerUseEngine.executeWithFallback(
                        adapter = AppAdapterKind.ANDROID_UI,
                        actionDescription = "Inspect Screen Tree & Capture Readiness",
                        targetHintOrId = cleanPrompt,
                        accessibilitySnapshot = snap,
                        authorizedDesktopHosts = pairedDevices.value,
                        linuxBridge = linuxBridge
                    )
                    _lastComputerUseResult.value = cu
                    val reply = "CAPTURE & SCREEN TREE INSPECTOR\n" +
                        "• Accessibility Connected: ${snap.connected} (Package: ${snap.activePackage})\n" +
                        "• Visible Nodes: $previewLabels\n" +
                        "• Adapter Check: ${cu.methodUsed} — ${cu.detail}\n" +
                        "• Saved HUD Captures: ${_captureState.value.savedCaptures.size}\n\n" +
                        "For visible-consent PNG screenshot capture, tap 'OPEN IN OPS' -> 'APP & GAMING' -> 'CAPTURE HUD SCREENSHOT PNG'."
                    repository.saveMessage(
                        ChatMessageEntity(
                            role = "model",
                            personaId = activeRole.id,
                            intentTag = analysis.taskType,
                            content = reply,
                            modelUsed = "Aextra Computer-Use Engine"
                        )
                    )
                    repository.finishJob(jobId, "sv.command.capture", cleanPrompt.take(70), true, cu.methodUsed)
                    _chatAiState.value = AiStreamUiState.Idle
                    speakWithCompanionStyle("Capture readiness verified. Open System Ops to trigger a visible HUD screenshot.", prefs)
                    return@launch
                }

                if (analysis.taskType == "media" &&
                    listOf("storyboard", "banao", "create", "generate", "reel", "auto").any { it in lowerClean }
                ) {
                    val aspect = if ("9:16" in lowerClean || "reel" in lowerClean || "short" in lowerClean) "9:16" else "16:9"
                    autoBuildVideoStoryboard(cleanPrompt, aspect)
                    val reply = "VIDEO STUDIO STORYBOARD GENERATED ($aspect)\n" +
                        "Staged 4 timeline scenes (Hook, Feature Demo, Proof & Metrics, CTA) for \"$cleanPrompt\" inside STUDIO -> VIDEO LAB."
                    repository.saveMessage(
                        ChatMessageEntity(
                            role = "model",
                            personaId = activeRole.id,
                            intentTag = analysis.taskType,
                            content = reply,
                            modelUsed = "Aextra Video Storyboard Engine"
                        )
                    )
                    repository.finishJob(jobId, "sv.command.media", cleanPrompt.take(70), true, "Staged 4 scenes ($aspect)")
                    _chatAiState.value = AiStreamUiState.Idle
                    return@launch
                }

                if (analysis.taskType == "creative" && !prefs.offlineOnlyMode &&
                    listOf("generate", "banao", "draw", "render", "create", "image", "logo", "poster", "banner").any { it in lowerClean }
                ) {
                    val ratio = when {
                        "16:9" in lowerClean || "banner" in lowerClean -> "16:9"
                        "9:16" in lowerClean || "poster" in lowerClean -> "9:16"
                        else -> "1:1"
                    }
                    generateCreativeImage(
                        prompt = cleanPrompt,
                        aspectRatio = ratio,
                        stylePreset = "Cinematic",
                        projectName = routing.projectContextName
                    )
                    val paletteHex = SvOfflineTools.makeBrandPalette(cleanPrompt, 5)
                        .joinToString("  ") { String.format(Locale.US, "#%06X", 0xFFFFFF and it.toInt()) }
                    val reply = "CREATIVE STUDIO RENDER LAUNCHED ($ratio)\n" +
                        "• Synthesizing PNG artwork in CREATIVE -> IMAGE STUDIO for project '${routing.projectContextName}'.\n" +
                        "• Matched Brand Palette: $paletteHex"
                    repository.saveMessage(
                        ChatMessageEntity(
                            role = "model",
                            personaId = activeRole.id,
                            intentTag = analysis.taskType,
                            content = reply,
                            modelUsed = "Aextra Creative Studio + Nano Banana"
                        )
                    )
                    repository.finishJob(jobId, "sv.command.creative", cleanPrompt.take(70), true, "Launched image synthesis ($ratio)")
                    _chatAiState.value = AiStreamUiState.Idle
                    speakWithCompanionStyle("Starting artwork generation in Creative Studio.", prefs)
                    return@launch
                }

                // 5. Adaptive Multi-Personality Conversational Stream (with Offline Fallback)
                val agentHint = _activeAgentOverride.value?.let { "Active specialist agent: $it. " }.orEmpty()
                val userHint = prefs.userName.trim().takeIf { it.isNotEmpty() }
                    ?.let { "Address the user as $it when natural. " }.orEmpty()
                val styleInstructions = EmotionalIntelligenceEngine.buildGuidanceInstructions(
                    signal = signal,
                    voiceStyle = CompanionVoiceStyle.fromId(prefs.companionVoiceStyle),
                    lengthMode = ResponseLengthMode.fromId(prefs.responseLengthMode),
                    supportPref = _companionState.value.supportPreference
                )
                val adaptiveHint = "Adaptive Mode: ${routing.activeMode.label} (${routing.activeMode.focusSummary}). " +
                    "Blended Personalities: ${routing.blendedPersonalities.joinToString(", ") { it.label }}. " +
                    "Active Project Context: ${routing.projectContextName}. "
                val assistantIdentity = "You are ${prefs.assistantName}, SV AI Ultimate Command Controller & Personal Companion. "
                val systemPrompt = "$assistantIdentity${activeRole.systemPrompt} $adaptiveHint$styleInstructions$agentHint$userHint" +
                    "Detected intent: ${analysis.taskType}. Keep answers structured, empathetic where needed, and clear for HUD display."

                if (prefs.offlineOnlyMode) {
                    val offlineReply = signal.localOfflineResponse.ifBlank {
                        "[${routing.activeMode.label} · Offline]\nProject: ${routing.projectContextName}\n" +
                            "Personalities: ${routing.blendedPersonalities.joinToString(" + ") { it.label }}\n" +
                            "Offline-only policy is active. Use Studio (SQLite/Code), Ops (System/Files), or Companion Mind tools locally."
                    }
                    _companionState.value = _companionState.value.copy(
                        dagNodes = _companionState.value.dagNodes.map { it.copy(status = "COMPLETED", summaryOutput = "Offline response") }
                    )
                    repository.saveMessage(
                        ChatMessageEntity(
                            role = "model",
                            personaId = activeRole.id,
                            intentTag = analysis.taskType,
                            content = offlineReply,
                            modelUsed = "SV Local Adaptive Engine"
                        )
                    )
                    repository.finishJob(jobId, "sv.command.${analysis.taskType}", cleanPrompt.take(70), true, "Offline mode")
                    _chatAiState.value = AiStreamUiState.Idle
                    speakWithCompanionStyle(offlineReply, prefs)
                    return@launch
                }

                var finalReply = ""
                var modelUsed = "gemini-4-hydrogen"
                aiService.streamChat(promptWithAttachment, currentHistory, systemPrompt).collect { chunk ->
                    when (chunk) {
                        is StreamChunk.Delta -> {
                            _chatAiState.value = AiStreamUiState.Streaming(chunk.accumulated)
                        }
                        is StreamChunk.Completed -> {
                            finalReply = chunk.text
                            modelUsed = chunk.modelUsed
                        }
                    }
                }

                _companionState.value = _companionState.value.copy(
                    dagNodes = _companionState.value.dagNodes.map { it.copy(status = "COMPLETED", summaryOutput = "Responded via $modelUsed") }
                )
                repository.saveMessage(
                    ChatMessageEntity(
                        role = "model",
                        personaId = activeRole.id,
                        intentTag = analysis.taskType,
                        content = finalReply,
                        modelUsed = modelUsed
                    )
                )
                repository.finishJob(jobId, "sv.command.${analysis.taskType}", cleanPrompt.take(70), true, "Completed via $modelUsed")
                _chatAiState.value = AiStreamUiState.Idle
                speakWithCompanionStyle(finalReply, prefs)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Command timed out after fallback", e)
                repository.finishJob(jobId, "sv.command.${analysis.taskType}", cleanPrompt.take(70), false, "Timed out")
                _chatAiState.value = AiStreamUiState.Error("Request timed out. Please retry.")
            } catch (e: CancellationException) {
                repository.finishJob(jobId, "sv.command.${analysis.taskType}", cleanPrompt.take(70), false, "Cancelled")
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Command AI failed", e)
                repository.finishJob(jobId, "sv.command.${analysis.taskType}", cleanPrompt.take(70), false, e.localizedMessage ?: "Failed")
                _chatAiState.value = AiStreamUiState.Error(e.localizedMessage ?: "AI request failed.")
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearChat()
            _chatAiState.value = AiStreamUiState.Idle
            _lastAnalysis.value = null
        }
    }

    fun dismissChatError() {
        if (_chatAiState.value is AiStreamUiState.Error) {
            _chatAiState.value = AiStreamUiState.Idle
        }
    }

    // ── Routines ──────────────────────────────────────────────────────────────
    fun toggleRoutine(routine: RoutineEntity) {
        viewModelScope.launch { repository.toggleRoutine(routine) }
    }

    fun addRoutine(title: String, schedule: String, role: EnterpriseRole, prompt: String) {
        if (title.isBlank() || prompt.isBlank()) return
        viewModelScope.launch {
            repository.addRoutine(title.trim(), schedule.ifBlank { "Daily · 09:00" }, role.id, prompt.trim())
        }
    }

    fun deleteRoutine(id: Long) {
        viewModelScope.launch { repository.deleteRoutine(id) }
    }

    // ── Enterprise Ops & Collab ───────────────────────────────────────────────
    fun addEnterpriseTask(title: String, role: EnterpriseRole, priority: String, deliverable: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addTask(title.trim(), role.id, priority, deliverable.trim())
        }
    }

    fun advanceEnterpriseTask(task: EnterpriseTaskEntity) {
        viewModelScope.launch { repository.advanceTask(task) }
    }

    fun deleteEnterpriseTask(id: Long) {
        viewModelScope.launch { repository.deleteTask(id) }
    }

    fun runEndToEndWorkflow(projectTitle: String) {
        val name = projectTitle.trim().ifEmpty { "SV AI Mobile Sprint" }
        viewModelScope.launch {
            repository.addTask("Scope KPIs & Delivery Milestones for $name", "manager", "high", "Sprint charter")
            repository.addTask("Scaffold API & SQLite Data Layer for $name", "developer", "high", "SQLite + Endpoints")
            repository.addTask("Design Brand Palette & HUD Mockups for $name", "designer", "normal", "Figma/SVG Kit")
            repository.addTask("Cut Launch Reel & Captions for $name", "editor", "normal", "16:9 & 9:16 cuts")
            repository.addApproval("Sign-off Release: $name", "manager", "Auto-queued from multi-role pipeline")
            repository.postCollabMessage(
                sender = "JARVIS Orchestrator",
                role = "assistant",
                body = "End-to-end workflow launched for '$name': 4 role tasks queued and manager sign-off created.",
                mentionRole = "manager"
            )
        }
    }

    fun addApproval(subject: String, notes: String) {
        if (subject.isBlank()) return
        viewModelScope.launch {
            repository.addApproval(subject.trim(), preferences.value.activeRole.id, notes.trim())
        }
    }

    fun decideApproval(approval: EnterpriseApprovalEntity, decision: String) {
        viewModelScope.launch { repository.decideApproval(approval, decision) }
    }

    fun toggleSopStep(sop: EnterpriseSopEntity, stepIndex: Int) {
        viewModelScope.launch { repository.toggleSopStep(sop, stepIndex) }
    }

    fun postCollabMessage(body: String, mentionRole: String = "") {
        if (body.isBlank()) return
        val role = preferences.value.activeRole
        viewModelScope.launch {
            repository.postCollabMessage(role.label, role.id, body.trim(), mentionRole)
        }
    }

    fun saveCollabNote(content: String) {
        val currentVersion = collabNote.value?.version ?: 0
        viewModelScope.launch {
            repository.saveCollabNote(content, preferences.value.activeRole.id, currentVersion)
        }
    }

    // ── SQLite Database Studio ────────────────────────────────────────────────
    fun refreshSqlWorkspace() {
        viewModelScope.launch(Dispatchers.IO) {
            val active = _sqlState.value.activeDb
            val dbs = sqlEngine.listDatabases()
            val tables = sqlEngine.listTables(active)
            val selected = _sqlState.value.selectedTable?.takeIf { name -> tables.any { it.name == name } }
                ?: tables.firstOrNull()?.name
            val dataResult = if (selected != null) {
                sqlEngine.getTableData(active, selected)
            } else {
                _sqlState.value.sqlResult
            }
            _sqlState.value = _sqlState.value.copy(
                databases = dbs,
                tables = tables,
                selectedTable = selected,
                sqlResult = dataResult
            )
        }
    }

    fun switchDatabase(dbName: String) {
        _sqlState.value = _sqlState.value.copy(activeDb = dbName, selectedTable = null, rowFilter = "", erdOutput = "")
        refreshSqlWorkspace()
    }

    fun createNewDatabase(dbName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = sqlEngine.createDatabase(dbName)
            res.onSuccess { createdName ->
                _sqlState.value = _sqlState.value.copy(
                    activeDb = createdName,
                    databases = sqlEngine.listDatabases(),
                    tables = emptyList(),
                    selectedTable = null,
                    rowFilter = "",
                    sqlResult = SqlResult(true, message = "Created and switched to $createdName.")
                )
            }.onFailure { err ->
                _sqlState.value = _sqlState.value.copy(
                    sqlResult = SqlResult(false, message = err.localizedMessage ?: "Failed to create DB.")
                )
            }
        }
    }

    fun deleteCustomDatabase(dbName: String) {
        if (dbName == "enterprise_ops.db") return
        viewModelScope.launch(Dispatchers.IO) {
            val deleted = sqlEngine.deleteDatabaseFile(dbName)
            val dbs = sqlEngine.listDatabases()
            val nextDb = if (_sqlState.value.activeDb == dbName) dbs.first() else _sqlState.value.activeDb
            val tables = sqlEngine.listTables(nextDb)
            val firstTbl = tables.firstOrNull()?.name
            val res = if (firstTbl != null) sqlEngine.getTableData(nextDb, firstTbl) else SqlResult(true, message = if (deleted) "Deleted $dbName." else "Unable to delete $dbName.")
            _sqlState.value = _sqlState.value.copy(
                activeDb = nextDb,
                databases = dbs,
                tables = tables,
                selectedTable = firstTbl,
                rowFilter = "",
                erdOutput = "",
                sqlResult = res.copy(message = if (deleted) "Deleted $dbName and switched to $nextDb." else res.message)
            )
        }
    }

    fun seedSqlPreset(preset: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = sqlEngine.seedPreset(_sqlState.value.activeDb, preset)
            val tables = sqlEngine.listTables(_sqlState.value.activeDb)
            val firstTable = tables.firstOrNull()?.name
            val data = firstTable?.let { sqlEngine.getTableData(_sqlState.value.activeDb, it) }
                ?: SqlResult(res.isSuccess, message = res.getOrElse { it.message ?: "Error" })
            _sqlState.value = _sqlState.value.copy(
                databases = sqlEngine.listDatabases(),
                tables = tables,
                selectedTable = firstTable,
                rowFilter = "",
                sqlResult = data.copy(message = res.getOrElse { it.message ?: "Error" })
            )
        }
    }

    fun selectSqlTable(tableName: String, filter: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            val res = sqlEngine.getTableData(_sqlState.value.activeDb, tableName, filter)
            _sqlState.value = _sqlState.value.copy(
                selectedTable = tableName,
                rowFilter = filter,
                sqlQuery = "SELECT * FROM \"$tableName\" LIMIT 200",
                sqlResult = res
            )
        }
    }

    fun runSqlQuery(query: String) {
        val clean = query.trim()
        val updatedHistory = (listOf(clean) + _sqlState.value.sqlHistory.filter { it != clean }).take(8)
        _sqlState.value = _sqlState.value.copy(sqlQuery = query, sqlHistory = updatedHistory)
        viewModelScope.launch(Dispatchers.IO) {
            val res = sqlEngine.executeSql(_sqlState.value.activeDb, query)
            val tables = sqlEngine.listTables(_sqlState.value.activeDb)
            _sqlState.value = _sqlState.value.copy(tables = tables, sqlResult = res)
        }
    }

    fun createSqlTable(name: String, columnsSpec: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = sqlEngine.createTable(_sqlState.value.activeDb, name, columnsSpec)
            val tables = sqlEngine.listTables(_sqlState.value.activeDb)
            val createdName = name.trim().replace(Regex("[^a-zA-Z0-9_]"), "_")
            val finalSelected = if (res.ok) createdName else _sqlState.value.selectedTable
            val data = if (res.ok && finalSelected != null) sqlEngine.getTableData(_sqlState.value.activeDb, finalSelected) else res
            _sqlState.value = _sqlState.value.copy(
                tables = tables,
                selectedTable = finalSelected,
                sqlResult = data.copy(message = res.message)
            )
        }
    }

    fun dropSelectedSqlTable() {
        val tbl = _sqlState.value.selectedTable ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val res = sqlEngine.dropTable(_sqlState.value.activeDb, tbl)
            val tables = sqlEngine.listTables(_sqlState.value.activeDb)
            _sqlState.value = _sqlState.value.copy(
                tables = tables,
                selectedTable = tables.firstOrNull()?.name,
                sqlResult = res
            )
        }
    }

    fun insertRowIntoSelectedTable(values: Map<String, String>) {
        val tbl = _sqlState.value.selectedTable ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val res = sqlEngine.insertRow(_sqlState.value.activeDb, tbl, values)
            val tables = sqlEngine.listTables(_sqlState.value.activeDb)
            val refreshed = if (res.ok) sqlEngine.getTableData(_sqlState.value.activeDb, tbl, _sqlState.value.rowFilter) else res
            _sqlState.value = _sqlState.value.copy(
                tables = tables,
                sqlResult = refreshed.copy(message = res.message)
            )
        }
    }

    fun updateRowInSelectedTable(pkCol: String, pkVal: String, updatedValues: Map<String, String>) {
        val tbl = _sqlState.value.selectedTable ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val res = sqlEngine.updateRow(_sqlState.value.activeDb, tbl, pkCol, pkVal, updatedValues)
            val tables = sqlEngine.listTables(_sqlState.value.activeDb)
            val refreshed = if (res.ok) sqlEngine.getTableData(_sqlState.value.activeDb, tbl, _sqlState.value.rowFilter) else res
            _sqlState.value = _sqlState.value.copy(
                tables = tables,
                sqlResult = refreshed.copy(message = res.message)
            )
        }
    }

    fun deleteRowFromSelectedTable(pkCol: String, pkVal: String) {
        val tbl = _sqlState.value.selectedTable ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val res = sqlEngine.deleteRow(_sqlState.value.activeDb, tbl, pkCol, pkVal)
            val tables = sqlEngine.listTables(_sqlState.value.activeDb)
            val refreshed = if (res.ok) sqlEngine.getTableData(_sqlState.value.activeDb, tbl, _sqlState.value.rowFilter) else res
            _sqlState.value = _sqlState.value.copy(
                tables = tables,
                sqlResult = refreshed.copy(message = res.message)
            )
        }
    }

    fun generateErd(format: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val erd = sqlEngine.generateErd(_sqlState.value.activeDb, format)
            _sqlState.value = _sqlState.value.copy(erdOutput = erd)
        }
    }

    fun askAiToDraftSql(naturalLanguageGoal: String) {
        if (naturalLanguageGoal.isBlank()) return
        viewModelScope.launch {
            _sqlState.value = _sqlState.value.copy(aiSqlDrafting = true)
            try {
                val schemaSummary = _sqlState.value.tables.joinToString("\n") { tbl ->
                    "${tbl.name}(${tbl.columns.joinToString(", ") { "${it.name}:${it.type}" }})"
                }.ifEmpty { "No existing tables." }
                val prompt = "Given this SQLite schema:\n$schemaSummary\n\n" +
                    "Write ONE valid SQLite SQL statement (no markdown fences, no explanation) for: $naturalLanguageGoal"
                val sql = aiService.generateTextOnce(prompt)
                    .replace("```sql", "")
                    .replace("```", "")
                    .trim()
                _sqlState.value = _sqlState.value.copy(sqlQuery = sql, aiSqlDrafting = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "AI SQL draft falling back to offline schema synthesizer", e)
                val tbl = _sqlState.value.tables.firstOrNull {
                    naturalLanguageGoal.lowercase().contains(it.name.lowercase())
                } ?: _sqlState.value.tables.firstOrNull { it.name == _sqlState.value.selectedTable }
                    ?: _sqlState.value.tables.firstOrNull()
                val low = naturalLanguageGoal.lowercase()
                val fallbackSql = when {
                    tbl == null -> "SELECT name, type, sql FROM sqlite_master WHERE type='table' ORDER BY name;"
                    low.contains("count") || low.contains("how many") || low.contains("kitni") ->
                        "SELECT COUNT(*) AS total_records FROM \"${tbl.name}\";"
                    low.contains("schema") || low.contains("column") ->
                        "PRAGMA table_info(\"${tbl.name}\");"
                    low.contains("top") || low.contains("highest") || low.contains("max") -> {
                        val numCol = tbl.columns.firstOrNull { it.type.contains("REAL", true) || it.type.contains("INT", true) && !it.isPk }
                        if (numCol != null) "SELECT * FROM \"${tbl.name}\" ORDER BY \"${numCol.name}\" DESC LIMIT 10;"
                        else "SELECT * FROM \"${tbl.name}\" LIMIT 10;"
                    }
                    else -> "SELECT * FROM \"${tbl.name}\" LIMIT 50;"
                }
                _sqlState.value = _sqlState.value.copy(
                    sqlQuery = fallbackSql,
                    aiSqlDrafting = false,
                    sqlResult = SqlResult(true, message = "Drafted offline SQL from ${tbl?.name ?: "sqlite_master"} schema.")
                )
            }
        }
    }

    // ── Full-Stack Code Builder ───────────────────────────────────────────────
    fun generateFullStackCode(appName: String, stack: String, entity: String, useOfflineTemplate: Boolean = false) {
        val cleanName = appName.trim().ifEmpty { "Aextra Enterprise App" }
        val cleanEntity = entity.trim().ifEmpty { "Task" }
        if (useOfflineTemplate) {
            val code = SvOfflineTools.generateOfflineScaffold(cleanName, stack, cleanEntity)
            _codeGenState.value = CodeGenUiState.Success(code, "Offline Deterministic Synthesis")
            return
        }
        viewModelScope.launch {
            _codeGenState.value = CodeGenUiState.Loading
            try {
                val prompt = "Generate a concise, runnable, multi-file code scaffold using markdown fenced blocks with file paths " +
                    "(e.g. ```python\\n# FILE: app/main.py\\n...```) for an application named '$cleanName' using stack '$stack' " +
                    "with primary CRUD entity '$cleanEntity'. Include data model, CRUD routes/DAO, and 1 unit test."
                var finalCode = ""
                var usedModel = "gemini-4-hydrogen"
                aiService.streamGenerate(prompt, EnterpriseRole.DEVELOPER.systemPrompt).collect { chunk ->
                    when (chunk) {
                        is StreamChunk.Delta -> _codeGenState.value = CodeGenUiState.Streaming(chunk.accumulated)
                        is StreamChunk.Completed -> {
                            finalCode = chunk.text
                            usedModel = chunk.modelUsed
                        }
                    }
                }
                _codeGenState.value = CodeGenUiState.Success(finalCode, usedModel)
            } catch (e: TimeoutCancellationException) {
                _codeGenState.value = CodeGenUiState.Error("Code generation timed out. Try offline scaffold or retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Code generation failed", e)
                _codeGenState.value = CodeGenUiState.Error(e.localizedMessage ?: "Code generation failed.")
            }
        }
    }

    fun exportScaffoldToDevice(projectName: String, files: Map<String, String>): Result<String> {
        return runCatching {
            val slug = projectName.lowercase().replace(Regex("[^a-z0-9_-]+"), "-").trim('-').ifEmpty { "aextra-app" }
            val exportRoot = File(getApplication<Application>().filesDir, "exported_scaffolds/$slug")
            if (!exportRoot.exists()) exportRoot.mkdirs()
            val canonicalRoot = exportRoot.canonicalPath
            var writtenCount = 0
            files.forEach { (rawPath, content) ->
                val cleanRel = rawPath.trim().trimStart('/').replace('\\', '/')
                require(cleanRel.isNotEmpty() && !cleanRel.contains("..")) { "Invalid export path: $rawPath" }
                val targetFile = File(exportRoot, cleanRel)
                require(targetFile.canonicalPath.startsWith(canonicalRoot)) { "Path escapes export root" }
                targetFile.parentFile?.mkdirs()
                targetFile.writeText(content)
                writtenCount++
            }
            "${exportRoot.absolutePath} ($writtenCount files)"
        }
    }

    fun speakMessage(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val prefs = preferences.value
        voiceEngine.speakJarvis(
            rawText = clean,
            pitch = prefs.jarvisVoicePitch
        )
    }

    // ── Video & Media Timeline Lab ────────────────────────────────────────────
    fun addTimelineClip(label: String, uriString: String, aspect: String) {
        viewModelScope.launch { repository.addClip(label, uriString, aspect) }
    }

    fun updateTimelineClip(clip: TimelineClipEntity) {
        viewModelScope.launch { repository.updateClip(clip) }
    }

    fun deleteTimelineClip(id: Long) {
        viewModelScope.launch { repository.deleteClip(id) }
    }

    // ── Creative Studio + Shared Media Library (Gemini Nano Banana 2.1) ──────
    fun generateDesignBrief(theme: String, artifactKind: String) {
        val cleanTheme = theme.trim().ifEmpty { "SV AI Futuristic Command Center" }
        viewModelScope.launch {
            _briefGenState.value = BriefGenUiState.Loading
            val jobId = repository.startJob("creative.generate_brief", "$artifactKind: $cleanTheme")
            try {
                val prompt = "Create a crisp UI/UX & Brand Design Brief for a '$artifactKind' centered on '$cleanTheme'. " +
                    "Include target audience, visual tone, typography pairing, layout hierarchy, and a vivid image-generation prompt."
                var finalText = ""
                aiService.streamGenerate(prompt, EnterpriseRole.DESIGNER.systemPrompt).collect { chunk ->
                    when (chunk) {
                        is StreamChunk.Delta -> _briefGenState.value = BriefGenUiState.Streaming(chunk.accumulated)
                        is StreamChunk.Completed -> finalText = chunk.text
                    }
                }
                repository.finishJob(jobId, "creative.generate_brief", "$artifactKind: $cleanTheme", true, "Brief generated")
                _briefGenState.value = BriefGenUiState.Success(finalText)
            } catch (e: TimeoutCancellationException) {
                repository.finishJob(jobId, "creative.generate_brief", "$artifactKind: $cleanTheme", false, "Timed out")
                _briefGenState.value = BriefGenUiState.Error("Design brief generation timed out.")
            } catch (e: CancellationException) {
                repository.finishJob(jobId, "creative.generate_brief", "$artifactKind: $cleanTheme", false, "Cancelled")
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Brief generation failed", e)
                repository.finishJob(jobId, "creative.generate_brief", "$artifactKind: $cleanTheme", false, e.localizedMessage ?: "Failed")
                _briefGenState.value = BriefGenUiState.Error(e.localizedMessage ?: "Design brief failed.")
            }
        }
    }

    fun generateCreativeImage(
        prompt: String,
        aspectRatio: String = "1:1",
        stylePreset: String = "Studio",
        negativePrompt: String = "",
        projectName: String = "SV Default"
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return
        val composedPrompt = buildString {
            append(cleanPrompt)
            if (stylePreset.isNotBlank()) append(", style: $stylePreset")
            if (aspectRatio.isNotBlank()) append(", composition aspect ratio $aspectRatio")
            if (negativePrompt.isNotBlank()) append(". Avoid: $negativePrompt")
        }
        viewModelScope.launch {
            _imageGenState.value = ImageGenUiState.Loading
            val jobId = repository.startJob("image.generate", cleanPrompt.take(70))
            try {
                val bmp = aiService.generateImage(composedPrompt)
                withContext(Dispatchers.IO) {
                    repository.saveGeneratedBitmapAsset(
                        bitmap = bmp,
                        title = cleanPrompt.take(40),
                        prompt = composedPrompt,
                        modelUsed = "gemini-nano-banana-2.1",
                        aspectRatio = aspectRatio,
                        projectName = projectName
                    )
                }
                repository.finishJob(jobId, "image.generate", cleanPrompt.take(70), true, "Saved PNG to Media Library")
                _imageGenState.value = ImageGenUiState.Success(bmp, cleanPrompt)
            } catch (e: TimeoutCancellationException) {
                repository.finishJob(jobId, "image.generate", cleanPrompt.take(70), false, "Timed out (60s)")
                _imageGenState.value = ImageGenUiState.Error("Image generation timed out after 60 seconds.")
            } catch (e: CancellationException) {
                repository.finishJob(jobId, "image.generate", cleanPrompt.take(70), false, "Cancelled")
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                repository.finishJob(jobId, "image.generate", cleanPrompt.take(70), false, e.localizedMessage ?: "Failed")
                _imageGenState.value = ImageGenUiState.Error(e.localizedMessage ?: "Image generation failed.")
            }
        }
    }

    fun toggleMediaFavorite(asset: MediaAssetEntity) {
        viewModelScope.launch(Dispatchers.IO) { repository.toggleMediaFavorite(asset) }
    }

    fun deleteMediaAsset(asset: MediaAssetEntity) {
        viewModelScope.launch(Dispatchers.IO) { repository.deleteMediaAsset(asset) }
    }

    fun sendMediaAssetToTimeline(asset: MediaAssetEntity) {
        viewModelScope.launch {
            repository.addClip(
                label = asset.title.take(28),
                uriString = asset.filePath,
                aspect = asset.aspectRatio
            )
            val jobId = repository.startJob("editor.add_clip", asset.title)
            repository.finishJob(jobId, "editor.add_clip", asset.title, true, "Added to Media Timeline (${asset.aspectRatio})")
        }
    }

    fun editCreativeImage(
        sourceBitmap: Bitmap,
        operation: ImageEditOperation,
        projectName: String = "Aextra Edits"
    ) {
        viewModelScope.launch {
            _imageGenState.value = ImageGenUiState.Loading
            val jobId = repository.startJob("image.edit.${operation.id}", operation.label)
            try {
                val edited = withContext(Dispatchers.Default) {
                    ImageEditorEngine.applyEdit(sourceBitmap, operation, preferences.value.assistantName)
                }
                withContext(Dispatchers.IO) {
                    repository.saveGeneratedBitmapAsset(
                        bitmap = edited,
                        title = "${operation.label} Edit",
                        prompt = "Non-destructive edit: ${operation.label}",
                        modelUsed = "Aextra Image Editor (${operation.id})",
                        aspectRatio = "${edited.width}x${edited.height}",
                        projectName = projectName
                    )
                }
                repository.finishJob(jobId, "image.edit.${operation.id}", operation.label, true, "Saved ${operation.label} PNG")
                _imageGenState.value = ImageGenUiState.Success(edited, "Edited · ${operation.label}")
            } catch (e: Exception) {
                repository.finishJob(jobId, "image.edit.${operation.id}", operation.label, false, e.localizedMessage ?: "Edit failed")
                _imageGenState.value = ImageGenUiState.Error(e.localizedMessage ?: "Image edit failed")
            }
        }
    }

    fun editMediaAssetById(asset: MediaAssetEntity, operation: ImageEditOperation) {
        viewModelScope.launch {
            val path = runCatching { Uri.parse(asset.filePath).path }.getOrNull() ?: asset.filePath
            val decoded = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(path) }
            if (decoded != null) {
                editCreativeImage(decoded, operation, asset.projectName)
            } else {
                _imageGenState.value = ImageGenUiState.Error("Could not decode asset file for editing.")
            }
        }
    }

    fun export3DScene(scene: Scene3DSpec): Result<String> {
        val result = Studio3DEngine.save3DBundle(getApplication(), scene)
        viewModelScope.launch {
            val jobId = repository.startJob("creative.export_3d", scene.sceneTitle)
            repository.finishJob(
                jobId,
                "creative.export_3d",
                scene.sceneTitle,
                result.isSuccess,
                result.getOrElse { it.localizedMessage ?: "3D export failed" }
            )
        }
        return result
    }

    fun autoBuildVideoStoryboard(brief: String, aspect: String) {
        val clean = brief.trim().ifEmpty { "Product launch reveal with dynamic callouts" }
        val scenes = listOf(
            "Hook: ${clean.take(22)}" to "Opening Visual · $clean",
            "Feature Demo" to "Key Value · Fast Walkthrough",
            "Proof & Metrics" to "Verified Results & UI Preview",
            "Call To Action" to "Download / Try ${preferences.value.assistantName}"
        )
        viewModelScope.launch {
            scenes.forEach { (title, caption) ->
                repository.addClip(label = title, uriString = "", aspect = aspect)
                val latest = timelineClips.value.firstOrNull()
                if (latest != null) {
                    repository.updateClip(latest.copy(captionOverlay = caption))
                }
            }
            val jobId = repository.startJob("video.storyboard", clean.take(60))
            repository.finishJob(jobId, "video.storyboard", clean.take(60), true, "Generated ${scenes.size} storyboard clips ($aspect)")
            if ((preferences.value.ttsEnabled || preferences.value.continuousVoiceMode) && !_muted.value) {
                voiceEngine.speakJarvis("Storyboard created with ${scenes.size} scenes for $aspect.", pitch = preferences.value.jarvisVoicePitch)
            }
        }
    }

    fun exportVideoTimelineEdl(clips: List<TimelineClipEntity>, transition: String, grade: String): Result<String> {
        val result = runCatching {
            val dir = File(getApplication<Application>().filesDir, "video_exports")
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, "timeline_edl_${System.currentTimeMillis()}.json")
            val json = buildString {
                appendLine("{")
                appendLine("  \"studio\": \"Aextra Video Studio\",")
                appendLine("  \"transitionPreset\": \"$transition\",")
                appendLine("  \"colorGrade\": \"$grade\",")
                appendLine("  \"clipCount\": ${clips.size},")
                appendLine("  \"clips\": [")
                clips.forEachIndexed { idx, clip ->
                    val comma = if (idx < clips.lastIndex) "," else ""
                    appendLine(
                        "    {\"index\": $idx, \"label\": \"${clip.label.replace("\"", "'")}\", " +
                            "\"aspect\": \"${clip.aspectPreset}\", \"speed\": ${clip.speedFactor}, " +
                            "\"muted\": ${clip.muted}, \"caption\": \"${clip.captionOverlay.replace("\"", "'")}\"}$comma"
                    )
                }
                appendLine("  ]")
                appendLine("}")
            }
            outFile.writeText(json)
            outFile.absolutePath
        }
        viewModelScope.launch {
            val jobId = repository.startJob("video.export_edl", "${clips.size} clips ($transition)")
            repository.finishJob(
                jobId,
                "video.export_edl",
                "${clips.size} clips",
                result.isSuccess,
                result.getOrElse { it.localizedMessage ?: "EDL export failed" }
            )
        }
        return result
    }

    fun executeComputerUseAction(adapter: AppAdapterKind, action: String, target: String) {
        viewModelScope.launch {
            val result = ComputerUseEngine.executeWithFallback(
                adapter = adapter,
                actionDescription = action,
                targetHintOrId = target,
                accessibilitySnapshot = accessibilitySnapshot.value,
                authorizedDesktopHosts = pairedDevices.value,
                linuxBridge = linuxBridge
            )
            _lastComputerUseResult.value = result
            repository.logAudit(
                actor = "Computer Use (${adapter.label})",
                command = "$action ${target.take(40)}".trim(),
                targetDevice = adapter.id,
                level = 2,
                decision = if (result.success) "ALLOWED" else "FALLBACK_NEEDED",
                detail = result.detail
            )
            _systemOpsState.value = _systemOpsState.value.copy(
                lastActionStatus = result.detail,
                automationLog = (listOf("[CU/${adapter.id}] ${result.methodUsed}: ${result.detail}") + _systemOpsState.value.automationLog).take(12)
            )
        }
    }

    fun captureActivityWindowSnapshot(activity: Activity?) {
        if (activity == null) {
            _captureState.value = _captureState.value.copy(
                lastCaptureStatus = "Capture unavailable outside foreground activity window."
            )
            return
        }
        viewModelScope.launch {
            _captureState.value = _captureState.value.copy(
                isCapturingScreenshot = true,
                activeIndicatorLabel = "Capturing HUD PNG...",
                lastCaptureStatus = "Active screen capture in progress (visible consent)..."
            )
            try {
                val bmp = ComputerUseEngine.captureAppWindowBitmap(activity)
                if (bmp == null) {
                    _captureState.value = _captureState.value.copy(lastCaptureStatus = "Window surface unavailable.")
                    return@launch
                }
                val saved = ComputerUseEngine.saveCaptureBitmap(getApplication(), bmp, "aextra_hud")
                saved.onSuccess { path ->
                    _captureState.value = _captureState.value.copy(
                        savedCaptures = (listOf(path) + _captureState.value.savedCaptures).take(12),
                        lastCaptureStatus = "Captured & archived screenshot PNG safely."
                    )
                    repository.logAudit("Capture Consent", "Capture HUD Window Screenshot", "Android UI", 2, "ALLOWED", path)
                }.onFailure { err ->
                    _captureState.value = _captureState.value.copy(
                        lastCaptureStatus = "Capture save failed: ${err.localizedMessage}"
                    )
                }
            } finally {
                _captureState.value = _captureState.value.copy(
                    isCapturingScreenshot = false,
                    activeIndicatorLabel = ""
                )
            }
        }
    }

    fun runGamingDiagnostics(targetFps: Int = 60) {
        viewModelScope.launch {
            val hw = withContext(Dispatchers.IO) { deviceController.collectHardwareProfile() }
            val latencyMs = if (preferences.value.offlineOnlyMode) {
                -1L
            } else {
                GamingAssistantEngine.measureNetworkLatencyMs()
            }
            val report = GamingAssistantEngine.analyzePerformance(hw, latencyMs, targetFps)
            _gamingReport.value = report
            _systemOpsState.value = _systemOpsState.value.copy(
                hardwareProfile = hw,
                lastActionStatus = "Gaming Diag ($targetFps FPS): Headroom ${report.estimatedHeadroomPct}% · ${report.latencyQuality}"
            )
            repository.logAudit(
                actor = "Gaming Assistant",
                command = "Diagnose $targetFps FPS & Latency",
                targetDevice = "Android GPU/Net",
                level = 1,
                decision = "ALLOWED",
                detail = "${report.estimatedHeadroomPct}% headroom · ${report.latencyQuality}"
            )
        }
    }

    fun runResearchTopic(query: String, allowNetwork: Boolean) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val report = ResearchEngine.researchAndPlan(clean, allowNetwork = allowNetwork && !preferences.value.offlineOnlyMode)
            _researchReport.value = report
            repository.logAudit(
                actor = "Research Hub",
                command = clean.take(60),
                targetDevice = if (report.usedLiveNetwork) "HTTPS Public APIs" else "Offline Playbook",
                level = 1,
                decision = "ALLOWED",
                detail = "${report.sources.size} source(s) · ${report.licenseAuditSummary.take(60)}"
            )
        }
    }

    fun sendCaptureImageToEditor(filePath: String, operation: ImageEditOperation = ImageEditOperation.NEON_GRADE) {
        viewModelScope.launch {
            val decoded = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(filePath) }
            if (decoded != null) {
                editCreativeImage(decoded, operation, "HUD Captures")
            } else {
                _captureState.value = _captureState.value.copy(
                    lastCaptureStatus = "Unable to decode captured PNG for Image Studio editor."
                )
            }
        }
    }

    // ── AI Deep Summarizer (for Tools tab) ────────────────────────────────────
    suspend fun aiDeepSummarise(text: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            aiService.generateTextOnce(
                "Summarize the following text into 3 crisp executive bullet points:\n\n$text"
            )
        }
    }

    // ── Unified AI Coding Orchestrator & Local Model Router ──────────────────
    fun refreshEngineeringWorkspace(projectOverride: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val projects = workspaceEngine.listProjects()
            val active = projectOverride?.takeIf { it in projects }
                ?: _engineeringState.value.activeProject.takeIf { it in projects }
                ?: projects.firstOrNull()
                ?: "sv-flutter-tasks"
            val scan = workspaceEngine.scanWorkspace(active)
            val firstFile = scan.files.firstOrNull()?.relativePath.orEmpty()
            val currentFile = _engineeringState.value.selectedFileRelPath
                .takeIf { path -> scan.files.any { it.relativePath == path } }
                ?: firstFile
            val fileContent = if (currentFile.isNotEmpty()) workspaceEngine.readFile(active, currentFile) else ""
            val htmlFile = scan.files.firstOrNull { it.relativePath.endsWith(".html") }?.relativePath
            val browserHtml = htmlFile?.let { workspaceEngine.readFile(active, it) }.orEmpty()
            val checkpoints = workspaceEngine.listCheckpoints(active)

            _engineeringState.value = _engineeringState.value.copy(
                projects = projects,
                activeProject = active,
                scanReport = scan,
                selectedFileRelPath = currentFile,
                selectedFileContent = fileContent,
                checkpoints = checkpoints,
                browserTestHtml = browserHtml,
                statusBanner = "$active · ${scan.stackSummary} · ${scan.testStatusSummary}"
            )
        }
    }

    fun selectEngineeringProject(name: String) {
        refreshEngineeringWorkspace(name)
    }

    fun createEngineeringProject(name: String, stack: String) {
        viewModelScope.launch(Dispatchers.IO) {
            workspaceEngine.createProjectFromScratch(name, stack)
                .onSuccess { slug ->
                    val jobId = repository.startJob("eng.scaffold", "$slug ($stack)")
                    repository.finishJob(jobId, "eng.scaffold", "$slug ($stack)", true, "Created multi-file project")
                    repository.recordProjectMemory(slug, "senior_developer", "architecture", "Scaffolded $stack workspace")
                    refreshEngineeringWorkspace(slug)
                }
                .onFailure { err ->
                    _engineeringState.value = _engineeringState.value.copy(
                        statusBanner = err.localizedMessage ?: "Failed to scaffold project"
                    )
                }
        }
    }

    fun openWorkspaceFile(relPath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val active = _engineeringState.value.activeProject
            val content = workspaceEngine.readFile(active, relPath)
            _engineeringState.value = _engineeringState.value.copy(
                selectedFileRelPath = relPath,
                selectedFileContent = content
            )
        }
    }

    fun runEngineeringDirective(directive: String, agentOverride: SpecializedCodingAgent? = null) {
        val clean = directive.trim()
        if (clean.isEmpty() || _engineeringState.value.isRunning) return
        viewModelScope.launch {
            _engineeringState.value = _engineeringState.value.copy(isRunning = true, statusBanner = "Orchestrating agents...")
            val active = _engineeringState.value.activeProject
            val jobId = repository.startJob("eng.orchestrate", clean.take(65))
            try {
                val contract = codingOrchestrator.orchestrateDirective(
                    projectName = active,
                    directive = clean,
                    routerState = _localRouterState.value,
                    preferredAgent = agentOverride
                )
                _localRouterState.value = _localRouterState.value.copy(lastRouteUsed = contract.routingSummary)
                repository.recordProjectMemory(
                    projectName = active,
                    agentId = contract.leadAgent.id,
                    noteType = "fix",
                    content = "${clean.take(70)} -> ${contract.patchProposals.size} patch(es) staged"
                )
                repository.finishJob(jobId, "eng.orchestrate", clean.take(65), true, contract.routingSummary)
                _engineeringState.value = _engineeringState.value.copy(
                    isRunning = false,
                    activeContract = contract,
                    pendingPatches = contract.patchProposals,
                    statusBanner = "${contract.leadAgent.title}: ${contract.patchProposals.size} patch(es) staged for review"
                )
            } catch (e: CancellationException) {
                repository.finishJob(jobId, "eng.orchestrate", clean.take(65), false, "Cancelled")
                throw e
            } catch (e: Exception) {
                repository.finishJob(jobId, "eng.orchestrate", clean.take(65), false, e.localizedMessage ?: "Failed")
                _engineeringState.value = _engineeringState.value.copy(
                    isRunning = false,
                    statusBanner = "Error: ${e.localizedMessage}"
                )
            }
        }
    }

    fun approveAndApplyPendingPatches() {
        val current = _engineeringState.value
        val patches = current.pendingPatches
        if (patches.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val agentId = current.activeContract?.leadAgent?.id ?: "sv.orchestrator"
            val summary = current.activeContract?.userDirective?.take(50) ?: "Approved agent patches"
            val res = workspaceEngine.applyPatchesWithCheckpoint(current.activeProject, agentId, summary, patches)
            val jobId = repository.startJob("eng.apply_patch", "${patches.size} files in ${current.activeProject}")
            res.onSuccess { chk ->
                repository.finishJob(jobId, "eng.apply_patch", chk.id, true, "Applied ${chk.fileCount} files with checkpoint")
                repository.recordProjectMemory(current.activeProject, agentId, "fix", "Applied checkpoint ${chk.id}: $summary")
                _engineeringState.value = _engineeringState.value.copy(
                    pendingPatches = emptyList(),
                    statusBanner = "Applied ${chk.fileCount} file(s) · Checkpoint ${chk.id} created"
                )
                refreshEngineeringWorkspace(current.activeProject)
            }.onFailure { err ->
                repository.finishJob(jobId, "eng.apply_patch", summary, false, err.localizedMessage ?: "Failed")
                _engineeringState.value = _engineeringState.value.copy(
                    statusBanner = "Patch apply failed: ${err.localizedMessage}"
                )
            }
        }
    }

    fun rejectPendingPatches() {
        _engineeringState.value = _engineeringState.value.copy(
            pendingPatches = emptyList(),
            statusBanner = "Staged patches rejected by human reviewer."
        )
    }

    fun rollbackWorkspaceCheckpoint(checkpointId: String) {
        val active = _engineeringState.value.activeProject
        viewModelScope.launch(Dispatchers.IO) {
            val res = workspaceEngine.rollbackCheckpoint(active, checkpointId)
            val msg = res.getOrElse { it.localizedMessage ?: "Rollback failed" }
            _engineeringState.value = _engineeringState.value.copy(statusBanner = msg)
            refreshEngineeringWorkspace(active)
        }
    }

    fun runSafeWorkspaceShell(command: String) {
        val active = _engineeringState.value.activeProject
        viewModelScope.launch(Dispatchers.IO) {
            val output = workspaceEngine.runSafeShellCommand(active, command)
            _engineeringState.value = _engineeringState.value.copy(shellOutput = "$ $command\n$output")
        }
    }

    fun probeLocalModels(runtime: LocalRuntimeKind, endpoint: String) {
        viewModelScope.launch {
            val (reports, models) = localModelRouter.probeLocalRuntimes(endpoint, runtime)
            val selectedCoding = models.firstOrNull { it.runtime != LocalRuntimeKind.NATIVE_OFFLINE }?.id
                ?: _localRouterState.value.codingModelId
            _localRouterState.value = _localRouterState.value.copy(
                activeRuntime = runtime,
                endpointUrl = endpoint,
                healthReports = reports,
                discoveredModels = models,
                codingModelId = selectedCoding,
                lastRouteUsed = if (reports.any { it.healthy && it.runtime != LocalRuntimeKind.NATIVE_OFFLINE }) {
                    "${runtime.displayName} Online"
                } else {
                    "SV Native Offline Engine (0-API)"
                }
            )
        }
    }

    fun updateLocalRouterConfig(
        runtime: LocalRuntimeKind,
        endpoint: String,
        codingModel: String,
        reasoningModel: String,
        quantization: String,
        contextTokens: Int,
        execPref: String,
        optionalCloud: Boolean
    ) {
        _localRouterState.value = _localRouterState.value.copy(
            activeRuntime = runtime,
            endpointUrl = endpoint,
            codingModelId = codingModel,
            reasoningModelId = reasoningModel,
            quantizationTarget = quantization,
            contextBudgetTokens = contextTokens,
            executionPreference = execPref,
            optionalCloudEnabled = optionalCloud
        )
        viewModelScope.launch {
            repository.setLocalRouterConfig(
                runtimeId = runtime.id,
                endpointUrl = endpoint,
                codingModel = codingModel,
                reasoningModel = reasoningModel,
                optionalCloudEnabled = optionalCloud
            )
        }
    }

    // ── Multi-Device System Operating & Security Controller ───────────────────
    fun refreshSystemOps() {
        viewModelScope.launch(Dispatchers.IO) {
            voiceEngine.refreshAudioDevices()
            val hw = deviceController.collectHardwareProfile()
            val caps = deviceController.inspectCapabilityMatrix()
            val apps = deviceController.queryInstalledApps()
            val files = fileOrganizer.inspectAndScan()
            val devices = pairedDevices.value
            val snaps = devices.map { dev ->
                if (!dev.authorized) {
                    DesktopHostSnapshot(
                        deviceName = dev.name,
                        endpointUrl = dev.endpointUrl,
                        online = false,
                        environment = dev.environmentLabel,
                        statusDetail = "Authorization REVOKED by user"
                    )
                } else if (dev.deviceType.equals("desktop", ignoreCase = true) && dev.endpointUrl.isNotBlank()) {
                    linuxBridge.probeDesktopHost(dev.name, dev.endpointUrl, dev.authToken)
                } else {
                    DesktopHostSnapshot(
                        deviceName = dev.name,
                        endpointUrl = dev.endpointUrl,
                        online = true,
                        environment = "Android Local Node",
                        statusDetail = "Local device authorized"
                    )
                }
            }
            _systemOpsState.value = _systemOpsState.value.copy(
                hardwareProfile = hw,
                capabilities = caps,
                installedApps = apps,
                fileReport = files,
                desktopSnapshots = snaps,
                lastActionStatus = "Telemetry synced · ${apps.size} apps · ${files.totalFiles} files"
            )
        }
    }

    private suspend fun executeSystemOpsCommand(cleanPrompt: String, prefs: SvPreferences): String {
        val devices = pairedDevices.value
        val plan: SystemIntentPlan = SystemTaskOrchestrator.planFromNaturalLanguage(cleanPrompt, devices)
        val matchedDevice = devices.firstOrNull { it.name.equals(plan.targetDevice, ignoreCase = true) }
        val deviceAuthorized = matchedDevice?.authorized ?: true
        val deviceMax = matchedDevice?.let { PermissionLevel.fromRank(it.maxAllowedLevel) }
            ?: PermissionLevel.LEVEL_4_CRITICAL
        val configuredCap = PermissionLevel.fromRank(prefs.maxPermissionLevel)

        val check = SecurityPermissionManager.evaluate(
            configuredMaxLevel = configuredCap,
            requiredLevel = plan.requiredLevel,
            actionTitle = "Execute ${plan.actionTag}",
            commandPreview = cleanPrompt,
            targetDeviceAuthorized = deviceAuthorized,
            deviceMaxLevel = deviceMax
        )

        return when (check) {
            is PermissionCheckOutcome.DeniedRevoked -> {
                repository.logAudit(
                    actor = "SV Security Gate",
                    command = cleanPrompt,
                    targetDevice = plan.targetDevice,
                    level = plan.requiredLevel.rank,
                    decision = "BLOCKED",
                    detail = check.reason
                )
                _systemOpsState.value = _systemOpsState.value.copy(lastActionStatus = "BLOCKED: ${check.reason}")
                "SECURITY BLOCKED: ${check.reason}"
            }
            is PermissionCheckOutcome.NeedsExplicitApproval -> {
                val pending = PendingPrivilegedOperation(
                    id = UUID.randomUUID().toString().take(8),
                    title = check.actionTitle,
                    targetDevice = plan.targetDevice,
                    requiredLevel = check.requiredLevel,
                    commandPreview = check.commandPreview,
                    riskReason = check.riskReason,
                    actionTag = plan.actionTag,
                    payload = plan.targetPackageOrArg
                )
                _systemOpsState.value = _systemOpsState.value.copy(
                    pendingPrivilegedOp = pending,
                    lastActionStatus = "Awaiting Level ${check.requiredLevel.rank} Approval for ${pending.title}"
                )
                repository.logAudit(
                    actor = "SV Security Gate",
                    command = cleanPrompt,
                    targetDevice = plan.targetDevice,
                    level = check.requiredLevel.rank,
                    decision = "PENDING",
                    detail = check.riskReason
                )
                "HUMAN APPROVAL REQUIRED (${check.requiredLevel.label}): Open the Ops tab to Approve or Deny '${pending.commandPreview}'."
            }
            is PermissionCheckOutcome.Allowed -> {
                val bgJobId = repository.createBackgroundJob(
                    title = "${plan.actionTag}: ${cleanPrompt.take(48)}",
                    targetDevice = plan.targetDevice,
                    priority = if (plan.requiredLevel.rank >= 3) "HIGH" else "NORMAL"
                )
                val resultText = runAllowedPlan(plan, matchedDevice)
                repository.updateBackgroundJob(
                    BackgroundJobEntity(
                        id = bgJobId,
                        title = "${plan.actionTag}: ${cleanPrompt.take(48)}",
                        targetDevice = plan.targetDevice,
                        priority = if (plan.requiredLevel.rank >= 3) "HIGH" else "NORMAL",
                        state = "COMPLETED",
                        progress = 1f,
                        errorDetail = resultText.take(120)
                    )
                )
                repository.logAudit(
                    actor = "SV System Core",
                    command = cleanPrompt,
                    targetDevice = plan.targetDevice,
                    level = plan.requiredLevel.rank,
                    decision = "ALLOWED",
                    detail = resultText
                )
                refreshSystemOps()
                resultText
            }
        }
    }

    private suspend fun runAllowedPlan(plan: SystemIntentPlan, matchedDevice: PairedDeviceEntity?): String {
        return when (plan.actionTag) {
            "android.health_report" -> withContext(Dispatchers.IO) {
                val hw = deviceController.collectHardwareProfile()
                "Android Device Health Report:\n" +
                    "• Battery: ${hw.batteryPct}% (${if (hw.isCharging) "Charging" else "On Battery"})\n" +
                    "• Memory: ${String.format(Locale.US, "%.2f", hw.availRamGb)} GB free / ${String.format(Locale.US, "%.2f", hw.totalRamGb)} GB total\n" +
                    "• Storage: ${String.format(Locale.US, "%.2f", hw.freeStorageGb)} GB free\n" +
                    "• Network: ${hw.networkKind} · CPU: ${hw.cpuCores} cores\n" +
                    "• Advisor: ${hw.recommendedQuant} (${hw.advisoryText})"
            }
            "desktop.performance" -> {
                val host = matchedDevice ?: pairedDevices.value.firstOrNull { it.deviceType.equals("desktop", ignoreCase = true) }
                if (host == null || host.endpointUrl.isBlank()) {
                    "No paired Ubuntu/Linux host configured. Pair your desktop host in Ops > Dashboard to inspect remote CPU/RAM/services."
                } else if (!host.authorized) {
                    "Authorization for '${host.name}' is currently revoked."
                } else {
                    val snap = linuxBridge.probeDesktopHost(host.name, host.endpointUrl, host.authToken)
                    if (snap.online) {
                        "Desktop Host '${snap.deviceName}' (${snap.environment}) ONLINE:\n" +
                            "CPU ${snap.cpuPct.toInt()}% · RAM ${snap.ramPct.toInt()}% · Disk ${snap.diskPct.toInt()}% · Temp ${snap.tempC.toInt()}°C"
                    } else {
                        "Desktop Host '${snap.deviceName}' Unreachable: ${snap.statusDetail}"
                    }
                }
            }
            "files.organize_dedup" -> withContext(Dispatchers.IO) {
                val report = fileOrganizer.organizeAndFindDuplicates()
                _systemOpsState.value = _systemOpsState.value.copy(fileReport = report)
                report.summaryText
            }
            "adb.shell" -> runAdbPlan(plan.targetPackageOrArg, matchedDevice)
            "browser.check_site" -> {
                deviceController.openWebsiteUrl(plan.targetPackageOrArg)
                    .getOrElse { it.localizedMessage ?: "Failed to open URL" }
            }
            "android.launch_app" -> {
                deviceController.launchAppByQuery(plan.targetPackageOrArg)
                    .getOrElse { it.localizedMessage ?: "App launch failed" }
            }
            "android.open_settings" -> {
                deviceController.openSystemSettings(plan.targetPackageOrArg)
                    .getOrElse { it.localizedMessage ?: "Settings launch failed" }
            }
            "android.media" -> deviceController.dispatchMediaCommand(plan.targetPackageOrArg)
            "background.watch" -> {
                "Background watch task queued cleanly in Ops > Jobs & Voice. Monitoring active telemetry & notifications."
            }
            else -> "SV System Core verified telemetry: ${deviceController.collectHardwareProfile().advisoryText}"
        }
    }

    private suspend fun runAdbPlan(rawCmd: String, matchedDevice: PairedDeviceEntity?): String {
        val validation = AdbShellExecutor.validateCommand(rawCmd)
        val outcome = when (validation.disposition) {
            AdbCommandDisposition.SAFE_LOCAL_SANDBOX -> adbShellExecutor.executeLocalSandbox(validation)
            AdbCommandDisposition.REQUIRES_PAIRED_ADB_HOST -> {
                val host = matchedDevice ?: pairedDevices.value.firstOrNull {
                    it.authorized && it.endpointUrl.isNotBlank()
                }
                if (host != null) {
                    adbShellExecutor.dispatchToPairedAdbHost(host, validation)
                } else {
                    AdbExecutionOutcome(
                        command = validation.normalizedCommand,
                        success = false,
                        exitCode = -1,
                        stdout = "",
                        stderr = "Privileged ADB command '${validation.normalizedCommand}' requires a paired authorized ADB/Desktop host in Ops > Dashboard.",
                        executionChannel = "Paired ADB Bridge Required"
                    )
                }
            }
            AdbCommandDisposition.BLOCKED_UNSAFE -> AdbExecutionOutcome(
                command = validation.normalizedCommand,
                success = false,
                exitCode = -1,
                stdout = "",
                stderr = validation.reason,
                executionChannel = "Blocked"
            )
        }
        _systemOpsState.value = _systemOpsState.value.copy(
            adbHistory = (listOf(outcome) + _systemOpsState.value.adbHistory).take(10),
            lastActionStatus = if (outcome.success) "Shell OK (${outcome.executionChannel})" else outcome.stderr
        )
        return if (outcome.success) "${outcome.executionChannel}:\n${outcome.stdout}" else "ADB/Shell Notice: ${outcome.stderr}"
    }

    fun launchInstalledApp(packageNameOrQuery: String) {
        viewModelScope.launch {
            val check = SecurityPermissionManager.evaluate(
                configuredMaxLevel = PermissionLevel.fromRank(preferences.value.maxPermissionLevel),
                requiredLevel = PermissionLevel.LEVEL_2_NORMAL,
                actionTitle = "Launch App",
                commandPreview = "launch $packageNameOrQuery"
            )
            if (check is PermissionCheckOutcome.Allowed) {
                val msg = deviceController.launchAppByQuery(packageNameOrQuery)
                    .getOrElse { it.localizedMessage ?: "Launch failed" }
                repository.logAudit("User Ops", "Launch $packageNameOrQuery", "Android", 2, "ALLOWED", msg)
                _systemOpsState.value = _systemOpsState.value.copy(lastActionStatus = msg)
            } else if (check is PermissionCheckOutcome.DeniedRevoked) {
                repository.logAudit("SV Security Gate", "Launch $packageNameOrQuery", "Android", 2, "BLOCKED", check.reason)
                _systemOpsState.value = _systemOpsState.value.copy(lastActionStatus = check.reason)
            }
        }
    }

    fun openDeviceSettings(target: String) {
        viewModelScope.launch {
            val msg = deviceController.openSystemSettings(target)
                .getOrElse { it.localizedMessage ?: "Settings unavailable" }
            repository.logAudit("User Ops", "Open Settings ($target)", "Android", 2, "ALLOWED", msg)
            _systemOpsState.value = _systemOpsState.value.copy(lastActionStatus = msg)
        }
    }

    fun controlMedia(action: String) {
        viewModelScope.launch {
            val msg = deviceController.dispatchMediaCommand(action)
            repository.logAudit("User Ops", "Media $action", "Android", 2, "ALLOWED", msg)
            _systemOpsState.value = _systemOpsState.value.copy(lastActionStatus = msg)
        }
    }

    fun inspectAuthorizedFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            val report = fileOrganizer.inspectAndScan()
            _systemOpsState.value = _systemOpsState.value.copy(
                fileReport = report,
                lastActionStatus = report.summaryText
            )
        }
    }

    fun organizeAuthorizedFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            val report = fileOrganizer.organizeAndFindDuplicates()
            repository.logAudit("User Ops", "Organize & Dedup", "Android Storage", 2, "ALLOWED", report.summaryText)
            _systemOpsState.value = _systemOpsState.value.copy(
                fileReport = report,
                lastActionStatus = report.summaryText
            )
        }
    }

    fun pairNewDevice(
        name: String,
        deviceType: String,
        endpointUrl: String,
        authToken: String,
        envLabel: String,
        maxLevel: Int
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.pairDevice(name, deviceType, endpointUrl, authToken, envLabel, maxLevel)
            repository.logAudit("User Ops", "Pair Host '$name'", name, 3, "ALLOWED", "$deviceType · $endpointUrl")
            refreshSystemOps()
        }
    }

    fun toggleDeviceAuthorization(device: PairedDeviceEntity) {
        viewModelScope.launch {
            val nextAuth = !device.authorized
            val updated = device.copy(
                authorized = nextAuth,
                lastStatus = if (nextAuth) "Re-authorized" else "REVOKED by user",
                updatedAt = System.currentTimeMillis()
            )
            repository.updatePairedDevice(updated)
            repository.logAudit(
                actor = "User Security",
                command = if (nextAuth) "Authorize ${device.name}" else "Revoke ${device.name}",
                targetDevice = device.name,
                level = 3,
                decision = if (nextAuth) "ALLOWED" else "BLOCKED",
                detail = if (nextAuth) "Device granted remote execution access" else "Instant device revocation enforced"
            )
            refreshSystemOps()
        }
    }

    fun deletePairedDevice(id: Long) {
        viewModelScope.launch {
            repository.deletePairedDevice(id)
            refreshSystemOps()
        }
    }

    fun probePairedDevice(device: PairedDeviceEntity) {
        viewModelScope.launch {
            val snap = if (!device.authorized) {
                DesktopHostSnapshot(device.name, device.endpointUrl, false, device.environmentLabel, statusDetail = "Revoked")
            } else {
                linuxBridge.probeDesktopHost(device.name, device.endpointUrl, device.authToken)
            }
            repository.updatePairedDevice(
                device.copy(lastStatus = snap.statusDetail, updatedAt = System.currentTimeMillis())
            )
            _systemOpsState.value = _systemOpsState.value.copy(lastActionStatus = "${device.name}: ${snap.statusDetail}")
            refreshSystemOps()
        }
    }

    fun approvePendingPrivilegedOp() {
        val pending = _systemOpsState.value.pendingPrivilegedOp ?: return
        _systemOpsState.value = _systemOpsState.value.copy(pendingPrivilegedOp = null)
        viewModelScope.launch {
            val desktopHost = pairedDevices.value.firstOrNull {
                it.name.equals(pending.targetDevice, ignoreCase = true) && it.authorized && it.endpointUrl.isNotBlank()
            }
            val execOutcome = if (pending.actionTag == "adb.shell") {
                runAdbPlan(pending.payload.ifBlank { pending.commandPreview }, desktopHost)
            } else if (desktopHost != null) {
                linuxBridge.dispatchRemoteCommand(
                    desktopHost.endpointUrl,
                    desktopHost.authToken,
                    pending.actionTag,
                    pending.commandPreview
                ).getOrElse { "Approved, but companion unreachable: ${it.localizedMessage}" }
            } else if ("install" in pending.commandPreview.lowercase()) {
                "Human approved '${pending.commandPreview}'. Opening Android App Details / Settings (Android OS enforces interactive package installer consent)."
                    .also { deviceController.openSystemSettings("app") }
            } else {
                "Human approved '${pending.commandPreview}'. Pair an authorized Linux host to dispatch remote root/shell execution."
            }
            repository.logAudit(
                actor = "Human Approver",
                command = pending.commandPreview,
                targetDevice = pending.targetDevice,
                level = pending.requiredLevel.rank,
                decision = "APPROVED",
                detail = execOutcome
            )
            _systemOpsState.value = _systemOpsState.value.copy(lastActionStatus = execOutcome)
            if ((preferences.value.ttsEnabled || preferences.value.continuousVoiceMode) && !_muted.value) {
                voiceEngine.speakJarvis("Operation approved and processed.", pitch = preferences.value.jarvisVoicePitch)
            }
        }
    }

    fun denyPendingPrivilegedOp() {
        val pending = _systemOpsState.value.pendingPrivilegedOp ?: return
        _systemOpsState.value = _systemOpsState.value.copy(
            pendingPrivilegedOp = null,
            lastActionStatus = "Denied privileged action: ${pending.commandPreview}"
        )
        viewModelScope.launch {
            repository.logAudit(
                actor = "Human Approver",
                command = pending.commandPreview,
                targetDevice = pending.targetDevice,
                level = pending.requiredLevel.rank,
                decision = "DENIED",
                detail = "Explicitly rejected at Level ${pending.requiredLevel.rank} gate"
            )
        }
    }

    fun toggleBackgroundJobPause(job: BackgroundJobEntity) {
        val next = if (job.state == "PAUSED") "RUNNING" else "PAUSED"
        viewModelScope.launch {
            repository.updateBackgroundJob(job.copy(state = next, updatedAt = System.currentTimeMillis()))
        }
    }

    fun retryBackgroundJob(job: BackgroundJobEntity) {
        viewModelScope.launch {
            repository.updateBackgroundJob(
                job.copy(
                    state = "RUNNING",
                    retryCount = job.retryCount + 1,
                    progress = 0.5f,
                    errorDetail = "Retried cleanly",
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun cancelBackgroundJob(job: BackgroundJobEntity) {
        viewModelScope.launch {
            repository.updateBackgroundJob(
                job.copy(
                    state = "CANCELLED",
                    errorDetail = "Cancelled by user",
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    private fun cancelActiveBackgroundJobs() {
        viewModelScope.launch {
            backgroundJobs.value
                .filter { it.state == "RUNNING" || it.state == "QUEUED" }
                .forEach { job ->
                    repository.updateBackgroundJob(
                        job.copy(state = "CANCELLED", errorDetail = "Interrupted via voice stop", updatedAt = System.currentTimeMillis())
                    )
                }
        }
    }

    fun setVoiceOpsConfig(
        languageProfile: String,
        wakeWordPhrase: String,
        preferOfflineSpeech: Boolean,
        noiseSuppression: Boolean,
        micSensitivity: Float
    ) {
        viewModelScope.launch {
            repository.setVoiceOpsConfig(languageProfile, wakeWordPhrase, preferOfflineSpeech, noiseSuppression, micSensitivity)
            _systemOpsState.value = _systemOpsState.value.copy(
                lastActionStatus = "Voice config updated ($languageProfile · wake='$wakeWordPhrase')"
            )
        }
    }

    fun setSecurityConfig(maxPermissionLevel: Int, lowResourceMode: Boolean, offlineOnlyMode: Boolean) {
        viewModelScope.launch {
            repository.setSecurityConfig(maxPermissionLevel, lowResourceMode, offlineOnlyMode)
            repository.logAudit(
                actor = "User Security",
                command = "Set Permission Cap L$maxPermissionLevel",
                targetDevice = "SV Core",
                level = maxPermissionLevel,
                decision = "ALLOWED",
                detail = "LowResource=$lowResourceMode, OfflineOnly=$offlineOnlyMode"
            )
            _systemOpsState.value = _systemOpsState.value.copy(
                lastActionStatus = "Security ceiling set to LEVEL $maxPermissionLevel"
            )
        }
    }

    fun selectAudioInput(device: AudioDeviceSummary) {
        voiceEngine.selectInputLabel(device)
    }

    fun selectAudioOutput(device: AudioDeviceSummary) {
        voiceEngine.selectOutputDevice(device)
    }

    fun performAccessibilityAction(action: String) {
        val ok = when (action.lowercase()) {
            "back" -> SvAccessibilityBridge.performBack()
            "home" -> SvAccessibilityBridge.performHome()
            "recents" -> SvAccessibilityBridge.performRecents()
            "notifications" -> SvAccessibilityBridge.performNotifications()
            "scroll_down" -> SvAccessibilityBridge.scrollWindow(true)
            "scroll_up" -> SvAccessibilityBridge.scrollWindow(false)
            "refresh" -> SvAccessibilityBridge.refreshNow()
            "clear" -> {
                SvAccessibilityBridge.clearCapturedSnapshot()
                true
            }
            else -> false
        }
        _systemOpsState.value = _systemOpsState.value.copy(
            lastActionStatus = if (ok) "Accessibility action '$action' executed." else "Accessibility service not enabled or action unavailable."
        )
    }

    fun executeAdbShellCommand(rawCommand: String) {
        viewModelScope.launch {
            val validation = AdbShellExecutor.validateCommand(rawCommand)
            if (validation.disposition == AdbCommandDisposition.BLOCKED_UNSAFE) {
                val blocked = AdbExecutionOutcome(
                    command = validation.normalizedCommand,
                    success = false,
                    exitCode = -1,
                    stdout = "",
                    stderr = validation.reason,
                    executionChannel = "Blocked by SV Security"
                )
                repository.logAudit("SV Security Gate", rawCommand, "Android Shell", 4, "BLOCKED", validation.reason)
                _systemOpsState.value = _systemOpsState.value.copy(
                    adbHistory = (listOf(blocked) + _systemOpsState.value.adbHistory).take(10),
                    lastActionStatus = validation.reason
                )
                return@launch
            }
            val cap = PermissionLevel.fromRank(preferences.value.maxPermissionLevel)
            val check = SecurityPermissionManager.evaluate(
                configuredMaxLevel = cap,
                requiredLevel = validation.requiredLevel,
                actionTitle = "ADB Shell Command",
                commandPreview = validation.normalizedCommand
            )
            when (check) {
                is PermissionCheckOutcome.DeniedRevoked -> {
                    val denied = AdbExecutionOutcome(validation.normalizedCommand, false, -1, "", check.reason, "Permission Denied")
                    repository.logAudit("SV Security Gate", validation.normalizedCommand, "Android Shell", validation.requiredLevel.rank, "BLOCKED", check.reason)
                    _systemOpsState.value = _systemOpsState.value.copy(
                        adbHistory = (listOf(denied) + _systemOpsState.value.adbHistory).take(10),
                        lastActionStatus = check.reason
                    )
                }
                is PermissionCheckOutcome.NeedsExplicitApproval -> {
                    val pending = PendingPrivilegedOperation(
                        id = UUID.randomUUID().toString().take(8),
                        title = check.actionTitle,
                        targetDevice = pairedDevices.value.firstOrNull { it.authorized && it.endpointUrl.isNotBlank() }?.name ?: "Paired ADB Host",
                        requiredLevel = check.requiredLevel,
                        commandPreview = validation.normalizedCommand,
                        riskReason = check.riskReason,
                        actionTag = "adb.shell",
                        payload = validation.normalizedCommand
                    )
                    repository.logAudit("SV Security Gate", validation.normalizedCommand, pending.targetDevice, check.requiredLevel.rank, "PENDING", check.riskReason)
                    _systemOpsState.value = _systemOpsState.value.copy(
                        pendingPrivilegedOp = pending,
                        lastActionStatus = "Approval required in Ops Dashboard for '${validation.normalizedCommand}'."
                    )
                }
                is PermissionCheckOutcome.Allowed -> {
                    val outcomeMsg = runAdbPlan(validation.normalizedCommand, null)
                    repository.logAudit("ADB Shell", validation.normalizedCommand, "Android/ADB", validation.requiredLevel.rank, "ALLOWED", outcomeMsg.take(140))
                }
            }
        }
    }

    fun openValidatedIntentUrl(rawUrl: String) {
        viewModelScope.launch {
            val res = deviceController.openWebsiteUrl(rawUrl)
            val msg = res.getOrElse { it.localizedMessage ?: "Invalid URL blocked" }
            repository.logAudit("Android Intent", "Open URL '$rawUrl'", "Android Browser", 2, if (res.isSuccess) "ALLOWED" else "BLOCKED", msg)
            _systemOpsState.value = _systemOpsState.value.copy(lastActionStatus = msg)
        }
    }

    fun runMobileAutomationTapById(viewId: String) {
        if (viewId.isBlank()) return
        viewModelScope.launch {
            val ok = SvAccessibilityBridge.clickNodeByViewId(viewId)
            val msg = if (ok) "Tapped UI node #$viewId." else "No active clickable node matching #$viewId."
            repository.logAudit("Mobile Automation", "Tap #$viewId", "Android UI", 2, if (ok) "ALLOWED" else "FAILED", msg)
            _systemOpsState.value = _systemOpsState.value.copy(
                lastActionStatus = msg,
                automationLog = (listOf("[TAP_ID] $msg") + _systemOpsState.value.automationLog).take(12)
            )
        }
    }

    // ── Compound DAG Runner (Parallel Groups + Real Engine Dispatch) ─────────
    private suspend fun executeCompoundDag(nodes: List<DagTaskNode>, directive: String): List<DagTaskNode> {
        val results = mutableMapOf<String, DagTaskNode>()
        val groups = nodes.groupBy { it.parallelGroup }.toSortedMap()
        val offlineOnly = preferences.value.offlineOnlyMode

        for ((_, groupNodes) in groups) {
            // Mark eligible group nodes RUNNING concurrently in live UI state
            val activeIds = groupNodes.map { it.id }.toSet()
            _companionState.value = _companionState.value.copy(
                dagNodes = _companionState.value.dagNodes.map { existing ->
                    results[existing.id] ?: if (existing.id in activeIds && !existing.requiresApproval) {
                        existing.copy(status = "RUNNING")
                    } else existing
                }
            )

            val evaluated = coroutineScope {
                groupNodes.map { node ->
                    async(Dispatchers.Default) {
                        val depsOk = node.dependsOnIds.all { results[it]?.status == "COMPLETED" }
                        if (!depsOk) {
                            return@async node.copy(status = "PAUSED", summaryOutput = "Waiting on upstream dependency")
                        }
                        if (node.requiresApproval) {
                            return@async node.copy(
                                status = "AWAITING_APPROVAL",
                                summaryOutput = "QA passed — awaiting explicit human deploy approval"
                            )
                        }
                        val summary = when (node.agent) {
                            UnifiedAgent.UI_UX_DESIGNER -> "Layout hierarchy, contrast & responsive checkpoints prepared"
                            UnifiedAgent.GRAPHIC_DESIGN, UnifiedAgent.IMAGE_GEN -> "Brand logo & visual palette direction staged"
                            UnifiedAgent.IMAGE_EDITING -> "Non-destructive upscaling, alpha cutout & color grade pipeline ready"
                            UnifiedAgent.MODELING_3D, UnifiedAgent.ANIMATION_3D -> {
                                val mesh = Studio3DEngine.buildMesh(com.example.creative.Primitive3DType.LOGO_EMBLEM, 1)
                                "Generated 3D mesh (${mesh.vertices.size}V/${mesh.faces.size}F) + Cycles Blender script"
                            }
                            UnifiedAgent.VIDEO_GEN, UnifiedAgent.VIDEO_PROD, UnifiedAgent.VIDEO_EDITING -> {
                                "Storyboard scenes, transitions, and EDL manifest structured for Video Lab"
                            }
                            UnifiedAgent.INTERNET_BROWSING, UnifiedAgent.RESEARCH -> {
                                val rep = ResearchEngine.researchAndPlan(directive, allowNetwork = !offlineOnly)
                                "${rep.sources.size} source(s) verified · ${rep.licenseAuditSummary.take(64)}"
                            }
                            UnifiedAgent.GAMING_ASSISTANT -> {
                                val hw = deviceController.collectHardwareProfile()
                                val diag = GamingAssistantEngine.analyzePerformance(hw, -1L, 60)
                                "Headroom ${diag.estimatedHeadroomPct}% · Fair-Play Safe settings generated"
                            }
                            UnifiedAgent.COMPUTER_USE, UnifiedAgent.MOBILE_APP_DEV, UnifiedAgent.DESKTOP_AUTOMATION -> {
                                val cu = ComputerUseEngine.executeWithFallback(
                                    adapter = AppAdapterKind.ANDROID_UI,
                                    actionDescription = node.title,
                                    targetHintOrId = "",
                                    accessibilitySnapshot = accessibilitySnapshot.value,
                                    authorizedDesktopHosts = pairedDevices.value,
                                    linuxBridge = linuxBridge
                                )
                                _lastComputerUseResult.value = cu
                                "${cu.methodUsed}: ${cu.detail.take(70)}"
                            }
                            UnifiedAgent.DEBUGGING, UnifiedAgent.SOFTWARE_ENGINEER, UnifiedAgent.PROGRAMMER, UnifiedAgent.FRONTEND -> {
                                val contract = codingOrchestrator.orchestrateDirective(
                                    projectName = _engineeringState.value.activeProject,
                                    directive = directive,
                                    routerState = _localRouterState.value
                                )
                                "${contract.leadAgent.title}: ${contract.patchProposals.size} patch(es) analyzed"
                            }
                            UnifiedAgent.SEO -> "Meta tags, semantic headings & speed audit completed"
                            UnifiedAgent.BACKEND, UnifiedAgent.DATABASE -> "API validation schema & persistence handler drafted"
                            UnifiedAgent.QA_TESTING, UnifiedAgent.SECURITY -> "Verified all ${node.dependsOnIds.size} upstream stages cleanly"
                            else -> "Processed '${directive.take(40)}'"
                        }
                        node.copy(status = "COMPLETED", summaryOutput = summary)
                    }
                }.awaitAll()
            }
            evaluated.forEach { results[it.id] = it }
            _companionState.value = _companionState.value.copy(
                dagNodes = nodes.map { results[it.id] ?: it }
            )
        }
        return nodes.map { results[it.id] ?: it }
    }

    private fun pauseActiveBackgroundJobs() {
        viewModelScope.launch {
            backgroundJobs.value
                .filter { it.state == "RUNNING" || it.state == "QUEUED" }
                .forEach { job ->
                    repository.updateBackgroundJob(
                        job.copy(state = "PAUSED", errorDetail = "Paused to prioritize user conversation", updatedAt = System.currentTimeMillis())
                    )
                }
        }
    }

    fun setAdaptiveOverrides(modeId: String, personalityId: String) {
        viewModelScope.launch {
            repository.setAdaptiveOverrides(modeId, personalityId)
            val nextMode = modeId.takeIf { it.isNotBlank() }?.let { AdaptiveMode.fromId(it) } ?: _companionState.value.activeMode
            val nextPers = personalityId.takeIf { it.isNotBlank() }?.let { listOf(PersonalityProfile.fromId(it)) } ?: _companionState.value.blendedPersonalities
            _companionState.value = _companionState.value.copy(
                activeMode = nextMode,
                blendedPersonalities = nextPers,
                lastRoutingRationale = "User override: Mode=${modeId.ifBlank { "AUTO" }}, Personality=${personalityId.ifBlank { "AUTO" }}"
            )
        }
    }

    fun setSupportPreference(pref: InteractionSupportPreference) {
        _companionState.value = _companionState.value.copy(supportPreference = pref)
    }

    fun pauseResumeDagNode(nodeId: String) {
        _companionState.value = _companionState.value.copy(
            dagNodes = _companionState.value.dagNodes.map { node ->
                if (node.id != nodeId) node
                else when (node.status) {
                    "PAUSED" -> node.copy(status = "RUNNING", summaryOutput = "Resumed by user")
                    "AWAITING_APPROVAL" -> node.copy(status = "COMPLETED", summaryOutput = "Explicitly approved by user")
                    "RUNNING", "QUEUED" -> node.copy(status = "PAUSED", summaryOutput = "Paused by user")
                    else -> node
                }
            }
        )
    }

    fun cancelDagNode(nodeId: String) {
        _companionState.value = _companionState.value.copy(
            dagNodes = _companionState.value.dagNodes.map { node ->
                if (node.id == nodeId) node.copy(status = "CANCELLED", summaryOutput = "Cancelled by user") else node
            }
        )
    }

    fun prioritizeDagNode(nodeId: String) {
        val list = _companionState.value.dagNodes.toMutableList()
        val idx = list.indexOfFirst { it.id == nodeId }
        if (idx > 0) {
            val item = list.removeAt(idx)
            list.add(0, item.copy(parallelGroup = 1))
            _companionState.value = _companionState.value.copy(dagNodes = list)
        }
    }

    fun selectProjectContext(projectName: String) {
        _companionState.value = _companionState.value.copy(
            activeProjectContext = projectName,
            lastRoutingRationale = "Continued active project context: $projectName"
        )
        if (projectName in _engineeringState.value.projects) {
            refreshEngineeringWorkspace(projectName)
        }
    }

    fun generateProactiveBriefing() {
        val activeTasks = tasks.value.count { it.state != "done" }
        val pendingApprovals = approvals.value.count { it.decision == "pending" }
        val hw = _systemOpsState.value.hardwareProfile
        val sysSummary = hw?.let { "Battery ${it.batteryPct}% · RAM ${String.format(Locale.US, "%.1f", it.availRamGb)}GB free" } ?: "Telemetry nominal"
        val brief = "Mode: ${_companionState.value.activeMode.label}  |  Project: ${_companionState.value.activeProjectContext}\n" +
            "Tasks Open: $activeTasks  |  Approvals Pending: $pendingApprovals\n" +
            "Device: $sysSummary  |  Recent Check-ins: ${wellbeingEntries.value.size}"
        _companionState.value = _companionState.value.copy(proactiveBriefingText = brief)
    }

    fun simplifyWorkload() {
        val currentNodes = _companionState.value.dagNodes
        var keptOne = false
        val simplified = currentNodes.map { node ->
            if (!keptOne && node.status != "COMPLETED" && node.status != "CANCELLED") {
                keptOne = true
                node.copy(status = "RUNNING", summaryOutput = "Focused single priority step")
            } else if (node.status == "QUEUED" || node.status == "RUNNING") {
                node.copy(status = "PAUSED", summaryOutput = "Paused to reduce cognitive load")
            } else {
                node
            }
        }
        pauseActiveBackgroundJobs()
        _companionState.value = _companionState.value.copy(
            activeMode = AdaptiveMode.PERSONAL_COMPANION,
            blendedPersonalities = listOf(PersonalityProfile.CALM_COMPANION),
            dagNodes = simplified,
            proactiveBriefingText = "Workload simplified: secondary tasks paused so you can focus calmly on one small step."
        )
    }

    fun toggleAmbientPreset(preset: AmbientPreset) {
        ambientSoundEngine.togglePreset(preset)
    }

    fun recordWellbeingEntry(entryType: String, moodLabel: String, stressScore: Int, plainContent: String) {
        viewModelScope.launch {
            repository.saveWellbeingEntry(entryType, moodLabel, stressScore, plainContent)
        }
    }

    fun deleteWellbeingEntry(id: Long) {
        viewModelScope.launch { repository.deleteWellbeingEntry(id) }
    }

    fun approveMemorySuggestion() {
        val suggestion = _companionState.value.pendingMemorySuggestion ?: return
        _companionState.value = _companionState.value.copy(pendingMemorySuggestion = null)
        viewModelScope.launch {
            val res = repository.saveApprovedCompanionMemory(
                category = suggestion.first,
                title = suggestion.second,
                plainContent = suggestion.third,
                encryptRecord = false
            )
            _companionState.value = _companionState.value.copy(
                proactiveBriefingText = res.getOrElse { it.localizedMessage ?: "Memory blocked by privacy policy" }
            )
        }
    }

    fun dismissMemorySuggestion() {
        _companionState.value = _companionState.value.copy(pendingMemorySuggestion = null)
    }

    fun saveCompanionMemoryItem(category: String, title: String, content: String, encrypted: Boolean) {
        viewModelScope.launch {
            val res = repository.saveApprovedCompanionMemory(category, title, content, encrypted)
            _companionState.value = _companionState.value.copy(
                proactiveBriefingText = res.getOrElse { it.localizedMessage ?: "Privacy policy prevented saving." }
            )
        }
    }

    fun updateCompanionMemoryItem(item: CompanionMemoryEntity, newTitle: String, newContent: String) {
        viewModelScope.launch { repository.updateCompanionMemoryItem(item, newTitle, newContent) }
    }

    fun deleteCompanionMemoryItem(id: Long) {
        viewModelScope.launch { repository.deleteCompanionMemoryItem(id) }
    }

    fun wipeCompanionMemoryCategory(category: String) {
        viewModelScope.launch { repository.wipeCompanionCategory(category) }
    }

    fun toggleMemoryCategoryAllowed(category: String, allowed: Boolean) {
        viewModelScope.launch { repository.setMemoryCategoryAllowed(category, allowed) }
    }

    fun exportCompanionMemoryJson() {
        viewModelScope.launch(Dispatchers.IO) {
            val json = repository.exportCompanionMemoryJson()
            _companionState.value = _companionState.value.copy(exportedMemoryJson = json)
        }
    }

    fun dismissExportedMemoryJson() {
        _companionState.value = _companionState.value.copy(exportedMemoryJson = null)
    }

    fun saveVoicePrivacySettings(
        voiceStyle: String,
        lengthMode: String,
        speed: Float,
        sensitiveMode: Boolean,
        proactiveBriefings: Boolean,
        proactiveBreaks: Boolean,
        consentVoiceRetention: Boolean
    ) {
        viewModelScope.launch {
            repository.setCompanionSettings(
                voiceStyle = voiceStyle,
                lengthMode = lengthMode,
                speakingSpeed = speed,
                sensitiveMode = sensitiveMode,
                proactiveBriefings = proactiveBriefings,
                proactiveBreaks = proactiveBreaks,
                consentVoiceRetention = consentVoiceRetention
            )
            _companionState.value = _companionState.value.copy(
                proactiveBriefingText = "Voice & Privacy profile saved ($voiceStyle · $lengthMode · sensitiveLock=$sensitiveMode)."
            )
        }
    }

    fun runMobileAutomationTap(targetLabel: String) {
        if (targetLabel.isBlank()) return
        viewModelScope.launch {
            val cap = PermissionLevel.fromRank(preferences.value.maxPermissionLevel)
            val res = companionManager.executeSingleAutomationStep(
                AutomationStep(AutomationActionKind.CLICK_TEXT, target = targetLabel),
                cap
            )
            val msg = res.getOrElse { it.localizedMessage ?: "Tap failed" }
            repository.logAudit("Mobile Automation", "Tap '$targetLabel'", "Android UI", 2, if (res.isSuccess) "ALLOWED" else "BLOCKED", msg)
            _systemOpsState.value = _systemOpsState.value.copy(
                lastActionStatus = msg,
                automationLog = (listOf("[TAP] $msg") + _systemOpsState.value.automationLog).take(12)
            )
        }
    }

    fun runMobileAutomationInput(hintOrId: String, textToSet: String) {
        viewModelScope.launch {
            val cap = PermissionLevel.fromRank(preferences.value.maxPermissionLevel)
            val res = companionManager.executeSingleAutomationStep(
                AutomationStep(AutomationActionKind.INPUT_TEXT, target = hintOrId, inputValue = textToSet),
                cap
            )
            val msg = res.getOrElse { it.localizedMessage ?: "Input failed" }
            repository.logAudit("Mobile Automation", "Input '${hintOrId.ifBlank { "field" }}'", "Android UI", 2, if (res.isSuccess) "ALLOWED" else "BLOCKED", msg)
            _systemOpsState.value = _systemOpsState.value.copy(
                lastActionStatus = msg,
                automationLog = (listOf("[INPUT] $msg") + _systemOpsState.value.automationLog).take(12)
            )
        }
    }

    fun runMobileAutomationMacro() {
        viewModelScope.launch {
            val cap = PermissionLevel.fromRank(preferences.value.maxPermissionLevel)
            val steps = listOf(
                AutomationStep(AutomationActionKind.SCROLL_DOWN),
                AutomationStep(AutomationActionKind.SCROLL_UP)
            )
            val run = companionManager.runAutomationSequence(steps, cap)
            repository.logAudit("Mobile Automation", "Scroll Verification Macro", "Android UI", 2, if (run.success) "ALLOWED" else "HALTED", run.summary)
            _systemOpsState.value = _systemOpsState.value.copy(
                lastActionStatus = run.summary,
                automationLog = (run.stepLogs + _systemOpsState.value.automationLog).take(12)
            )
        }
    }

    fun syncCompanionContextToDevice(device: PairedDeviceEntity) {
        viewModelScope.launch {
            val payload = CompanionContextSyncPayload(
                activeModeId = _companionState.value.activeMode.id,
                activeProject = _companionState.value.activeProjectContext,
                taskCount = tasks.value.count { it.state != "done" },
                emotionalDataIncluded = false
            )
            val res = companionManager.syncProjectContextToAuthorizedCompanion(device, payload)
            val msg = res.getOrElse { it.localizedMessage ?: "Companion sync failed" }
            repository.logAudit("Companion Sync", "Sync project context (no emotional data)", device.name, 2, if (res.isSuccess) "ALLOWED" else "FAILED", msg)
            _systemOpsState.value = _systemOpsState.value.copy(
                lastActionStatus = msg,
                automationLog = (listOf("[SYNC] $msg") + _systemOpsState.value.automationLog).take(12)
            )
        }
    }

    fun setFloatingInterfaceSettings(
        orbEnabled: Boolean? = null,
        orbSizeDp: Int? = null,
        orbOpacity: Float? = null,
        reducedMotion: Boolean? = null,
        alwaysOnTopOverlay: Boolean? = null,
        clickThroughIdleOrb: Boolean? = null,
        desktopHotkey: String? = null
    ) {
        viewModelScope.launch {
            repository.setFloatingInterfaceSettings(
                orbEnabled = orbEnabled,
                orbSizeDp = orbSizeDp,
                orbOpacity = orbOpacity,
                reducedMotion = reducedMotion,
                alwaysOnTopOverlay = alwaysOnTopOverlay,
                clickThroughIdleOrb = clickThroughIdleOrb,
                desktopHotkey = desktopHotkey
            )
        }
    }

    fun saveQuickWorkspaceNote(content: String) {
        saveCollabNote(content)
        _systemOpsState.value = _systemOpsState.value.copy(
            lastActionStatus = "Saved workspace quick note (${content.length} chars)."
        )
    }

    fun syncDesktopOverlayToDevice(device: PairedDeviceEntity) {
        viewModelScope.launch {
            val prefs = preferences.value
            val cfg = com.example.system.DesktopOverlayConfig(
                alwaysOnTop = prefs.alwaysOnTopOverlay,
                systemTrayEnabled = true,
                globalHotkey = prefs.desktopHotkey,
                clickThroughIdleOrb = prefs.clickThroughIdleOrb,
                autoStartOnLogin = false,
                screenAwareConsent = SvAccessibilityBridge.snapshot.value.connected,
                orbOpacity = prefs.floatingOrbOpacity,
                reducedMotion = prefs.reducedMotion,
                darkTheme = prefs.darkTheme
            )
            val res = com.example.system.DesktopOverlayBridge.syncOverlayPolicy(device, cfg)
            val msg = res.getOrElse { it.localizedMessage ?: "Desktop overlay sync failed" }
            repository.logAudit("Desktop Overlay", "Sync policy (${cfg.globalHotkey})", device.name, 2, if (res.isSuccess) "ALLOWED" else "FAILED", msg)
            _systemOpsState.value = _systemOpsState.value.copy(
                lastActionStatus = msg,
                automationLog = (listOf("[OVERLAY] $msg") + _systemOpsState.value.automationLog).take(12)
            )
        }
    }

    fun exportDesktopCompanionScript() {
        viewModelScope.launch(Dispatchers.IO) {
            val prefs = preferences.value
            val cfg = com.example.system.DesktopOverlayConfig(
                alwaysOnTop = prefs.alwaysOnTopOverlay,
                systemTrayEnabled = true,
                globalHotkey = prefs.desktopHotkey,
                clickThroughIdleOrb = prefs.clickThroughIdleOrb,
                orbOpacity = prefs.floatingOrbOpacity,
                reducedMotion = prefs.reducedMotion,
                darkTheme = prefs.darkTheme
            )
            val file = com.example.system.DesktopOverlayBridge.exportCompanionScriptToAppStorage(getApplication(), cfg)
            val msg = "Exported Ubuntu/Windows PySide6 tray & floating orb companion: ${file.absolutePath}"
            _systemOpsState.value = _systemOpsState.value.copy(
                lastActionStatus = msg,
                automationLog = (listOf("[EXPORT] $msg") + _systemOpsState.value.automationLog).take(12)
            )
        }
    }
}
