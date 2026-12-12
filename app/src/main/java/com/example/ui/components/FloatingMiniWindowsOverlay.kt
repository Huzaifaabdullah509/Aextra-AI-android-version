package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.companion.LocalVaultCipher
import com.example.data.local.BackgroundJobEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.CollabNoteEntity
import com.example.data.local.CompanionMemoryEntity
import com.example.data.local.EnterpriseApprovalEntity
import com.example.data.local.EnterpriseTaskEntity
import com.example.data.local.MediaAssetEntity
import com.example.data.local.ProjectContextEntity
import com.example.data.local.SvPreferences
import com.example.domain.DeviceTelemetry
import com.example.system.BridgedNotification
import com.example.system.HardwareResourceProfile
import com.example.system.PendingPrivilegedOperation
import com.example.ui.AiStreamUiState
import com.example.ui.ImageGenUiState
import com.example.ui.MiniWindowInstance
import com.example.ui.MiniWindowKind
import com.example.ui.OrbVisualState
import com.example.ui.screens.CompanionUiState
import com.example.ui.screens.EngineeringStudioState
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalSvPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SvWarning
import com.example.voice.JarvisVoiceState
import com.example.voice.MicListenState
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Multi-window layer rendering up to all 10 movable, resizable, minimizable, maximizable
 * floating mini-panels simultaneously, wired to live SV AI / Aextra AI backend streams.
 */
@Composable
fun FloatingMiniWindowsLayer(
    windows: List<MiniWindowInstance>,
    maxWidthDp: Dp,
    maxHeightDp: Dp,
    preferences: SvPreferences,
    orbState: OrbVisualState,
    progressPct: Float,
    aiState: AiStreamUiState,
    voiceState: JarvisVoiceState,
    muted: Boolean,
    telemetry: DeviceTelemetry,
    hardwareProfile: HardwareResourceProfile?,
    messages: List<ChatMessageEntity>,
    tasks: List<EnterpriseTaskEntity>,
    backgroundJobs: List<BackgroundJobEntity>,
    approvals: List<EnterpriseApprovalEntity>,
    pendingPrivilegedOp: PendingPrivilegedOperation?,
    companionState: CompanionUiState,
    engState: EngineeringStudioState,
    notifications: List<BridgedNotification>,
    collabNote: CollabNoteEntity?,
    companionMemory: List<CompanionMemoryEntity>,
    imageGenState: ImageGenUiState,
    mediaAssets: List<MediaAssetEntity>,
    projectContexts: List<ProjectContextEntity>,
    onBringToFront: (MiniWindowKind) -> Unit,
    onMoveWindow: (MiniWindowKind, Float, Float) -> Unit,
    onResizeWindow: (MiniWindowKind, Float, Float) -> Unit,
    onToggleMinimize: (MiniWindowKind) -> Unit,
    onToggleMaximize: (MiniWindowKind) -> Unit,
    onCloseWindow: (MiniWindowKind) -> Unit,
    onSendCommand: (String) -> Unit,
    onStartVoice: () -> Unit,
    onToggleMute: () -> Unit,
    onAdvanceTask: (EnterpriseTaskEntity) -> Unit,
    onDecideApproval: (EnterpriseApprovalEntity, String) -> Unit,
    onApprovePrivilegedOp: () -> Unit,
    onDenyPrivilegedOp: () -> Unit,
    onSaveQuickNote: (String) -> Unit,
    onSelectProjectContext: (String) -> Unit
) {
    if (windows.isEmpty()) return
    val sorted = remember(windows) { windows.sortedBy { it.zOrder } }

    Box(modifier = Modifier.fillMaxSize()) {
        sorted.forEach { win ->
            FloatingMiniWindowFrame(
                window = win,
                maxWidthDp = maxWidthDp,
                maxHeightDp = maxHeightDp,
                preferences = preferences,
                orbState = orbState,
                progressPct = progressPct,
                aiState = aiState,
                voiceState = voiceState,
                muted = muted,
                telemetry = telemetry,
                hardwareProfile = hardwareProfile,
                messages = messages,
                tasks = tasks,
                backgroundJobs = backgroundJobs,
                approvals = approvals,
                pendingPrivilegedOp = pendingPrivilegedOp,
                companionState = companionState,
                engState = engState,
                notifications = notifications,
                collabNote = collabNote,
                companionMemory = companionMemory,
                imageGenState = imageGenState,
                mediaAssets = mediaAssets,
                projectContexts = projectContexts,
                onBringToFront = { onBringToFront(win.kind) },
                onMove = { dx, dy -> onMoveWindow(win.kind, dx, dy) },
                onResize = { dw, dh -> onResizeWindow(win.kind, dw, dh) },
                onToggleMinimize = { onToggleMinimize(win.kind) },
                onToggleMaximize = { onToggleMaximize(win.kind) },
                onClose = { onCloseWindow(win.kind) },
                onSendCommand = onSendCommand,
                onStartVoice = onStartVoice,
                onToggleMute = onToggleMute,
                onAdvanceTask = onAdvanceTask,
                onDecideApproval = onDecideApproval,
                onApprovePrivilegedOp = onApprovePrivilegedOp,
                onDenyPrivilegedOp = onDenyPrivilegedOp,
                onSaveQuickNote = onSaveQuickNote,
                onSelectProjectContext = onSelectProjectContext
            )
        }
    }
}

@Composable
private fun FloatingMiniWindowFrame(
    window: MiniWindowInstance,
    maxWidthDp: Dp,
    maxHeightDp: Dp,
    preferences: SvPreferences,
    orbState: OrbVisualState,
    progressPct: Float,
    aiState: AiStreamUiState,
    voiceState: JarvisVoiceState,
    muted: Boolean,
    telemetry: DeviceTelemetry,
    hardwareProfile: HardwareResourceProfile?,
    messages: List<ChatMessageEntity>,
    tasks: List<EnterpriseTaskEntity>,
    backgroundJobs: List<BackgroundJobEntity>,
    approvals: List<EnterpriseApprovalEntity>,
    pendingPrivilegedOp: PendingPrivilegedOperation?,
    companionState: CompanionUiState,
    engState: EngineeringStudioState,
    notifications: List<BridgedNotification>,
    collabNote: CollabNoteEntity?,
    companionMemory: List<CompanionMemoryEntity>,
    imageGenState: ImageGenUiState,
    mediaAssets: List<MediaAssetEntity>,
    projectContexts: List<ProjectContextEntity>,
    onBringToFront: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onResize: (Float, Float) -> Unit,
    onToggleMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit,
    onSendCommand: (String) -> Unit,
    onStartVoice: () -> Unit,
    onToggleMute: () -> Unit,
    onAdvanceTask: (EnterpriseTaskEntity) -> Unit,
    onDecideApproval: (EnterpriseApprovalEntity, String) -> Unit,
    onApprovePrivilegedOp: () -> Unit,
    onDenyPrivilegedOp: () -> Unit,
    onSaveQuickNote: (String) -> Unit,
    onSelectProjectContext: (String) -> Unit
) {
    val pal = LocalSvPalette.current
    val density = LocalDensity.current

    val effectiveWidth = when {
        window.isMaximized -> (maxWidthDp - 16.dp).coerceAtLeast(240.dp)
        window.isMinimized -> 220.dp
        else -> window.widthDp.dp.coerceIn(220.dp, (maxWidthDp - 16.dp).coerceAtLeast(220.dp))
    }
    val effectiveHeight = when {
        window.isMinimized -> 44.dp
        window.isMaximized -> (maxHeightDp - 80.dp).coerceAtLeast(260.dp)
        else -> window.heightDp.dp.coerceIn(180.dp, (maxHeightDp - 80.dp).coerceAtLeast(200.dp))
    }

    val maxXPx = with(density) { (maxWidthDp - effectiveWidth - 8.dp).coerceAtLeast(8.dp).toPx() }
    val maxYPx = with(density) { (maxHeightDp - effectiveHeight - 24.dp).coerceAtLeast(16.dp).toPx() }

    val xOffset = if (window.isMaximized) 8 else window.offsetX.coerceIn(8f, maxXPx).roundToInt()
    val yOffset = if (window.isMaximized) 16 else window.offsetY.coerceIn(16f, maxYPx).roundToInt()

    Surface(
        modifier = Modifier
            .offset { IntOffset(xOffset, yOffset) }
            .size(effectiveWidth, effectiveHeight)
            .shadow(12.dp, RoundedCornerShape(12.dp))
            .clickable { onBringToFront() }
            .testTag("mini_window_${window.kind.name.lowercase()}"),
        shape = RoundedCornerShape(12.dp),
        color = pal.panel.copy(alpha = 0.96f),
        border = androidx.compose.foundation.BorderStroke(1.dp, pal.pri.copy(alpha = 0.50f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Window Header (Drag handle + Minimize/Maximize/Close)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .background(pal.panel2)
                        .pointerInput(window.kind, window.isMaximized) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                onBringToFront()
                                if (!window.isMaximized) {
                                    onMove(dragAmount.x, dragAmount.y)
                                }
                            }
                        }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = window.kind.shortTag,
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = pal.pri
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = window.kind.title,
                        style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                        color = pal.white,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onToggleMinimize, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Minimize, contentDescription = "Minimize", tint = pal.textMed, modifier = Modifier.size(15.dp))
                    }
                    IconButton(onClick = onToggleMaximize, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = if (window.isMaximized) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                            contentDescription = "Maximize",
                            tint = pal.pri,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = pal.red, modifier = Modifier.size(15.dp))
                    }
                }

                if (!window.isMinimized) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(8.dp)
                    ) {
                        MiniWindowBody(
                            kind = window.kind,
                            preferences = preferences,
                            orbState = orbState,
                            progressPct = progressPct,
                            aiState = aiState,
                            voiceState = voiceState,
                            muted = muted,
                            telemetry = telemetry,
                            hardwareProfile = hardwareProfile,
                            messages = messages,
                            tasks = tasks,
                            backgroundJobs = backgroundJobs,
                            approvals = approvals,
                            pendingPrivilegedOp = pendingPrivilegedOp,
                            companionState = companionState,
                            engState = engState,
                            notifications = notifications,
                            collabNote = collabNote,
                            companionMemory = companionMemory,
                            imageGenState = imageGenState,
                            mediaAssets = mediaAssets,
                            projectContexts = projectContexts,
                            onSendCommand = onSendCommand,
                            onStartVoice = onStartVoice,
                            onToggleMute = onToggleMute,
                            onAdvanceTask = onAdvanceTask,
                            onDecideApproval = onDecideApproval,
                            onApprovePrivilegedOp = onApprovePrivilegedOp,
                            onDenyPrivilegedOp = onDenyPrivilegedOp,
                            onSaveQuickNote = onSaveQuickNote,
                            onSelectProjectContext = onSelectProjectContext
                        )
                    }
                }
            }

            // Resize Grip (Bottom-Right)
            if (!window.isMinimized && !window.isMaximized) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(20.dp)
                        .pointerInput(window.kind) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val dxDp = with(density) { dragAmount.x.toDp().value }
                                val dyDp = with(density) { dragAmount.y.toDp().value }
                                onResize(dxDp, dyDp)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(pal.pri.copy(alpha = 0.65f))
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniWindowBody(
    kind: MiniWindowKind,
    preferences: SvPreferences,
    orbState: OrbVisualState,
    progressPct: Float,
    aiState: AiStreamUiState,
    voiceState: JarvisVoiceState,
    muted: Boolean,
    telemetry: DeviceTelemetry,
    hardwareProfile: HardwareResourceProfile?,
    messages: List<ChatMessageEntity>,
    tasks: List<EnterpriseTaskEntity>,
    backgroundJobs: List<BackgroundJobEntity>,
    approvals: List<EnterpriseApprovalEntity>,
    pendingPrivilegedOp: PendingPrivilegedOperation?,
    companionState: CompanionUiState,
    engState: EngineeringStudioState,
    notifications: List<BridgedNotification>,
    collabNote: CollabNoteEntity?,
    companionMemory: List<CompanionMemoryEntity>,
    imageGenState: ImageGenUiState,
    mediaAssets: List<MediaAssetEntity>,
    projectContexts: List<ProjectContextEntity>,
    onSendCommand: (String) -> Unit,
    onStartVoice: () -> Unit,
    onToggleMute: () -> Unit,
    onAdvanceTask: (EnterpriseTaskEntity) -> Unit,
    onDecideApproval: (EnterpriseApprovalEntity, String) -> Unit,
    onApprovePrivilegedOp: () -> Unit,
    onDenyPrivilegedOp: () -> Unit,
    onSaveQuickNote: (String) -> Unit,
    onSelectProjectContext: (String) -> Unit
) {
    val pal = LocalSvPalette.current

    when (kind) {
        MiniWindowKind.AI_CHAT -> {
            var chatDraft by remember { mutableStateOf("") }
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (aiState is AiStreamUiState.Streaming) {
                        item {
                            Text(aiState.text, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.pri)
                        }
                    }
                    items(messages.takeLast(8), key = { "mc_${it.id}" }) { m ->
                        Text(
                            text = "${if (m.role == "user") "YOU" else "AI"}: ${m.content}",
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                            color = if (m.role == "user") pal.white else pal.text,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = chatDraft,
                        onValueChange = { chatDraft = it },
                        placeholder = { Text("Ask...", fontSize = 10.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        if (chatDraft.isNotBlank()) {
                            onSendCommand(chatDraft)
                            chatDraft = ""
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = pal.pri)
                    }
                }
            }
        }

        MiniWindowKind.VOICE_ASSISTANT -> {
            val isMic = voiceState.listenState == MicListenState.LISTENING || voiceState.listenState == MicListenState.STARTING
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ParticleAiOrb(
                    orbState = orbState,
                    size = 76.dp,
                    micAmplitude = voiceState.micRmsNormalized,
                    progressPct = progressPct,
                    reducedMotion = preferences.reducedMotion
                )
                VoiceWaveformVisualizer(
                    assistantName = preferences.assistantName,
                    mode = if (isMic) ReactorMode.LISTENING else if (voiceState.isSpeaking) ReactorMode.STREAMING else ReactorMode.IDLE,
                    muted = muted,
                    micAmplitude = voiceState.micRmsNormalized,
                    partialTranscript = voiceState.partialTranscript,
                    compact = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onStartVoice) {
                        Icon(Icons.Default.Mic, contentDescription = "Voice", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isMic) "STOP" else "SPEAK", fontSize = 11.sp)
                    }
                    Button(onClick = onToggleMute) {
                        Text(if (muted) "UNMUTE" else "MUTE", fontSize = 11.sp)
                    }
                }
            }
        }

        MiniWindowKind.TASK_MANAGER -> {
            LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(tasks, key = { "mt_${it.id}" }) { t ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(pal.panel2)
                            .clickable { onAdvanceTask(t) }
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.title, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.white, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Role: ${t.assignedRole} · Tap to advance", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 8.sp), color = pal.textDim)
                        }
                        Text(t.state.uppercase(), style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold), color = pal.pri)
                    }
                }
                items(backgroundJobs.take(5), key = { "mj_${it.id}" }) { job ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(pal.bg)
                            .padding(6.dp)
                    ) {
                        Text("${job.title} (${job.state})", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp), color = pal.green)
                        LinearProgressIndicator(progress = { job.progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(3.dp))
                    }
                }
            }
        }

        MiniWindowKind.AGENT_MONITOR -> {
            LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (companionState.dagNodes.isEmpty()) {
                    item {
                        Text(
                            text = "No active multi-agent DAG running. Issue a multi-step voice/text command to inspect live agent operations.",
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                            color = pal.textMed
                        )
                    }
                } else {
                    items(companionState.dagNodes, key = { "ma_${it.id}" }) { node ->
                        LiveAgentNodeRow(node = node)
                    }
                }
                engState.activeContract?.let { c ->
                    item {
                        Text(
                            text = "Lead Coding Agent: ${c.leadAgent.title} (${c.patchProposals.size} staged patches)",
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                            color = pal.pri
                        )
                    }
                }
            }
        }

        MiniWindowKind.SYSTEM_MONITOR -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HudDataRow("CPU LOAD", String.format(Locale.US, "%.0f%%", telemetry.cpuPct))
                HudDataRow("MEMORY", String.format(Locale.US, "%.0f%%", telemetry.memPct))
                HudDataRow("THERMAL", String.format(Locale.US, "%.1f°C", telemetry.tempC))
                hardwareProfile?.let { hw ->
                    HudDataRow("AVAIL RAM", String.format(Locale.US, "%.1f / %.1f GB", hw.availRamGb, hw.totalRamGb))
                    HudDataRow("BATTERY", "${hw.batteryPct}% ${if (hw.isCharging) "(CHARGING)" else ""}")
                    HudDataRow("QUANT PROFILE", "${hw.recommendedQuant} (${hw.networkKind})")
                }
            }
        }

        MiniWindowKind.NOTIFICATIONS -> {
            LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (notifications.isEmpty()) {
                    item {
                        Text("No bridged notifications yet. Grant Notification Listener access in Ops or watch live task updates.", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.textMed)
                    }
                } else {
                    items(notifications.take(15)) { n ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(pal.panel2)
                                .padding(6.dp)
                        ) {
                            Text("${n.packageName}: ${n.title}", style = TextStyle(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp), color = pal.pri)
                            Text(n.text, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp), color = pal.white, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        MiniWindowKind.QUICK_NOTES -> {
            var noteDraft by remember(collabNote?.content) { mutableStateOf(collabNote?.content ?: "") }
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    label = { Text("Quick Workspace Note", fontSize = 10.sp) },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                Button(onClick = { onSaveQuickNote(noteDraft) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Save, contentDescription = "Save Note", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("SAVE NOTE TO VAULT", fontSize = 11.sp)
                }
                companionMemory.take(2).forEach { mem ->
                    val txt = if (mem.encrypted) LocalVaultCipher.decrypt(mem.content) else mem.content
                    Text("• ${mem.title}: ${txt.take(60)}", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp), color = pal.textDim, maxLines = 1)
                }
            }
        }

        MiniWindowKind.MEDIA_PREVIEW -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                when (imageGenState) {
                    is ImageGenUiState.Success -> {
                        Image(
                            bitmap = imageGenState.bitmap.asImageBitmap(),
                            contentDescription = imageGenState.promptUsed,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                    else -> {
                        val firstPath = mediaAssets.firstOrNull { it.filePath.isNotBlank() && File(it.filePath).exists() }?.filePath
                        if (firstPath != null) {
                            AsyncImage(
                                model = File(firstPath),
                                contentDescription = "Recent media asset",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(pal.panel2),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Generate an image or capture screen to preview here.", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.textDim)
                            }
                        }
                    }
                }
            }
        }

        MiniWindowKind.PROJECT_BROWSER -> {
            LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(projectContexts, key = { it.projectName }) { proj ->
                    val active = proj.projectName == companionState.activeProjectContext
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) pal.pri.copy(alpha = 0.16f) else pal.panel2)
                            .border(1.dp, if (active) pal.pri else pal.border, RoundedCornerShape(6.dp))
                            .clickable { onSelectProjectContext(proj.projectName) }
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(proj.projectName, style = TextStyle(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp), color = pal.white)
                            Text(proj.lastSummary, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp), color = pal.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (active) {
                            Text("ACTIVE", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 8.sp, fontWeight = FontWeight.Bold), color = pal.green)
                        }
                    }
                }
            }
        }

        MiniWindowKind.APPROVAL_CENTER -> {
            LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                pendingPrivilegedOp?.let { op ->
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(SvWarning.copy(alpha = 0.14f))
                                .border(1.dp, SvWarning, RoundedCornerShape(6.dp))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("PRIVILEGED OPS GATE · L${op.requiredLevel.rank}", style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp), color = SvWarning)
                            Text(op.title, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.white)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onApprovePrivilegedOp) { Text("APPROVE", fontSize = 10.sp) }
                                Button(onClick = onDenyPrivilegedOp) { Text("DENY", fontSize = 10.sp) }
                            }
                        }
                    }
                }
                val pending = approvals.filter { it.decision == "pending" }
                if (pending.isEmpty() && pendingPrivilegedOp == null) {
                    item {
                        Text("All approvals cleared. High-risk operations automatically appear here.", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.green)
                    }
                } else {
                    items(pending, key = { "ap_${it.id}" }) { app ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(pal.panel2)
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(app.subject, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.white)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onDecideApproval(app, "approved") }) { Text("APPROVE", fontSize = 10.sp) }
                                Button(onClick = { onDecideApproval(app, "rejected") }) { Text("REJECT", fontSize = 10.sp) }
                            }
                        }
                    }
                }
            }
        }
    }
}
