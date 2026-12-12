package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.adaptive.AdaptiveMode
import com.example.adaptive.AdaptiveRoutingDecision
import com.example.adaptive.DagTaskNode
import com.example.adaptive.PersonalityProfile
import com.example.adaptive.UnifiedAgent
import com.example.companion.AmbientPreset
import com.example.companion.CompanionVoiceStyle
import com.example.companion.EmotionalSignalEstimate
import com.example.companion.EmotionalTone
import com.example.companion.InteractionSupportPreference
import com.example.companion.LocalVaultCipher
import com.example.companion.ResponseLengthMode
import com.example.data.local.CompanionMemoryEntity
import com.example.data.local.EnterpriseTaskEntity
import com.example.data.local.ProjectContextEntity
import com.example.data.local.SvPreferences
import com.example.data.local.WellbeingEntryEntity
import com.example.system.HardwareResourceProfile
import com.example.ui.components.HoloPanel
import com.example.ui.components.HudDataRow
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalSvPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SvWarning
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CompanionUiState(
    val activeMode: AdaptiveMode = AdaptiveMode.PERSONAL_COMPANION,
    val blendedPersonalities: List<PersonalityProfile> = listOf(PersonalityProfile.FRIENDLY),
    val activeAgents: List<UnifiedAgent> = listOf(UnifiedAgent.CHIEF_ORCHESTRATOR, UnifiedAgent.PERSONAL_COMPANION),
    val activeProjectContext: String = "sv-unified-workspace",
    val lastRoutingRationale: String = "Adaptive mode ready (auto)",
    val lastEmotionalSignal: EmotionalSignalEstimate? = null,
    val supportPreference: InteractionSupportPreference = InteractionSupportPreference.AUTO,
    val dagNodes: List<DagTaskNode> = emptyList(),
    val pendingMemorySuggestion: Triple<String, String, String>? = null, // category, title, content
    val exportedMemoryJson: String? = null,
    val proactiveBriefingText: String = ""
)

@Composable
fun CompanionScreen(
    preferences: SvPreferences,
    companionState: CompanionUiState,
    hardwareProfile: HardwareResourceProfile?,
    ambientPreset: AmbientPreset,
    companionMemories: List<CompanionMemoryEntity>,
    wellbeingEntries: List<WellbeingEntryEntity>,
    projectContexts: List<ProjectContextEntity>,
    tasks: List<EnterpriseTaskEntity>,
    onSetOverrides: (String, String) -> Unit,
    onSetSupportPreference: (InteractionSupportPreference) -> Unit,
    onPauseResumeDagNode: (String) -> Unit,
    onCancelDagNode: (String) -> Unit,
    onPrioritizeDagNode: (String) -> Unit,
    onSelectProjectContext: (String) -> Unit,
    onGenerateProactiveBriefing: () -> Unit,
    onSimplifyWorkload: () -> Unit,
    onToggleAmbient: (AmbientPreset) -> Unit,
    onRecordWellbeing: (String, String, Int, String) -> Unit,
    onDeleteWellbeing: (Long) -> Unit,
    onApproveMemorySuggestion: () -> Unit,
    onDismissMemorySuggestion: () -> Unit,
    onSaveMemoryItem: (String, String, String, Boolean) -> Unit,
    onUpdateMemoryItem: (CompanionMemoryEntity, String, String) -> Unit,
    onDeleteMemoryItem: (Long) -> Unit,
    onWipeMemoryCategory: (String) -> Unit,
    onToggleMemoryCategory: (String, Boolean) -> Unit,
    onExportMemory: () -> Unit,
    onDismissExport: () -> Unit,
    onSaveVoicePrivacySettings: (String, String, Float, Boolean, Boolean, Boolean, Boolean) -> Unit
) {
    val pal = LocalSvPalette.current
    var subTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("ADAPTIVE AI", "WELLBEING", "MEMORY VAULT", "VOICE & PRIVACY")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.bg)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val selected = subTab == idx
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (selected) pal.pri.copy(alpha = 0.16f) else pal.panel)
                        .border(1.dp, if (selected) pal.pri else pal.border, RoundedCornerShape(5.dp))
                        .clickable { subTab = idx }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("companion_subtab_$idx")
                ) {
                    Text(
                        text = label,
                        style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 1.sp),
                        color = if (selected) pal.pri else pal.textMed
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (subTab) {
                0 -> AdaptiveOrchestrationTab(
                    preferences = preferences,
                    state = companionState,
                    hardwareProfile = hardwareProfile,
                    projectContexts = projectContexts,
                    tasks = tasks,
                    onSetOverrides = onSetOverrides,
                    onSetSupportPreference = onSetSupportPreference,
                    onPauseResumeDagNode = onPauseResumeDagNode,
                    onCancelDagNode = onCancelDagNode,
                    onPrioritizeDagNode = onPrioritizeDagNode,
                    onSelectProjectContext = onSelectProjectContext,
                    onGenerateProactiveBriefing = onGenerateProactiveBriefing,
                    onSimplifyWorkload = onSimplifyWorkload
                )
                1 -> WellbeingStressTab(
                    ambientPreset = ambientPreset,
                    wellbeingEntries = wellbeingEntries,
                    onToggleAmbient = onToggleAmbient,
                    onRecordWellbeing = onRecordWellbeing,
                    onSimplifyWorkload = onSimplifyWorkload
                )
                2 -> MemoryVaultTab(
                    preferences = preferences,
                    state = companionState,
                    memories = companionMemories,
                    wellbeingEntries = wellbeingEntries,
                    onApproveSuggestion = onApproveMemorySuggestion,
                    onDismissSuggestion = onDismissMemorySuggestion,
                    onSaveMemoryItem = onSaveMemoryItem,
                    onUpdateMemoryItem = onUpdateMemoryItem,
                    onDeleteMemoryItem = onDeleteMemoryItem,
                    onWipeCategory = onWipeMemoryCategory,
                    onToggleCategory = onToggleMemoryCategory,
                    onExportMemory = onExportMemory,
                    onRecordJournal = { content -> onRecordWellbeing("JOURNAL", "Private Note", 3, content) },
                    onDeleteWellbeing = onDeleteWellbeing
                )
                else -> VoiceAndPrivacyTab(
                    preferences = preferences,
                    state = companionState,
                    onSaveVoicePrivacy = onSaveVoicePrivacySettings
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    companionState.exportedMemoryJson?.let { json ->
        AlertDialog(
            onDismissRequest = onDismissExport,
            title = { Text("Exported Companion Memory (JSON)") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(json, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp))
                }
            },
            confirmButton = {
                Button(onClick = onDismissExport) { Text("CLOSE") }
            }
        )
    }
}

@Composable
private fun AdaptiveOrchestrationTab(
    preferences: SvPreferences,
    state: CompanionUiState,
    hardwareProfile: HardwareResourceProfile?,
    projectContexts: List<ProjectContextEntity>,
    tasks: List<EnterpriseTaskEntity>,
    onSetOverrides: (String, String) -> Unit,
    onSetSupportPreference: (InteractionSupportPreference) -> Unit,
    onPauseResumeDagNode: (String) -> Unit,
    onCancelDagNode: (String) -> Unit,
    onPrioritizeDagNode: (String) -> Unit,
    onSelectProjectContext: (String) -> Unit,
    onGenerateProactiveBriefing: () -> Unit,
    onSimplifyWorkload: () -> Unit
) {
    val pal = LocalSvPalette.current

    HoloPanel(
        title = "UNIFIED ADAPTIVE INTELLIGENCE",
        code = if (preferences.manualModeOverrideId == "auto") "AUTO SWITCH" else "MANUAL LOCK"
    ) {
        HudDataRow("ACTIVE MODE", state.activeMode.label, pal.pri)
        HudDataRow("PERSONALITIES", state.blendedPersonalities.joinToString(" + ") { it.label }, pal.acc2)
        HudDataRow("ACTIVE PROJECT", state.activeProjectContext, pal.green)
        HudDataRow("ACTIVE AGENTS (${state.activeAgents.size})", state.activeAgents.take(4).joinToString(", ") { it.title })
        state.lastEmotionalSignal?.let { sig ->
            val toneCol = when {
                sig.needsSafetySupport -> pal.red
                sig.stressScore > 0.6f -> SvWarning
                sig.excitementScore > 0.5f -> pal.green
                else -> pal.pri
            }
            HudDataRow(
                "EMOTIONAL ESTIMATE",
                "${sig.tone.label} (${(sig.confidence * 100).toInt()}%${if (sig.isUncertain) " · Uncertain" else ""})",
                toneCol
            )
        }
        Spacer(Modifier.height(6.dp))
        Text("MODE OVERRIDE (OR AUTO)", style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 9.sp), color = pal.textDim)
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { onSetOverrides("auto", preferences.manualPersonalityOverrideId) }) {
                Text("Auto", fontSize = 10.sp, color = if (preferences.manualModeOverrideId == "auto") pal.green else pal.textMed)
            }
            AdaptiveMode.entries.forEach { m ->
                val sel = preferences.manualModeOverrideId == m.id || (preferences.manualModeOverrideId == "auto" && state.activeMode == m)
                OutlinedButton(onClick = { onSetOverrides(m.id, preferences.manualPersonalityOverrideId) }) {
                    Text(m.label.removeSuffix(" Mode"), fontSize = 10.sp, color = if (sel) pal.pri else pal.textMed)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("PERSONALITY OVERRIDE (OR BLENDED AUTO)", style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 9.sp), color = pal.textDim)
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { onSetOverrides(preferences.manualModeOverrideId, "auto") }) {
                Text("Auto Blend", fontSize = 10.sp, color = if (preferences.manualPersonalityOverrideId == "auto") pal.green else pal.textMed)
            }
            PersonalityProfile.entries.forEach { p ->
                val sel = preferences.manualPersonalityOverrideId == p.id
                OutlinedButton(onClick = { onSetOverrides(preferences.manualModeOverrideId, p.id) }) {
                    Text(p.label, fontSize = 10.sp, color = if (sel) pal.acc2 else pal.textMed)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("SUPPORT PREFERENCE", style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 9.sp), color = pal.textDim)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            InteractionSupportPreference.entries.forEach { pref ->
                OutlinedButton(onClick = { onSetSupportPreference(pref) }) {
                    Text(pref.label, fontSize = 10.sp, color = if (state.supportPreference == pref) pal.green else pal.textMed)
                }
            }
        }
    }

    HoloPanel(title = "MULTI-TASK CHIEF ORCHESTRATOR (DAG)", code = "${state.dagNodes.size} NODES") {
        if (state.dagNodes.isEmpty()) {
            Text(
                "Give any compound request (e.g. 'Meri website improve karo, logo banao, SEO check karo aur contact form bhi working karo') to orchestrate parallel & dependent agents.",
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                color = pal.textDim
            )
        } else {
            state.dagNodes.forEach { node ->
                val stCol = when (node.status) {
                    "COMPLETED" -> pal.green
                    "RUNNING" -> pal.pri
                    "PAUSED" -> SvWarning
                    "CANCELLED", "FAILED" -> pal.red
                    else -> pal.acc2
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .background(pal.panel2)
                        .border(1.dp, pal.border, RoundedCornerShape(6.dp))
                        .padding(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(node.title, color = pal.white, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Stage ${node.parallelGroup} · ${node.agent.title}" +
                                    if (node.dependsOnIds.isNotEmpty()) " · Waits on ${node.dependsOnIds.size} task(s)" else " · Parallel OK",
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                                color = pal.textDim
                            )
                        }
                        Text(node.status, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold), color = stCol)
                    }
                    if (node.summaryOutput.isNotBlank()) {
                        Text(node.summaryOutput, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp), color = pal.textMed)
                    }
                    if (node.status in setOf("QUEUED", "RUNNING", "PAUSED")) {
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { onPauseResumeDagNode(node.id) }, modifier = Modifier.weight(1f)) {
                                Text(if (node.status == "PAUSED") "RESUME" else "PAUSE", fontSize = 9.sp)
                            }
                            OutlinedButton(onClick = { onPrioritizeDagNode(node.id) }, modifier = Modifier.weight(1f)) {
                                Text("PRIORITY", fontSize = 9.sp, color = pal.pri)
                            }
                            OutlinedButton(onClick = { onCancelDagNode(node.id) }, modifier = Modifier.weight(1f)) {
                                Text("CANCEL", fontSize = 9.sp, color = pal.red)
                            }
                        }
                    }
                }
            }
        }
    }

    HoloPanel(title = "PROJECT CONTEXT & PROACTIVE BRIEFING", code = "${projectContexts.size} PROJECTS") {
        if (projectContexts.isNotEmpty()) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                projectContexts.forEach { ctx ->
                    val sel = ctx.projectName == state.activeProjectContext
                    OutlinedButton(onClick = { onSelectProjectContext(ctx.projectName) }) {
                        Text(ctx.projectName, fontSize = 10.sp, color = if (sel) pal.green else pal.textMed)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        hardwareProfile?.let { hw ->
            HudDataRow("SYSTEM BUDGET", "CPU ${hw.cpuCores}c · Free RAM ${String.format(Locale.US, "%.1f", hw.availRamGb)}GB · Bat ${hw.batteryPct}%")
        }
        HudDataRow("OVERDUE / ACTIVE TASKS", "${tasks.count { it.state != "done" }} open")
        if (state.proactiveBriefingText.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(state.proactiveBriefingText, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.textMed)
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onGenerateProactiveBriefing, modifier = Modifier.weight(1f)) {
                Text("DAILY / WEEKLY BRIEF", fontSize = 10.sp)
            }
            OutlinedButton(onClick = onSimplifyWorkload, modifier = Modifier.weight(1f)) {
                Text("SIMPLIFY LOAD", fontSize = 10.sp, color = pal.pri)
            }
        }
    }
}

@Composable
private fun WellbeingStressTab(
    ambientPreset: AmbientPreset,
    wellbeingEntries: List<WellbeingEntryEntity>,
    onToggleAmbient: (AmbientPreset) -> Unit,
    onRecordWellbeing: (String, String, Int, String) -> Unit,
    onSimplifyWorkload: () -> Unit
) {
    val pal = LocalSvPalette.current
    var breathingRunning by remember { mutableStateOf(false) }
    var breathPattern by remember { mutableStateOf("4-7-8") } // 4-7-8 | Box 4-4-4-4 | Calm 4-6
    var breathPhaseLabel by remember { mutableStateOf("Ready to Breathe") }
    var breathTargetScale by remember { mutableFloatStateOf(0.45f) }

    LaunchedEffect(breathingRunning, breathPattern) {
        if (!breathingRunning) {
            breathPhaseLabel = "Tap Start for Guided Breathing"
            breathTargetScale = 0.45f
            return@LaunchedEffect
        }
        val (inhaleSec, holdSec, exhaleSec) = when (breathPattern) {
            "Box 4-4-4-4" -> Triple(4, 4, 4)
            "Calm 4-6" -> Triple(4, 1, 6)
            else -> Triple(4, 7, 8)
        }
        while (breathingRunning) {
            breathPhaseLabel = "Inhale slowly (${inhaleSec}s)..."
            breathTargetScale = 0.95f
            delay(inhaleSec * 1000L)
            if (!breathingRunning) break
            breathPhaseLabel = "Hold gently (${holdSec}s)..."
            delay(holdSec * 1000L)
            if (!breathingRunning) break
            breathPhaseLabel = "Exhale softly (${exhaleSec}s)..."
            breathTargetScale = 0.42f
            delay(exhaleSec * 1000L)
        }
    }

    val animatedRadius by animateFloatAsState(
        targetValue = breathTargetScale,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "breath_orb"
    )

    var focusSecLeft by remember { mutableIntStateOf(0) }
    var focusRunning by remember { mutableStateOf(false) }
    LaunchedEffect(focusRunning) {
        while (focusRunning && focusSecLeft > 0) {
            delay(1000L)
            focusSecLeft--
        }
        if (focusRunning && focusSecLeft == 0) {
            focusRunning = false
            onRecordWellbeing("FOCUS", "Completed Focus Session", 2, "Focus block completed with break reminder.")
        }
    }

    var moodScore by remember { mutableIntStateOf(3) }
    var moodNote by remember { mutableStateOf("") }

    HoloPanel(title = "GUIDED BREATHING & RELAXATION", code = breathPattern) {
        Text(
            "Wellbeing & stress-relief tool (non-medical; not a substitute for clinical care).",
            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
            color = pal.textDim
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("4-7-8", "Box 4-4-4-4", "Calm 4-6").forEach { pat ->
                OutlinedButton(onClick = { breathPattern = pat }, modifier = Modifier.weight(1f)) {
                    Text(pat, fontSize = 10.sp, color = if (breathPattern == pat) pal.pri else pal.textMed)
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(128.dp)) {
                val r = (size.minDimension / 2f) * animatedRadius
                drawCircle(
                    brush = Brush.radialGradient(listOf(pal.pri.copy(alpha = 0.45f), Color.Transparent)),
                    radius = r * 1.25f
                )
                drawCircle(color = pal.pri, radius = r, style = Stroke(width = 3.dp.toPx()))
            }
            Text(breathPhaseLabel, color = pal.white, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    if (breathingRunning) {
                        breathingRunning = false
                        onRecordWellbeing("BREATHING", breathPattern, 2, "Completed guided breathing reset")
                    } else {
                        breathingRunning = true
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("breathing_toggle_button")
            ) {
                Icon(if (breathingRunning) Icons.Default.Stop else Icons.Default.SelfImprovement, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (breathingRunning) "STOP & LOG" else "START BREATHING", fontSize = 11.sp)
            }
            OutlinedButton(onClick = onSimplifyWorkload, modifier = Modifier.weight(1f)) {
                Text("1-STEP SIMPLIFY", fontSize = 10.sp, color = pal.green)
            }
        }
    }

    HoloPanel(title = "AMBIENT SOUNDSCAPES (100% OFFLINE)", code = ambientPreset.label.uppercase()) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AmbientPreset.entries.forEach { preset ->
                val active = ambientPreset == preset
                OutlinedButton(onClick = { onToggleAmbient(preset) }) {
                    Text(preset.label, fontSize = 10.sp, color = if (active) pal.green else pal.textMed)
                }
            }
        }
    }

    HoloPanel(title = "FOCUS TIMER & WORK-BREAK PACE", code = if (focusSecLeft > 0) "${focusSecLeft / 60}m ${focusSecLeft % 60}s" else "READY") {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { focusSecLeft = 5 * 60; focusRunning = true }, modifier = Modifier.weight(1f)) {
                Text("5m Break", fontSize = 10.sp)
            }
            OutlinedButton(onClick = { focusSecLeft = 25 * 60; focusRunning = true }, modifier = Modifier.weight(1f)) {
                Text("25m Focus", fontSize = 10.sp)
            }
            OutlinedButton(onClick = { focusSecLeft = 45 * 60; focusRunning = true }, modifier = Modifier.weight(1f)) {
                Text("45m Deep", fontSize = 10.sp)
            }
            if (focusRunning) {
                OutlinedButton(onClick = { focusRunning = false }) {
                    Text("Pause", fontSize = 10.sp, color = SvWarning)
                }
            }
        }
    }

    HoloPanel(title = "OPTIONAL DAILY MOOD CHECK-IN", code = "LOCAL ENCRYPTED") {
        Text("Stress / Load Level: $moodScore / 5", color = pal.pri, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Slider(
            value = moodScore.toFloat(),
            onValueChange = { moodScore = it.toInt().coerceIn(1, 5) },
            valueRange = 1f..5f,
            steps = 3
        )
        OutlinedTextField(
            value = moodNote,
            onValueChange = { moodNote = it },
            label = { Text("Thought organization / brief note (optional)") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        Button(
            onClick = {
                val label = when (moodScore) {
                    1 -> "Very Calm"
                    2 -> "Steady"
                    3 -> "Moderate Load"
                    4 -> "Stressed"
                    else -> "Overloaded"
                }
                onRecordWellbeing("MOOD", label, moodScore, moodNote)
                moodNote = ""
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("SAVE ENCRYPTED CHECK-IN")
        }
        if (wellbeingEntries.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            wellbeingEntries.take(4).forEach { e ->
                HudDataRow("${e.entryType} · ${e.moodLabel}", "Load ${e.stressScore}/5")
            }
        }
    }
}

@Composable
private fun MemoryVaultTab(
    preferences: SvPreferences,
    state: CompanionUiState,
    memories: List<CompanionMemoryEntity>,
    wellbeingEntries: List<WellbeingEntryEntity>,
    onApproveSuggestion: () -> Unit,
    onDismissSuggestion: () -> Unit,
    onSaveMemoryItem: (String, String, String, Boolean) -> Unit,
    onUpdateMemoryItem: (CompanionMemoryEntity, String, String) -> Unit,
    onDeleteMemoryItem: (Long) -> Unit,
    onWipeCategory: (String) -> Unit,
    onToggleCategory: (String, Boolean) -> Unit,
    onExportMemory: () -> Unit,
    onRecordJournal: (String) -> Unit,
    onDeleteWellbeing: (Long) -> Unit
) {
    val pal = LocalSvPalette.current
    val timeFmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    var editingItem by remember { mutableStateOf<CompanionMemoryEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var journalDraft by remember { mutableStateOf("") }
    var unlockJournalPreview by remember { mutableStateOf(false) }

    state.pendingMemorySuggestion?.let { (cat, title, content) ->
        HoloPanel(title = "MEMORY CONSENT REQUEST", code = cat) {
            Text("Save approved memory item '$title'?", color = SvWarning, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(content, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.textMed)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onApproveSuggestion, modifier = Modifier.weight(1f)) { Text("APPROVE & SAVE", fontSize = 10.sp) }
                OutlinedButton(onClick = onDismissSuggestion, modifier = Modifier.weight(1f)) { Text("DO NOT SAVE", fontSize = 10.sp, color = pal.red) }
            }
        }
    }

    HoloPanel(
        title = "PERMISSION-CONTROLLED COMPANION MEMORY",
        code = "${memories.size} ITEMS",
        headerAction = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "EXPORT",
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = pal.pri,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(pal.pri.copy(alpha = 0.14f))
                        .clickable { onExportMemory() }
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                )
                Text(
                    text = "+ADD",
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = pal.green,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(pal.green.copy(alpha = 0.14f))
                        .clickable { showAddDialog = true }
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
        }
    ) {
        if (preferences.sensitiveConversationMode) {
            Text(
                "SENSITIVE CONVERSATION LOCK IS ACTIVE: New memory storage is paused.",
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                color = SvWarning
            )
            Spacer(Modifier.height(4.dp))
        }
        Text("PER-CATEGORY STORAGE CONSENT", style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 9.sp), color = pal.textDim)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("GOAL", "PREFERENCE", "PROJECT", "ROUTINE", "DECISION", "NOTE").forEach { cat ->
                val allowed = cat in preferences.allowedMemoryCategories
                OutlinedButton(onClick = { onToggleCategory(cat, !allowed) }) {
                    Text(if (allowed) "✓ $cat" else "✕ $cat", fontSize = 9.sp, color = if (allowed) pal.green else pal.red)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        memories.forEach { item ->
            val displayText = if (item.encrypted) LocalVaultCipher.decrypt(item.content) else item.content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .background(pal.panel2)
                    .border(1.dp, pal.border, RoundedCornerShape(6.dp))
                    .padding(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.category + if (item.encrypted) " · AES-GCM" else "",
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = pal.pri,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { editingItem = item }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Memory", tint = pal.pri, modifier = Modifier.size(15.dp))
                    }
                    IconButton(onClick = { onDeleteMemoryItem(item.id) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Memory", tint = pal.red, modifier = Modifier.size(15.dp))
                    }
                }
                Text(item.title, color = pal.white, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Text(displayText, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.textMed)
            }
        }
        if (memories.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("GOAL", "NOTE", "PREFERENCE").forEach { cat ->
                    OutlinedButton(onClick = { onWipeCategory(cat) }) {
                        Text("WIPE $cat", fontSize = 9.sp, color = pal.red)
                    }
                }
            }
        }
    }

    HoloPanel(
        title = "ENCRYPTED PRIVATE JOURNAL (AES-GCM)",
        code = if (unlockJournalPreview) "UNLOCKED VIEW" else "LOCKED VIEW",
        headerAction = {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(pal.acc.copy(alpha = 0.16f))
                    .clickable { unlockJournalPreview = !unlockJournalPreview }
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = pal.pri, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (unlockJournalPreview) "HIDE" else "REVEAL", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp), color = pal.pri)
            }
        }
    ) {
        OutlinedTextField(
            value = journalDraft,
            onValueChange = { journalDraft = it },
            label = { Text("Write a private reflection (stored encrypted on-device)...") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        Button(
            onClick = {
                if (journalDraft.isNotBlank()) {
                    onRecordJournal(journalDraft)
                    journalDraft = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("ENCRYPT & SAVE ENTRY")
        }
        Spacer(Modifier.height(6.dp))
        wellbeingEntries.filter { it.entryType == "JOURNAL" || it.encryptedContent.isNotBlank() }.take(10).forEach { entry ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .border(1.dp, pal.border.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${entry.entryType} · ${timeFmt.format(Date(entry.createdAt))}",
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                        color = pal.pri
                    )
                    Text(
                        text = if (unlockJournalPreview) LocalVaultCipher.decrypt(entry.encryptedContent) else "•••••••• [Tap REVEAL to decrypt locally]",
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                        color = pal.textMed
                    )
                }
                IconButton(onClick = { onDeleteWellbeing(entry.id) }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Journal Entry", tint = pal.red, modifier = Modifier.size(15.dp))
                }
            }
        }
    }

    if (showAddDialog) {
        MemoryEditDialog(
            initialCategory = "GOAL",
            initialTitle = "",
            initialContent = "",
            onDismiss = { showAddDialog = false },
            onConfirm = { cat, title, body, enc ->
                onSaveMemoryItem(cat, title, body, enc)
                showAddDialog = false
            }
        )
    }

    editingItem?.let { item ->
        MemoryEditDialog(
            initialCategory = item.category,
            initialTitle = item.title,
            initialContent = if (item.encrypted) LocalVaultCipher.decrypt(item.content) else item.content,
            allowCategoryEdit = false,
            onDismiss = { editingItem = null },
            onConfirm = { _, title, body, _ ->
                onUpdateMemoryItem(item, title, body)
                editingItem = null
            }
        )
    }
}

@Composable
private fun VoiceAndPrivacyTab(
    preferences: SvPreferences,
    state: CompanionUiState,
    onSaveVoicePrivacy: (String, String, Float, Boolean, Boolean, Boolean, Boolean) -> Unit
) {
    val pal = LocalSvPalette.current
    var speed by remember(preferences.voiceSpeakingSpeed) { mutableFloatStateOf(preferences.voiceSpeakingSpeed) }

    HoloPanel(title = "PERSONAL VOICE PERSONALITY & TONE", code = preferences.companionVoiceStyle.uppercase()) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CompanionVoiceStyle.entries.forEach { st ->
                val sel = preferences.companionVoiceStyle == st.id
                OutlinedButton(
                    onClick = {
                        onSaveVoicePrivacy(
                            st.id,
                            preferences.responseLengthMode,
                            speed,
                            preferences.sensitiveConversationMode,
                            preferences.proactiveBriefingsEnabled,
                            preferences.proactiveBreakReminders,
                            preferences.consentVoiceRetention
                        )
                    }
                ) {
                    Text(st.label, fontSize = 10.sp, color = if (sel) pal.pri else pal.textMed)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("RESPONSE LENGTH", style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 9.sp), color = pal.textDim)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ResponseLengthMode.entries.forEach { lm ->
                val sel = preferences.responseLengthMode == lm.id
                OutlinedButton(
                    onClick = {
                        onSaveVoicePrivacy(
                            preferences.companionVoiceStyle,
                            lm.id,
                            speed,
                            preferences.sensitiveConversationMode,
                            preferences.proactiveBriefingsEnabled,
                            preferences.proactiveBreakReminders,
                            preferences.consentVoiceRetention
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(lm.label, fontSize = 10.sp, color = if (sel) pal.green else pal.textMed)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("SPEAKING SPEED (${String.format(Locale.US, "%.2fx", speed)})", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.pri)
        Slider(value = speed, onValueChange = { speed = it }, valueRange = 0.75f..1.4f)
        Button(
            onClick = {
                onSaveVoicePrivacy(
                    preferences.companionVoiceStyle,
                    preferences.responseLengthMode,
                    speed,
                    preferences.sensitiveConversationMode,
                    preferences.proactiveBriefingsEnabled,
                    preferences.proactiveBreakReminders,
                    preferences.consentVoiceRetention
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("APPLY VOICE PERSONALITY")
        }
    }

    HoloPanel(title = "PRIVACY, CONSENT & SAFETY BOUNDARIES", code = "LOCAL FIRST") {
        PrivacySwitchRow(
            title = "Sensitive Conversation Exclusion Lock",
            subtitle = "Do not save private emotional disclosures to Companion Memory",
            checked = preferences.sensitiveConversationMode,
            onToggle = {
                onSaveVoicePrivacy(
                    preferences.companionVoiceStyle,
                    preferences.responseLengthMode,
                    speed,
                    it,
                    preferences.proactiveBriefingsEnabled,
                    preferences.proactiveBreakReminders,
                    preferences.consentVoiceRetention
                )
            }
        )
        PrivacySwitchRow(
            title = "Proactive Daily & Weekly Briefings",
            subtitle = "Summarize goals, progress, and overdue tasks cleanly",
            checked = preferences.proactiveBriefingsEnabled,
            onToggle = {
                onSaveVoicePrivacy(
                    preferences.companionVoiceStyle,
                    preferences.responseLengthMode,
                    speed,
                    preferences.sensitiveConversationMode,
                    it,
                    preferences.proactiveBreakReminders,
                    preferences.consentVoiceRetention
                )
            }
        )
        PrivacySwitchRow(
            title = "Work-Break Suggestions",
            subtitle = "Gentle break nudges after extended work blocks (respects Quiet Hours)",
            checked = preferences.proactiveBreakReminders,
            onToggle = {
                onSaveVoicePrivacy(
                    preferences.companionVoiceStyle,
                    preferences.responseLengthMode,
                    speed,
                    preferences.sensitiveConversationMode,
                    preferences.proactiveBriefingsEnabled,
                    it,
                    preferences.consentVoiceRetention
                )
            }
        )
        PrivacySwitchRow(
            title = "Optional Voice Audio Retention Consent",
            subtitle = "Default OFF: SV AI discards raw mic audio immediately",
            checked = preferences.consentVoiceRetention,
            onToggle = {
                onSaveVoicePrivacy(
                    preferences.companionVoiceStyle,
                    preferences.responseLengthMode,
                    speed,
                    preferences.sensitiveConversationMode,
                    preferences.proactiveBriefingsEnabled,
                    preferences.proactiveBreakReminders,
                    it
                )
            }
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "• Emotional analysis runs locally without surveillance of mic, camera, or third-party chats.\n" +
                "• Emotional subsystem is isolated from privileged device-control permissions.\n" +
                "• SV AI never claims human consciousness, never diagnoses conditions, and never pressures emotional dependence.",
            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, lineHeight = 14.sp),
            color = pal.textMed
        )
    }
}

@Composable
private fun PrivacySwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val pal = LocalSvPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = pal.white, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp), color = pal.textDim)
        }
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}

@Composable
private fun MemoryEditDialog(
    initialCategory: String,
    initialTitle: String,
    initialContent: String,
    allowCategoryEdit: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, Boolean) -> Unit
) {
    var category by remember { mutableStateOf(initialCategory) }
    var title by remember { mutableStateOf(initialTitle) }
    var content by remember { mutableStateOf(initialContent) }
    var encrypt by remember { mutableStateOf(initialCategory == "NOTE") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (allowCategoryEdit) "Add Approved Memory" else "Edit Companion Memory") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (allowCategoryEdit) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("GOAL", "PREFERENCE", "PROJECT", "ROUTINE", "DECISION", "NOTE").forEach { cat ->
                            OutlinedButton(onClick = {
                                category = cat
                                if (cat == "NOTE") encrypt = true
                            }) {
                                Text(if (category == cat) "[$cat]" else cat, fontSize = 9.sp)
                            }
                        }
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Content") })
                if (allowCategoryEdit) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Encrypt locally (AES-GCM)", modifier = Modifier.weight(1f), fontSize = 12.sp)
                        Switch(checked = encrypt, onCheckedChange = { encrypt = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(category, title, content, encrypt) }) { Text("SAVE") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL") }
        }
    )
}
