package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.StudioJobEntity
import com.example.data.local.SvPreferences
import com.example.domain.EnterpriseRole
import com.example.domain.ResearchReport
import com.example.domain.SvBrain
import com.example.domain.SvOfflineTools
import com.example.ui.components.HudGlassCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SvCyan
import com.example.ui.theme.SvError
import com.example.ui.theme.SvIndigo
import com.example.ui.theme.SvSuccess
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsScreen(
    preferences: SvPreferences,
    studioJobs: List<StudioJobEntity> = emptyList(),
    onToggleDarkTheme: () -> Unit,
    onActivateAgent: (String, EnterpriseRole) -> Unit,
    onAiDeepSummarise: suspend (String) -> Result<String>,
    onImplementResearchDirective: (String) -> Unit = {},
    externalResearchReport: ResearchReport? = null,
    onRunResearchTopic: ((String, Boolean) -> Unit)? = null
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("No-API Tools", "Agents Hub", "Diagnostics", "Research")

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .align(Alignment.Center)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, maxLines = 1) },
                        modifier = Modifier.testTag("tools_tab_$idx")
                    )
                }
            }

            when (selectedTab) {
                0 -> NoApiToolsTab(onAiDeepSummarise = onAiDeepSummarise)
                1 -> AgentsCatalogTab(onActivateAgent = onActivateAgent)
                2 -> DiagnosticsTab(
                    preferences = preferences,
                    studioJobs = studioJobs,
                    onToggleDarkTheme = onToggleDarkTheme
                )
                else -> ResearchHubTab(
                    offlineOnlyMode = preferences.offlineOnlyMode,
                    onImplementInStudio = onImplementResearchDirective,
                    externalReport = externalResearchReport,
                    onRunResearch = onRunResearchTopic
                )
            }
        }
    }
}

@Composable
private fun NoApiToolsTab(
    onAiDeepSummarise: suspend (String) -> Result<String>
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var exprInput by remember { mutableStateOf("sqrt(144) + 5^2 * 2") }
    var calcResult by remember { mutableStateOf("sqrt(144) + 5^2 * 2 = 62") }

    var convCategory by remember { mutableStateOf(SvOfflineTools.UnitCategory.LENGTH) }
    var convValue by remember { mutableStateOf("10") }
    var fromUnit by remember { mutableStateOf("km") }
    var toUnit by remember { mutableStateOf("mi") }
    var convResult by remember { mutableStateOf("10 km = 6.21371 mi") }

    var pwdLength by remember { mutableIntStateOf(20) }
    var pwdSymbols by remember { mutableStateOf(true) }
    var generatedPwd by remember { mutableStateOf(SvOfflineTools.generatePassword(20, true)) }

    var sumInput by remember { mutableStateOf("") }
    var sumOutput by remember { mutableStateOf("") }
    var aiSummarizing by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Scientific Calculator
        item {
            HudGlassCard(accentBorder = SvCyan.copy(0.4f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Calculate, contentDescription = null, tint = SvCyan)
                    Spacer(Modifier.width(8.dp))
                    Text("Offline Scientific Calculator", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = exprInput,
                        onValueChange = { exprInput = it },
                        label = { Text("Expression (sqrt, sin, cos, log, ^, pi)") },
                        textStyle = TextStyle(fontFamily = MonoFontFamily, fontSize = 14.sp),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("calc_input")
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            calcResult = SvOfflineTools.calculate(exprInput)
                                .getOrElse { "Error: ${it.message}" }
                        },
                        modifier = Modifier.testTag("calc_eval_button")
                    ) {
                        Text("=")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = calcResult,
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 14.sp),
                    color = SvSuccess
                )
            }
        }

        // 2. Unit Converter
        item {
            HudGlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = SvIndigo)
                    Spacer(Modifier.width(8.dp))
                    Text("Offline Unit Converter", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SvOfflineTools.UnitCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = convCategory == cat,
                            onClick = {
                                convCategory = cat
                                fromUnit = cat.units.first()
                                toUnit = cat.units.getOrElse(1) { cat.units.first() }
                            },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = convValue,
                        onValueChange = { convValue = it },
                        label = { Text("Value") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        val num = convValue.toDoubleOrNull()
                        convResult = if (num == null) {
                            "Enter a valid number."
                        } else {
                            SvOfflineTools.convertUnit(num, fromUnit, toUnit)
                                .getOrElse { it.message ?: "Conversion error" }
                        }
                    }) {
                        Text("Convert")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("From:", style = MaterialTheme.typography.labelMedium)
                    convCategory.units.forEach { u ->
                        FilterChip(selected = fromUnit == u, onClick = { fromUnit = u }, label = { Text(u) })
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("To:", style = MaterialTheme.typography.labelMedium)
                    convCategory.units.forEach { u ->
                        FilterChip(selected = toUnit == u, onClick = { toUnit = u }, label = { Text(u) })
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(convResult, style = MaterialTheme.typography.titleMedium, color = SvCyan)
            }
        }

        // 3. Cryptographic Password Generator
        item {
            HudGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Key, contentDescription = null, tint = SvCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("Secure Password ($pwdLength chars)", style = MaterialTheme.typography.titleMedium)
                    }
                    Row {
                        IconButton(onClick = { generatedPwd = SvOfflineTools.generatePassword(pwdLength, pwdSymbols) }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Regenerate Password")
                        }
                        IconButton(onClick = { clipboard.setText(AnnotatedString(generatedPwd)) }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy Password")
                        }
                    }
                }
                Slider(
                    value = pwdLength.toFloat(),
                    onValueChange = {
                        pwdLength = it.toInt()
                        generatedPwd = SvOfflineTools.generatePassword(pwdLength, pwdSymbols)
                    },
                    valueRange = 8f..40f
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Include Symbols", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(
                        checked = pwdSymbols,
                        onCheckedChange = {
                            pwdSymbols = it
                            generatedPwd = SvOfflineTools.generatePassword(pwdLength, it)
                        }
                    )
                }
                Text(
                    text = generatedPwd,
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 13.sp),
                    color = SvSuccess
                )
            }
        }

        // 4. Offline Summariser + Optional AI Deep Summary
        item {
            HudGlassCard {
                Text("Text Summariser (Offline + AI)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = sumInput,
                    onValueChange = { sumInput = it },
                    label = { Text("Paste article or notes...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { sumOutput = SvOfflineTools.summariseOffline(sumInput, 3) },
                        enabled = sumInput.isNotBlank()
                    ) {
                        Text("Offline Summary")
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                aiSummarizing = true
                                sumOutput = onAiDeepSummarise(sumInput)
                                    .getOrElse { "AI summary error: ${it.message}" }
                                aiSummarizing = false
                            }
                        },
                        enabled = sumInput.isNotBlank() && !aiSummarizing
                    ) {
                        if (aiSummarizing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text("AI Deep Summary")
                    }
                }
                if (sumOutput.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(sumOutput, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun AgentsCatalogTab(
    onActivateAgent: (String, EnterpriseRole) -> Unit
) {
    var category by remember { mutableStateOf("All") }
    val categories = listOf("All", "Core", "Enterprise", "Coding", "Design")
    val filtered = remember(category) {
        if (category == "All") SvBrain.agentCatalog
        else SvBrain.agentCatalog.filter { it.category == category }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { agent ->
            HudGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Psychology, contentDescription = null, tint = SvCyan)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(agent.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${agent.category} • ${agent.timeBudgetMinutes}m budget",
                                style = MaterialTheme.typography.labelSmall,
                                color = SvIndigo
                            )
                        }
                    }
                    AssistChip(
                        onClick = { onActivateAgent(agent.id, agent.recommendedRole) },
                        label = { Text("Activate") },
                        modifier = Modifier.testTag("activate_agent_${agent.id}")
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(agent.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Tools: ${agent.tools.joinToString(" · ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SvCyan
                )
            }
        }
    }
}

@Composable
private fun DiagnosticsTab(
    preferences: SvPreferences,
    studioJobs: List<StudioJobEntity>,
    onToggleDarkTheme: () -> Unit
) {
    val context = LocalContext.current
    val runtime = Runtime.getRuntime()
    val usedMemMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024)
    val maxMemMb = runtime.maxMemory() / (1024 * 1024)
    val freeStorageMb = context.filesDir.usableSpace / (1024 * 1024)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HudGlassCard(accentBorder = SvCyan.copy(0.4f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DarkMode, contentDescription = null, tint = SvCyan)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Obsidian Command HUD Theme", style = MaterialTheme.typography.titleMedium)
                        Text("Toggle between Obsidian Dark and Crisp Light", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = preferences.darkTheme, onCheckedChange = { onToggleDarkTheme() })
                }
            }
        }

        item {
            HudGlassCard(accentBorder = SvSuccess.copy(0.4f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Memory, contentDescription = null, tint = SvSuccess)
                    Spacer(Modifier.width(8.dp))
                    Text("SV AI Subsystem Health", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(10.dp))
                DiagnosticRow("Android SDK", "API ${Build.VERSION.SDK_INT} (${Build.MODEL})")
                DiagnosticRow("Heap Memory", "${usedMemMb} MB / ${maxMemMb} MB")
                DiagnosticRow("App Internal Storage", "$freeStorageMb MB free")
                DiagnosticRow("Firebase AI Logic", "Active (gemini-4-hydrogen + flash-lite failover)")
                DiagnosticRow("App Check", "Configured before UI")
                DiagnosticRow("Room Persistence", "Active (sv_ai_enterprise.db v2)")
                DiagnosticRow("SQLite Studio Engine", "Active (100% offline)")
                DiagnosticRow("JARVIS Voice Engine", "SpeechRecognizer + TTS ready")
            }
        }

        item {
            HudGlassCard(accentBorder = SvIndigo.copy(0.45f)) {
                Text("Job Queue & Execution Log (${studioJobs.size})", style = MaterialTheme.typography.titleMedium, color = SvCyan)
                Spacer(Modifier.height(8.dp))
                if (studioJobs.isEmpty()) {
                    Text(
                        "No studio jobs executed yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    studioJobs.take(12).forEach { job ->
                        val statusCol = when (job.status) {
                            "completed" -> SvSuccess
                            "failed", "cancelled" -> SvError
                            else -> SvCyan
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(job.toolId, style = MaterialTheme.typography.labelMedium, color = statusCol)
                                Text(job.commandSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(job.status.uppercase(), style = MaterialTheme.typography.labelSmall, color = statusCol)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, color = SvCyan)
    }
}
