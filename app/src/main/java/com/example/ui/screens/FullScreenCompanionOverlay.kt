package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ChatMessageEntity
import com.example.data.local.EnterpriseTaskEntity
import com.example.data.local.ProjectContextEntity
import com.example.data.local.SvPreferences
import com.example.ui.AiStreamUiState
import com.example.ui.CompanionDisplayMode
import com.example.ui.OrbVisualState
import com.example.ui.components.HoloAvatarFace
import com.example.ui.components.LiveAgentNodeRow
import com.example.ui.components.ParticleAiOrb
import com.example.ui.components.ReactorMode
import com.example.ui.components.VoiceWaveformVisualizer
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalSvPalette
import com.example.ui.theme.MonoFontFamily
import com.example.voice.JarvisVoiceState
import com.example.voice.MicListenState

/**
 * Immersive Full-Screen Companion Mode supporting Orb-only, Avatar, Chat, and Workspace modes,
 * live waveform, multi-agent DAG telemetry, quick project switching, and voice/text controls.
 */
@Composable
fun FullScreenCompanionOverlay(
    preferences: SvPreferences,
    displayMode: CompanionDisplayMode,
    orbState: OrbVisualState,
    progressPct: Float,
    voiceState: JarvisVoiceState,
    aiState: AiStreamUiState,
    muted: Boolean,
    companionState: CompanionUiState,
    messages: List<ChatMessageEntity>,
    tasks: List<EnterpriseTaskEntity>,
    projectContexts: List<ProjectContextEntity>,
    onChangeDisplayMode: (CompanionDisplayMode) -> Unit,
    onSendCommand: (String) -> Unit,
    onStartVoice: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleContinuousVoice: () -> Unit,
    onInterrupt: () -> Unit,
    onSelectProjectContext: (String) -> Unit,
    onOpenPalette: () -> Unit,
    onExit: () -> Unit
) {
    val pal = LocalSvPalette.current
    var draftInput by remember { mutableStateOf("") }

    BackHandler { onExit() }

    val isMicActive = voiceState.listenState == MicListenState.LISTENING ||
        voiceState.listenState == MicListenState.STARTING
    val isBusy = aiState is AiStreamUiState.Loading || aiState is AiStreamUiState.Streaming

    val reactorMode = when {
        isMicActive -> ReactorMode.LISTENING
        voiceState.isSpeaking || aiState is AiStreamUiState.Streaming -> ReactorMode.STREAMING
        aiState is AiStreamUiState.Loading -> ReactorMode.THINKING
        else -> ReactorMode.IDLE
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("fullscreen_companion_overlay"),
        color = pal.bg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            pal.bg,
                            pal.priGhost.copy(alpha = 0.42f),
                            pal.bg
                        )
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Bar: Status + 4 Mode Switchers + Exit
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${preferences.assistantName.uppercase()} COMPANION",
                        style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, letterSpacing = 1.8.sp),
                        color = pal.white,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${orbState.label} · ${companionState.activeMode.label} · ${companionState.activeProjectContext}",
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                        color = pal.pri,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onOpenPalette, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Bolt, contentDescription = "Command Palette", tint = pal.pri)
                }
                IconButton(
                    onClick = onExit,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("companion_exit_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Exit Full-Screen Companion", tint = pal.white)
                }
            }

            // 4 Companion Display Mode Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompanionDisplayMode.entries.forEach { mode ->
                    val selected = displayMode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) pal.pri.copy(alpha = 0.20f) else pal.panel)
                            .border(1.dp, if (selected) pal.pri else pal.border, RoundedCornerShape(8.dp))
                            .clickable { onChangeDisplayMode(mode) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("companion_mode_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = mode.label.uppercase(),
                            style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 1.sp),
                            color = if (selected) pal.pri else pal.textMed
                        )
                    }
                }
            }

            // Main Stage Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (displayMode) {
                    CompanionDisplayMode.ORB_ONLY -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            ParticleAiOrb(
                                orbState = orbState,
                                size = 216.dp,
                                micAmplitude = voiceState.micRmsNormalized,
                                progressPct = progressPct,
                                activeAgentsCount = companionState.activeAgents.size,
                                opacity = preferences.floatingOrbOpacity,
                                reducedMotion = preferences.reducedMotion
                            )
                            Spacer(Modifier.height(18.dp))
                            VoiceWaveformVisualizer(
                                assistantName = preferences.assistantName,
                                mode = reactorMode,
                                muted = muted,
                                micAmplitude = voiceState.micRmsNormalized,
                                partialTranscript = voiceState.partialTranscript,
                                continuousVoice = preferences.continuousVoiceMode,
                                modifier = Modifier.fillMaxWidth(0.92f)
                            )
                            Spacer(Modifier.height(10.dp))
                            val latestModelReply = messages.lastOrNull { it.role == "model" }?.content
                            if (!latestModelReply.isNullOrBlank()) {
                                Text(
                                    text = latestModelReply,
                                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp),
                                    color = pal.text,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .fillMaxWidth(0.92f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(pal.panel.copy(alpha = 0.72f))
                                        .border(1.dp, pal.border, RoundedCornerShape(10.dp))
                                        .padding(10.dp)
                                )
                            }
                        }
                    }

                    CompanionDisplayMode.AVATAR -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                ParticleAiOrb(
                                    orbState = orbState,
                                    size = 224.dp,
                                    micAmplitude = voiceState.micRmsNormalized,
                                    progressPct = progressPct,
                                    opacity = 0.45f,
                                    reducedMotion = preferences.reducedMotion
                                )
                                HoloAvatarFace(
                                    mode = reactorMode,
                                    muted = muted,
                                    size = 166.dp
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "PERSONA // ${companionState.blendedPersonalities.joinToString(" + ") { it.label }.uppercase()}",
                                style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 11.sp, letterSpacing = 1.4.sp),
                                color = pal.acc2
                            )
                            Spacer(Modifier.height(8.dp))
                            VoiceWaveformVisualizer(
                                assistantName = preferences.assistantName,
                                mode = reactorMode,
                                muted = muted,
                                micAmplitude = voiceState.micRmsNormalized,
                                partialTranscript = voiceState.partialTranscript,
                                continuousVoice = preferences.continuousVoiceMode,
                                modifier = Modifier.fillMaxWidth(0.92f)
                            )
                        }
                    }

                    CompanionDisplayMode.CHAT -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VoiceWaveformVisualizer(
                                assistantName = preferences.assistantName,
                                mode = reactorMode,
                                muted = muted,
                                micAmplitude = voiceState.micRmsNormalized,
                                partialTranscript = voiceState.partialTranscript,
                                compact = false,
                                continuousVoice = preferences.continuousVoiceMode
                            )
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(pal.panel.copy(alpha = 0.78f))
                                    .border(1.dp, pal.border, RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(messages.takeLast(20), key = { "cc_${it.id}" }) { msg ->
                                    val isUser = msg.role == "user"
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isUser) pal.pri.copy(alpha = 0.14f) else pal.panel2)
                                            .padding(8.dp)
                                    ) {
                                        Text(
                                            text = if (isUser) "YOU" else preferences.assistantName.uppercase(),
                                            style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp),
                                            color = if (isUser) pal.pri else pal.green
                                        )
                                        Text(
                                            text = msg.content,
                                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp),
                                            color = pal.white
                                        )
                                    }
                                }
                            }
                        }
                    }

                    CompanionDisplayMode.WORKSPACE -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(pal.panel)
                                        .border(1.dp, pal.border, RoundedCornerShape(12.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ParticleAiOrb(
                                        orbState = orbState,
                                        size = 76.dp,
                                        micAmplitude = voiceState.micRmsNormalized,
                                        progressPct = progressPct,
                                        activeAgentsCount = companionState.activeAgents.size,
                                        reducedMotion = preferences.reducedMotion
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "ACTIVE AGENTS (${companionState.activeAgents.size})",
                                            style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                            color = pal.pri
                                        )
                                        Text(
                                            text = companionState.activeAgents.joinToString(", ") { it.title },
                                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                                            color = pal.white,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = companionState.lastRoutingRationale,
                                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                                            color = pal.textDim,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }

                            item {
                                Text(
                                    text = "PROJECTS QUICK ACCESS",
                                    style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 10.sp, letterSpacing = 1.sp),
                                    color = pal.pri
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    projectContexts.forEach { proj ->
                                        val active = proj.projectName == companionState.activeProjectContext
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (active) pal.pri.copy(alpha = 0.2f) else pal.panel)
                                                .border(1.dp, if (active) pal.pri else pal.border, RoundedCornerShape(8.dp))
                                                .clickable { onSelectProjectContext(proj.projectName) }
                                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = proj.projectName,
                                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                                                color = if (active) pal.pri else pal.white
                                            )
                                        }
                                    }
                                }
                            }

                            if (companionState.dagNodes.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "LIVE EXECUTION PIPELINE",
                                        style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 10.sp, letterSpacing = 1.sp),
                                        color = pal.green
                                    )
                                }
                                items(companionState.dagNodes, key = { "cw_${it.id}" }) { node ->
                                    LiveAgentNodeRow(node = node)
                                }
                            }

                            if (tasks.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "ACTIVE TASKS (${tasks.count { it.state != "done" }})",
                                        style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 10.sp, letterSpacing = 1.sp),
                                        color = pal.acc2
                                    )
                                }
                                items(tasks.take(5), key = { "ct_${it.id}" }) { task ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(pal.panel)
                                            .padding(8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(task.title, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.white, modifier = Modifier.weight(1f))
                                        Text(task.state.uppercase(), style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold), color = pal.pri)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Companion Voice & Command Dock
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onStartVoice,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isMicActive) pal.green else pal.pri.copy(alpha = 0.22f))
                        .border(1.dp, if (isMicActive) pal.green else pal.pri, CircleShape)
                        .testTag("companion_mic_button")
                ) {
                    Icon(
                        imageVector = if (muted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "Start Voice",
                        tint = if (isMicActive) pal.bg else pal.pri
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (preferences.continuousVoiceMode) pal.green.copy(alpha = 0.16f) else pal.panel)
                        .border(1.dp, if (preferences.continuousVoiceMode) pal.green else pal.border, RoundedCornerShape(8.dp))
                        .clickable { onToggleContinuousVoice() }
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = if (preferences.continuousVoiceMode) "AUTO ON" else "AUTO",
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = if (preferences.continuousVoiceMode) pal.green else pal.textDim
                    )
                }

                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(pal.panel)
                        .border(1.dp, pal.border, RoundedCornerShape(8.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.MicOff,
                        contentDescription = "Mute",
                        tint = if (muted) pal.red else pal.textMed,
                        modifier = Modifier.size(18.dp)
                    )
                }

                OutlinedTextField(
                    value = draftInput,
                    onValueChange = { draftInput = it },
                    placeholder = { Text("Speak or write to ${preferences.assistantName}...", fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (draftInput.isNotBlank()) {
                                onSendCommand(draftInput)
                                draftInput = ""
                            }
                        }
                    ),
                    modifier = Modifier.weight(1f)
                )

                if (isBusy) {
                    IconButton(onClick = onInterrupt, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Default.Stop, contentDescription = "Stop", tint = pal.red)
                    }
                } else {
                    IconButton(
                        onClick = {
                            if (draftInput.isNotBlank()) {
                                onSendCommand(draftInput)
                                draftInput = ""
                            }
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = pal.pri)
                    }
                }
            }
        }
    }
}
