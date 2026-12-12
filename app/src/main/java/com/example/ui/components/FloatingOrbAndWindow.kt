package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.adaptive.DagTaskNode
import com.example.data.local.ChatMessageEntity
import com.example.data.local.EnterpriseApprovalEntity
import com.example.data.local.EnterpriseTaskEntity
import com.example.data.local.SvPreferences
import com.example.system.PendingPrivilegedOperation
import com.example.ui.AiStreamUiState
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
import kotlin.math.roundToInt

/**
 * Draggable Floating AI Orb with tap (Floating Window), double-tap (Full-Screen Companion),
 * long-press Quick Actions menu, adjustable size, opacity, and 8-state particle glow.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatingAiOrbBubble(
    maxWidthDp: Dp,
    maxHeightDp: Dp,
    preferences: SvPreferences,
    orbState: OrbVisualState,
    progressPct: Float,
    micAmplitude: Float,
    runningAgentsCount: Int,
    pendingApprovalsCount: Int,
    isWindowMinimized: Boolean,
    onTapOrb: () -> Unit,
    onDoubleTapOrb: () -> Unit,
    onStartVoice: () -> Unit,
    onOpenPalette: () -> Unit,
    onOpenMiniWindow: (MiniWindowKind) -> Unit,
    onCycleOrbSize: () -> Unit,
    onCycleOpacity: () -> Unit,
    onToggleReducedMotion: () -> Unit,
    onHideOrb: () -> Unit,
    onLaunchSystemBubble: () -> Unit
) {
    val pal = LocalSvPalette.current
    val density = LocalDensity.current
    val orbDp = preferences.floatingOrbSizeDp.dp
    val maxWidthPx = with(density) { (maxWidthDp - orbDp - 12.dp).coerceAtLeast(24.dp).toPx() }
    val maxHeightPx = with(density) { (maxHeightDp - orbDp - 72.dp).coerceAtLeast(24.dp).toPx() }

    var offsetX by remember(maxWidthPx) { mutableFloatStateOf(maxWidthPx - 8f) }
    var offsetY by remember(maxHeightPx) { mutableFloatStateOf((maxHeightPx * 0.62f).coerceAtLeast(16f)) }
    var showQuickMenu by remember { mutableStateOf(false) }

    val badgeColor = when {
        orbState == OrbVisualState.ERROR -> pal.red
        pendingApprovalsCount > 0 -> SvWarning
        runningAgentsCount > 0 -> pal.green
        else -> pal.pri
    }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    offsetX.coerceIn(8f, maxWidthPx).roundToInt(),
                    offsetY.coerceIn(16f, maxHeightPx).roundToInt()
                )
            }
            .pointerInput(maxWidthPx, maxHeightPx) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX = (offsetX + dragAmount.x).coerceIn(8f, maxWidthPx)
                    offsetY = (offsetY + dragAmount.y).coerceIn(16f, maxHeightPx)
                }
            }
    ) {
        Box(
            modifier = Modifier
                .size(orbDp)
                .alpha(preferences.floatingOrbOpacity)
                .shadow(elevation = 10.dp, shape = CircleShape, ambientColor = pal.pri, spotColor = pal.acc)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(pal.panel.copy(alpha = 0.96f), pal.bg.copy(alpha = 0.92f))
                    )
                )
                .border(
                    width = if (isWindowMinimized) 2.dp else 1.4.dp,
                    color = badgeColor.copy(alpha = 0.78f),
                    shape = CircleShape
                )
                .combinedClickable(
                    onClick = onTapOrb,
                    onDoubleClick = onDoubleTapOrb,
                    onLongClick = { showQuickMenu = true }
                )
                .testTag("floating_ai_orb"),
            contentAlignment = Alignment.Center
        ) {
            ParticleAiOrb(
                orbState = orbState,
                size = orbDp - 6.dp,
                micAmplitude = micAmplitude,
                progressPct = progressPct,
                activeAgentsCount = runningAgentsCount,
                opacity = preferences.floatingOrbOpacity,
                reducedMotion = preferences.reducedMotion
            )

            // Subtle state/approval indicator pill
            if (pendingApprovalsCount > 0 || runningAgentsCount > 0 || orbState == OrbVisualState.LISTENING) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                        .border(1.dp, pal.bg, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    val badgeTxt = when {
                        pendingApprovalsCount > 0 -> pendingApprovalsCount.toString()
                        runningAgentsCount > 0 -> runningAgentsCount.toString()
                        else -> "M"
                    }
                    Text(
                        text = badgeTxt,
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 8.sp, fontWeight = FontWeight.Bold),
                        color = pal.bg
                    )
                }
            }
        }

        DropdownMenu(
            expanded = showQuickMenu,
            onDismissRequest = { showQuickMenu = false }
        ) {
            DropdownMenuItem(
                text = { Text("Start Voice Assistant") },
                onClick = {
                    showQuickMenu = false
                    onStartVoice()
                }
            )
            DropdownMenuItem(
                text = { Text("Full-Screen Companion") },
                onClick = {
                    showQuickMenu = false
                    onDoubleTapOrb()
                }
            )
            DropdownMenuItem(
                text = { Text("Quick Command Palette (Ctrl+K)") },
                onClick = {
                    showQuickMenu = false
                    onOpenPalette()
                }
            )
            DropdownMenuItem(
                text = { Text("Open Agent Monitor Window") },
                onClick = {
                    showQuickMenu = false
                    onOpenMiniWindow(MiniWindowKind.AGENT_MONITOR)
                }
            )
            DropdownMenuItem(
                text = { Text("Open Approval Center") },
                onClick = {
                    showQuickMenu = false
                    onOpenMiniWindow(MiniWindowKind.APPROVAL_CENTER)
                }
            )
            DropdownMenuItem(
                text = { Text("Android System Bubble Overlay") },
                onClick = {
                    showQuickMenu = false
                    onLaunchSystemBubble()
                }
            )
            DropdownMenuItem(
                text = { Text("Cycle Orb Size (${preferences.floatingOrbSizeDp}dp)") },
                onClick = {
                    showQuickMenu = false
                    onCycleOrbSize()
                }
            )
            DropdownMenuItem(
                text = { Text("Cycle Transparency (${(preferences.floatingOrbOpacity * 100).roundToInt()}%)") },
                onClick = {
                    showQuickMenu = false
                    onCycleOpacity()
                }
            )
            DropdownMenuItem(
                text = { Text(if (preferences.reducedMotion) "Motion: Reduced (On)" else "Motion: Standard") },
                onClick = {
                    showQuickMenu = false
                    onToggleReducedMotion()
                }
            )
            DropdownMenuItem(
                text = { Text("Hide Orb") },
                onClick = {
                    showQuickMenu = false
                    onHideOrb()
                }
            )
        }
    }
}

/**
 * Draggable, Resizable Floating Assistant Window triggered by clicking the AI Orb.
 * Integrates orb telemetry, voice/text controls, live multi-agent execution, approvals, and mini-window launchers.
 */
@Composable
fun FloatingAssistantWindow(
    visible: Boolean,
    maxWidthDp: Dp,
    maxHeightDp: Dp,
    preferences: SvPreferences,
    orbState: OrbVisualState,
    progressPct: Float,
    voiceState: JarvisVoiceState,
    aiState: AiStreamUiState,
    companionState: CompanionUiState,
    engState: EngineeringStudioState,
    messages: List<ChatMessageEntity>,
    tasks: List<EnterpriseTaskEntity>,
    approvals: List<EnterpriseApprovalEntity>,
    pendingPrivilegedOp: PendingPrivilegedOperation?,
    onSendCommand: (String) -> Unit,
    onStartVoice: () -> Unit,
    onInterrupt: () -> Unit,
    onMinimize: () -> Unit,
    onClose: () -> Unit,
    onEnterCompanion: () -> Unit,
    onOpenPalette: () -> Unit,
    onOpenMiniWindow: (MiniWindowKind) -> Unit,
    onDecideApproval: (EnterpriseApprovalEntity, String) -> Unit,
    onApprovePrivilegedOp: () -> Unit,
    onDenyPrivilegedOp: () -> Unit
) {
    val pal = LocalSvPalette.current
    val density = LocalDensity.current
    val durationMs = if (preferences.reducedMotion) 60 else 220

    var sizePreset by remember { mutableIntStateOf(0) } // 0=Standard, 1=Expanded
    val defaultWidth = if (sizePreset == 1) (maxWidthDp - 24.dp).coerceAtMost(460.dp) else (maxWidthDp - 28.dp).coerceIn(280.dp, 356.dp)
    val defaultHeight = if (sizePreset == 1) (maxHeightDp - 96.dp).coerceAtMost(560.dp) else (maxHeightDp - 120.dp).coerceIn(320.dp, 430.dp)

    var widthDp by remember(sizePreset, maxWidthDp) { mutableFloatStateOf(defaultWidth.value) }
    var heightDp by remember(sizePreset, maxHeightDp) { mutableFloatStateOf(defaultHeight.value) }
    var offsetX by remember(maxWidthDp) { mutableFloatStateOf(14f) }
    var offsetY by remember(maxHeightDp) { mutableFloatStateOf(52f) }
    var commandInput by remember { mutableStateOf("") }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(durationMs)) + scaleIn(tween(durationMs), initialScale = 0.92f),
        exit = fadeOut(tween(durationMs)) + scaleOut(tween(durationMs), targetScale = 0.92f)
    ) {
        val maxXPx = with(density) { (maxWidthDp - widthDp.dp - 8.dp).coerceAtLeast(16.dp).toPx() }
        val maxYPx = with(density) { (maxHeightDp - heightDp.dp - 24.dp).coerceAtLeast(24.dp).toPx() }

        Surface(
            modifier = Modifier
                .offset {
                    IntOffset(
                        offsetX.coerceIn(8f, maxXPx).roundToInt(),
                        offsetY.coerceIn(16f, maxYPx).roundToInt()
                    )
                }
                .size(widthDp.dp, heightDp.dp)
                .alpha(preferences.floatingOrbOpacity.coerceAtLeast(0.86f))
                .shadow(14.dp, RoundedCornerShape(16.dp))
                .testTag("floating_assistant_window"),
            shape = RoundedCornerShape(16.dp),
            color = pal.panel.copy(alpha = 0.96f),
            border = androidx.compose.foundation.BorderStroke(1.2.dp, pal.pri.copy(alpha = 0.55f))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Draggable Header Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(pal.panel2)
                            .border(1.dp, pal.border, RoundedCornerShape(10.dp))
                            .pointerInput(maxXPx, maxYPx) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    offsetX = (offsetX + dragAmount.x).coerceIn(8f, maxXPx)
                                    offsetY = (offsetY + dragAmount.y).coerceIn(16f, maxYPx)
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ParticleAiOrb(
                            orbState = orbState,
                            size = 34.dp,
                            micAmplitude = voiceState.micRmsNormalized,
                            progressPct = progressPct,
                            activeAgentsCount = companionState.activeAgents.size,
                            reducedMotion = preferences.reducedMotion
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preferences.assistantName.uppercase(),
                                style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.2.sp),
                                color = pal.white,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${orbState.label} · ${companionState.activeMode.label} · ${companionState.blendedPersonalities.firstOrNull()?.label ?: "Balanced"}",
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                                color = pal.pri,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { sizePreset = if (sizePreset == 0) 1 else 0 },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Default.OpenInFull, contentDescription = "Toggle floating window size", tint = pal.pri, modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = onEnterCompanion,
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("floating_window_fullscreen_button")
                        ) {
                            Icon(Icons.Default.Fullscreen, contentDescription = "Full-Screen Companion", tint = pal.acc2, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = onMinimize,
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("floating_window_minimize_button")
                        ) {
                            Icon(Icons.Default.Minimize, contentDescription = "Minimize floating window", tint = pal.textMed, modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("floating_window_close_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close floating window", tint = pal.red, modifier = Modifier.size(16.dp))
                        }
                    }

                    // Quick Action Buttons Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FloatingChipButton(
                            label = "PALETTE",
                            icon = Icons.Default.Bolt,
                            accent = pal.pri,
                            onClick = onOpenPalette
                        )
                        FloatingChipButton(
                            label = "AGENTS",
                            icon = Icons.Default.Apps,
                            accent = pal.green,
                            onClick = { onOpenMiniWindow(MiniWindowKind.AGENT_MONITOR) }
                        )
                        FloatingChipButton(
                            label = "TASKS",
                            icon = Icons.Default.DragHandle,
                            accent = pal.acc,
                            onClick = { onOpenMiniWindow(MiniWindowKind.TASK_MANAGER) }
                        )
                        FloatingChipButton(
                            label = "APPROVALS",
                            icon = Icons.Default.Check,
                            accent = SvWarning,
                            onClick = { onOpenMiniWindow(MiniWindowKind.APPROVAL_CENTER) }
                        )
                        FloatingChipButton(
                            label = "SYSTEM",
                            icon = Icons.Default.Apps,
                            accent = pal.acc2,
                            onClick = { onOpenMiniWindow(MiniWindowKind.SYSTEM_MONITOR) }
                        )
                    }

                    // Inline Approval Banner if pending
                    val pendingEntApprovals = approvals.filter { it.decision == "pending" }
                    if (pendingPrivilegedOp != null || pendingEntApprovals.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(SvWarning.copy(alpha = 0.12f))
                                .border(1.dp, SvWarning.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "APPROVAL REQUIRED",
                                style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp),
                                color = SvWarning
                            )
                            pendingPrivilegedOp?.let { op ->
                                Text(op.title, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.white, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SmallActionPill("APPROVE", pal.green, onApprovePrivilegedOp)
                                    SmallActionPill("DENY", pal.red, onDenyPrivilegedOp)
                                }
                            }
                            pendingEntApprovals.firstOrNull()?.let { app ->
                                Text(app.subject, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.white, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SmallActionPill("APPROVE", pal.green) { onDecideApproval(app, "approved") }
                                    SmallActionPill("REJECT", pal.red) { onDecideApproval(app, "rejected") }
                                }
                            }
                        }
                    }

                    // Live Multi-Agent Task Feed + Conversation Preview
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(pal.bg.copy(alpha = 0.72f))
                            .border(1.dp, pal.border.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val realDag = companionState.dagNodes
                        if (realDag.isNotEmpty()) {
                            item {
                                Text(
                                    text = "LIVE AGENT EXECUTION (${realDag.size})",
                                    style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 9.sp, letterSpacing = 1.sp),
                                    color = pal.pri
                                )
                            }
                            items(realDag, key = { it.id }) { node ->
                                LiveAgentNodeRow(node = node)
                            }
                        } else if (engState.activeContract != null) {
                            item {
                                val contract = engState.activeContract
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(pal.panel2)
                                        .padding(7.dp)
                                ) {
                                    Text(
                                        text = "${contract.leadAgent.title} · ${contract.projectName}",
                                        style = TextStyle(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                        color = pal.green
                                    )
                                    Text(
                                        text = contract.routingSummary,
                                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                                        color = pal.textMed,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else if (tasks.isNotEmpty()) {
                            item {
                                Text(
                                    text = "ACTIVE TASKS (${tasks.count { it.state != "done" }})",
                                    style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 9.sp, letterSpacing = 1.sp),
                                    color = pal.pri
                                )
                            }
                            items(tasks.take(3), key = { "ft_${it.id}" }) { t ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(pal.panel2)
                                        .padding(6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = t.title,
                                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                                        color = pal.white,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = t.state.uppercase(),
                                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                        color = if (t.state == "done") pal.green else pal.pri
                                    )
                                }
                            }
                        }

                        item {
                            Text(
                                text = "CONVERSATION STREAM",
                                style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 9.sp, letterSpacing = 1.sp),
                                color = pal.textDim
                            )
                        }

                        if (aiState is AiStreamUiState.Streaming) {
                            item {
                                Text(
                                    text = "${preferences.assistantName}: ${aiState.text}",
                                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                                    color = pal.pri
                                )
                            }
                        } else if (aiState is AiStreamUiState.Error) {
                            item {
                                Text(
                                    text = "ERR: ${aiState.message}",
                                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                                    color = pal.red
                                )
                            }
                        }

                        items(messages.takeLast(6), key = { "fm_${it.id}" }) { msg ->
                            val isUser = msg.role == "user"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isUser) pal.pri.copy(alpha = 0.12f) else pal.panel2)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = "${if (isUser) "YOU" else preferences.assistantName.uppercase()}: ${msg.content}",
                                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                                    color = if (isUser) pal.white else pal.text,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Voice + Text Input Bar
                    val isMicActive = voiceState.listenState == MicListenState.LISTENING ||
                        voiceState.listenState == MicListenState.STARTING
                    val isBusy = aiState is AiStreamUiState.Loading || aiState is AiStreamUiState.Streaming
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = onStartVoice,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isMicActive) pal.green.copy(alpha = 0.22f) else pal.panel2)
                                .border(1.dp, if (isMicActive) pal.green else pal.border, RoundedCornerShape(8.dp))
                                .testTag("floating_window_voice_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Voice Command",
                                tint = if (isMicActive) pal.green else pal.pri,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        OutlinedTextField(
                            value = commandInput,
                            onValueChange = { commandInput = it },
                            placeholder = { Text("Speak or type directive...", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (commandInput.isNotBlank()) {
                                        onSendCommand(commandInput)
                                        commandInput = ""
                                    }
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("floating_window_input")
                        )

                        if (isBusy) {
                            IconButton(
                                onClick = onInterrupt,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(pal.red.copy(alpha = 0.18f))
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = "Stop", tint = pal.red, modifier = Modifier.size(18.dp))
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    if (commandInput.isNotBlank()) {
                                        onSendCommand(commandInput)
                                        commandInput = ""
                                    }
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(pal.pri.copy(alpha = 0.20f))
                                    .testTag("floating_window_send_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Directive", tint = pal.pri, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Bottom-Right Corner Drag-to-Resize Handle
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(22.dp)
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val dxDp = with(density) { dragAmount.x.toDp().value }
                                val dyDp = with(density) { dragAmount.y.toDp().value }
                                widthDp = (widthDp + dxDp).coerceIn(260f, (maxWidthDp.value - 16f).coerceAtLeast(280f))
                                heightDp = (heightDp + dyDp).coerceIn(260f, (maxHeightDp.value - 40f).coerceAtLeast(300f))
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(pal.pri.copy(alpha = 0.65f))
                    )
                }
            }
        }
    }
}

@Composable
fun LiveAgentNodeRow(node: DagTaskNode) {
    val pal = LocalSvPalette.current
    val statusUpper = node.status.uppercase()
    val statusColor = when (statusUpper) {
        "COMPLETED" -> pal.green
        "RUNNING" -> pal.pri
        "WAITING_APPROVAL" -> SvWarning
        "FAILED", "CANCELLED" -> pal.red
        else -> pal.textDim
    }
    val progressFrac = when (statusUpper) {
        "COMPLETED" -> 1.0f
        "RUNNING" -> 0.58f
        "WAITING_APPROVAL" -> 0.80f
        "PAUSED" -> 0.35f
        else -> 0.12f
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(pal.panel2)
            .border(1.dp, statusColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .padding(7.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${node.agent.title} — ${node.title}",
                style = TextStyle(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = pal.white,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "$statusUpper · ${(progressFrac * 100).roundToInt()}%",
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = statusColor
            )
        }
        LinearProgressIndicator(
            progress = { progressFrac },
            color = statusColor,
            trackColor = pal.border,
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
        )
        val op = node.summaryOutput.ifBlank { "${node.agent.domain} · ${node.targetFileOrLockKey ?: "Stage ${node.parallelGroup}"}" }
        if (op.isNotBlank()) {
            Text(
                text = "Op: $op",
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                color = pal.textMed,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (node.dependsOnIds.isNotEmpty() || node.requiresApproval) {
            Text(
                text = buildString {
                    if (node.dependsOnIds.isNotEmpty()) append("Deps: ${node.dependsOnIds.joinToString(",")}  ")
                    if (node.requiresApproval) append("Approval Gate Required")
                }.trim(),
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 8.sp),
                color = if (node.requiresApproval) SvWarning else pal.textDim
            )
        }
    }
}

@Composable
private fun FloatingChipButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    val pal = LocalSvPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(12.dp))
        Text(
            text = label,
            style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp),
            color = pal.white
        )
    }
}

@Composable
private fun SmallActionPill(label: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(color.copy(alpha = 0.18f))
            .border(1.dp, color, RoundedCornerShape(5.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp),
            color = color
        )
    }
}
