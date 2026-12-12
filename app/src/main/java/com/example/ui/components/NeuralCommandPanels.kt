package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AuditLogEntity
import com.example.data.local.SvPreferences
import com.example.ui.AiStreamUiState
import com.example.ui.screens.CompanionUiState
import com.example.ui.screens.EngineeringStudioState
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalSvPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SvWarning
import com.example.voice.JarvisVoiceState
import com.example.voice.MicListenState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class QuickActionCardSpec(
    val tag: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
fun QuickActionCardsStrip(
    isListening: Boolean,
    onVoiceAction: () -> Unit,
    onOpenSqlStudio: () -> Unit,
    onScanWorkspace: () -> Unit,
    onCheckDeviceHealth: () -> Unit,
    onOpenOps: () -> Unit,
    onDailyBriefing: () -> Unit
) {
    val pal = LocalSvPalette.current
    val cards = listOf(
        QuickActionCardSpec(
            tag = "quick_action_voice",
            title = if (isListening) "Listening" else "Voice Link",
            subtitle = "EN / Roman Urdu",
            icon = Icons.Default.Mic,
            accent = if (isListening) pal.green else pal.pri,
            onClick = onVoiceAction
        ),
        QuickActionCardSpec(
            tag = "quick_action_sqlite",
            title = "SQLite Studio",
            subtitle = "Tables & SQL",
            icon = Icons.Default.Storage,
            accent = pal.acc2,
            onClick = onOpenSqlStudio
        ),
        QuickActionCardSpec(
            tag = "quick_action_dev",
            title = "AI Dev Scan",
            subtitle = "Repo & Bugs",
            icon = Icons.Default.Build,
            accent = pal.pri,
            onClick = onScanWorkspace
        ),
        QuickActionCardSpec(
            tag = "quick_action_health",
            title = "Device Health",
            subtitle = "Battery & RAM",
            icon = Icons.Default.Devices,
            accent = pal.green,
            onClick = onCheckDeviceHealth
        ),
        QuickActionCardSpec(
            tag = "quick_action_ops",
            title = "Security Ops",
            subtitle = "Gates & ADB",
            icon = Icons.Default.Security,
            accent = SvWarning,
            onClick = onOpenOps
        ),
        QuickActionCardSpec(
            tag = "quick_action_brief",
            title = "Daily Brief",
            subtitle = "Priorities",
            icon = Icons.Default.AutoAwesome,
            accent = pal.acc2,
            onClick = onDailyBriefing
        )
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("quick_action_cards_strip"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        cards.forEach { card ->
            Column(
                modifier = Modifier
                    .width(114.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(pal.panel)
                    .border(1.dp, card.accent.copy(alpha = 0.42f), RoundedCornerShape(8.dp))
                    .clickable { card.onClick() }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag(card.tag),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(card.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = card.icon,
                            contentDescription = card.title,
                            tint = card.accent,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = card.title.uppercase(),
                        style = TextStyle(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 0.5.sp
                        ),
                        color = pal.white,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = card.subtitle,
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                    color = pal.textDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MultiAgentCompactStrip(
    companionState: CompanionUiState,
    engState: EngineeringStudioState,
    auditLogsCount: Int,
    onOpenSystemsTab: () -> Unit
) {
    val pal = LocalSvPalette.current
    val runningDag = companionState.dagNodes.count { it.status.equals("running", ignoreCase = true) }
    val activeAgentsCount = maxOf(companionState.activeAgents.size, if (engState.isRunning) 1 else 0)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(pal.panel)
            .border(1.dp, pal.pri.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .clickable { onOpenSystemsTab() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("multi_agent_compact_strip"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (runningDag > 0 || engState.isRunning) pal.green else pal.pri)
            )
            Text(
                text = "SWARM: $activeAgentsCount AGENTS · ${if (runningDag > 0) "$runningDag ACTIVE" else "READY"} · $auditLogsCount LOGS",
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Medium),
                color = pal.textMed,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = "MONITOR ›",
            style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp),
            color = pal.pri
        )
    }
}

private data class AgentStatusRow(
    val name: String,
    val detail: String,
    val status: String,
    val accent: Color
)

@Composable
fun MultiAgentStatusPanel(
    preferences: SvPreferences,
    companionState: CompanionUiState,
    engState: EngineeringStudioState,
    voiceState: JarvisVoiceState,
    aiState: AiStreamUiState,
    onOpenCompanion: () -> Unit,
    onOpenStudio: () -> Unit
) {
    val pal = LocalSvPalette.current

    val swarmRows = buildList {
        add(
            AgentStatusRow(
                name = "Chief Orchestrator",
                detail = "${companionState.activeMode.label} · ${companionState.activeProjectContext}",
                status = if (aiState is AiStreamUiState.Streaming || aiState is AiStreamUiState.Loading) "ACTIVE" else "ARMED",
                accent = if (aiState is AiStreamUiState.Streaming || aiState is AiStreamUiState.Loading) pal.green else pal.pri
            )
        )
        add(
            AgentStatusRow(
                name = "Voice & TTS Engine",
                detail = if (voiceState.listenState == MicListenState.LISTENING) "Capturing audio" else voiceState.languageProfile.label,
                status = when {
                    voiceState.listenState == MicListenState.LISTENING -> "LISTENING"
                    voiceState.isSpeaking -> "SPEAKING"
                    preferences.continuousVoiceMode -> "CONTINUOUS"
                    else -> "READY"
                },
                accent = if (voiceState.listenState == MicListenState.LISTENING || voiceState.isSpeaking) pal.green else pal.acc2
            )
        )
        add(
            AgentStatusRow(
                name = "Engineering & SQLite",
                detail = engState.activeContract?.let { "${it.leadAgent.title}: ${it.userDirective}" } ?: "Project: ${engState.activeProject}",
                status = if (engState.isRunning) "RUNNING" else "STANDBY",
                accent = if (engState.isRunning) SvWarning else pal.pri
            )
        )
        add(
            AgentStatusRow(
                name = "Security Gate",
                detail = "Level ${preferences.maxPermissionLevel} · Offline-first=${preferences.offlineOnlyMode}",
                status = "GUARDED",
                accent = pal.green
            )
        )
    }

    HoloPanel(
        title = "MULTI-AGENT SWARM MONITOR",
        code = "${companionState.activeAgents.size.coerceAtLeast(4)} ONLINE",
        modifier = Modifier.testTag("multi_agent_status_panel"),
        headerAction = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "DAG",
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = pal.acc2,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(pal.acc2.copy(alpha = 0.14f))
                        .clickable { onOpenCompanion() }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                Text(
                    text = "DEV",
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = pal.pri,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(pal.pri.copy(alpha = 0.14f))
                        .clickable { onOpenStudio() }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            swarmRows.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pal.panel2.copy(alpha = 0.72f), RoundedCornerShape(5.dp))
                        .border(1.dp, row.accent.copy(alpha = 0.25f), RoundedCornerShape(5.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(row.accent)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = row.name,
                            style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                            color = pal.white,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = row.detail,
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                            color = pal.textDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = row.status,
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = row.accent,
                        modifier = Modifier
                            .background(row.accent.copy(alpha = 0.14f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            if (companionState.dagNodes.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "ACTIVE EXECUTION DAG (${companionState.dagNodes.size} STEPS)",
                    style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 9.sp, letterSpacing = 1.sp),
                    color = pal.acc2
                )
                companionState.dagNodes.take(4).forEach { node ->
                    val nodeCol = when (node.status.lowercase()) {
                        "completed" -> pal.green
                        "running" -> pal.pri
                        "paused" -> SvWarning
                        "cancelled", "failed" -> pal.red
                        else -> pal.textMed
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "W${node.parallelGroup}",
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = pal.acc2
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${node.agent.title}: ${node.title}",
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                            color = pal.white,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = node.status.uppercase(),
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = nodeCol
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SystemLogsDashboardPanel(
    auditLogs: List<AuditLogEntity>,
    automationLogs: List<String>,
    onOpenOpsLogs: () -> Unit
) {
    val pal = LocalSvPalette.current
    var logFilter by remember { mutableIntStateOf(0) } // 0 = ALL, 1 = AUDIT, 2 = RUNTIME
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    HoloPanel(
        title = "SYSTEM & AUDIT LOGS",
        code = "${auditLogs.size + automationLogs.size} EVENTS",
        modifier = Modifier.testTag("system_logs_dashboard_panel"),
        headerAction = {
            Text(
                text = "FULL LOGS ›",
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = pal.pri,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(pal.pri.copy(alpha = 0.14f))
                    .clickable { onOpenOpsLogs() }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("ALL", "SECURITY AUDIT", "RUNTIME STREAM").forEachIndexed { idx, label ->
                val selected = logFilter == idx
                Text(
                    text = label,
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = if (selected) pal.pri else pal.textDim,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (selected) pal.pri.copy(alpha = 0.18f) else pal.panel2)
                        .border(1.dp, if (selected) pal.pri else pal.border, RoundedCornerShape(4.dp))
                        .clickable { logFilter = idx }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        val showAudit = logFilter == 0 || logFilter == 1
        val showRuntime = logFilter == 0 || logFilter == 2

        if ((showAudit && auditLogs.isEmpty()) && (showRuntime && automationLogs.isEmpty())) {
            Text(
                text = "SYS // No events recorded yet. Run a command, ADB probe, or SQL query.",
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                color = pal.textDim
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (showAudit) {
                    auditLogs.take(5).forEach { log ->
                        val outcomeCol = when {
                            log.decision.contains("deny", true) || log.decision.contains("denied", true) || log.decision.contains("block", true) || log.decision.contains("fail", true) -> pal.red
                            log.decision.contains("pend", true) -> SvWarning
                            else -> pal.green
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(pal.bg.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                                .border(0.5.dp, pal.border.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = timeFmt.format(Date(log.createdAt)),
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                                color = pal.textDim
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "[L${log.permissionLevel}]",
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = outcomeCol
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${log.actor}: ${log.commandSummary}",
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                                color = pal.white,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = log.decision.uppercase(),
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                color = outcomeCol
                            )
                        }
                    }
                }
                if (showRuntime) {
                    automationLogs.take(5).forEach { line ->
                        val col = when {
                            line.contains("block", true) || line.contains("fail", true) || line.contains("error", true) -> pal.red
                            line.contains("warn", true) || line.contains("approval", true) -> SvWarning
                            else -> pal.pri
                        }
                        Text(
                            text = "› $line",
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                            color = col,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(pal.panel2.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
