package com.example.ui

import com.example.adaptive.DagTaskNode
import com.example.ui.theme.SvError
import com.example.ui.theme.SvWarning
import com.example.voice.MicListenState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * All 8 required visual states of the animated Particle AI Orb.
 */
enum class OrbVisualState(val label: String) {
    IDLE("IDLE"),
    LISTENING("LISTENING"),
    THINKING("THINKING"),
    SPEAKING("SPEAKING"),
    WORKING("WORKING"),
    MULTI_TASKING("MULTI-TASKING"),
    ERROR("ERROR"),
    CONFIRMATION_REQUIRED("APPROVAL REQ")
}

enum class CompanionDisplayMode(val label: String) {
    ORB_ONLY("Orb"),
    AVATAR("Avatar"),
    CHAT("Chat"),
    WORKSPACE("Workspace")
}

enum class MiniWindowKind(val title: String, val shortTag: String) {
    AI_CHAT("AI Chat", "CHAT"),
    VOICE_ASSISTANT("Voice Assistant", "VOICE"),
    TASK_MANAGER("Task Manager", "TASKS"),
    AGENT_MONITOR("Agent Monitor", "AGENTS"),
    SYSTEM_MONITOR("System Monitor", "SYSTEM"),
    NOTIFICATIONS("Notifications", "ALERTS"),
    QUICK_NOTES("Quick Notes", "NOTES"),
    MEDIA_PREVIEW("Media Preview", "MEDIA"),
    PROJECT_BROWSER("Project Browser", "PROJECTS"),
    APPROVAL_CENTER("Approval Center", "APPROVALS")
}

data class MiniWindowInstance(
    val kind: MiniWindowKind,
    val offsetX: Float = 16f,
    val offsetY: Float = 64f,
    val widthDp: Float = 300f,
    val heightDp: Float = 260f,
    val isMinimized: Boolean = false,
    val isMaximized: Boolean = false,
    val zOrder: Int = 0
)

data class LiveFloatingSnapshot(
    val assistantName: String = "Aextra AI",
    val orbState: OrbVisualState = OrbVisualState.IDLE,
    val progressPct: Float = 0f,
    val micAmplitude: Float = 0f,
    val partialTranscript: String = "",
    val activeModeLabel: String = "Companion",
    val activePersonalityLabel: String = "Friendly",
    val activeProject: String = "sv-unified-workspace",
    val runningAgentsCount: Int = 0,
    val activeAgentSummary: String = "Standby · Ready for directive",
    val pendingApprovalsCount: Int = 0,
    val lastReplyPreview: String = "",
    val darkTheme: Boolean = true,
    val accentHex: String = "#00D4FF",
    val orbSizeDp: Int = 62,
    val orbOpacity: Float = 0.94f,
    val reducedMotion: Boolean = false,
    val serviceRunning: Boolean = false,
    val dagNodes: List<DagTaskNode> = emptyList()
)

/**
 * Pure deterministic state resolver mapping live ViewModel/Engine streams onto the 8 OrbVisualStates.
 */
object OrbStateResolver {
    fun resolve(
        listenState: MicListenState,
        isSpeaking: Boolean,
        aiState: AiStreamUiState,
        dagNodes: List<DagTaskNode>,
        engineeringBusy: Boolean,
        pendingApprovalsCount: Int,
        hasVoiceError: Boolean
    ): Pair<OrbVisualState, Float> {
        val activeDag = dagNodes.filter {
            it.status.equals("RUNNING", ignoreCase = true) ||
                it.status.equals("QUEUED", ignoreCase = true)
        }
        val completedDag = dagNodes.count { it.status.equals("COMPLETED", ignoreCase = true) }
        val failedDag = dagNodes.any { it.status.equals("FAILED", ignoreCase = true) }
        val awaitingApprovalDag = dagNodes.any { it.status.equals("AWAITING_APPROVAL", ignoreCase = true) }

        val progress = when {
            dagNodes.isNotEmpty() -> (completedDag.toFloat() / dagNodes.size.toFloat()).coerceIn(0.05f, 1f)
            aiState is AiStreamUiState.Loading -> 0.35f
            aiState is AiStreamUiState.Streaming -> 0.72f
            engineeringBusy -> 0.55f
            else -> 0f
        }

        val state = when {
            aiState is AiStreamUiState.Error || hasVoiceError || failedDag -> OrbVisualState.ERROR
            pendingApprovalsCount > 0 || awaitingApprovalDag -> OrbVisualState.CONFIRMATION_REQUIRED
            listenState == MicListenState.LISTENING || listenState == MicListenState.STARTING -> OrbVisualState.LISTENING
            isSpeaking -> OrbVisualState.SPEAKING
            activeDag.size >= 2 -> OrbVisualState.MULTI_TASKING
            activeDag.size == 1 || engineeringBusy -> OrbVisualState.WORKING
            aiState is AiStreamUiState.Loading || aiState is AiStreamUiState.Streaming -> OrbVisualState.THINKING
            else -> OrbVisualState.IDLE
        }
        return state to progress
    }
}

/**
 * Process-scoped real-time event bus bridging SvMainViewModel and Android WindowManager Overlay Service.
 */
object SvLiveStateBus {
    private val _snapshot = MutableStateFlow(LiveFloatingSnapshot())
    val snapshot: StateFlow<LiveFloatingSnapshot> = _snapshot.asStateFlow()

    @Volatile
    var onSendPrompt: ((String) -> Unit)? = null

    @Volatile
    var onToggleVoice: (() -> Unit)? = null

    @Volatile
    var onOpenPalette: (() -> Unit)? = null

    fun publish(snapshot: LiveFloatingSnapshot) {
        _snapshot.value = snapshot
    }

    fun setServiceRunning(running: Boolean) {
        _snapshot.value = _snapshot.value.copy(serviceRunning = running)
    }
}
