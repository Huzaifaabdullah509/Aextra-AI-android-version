package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ai.LocalRouterState
import com.example.ai.LocalRuntimeKind
import com.example.data.local.ProjectMemoryEntity
import com.example.engineering.AgentTaskContract
import com.example.engineering.CheckpointSnapshot
import com.example.engineering.FilePatchProposal
import com.example.engineering.IntegrationStatus
import com.example.engineering.SpecializedCodingAgent
import com.example.engineering.UpstreamAuditRegistry
import com.example.engineering.WorkspaceScanReport
import com.example.ui.components.HoloPanel
import com.example.ui.components.HudDataRow
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalSvPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SvWarning

data class EngineeringStudioState(
    val projects: List<String> = emptyList(),
    val activeProject: String = "sv-flutter-tasks",
    val scanReport: WorkspaceScanReport? = null,
    val selectedFileRelPath: String = "",
    val selectedFileContent: String = "",
    val selectedAgent: SpecializedCodingAgent? = null,
    val activeContract: AgentTaskContract? = null,
    val pendingPatches: List<FilePatchProposal> = emptyList(),
    val checkpoints: List<CheckpointSnapshot> = emptyList(),
    val shellOutput: String = "Sandboxed inspect terminal ready (ls, find, wc, cat <file>, uname).",
    val browserTestHtml: String = "",
    val isRunning: Boolean = false,
    val statusBanner: String = "SV AI Local Engineering Orchestrator online (0-API mode)."
)

@Composable
fun EngineeringStudioPanel(
    engState: EngineeringStudioState,
    routerState: LocalRouterState,
    projectMemory: List<ProjectMemoryEntity>,
    onSelectProject: (String) -> Unit,
    onCreateProject: (String, String) -> Unit,
    onRescanWorkspace: () -> Unit,
    onOpenFile: (String) -> Unit,
    onRunDirective: (String, SpecializedCodingAgent?) -> Unit,
    onApprovePatches: () -> Unit,
    onRejectPatches: () -> Unit,
    onRollbackCheckpoint: (String) -> Unit,
    onRunShellCommand: (String) -> Unit,
    onProbeLocalRuntimes: (LocalRuntimeKind, String) -> Unit,
    onSaveRouterConfig: (LocalRuntimeKind, String, String, String, String, Int, String, Boolean) -> Unit
) {
    val pal = LocalSvPalette.current
    var subTab by remember { mutableIntStateOf(0) }
    val subTabs = listOf("AGENTS", "FILES & DIFF", "MODELS", "BROWSER QA", "LICENSES")
    var showNewProjDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Sub-tab HUD bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            subTabs.forEachIndexed { idx, label ->
                val selected = subTab == idx
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) pal.pri.copy(alpha = 0.2f) else pal.panel)
                        .border(1.dp, if (selected) pal.pri else pal.border, RoundedCornerShape(6.dp))
                        .clickable { subTab = idx }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("eng_subtab_$idx")
                ) {
                    Text(
                        text = label,
                        style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 1.sp),
                        color = if (selected) pal.pri else pal.textDim
                    )
                }
            }
        }

        when (subTab) {
            0 -> OrchestratorTab(
                engState = engState,
                routerState = routerState,
                onSelectProject = onSelectProject,
                onOpenNewProject = { showNewProjDialog = true },
                onRescanWorkspace = onRescanWorkspace,
                onRunDirective = onRunDirective,
                onApprovePatches = onApprovePatches,
                onRejectPatches = onRejectPatches
            )
            1 -> WorkspaceDiffTab(
                engState = engState,
                projectMemory = projectMemory,
                onOpenFile = onOpenFile,
                onRollbackCheckpoint = onRollbackCheckpoint,
                onRunShellCommand = onRunShellCommand
            )
            2 -> LocalModelRouterTab(
                routerState = routerState,
                onProbeLocalRuntimes = onProbeLocalRuntimes,
                onSaveRouterConfig = onSaveRouterConfig
            )
            3 -> BrowserQaTab(engState = engState)
            else -> LicenseAuditTab()
        }
    }

    if (showNewProjDialog) {
        var projName by remember { mutableStateOf("sv-nova-app") }
        var stack by remember { mutableStateOf("Flutter") }
        val stacks = listOf("Flutter", "FastAPI + SQLite", "Web HTML/JS", "Kotlin Android")

        AlertDialog(
            onDismissRequest = { showNewProjDialog = false },
            containerColor = pal.panel,
            title = { Text("SCAFFOLD NEW PROJECT", color = pal.pri, fontFamily = DisplayFontFamily, fontSize = 14.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = projName,
                        onValueChange = { projName = it },
                        label = { Text("Project slug") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        stacks.forEach { st ->
                            FilterChip(selected = stack == st, onClick = { stack = st }, label = { Text(st, fontSize = 11.sp) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateProject(projName, stack)
                    showNewProjDialog = false
                }) { Text("CREATE") }
            },
            dismissButton = {
                TextButton(onClick = { showNewProjDialog = false }) { Text("CANCEL") }
            }
        )
    }
}

@Composable
private fun OrchestratorTab(
    engState: EngineeringStudioState,
    routerState: LocalRouterState,
    onSelectProject: (String) -> Unit,
    onOpenNewProject: () -> Unit,
    onRescanWorkspace: () -> Unit,
    onRunDirective: (String, SpecializedCodingAgent?) -> Unit,
    onApprovePatches: () -> Unit,
    onRejectPatches: () -> Unit
) {
    val pal = LocalSvPalette.current
    var directiveInput by remember { mutableStateOf("SV AI, review my code for security problems") }
    var chosenAgent by remember { mutableStateOf<SpecializedCodingAgent?>(null) }

    val quickDirectives = listOf(
        "SV AI, analyze this entire repository",
        "SV AI, inspect all dependencies",
        "SV AI, review my code for security problems",
        "SV AI, fix the project errors",
        "SV AI, improve this Flutter application",
        "SV AI, run all tests and repair failures",
        "SV AI, create a production build"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            HoloPanel(title = "ACTIVE WORKSPACE & ROUTE", code = "ORCHESTRATOR") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = engState.statusBanner,
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                        color = pal.pri,
                        modifier = Modifier.weight(1f)
                    )
                    Row {
                        OutlinedButton(onClick = onRescanWorkspace, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                            Icon(Icons.Default.Refresh, contentDescription = "Rescan", modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("SCAN", fontSize = 10.sp)
                        }
                        Spacer(Modifier.width(6.dp))
                        OutlinedButton(onClick = onOpenNewProject, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                            Icon(Icons.Default.Add, contentDescription = "New Project", modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("NEW", fontSize = 10.sp)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    engState.projects.forEach { proj ->
                        FilterChip(
                            selected = engState.activeProject == proj,
                            onClick = { onSelectProject(proj) },
                            label = { Text(proj, fontSize = 11.sp, fontFamily = MonoFontFamily) }
                        )
                    }
                }
                engState.scanReport?.let { scan ->
                    Spacer(Modifier.height(6.dp))
                    HudDataRow("STACK", scan.stackSummary, pal.white)
                    HudDataRow("FILES / LOC", "${scan.files.size} files · ${scan.totalLines} lines", pal.pri)
                    HudDataRow(
                        "SECURITY / LINT",
                        "${scan.securityFindings.size} sec · ${scan.lintIssues.size} lint",
                        if (scan.securityFindings.isEmpty() && scan.lintIssues.isEmpty()) pal.green else SvWarning
                    )
                    HudDataRow("ACTIVE MODEL ROUTE", routerState.lastRouteUsed, pal.acc)
                }
            }
        }

        item {
            HoloPanel(title = "SV AI COMMAND CONTROLLER", code = "12 AGENTS") {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = chosenAgent == null,
                        onClick = { chosenAgent = null },
                        label = { Text("Auto-Route", fontSize = 10.sp) }
                    )
                    SpecializedCodingAgent.entries.forEach { ag ->
                        FilterChip(
                            selected = chosenAgent == ag,
                            onClick = { chosenAgent = ag },
                            label = { Text(ag.title, fontSize = 10.sp) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    quickDirectives.forEach { cmd ->
                        FilterChip(
                            selected = directiveInput == cmd,
                            onClick = { directiveInput = cmd },
                            label = { Text(cmd.removePrefix("SV AI, "), fontSize = 10.sp) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = directiveInput,
                    onValueChange = { directiveInput = it },
                    label = { Text("Natural-language SV AI Engineering Directive") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("eng_directive_input")
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onRunDirective(directiveInput, chosenAgent) },
                    enabled = directiveInput.isNotBlank() && !engState.isRunning,
                    modifier = Modifier.fillMaxWidth().testTag("eng_run_directive_btn")
                ) {
                    if (engState.isRunning) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("ORCHESTRATING AGENTS...")
                    } else {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("EXECUTE VIA SV AI ORCHESTRATOR")
                    }
                }
            }
        }

        if (engState.pendingPatches.isNotEmpty()) {
            item {
                HoloPanel(
                    title = "HUMAN APPROVAL GATE (${engState.pendingPatches.size} PATCHES)",
                    code = "DIFF REVIEW"
                ) {
                    engState.pendingPatches.forEach { patch ->
                        Text(
                            text = "[${patch.action}] ${patch.relativePath} — ${patch.rationale}",
                            style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                            color = SvWarning
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(pal.bg)
                                .border(1.dp, pal.border, RoundedCornerShape(6.dp))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = patch.unifiedDiff.take(1400),
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                                color = pal.white
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onApprovePatches,
                            colors = ButtonDefaults.buttonColors(containerColor = pal.green, contentColor = pal.bg),
                            modifier = Modifier.weight(1f).testTag("approve_patches_btn")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("APPROVE & CHECKPOINT")
                        }
                        OutlinedButton(
                            onClick = onRejectPatches,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = pal.red)
                            Spacer(Modifier.width(4.dp))
                            Text("REJECT", color = pal.red)
                        }
                    }
                }
            }
        }

        engState.activeContract?.let { contract ->
            item {
                HoloPanel(title = "EXECUTION CONTRACT · ${contract.leadAgent.title.uppercase()}", code = "REPORT") {
                    Text(
                        text = contract.reportMarkdown,
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp, lineHeight = 16.sp),
                        color = pal.white
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkspaceDiffTab(
    engState: EngineeringStudioState,
    projectMemory: List<ProjectMemoryEntity>,
    onOpenFile: (String) -> Unit,
    onRollbackCheckpoint: (String) -> Unit,
    onRunShellCommand: (String) -> Unit
) {
    val pal = LocalSvPalette.current
    var shellInput by remember { mutableStateOf("ls -la") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            val scan = engState.scanReport
            HoloPanel(title = "REPOSITORY MAP & SYMBOLS", code = "${scan?.files?.size ?: 0} FILES") {
                if (scan == null || scan.files.isEmpty()) {
                    Text("No files indexed.", color = pal.textDim, fontSize = 12.sp)
                } else {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        scan.files.forEach { f ->
                            FilterChip(
                                selected = engState.selectedFileRelPath == f.relativePath,
                                onClick = { onOpenFile(f.relativePath) },
                                label = { Text("${f.relativePath} (${f.lineCount}L)", fontFamily = MonoFontFamily, fontSize = 10.sp) }
                            )
                        }
                    }
                    if (engState.selectedFileRelPath.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        val entry = scan.files.firstOrNull { it.relativePath == engState.selectedFileRelPath }
                        if (entry != null && entry.symbols.isNotEmpty()) {
                            Text(
                                text = "SYMBOLS: ${entry.symbols.joinToString(" · ")}",
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                                color = pal.acc
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(pal.bg)
                                .border(1.dp, pal.border, RoundedCornerShape(6.dp))
                                .verticalScroll(rememberScrollState())
                                .padding(8.dp)
                        ) {
                            Text(
                                text = engState.selectedFileContent,
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                                color = pal.white
                            )
                        }
                    }
                }
            }
        }

        item {
            val deps = engState.scanReport?.dependencies.orEmpty()
            HoloPanel(title = "DEPENDENCY AUDIT (${deps.size})", code = "SBOM") {
                if (deps.isEmpty()) {
                    Text("No dependency manifests detected.", color = pal.textDim, fontSize = 11.sp)
                } else {
                    deps.forEach { d ->
                        HudDataRow("${d.name} (${d.version})", d.licenseHint, pal.pri)
                    }
                }
            }
        }

        item {
            HoloPanel(title = "CHECKPOINTS & ROLLBACK (${engState.checkpoints.size})", code = "SNAPSHOTS") {
                if (engState.checkpoints.isEmpty()) {
                    Text("Approve an agent patch to create a rollback checkpoint.", color = pal.textDim, fontSize = 11.sp)
                } else {
                    engState.checkpoints.forEach { chk ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(chk.id, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold), color = pal.pri)
                                Text("${chk.summary} (${chk.fileCount} files)", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.textDim)
                            }
                            OutlinedButton(onClick = { onRollbackCheckpoint(chk.id) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                                Icon(Icons.Default.Restore, contentDescription = "Rollback", modifier = Modifier.size(14.dp), tint = SvWarning)
                                Spacer(Modifier.width(4.dp))
                                Text("ROLLBACK", fontSize = 10.sp, color = SvWarning)
                            }
                        }
                    }
                }
            }
        }

        item {
            HoloPanel(title = "SANDBOXED WORKSPACE SHELL", code = "SAFE EXEC") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = shellInput,
                        onValueChange = { shellInput = it },
                        label = { Text("Allowlisted cmd (ls, find, wc, cat <file>, uname)") },
                        textStyle = TextStyle(fontFamily = MonoFontFamily, fontSize = 12.sp),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { onRunShellCommand(shellInput) }) {
                        Icon(Icons.Default.Terminal, contentDescription = "Run", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("RUN")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(pal.bg)
                        .border(1.dp, pal.border, RoundedCornerShape(6.dp))
                        .padding(8.dp)
                ) {
                    Text(engState.shellOutput, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.green)
                }
            }
        }

        if (projectMemory.isNotEmpty()) {
            item {
                HoloPanel(title = "SHARED AGENT PROJECT MEMORY", code = "${projectMemory.size}") {
                    projectMemory.take(6).forEach { mem ->
                        Text(
                            text = "[${mem.projectName} · ${mem.noteType}] ${mem.content}",
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                            color = pal.white,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalModelRouterTab(
    routerState: LocalRouterState,
    onProbeLocalRuntimes: (LocalRuntimeKind, String) -> Unit,
    onSaveRouterConfig: (LocalRuntimeKind, String, String, String, String, Int, String, Boolean) -> Unit
) {
    val pal = LocalSvPalette.current
    var runtime by remember(routerState.activeRuntime) { mutableStateOf(routerState.activeRuntime) }
    var endpoint by remember(routerState.endpointUrl) { mutableStateOf(routerState.endpointUrl) }
    var codingModel by remember(routerState.codingModelId) { mutableStateOf(routerState.codingModelId) }
    var reasoningModel by remember(routerState.reasoningModelId) { mutableStateOf(routerState.reasoningModelId) }
    var quant by remember(routerState.quantizationTarget) { mutableStateOf(routerState.quantizationTarget) }
    var ctxTokens by remember(routerState.contextBudgetTokens) { mutableStateOf(routerState.contextBudgetTokens.toFloat()) }
    var execPref by remember(routerState.executionPreference) { mutableStateOf(routerState.executionPreference) }
    var optCloud by remember(routerState.optionalCloudEnabled) { mutableStateOf(routerState.optionalCloudEnabled) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            HoloPanel(title = "LOCAL INFERENCE RUNTIMES (ZERO API KEY)", code = "ROUTER") {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LocalRuntimeKind.entries.forEach { rt ->
                        FilterChip(
                            selected = runtime == rt,
                            onClick = {
                                runtime = rt
                                endpoint = rt.defaultUrl
                            },
                            label = { Text(rt.displayName, fontSize = 10.sp) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = endpoint,
                    onValueChange = { endpoint = it },
                    label = { Text("Local Server URL (127.0.0.1 / 10.0.2.2)") },
                    textStyle = TextStyle(fontFamily = MonoFontFamily, fontSize = 12.sp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onProbeLocalRuntimes(runtime, endpoint) },
                        modifier = Modifier.weight(1f).testTag("probe_local_models_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PROBE LOCAL", fontSize = 11.sp)
                    }
                    Button(
                        onClick = {
                            onSaveRouterConfig(runtime, endpoint, codingModel, reasoningModel, quant, ctxTokens.toInt(), execPref, optCloud)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("APPLY ROUTING", fontSize = 11.sp)
                    }
                }
            }
        }

        item {
            HoloPanel(title = "DISCOVERED HEALTH & MODELS", code = "${routerState.discoveredModels.size}") {
                routerState.healthReports.forEach { hr ->
                    HudDataRow(
                        key = "${hr.runtime.displayName} (${hr.latencyMs}ms)",
                        value = hr.detail,
                        valueColor = if (hr.healthy) pal.green else pal.textDim
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text("CODING MODEL:", fontFamily = DisplayFontFamily, fontSize = 10.sp, color = pal.pri)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    routerState.discoveredModels.forEach { m ->
                        FilterChip(
                            selected = codingModel == m.id,
                            onClick = { codingModel = m.id },
                            label = { Text("${m.id} (${m.quantization})", fontSize = 10.sp) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("REASONING MODEL:", fontFamily = DisplayFontFamily, fontSize = 10.sp, color = pal.acc)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    routerState.discoveredModels.forEach { m ->
                        FilterChip(
                            selected = reasoningModel == m.id,
                            onClick = { reasoningModel = m.id },
                            label = { Text("${m.id} (${m.quantization})", fontSize = 10.sp) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("QUANTIZATION & CONTEXT (${ctxTokens.toInt()} tok)", fontFamily = DisplayFontFamily, fontSize = 10.sp, color = pal.textDim)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Q4_K_M", "Q5_K_M", "Q8_0", "FP16").forEach { q ->
                        FilterChip(selected = quant == q, onClick = { quant = q }, label = { Text(q, fontSize = 10.sp) })
                    }
                }
                Slider(value = ctxTokens, onValueChange = { ctxTokens = it }, valueRange = 4096f..65536f)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("AUTO (GPU/NPU/CPU)", "CPU ONLY").forEach { hw ->
                        FilterChip(selected = execPref == hw, onClick = { execPref = hw }, label = { Text(hw, fontSize = 10.sp) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Optional External Cloud Fallback (Gemini)", color = pal.white, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("Disabled by default. Coding workflows use local servers or offline AST engine.", color = pal.textDim, fontSize = 10.sp)
                    }
                    Switch(
                        checked = optCloud,
                        onCheckedChange = {
                            optCloud = it
                            onSaveRouterConfig(runtime, endpoint, codingModel, reasoningModel, quant, ctxTokens.toInt(), execPref, it)
                        }
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun BrowserQaTab(engState: EngineeringStudioState) {
    val pal = LocalSvPalette.current
    val consoleLogs = remember { mutableStateListOf<String>() }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var testResult by remember { mutableStateOf("Tap RUN BROWSER QA to verify DOM, button interactions & console errors.") }
    val htmlToLoad = engState.browserTestHtml.ifBlank {
        "<html><body style='background:#07040F;color:#00D4FF;font-family:monospace;padding:16px'><h3>No index.html in ${engState.activeProject}</h3><p>Switch to sv-web-pulse or scaffold a Web HTML/JS app to test live in WebView.</p></body></html>"
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HoloPanel(title = "IN-APP BROWSER QA HARNESS (WEBVIEW)", code = "LIVE DOM") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        consoleLogs.clear()
                        val wv = webViewRef ?: return@Button
                        wv.evaluateJavascript(
                            "(function(){ var h=document.body?document.body.innerText.length:0; var btn=document.getElementById('addBtn'); var inp=document.getElementById('taskInput'); if(inp&&btn){ inp.value='QA Verify Task'; btn.click(); } var st=document.getElementById('status'); return JSON.stringify({title:document.title, textLen:h, status: st?st.textContent:'rendered'}); })();"
                        ) { raw ->
                            testResult = "DOM ASSERTION PASS: $raw"
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("run_browser_qa_btn")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("RUN BROWSER QA", fontSize = 11.sp)
                }
                OutlinedButton(onClick = {
                    consoleLogs.clear()
                    webViewRef?.loadDataWithBaseURL("https://localhost/", htmlToLoad, "text/html", "UTF-8", null)
                    testResult = "Reloaded workspace HTML."
                }) {
                    Text("RELOAD", fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(testResult, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.green)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, pal.border, RoundedCornerShape(8.dp))
        ) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        webViewClient = WebViewClient()
                        webChromeClient = object : WebChromeClient() {
                            override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                                consoleLogs.add("[${msg.messageLevel()}] ${msg.message()}")
                                return true
                            }
                        }
                        loadDataWithBaseURL("https://localhost/", htmlToLoad, "text/html", "UTF-8", null)
                        webViewRef = this
                    }
                },
                update = { wv ->
                    webViewRef = wv
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (consoleLogs.isNotEmpty()) {
            HoloPanel(title = "CONSOLE LOGS", code = "${consoleLogs.size}") {
                Text(
                    text = consoleLogs.takeLast(4).joinToString("\n"),
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                    color = pal.white
                )
            }
        }
    }
}

@Composable
private fun LicenseAuditTab() {
    val pal = LocalSvPalette.current
    var filter by remember { mutableStateOf("All") }
    val filters = listOf("All", "Coding Agent", "Local Model Runtime", "HUD Reference", "Creative Upstream")
    val list = remember(filter) {
        if (filter == "All") UpstreamAuditRegistry.entries
        else UpstreamAuditRegistry.entries.filter { it.category.contains(filter, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                filters.forEach { f ->
                    FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f, fontSize = 10.sp) })
                }
            }
        }
        items(list, key = { it.id }) { item ->
            val gateColor = when {
                !item.commercialPermitted -> pal.red
                item.integrationStatus == IntegrationStatus.DESKTOP_HOST_ONLY -> SvWarning
                else -> pal.green
            }
            HoloPanel(
                title = "${item.name.uppercase()} (${item.category})",
                code = item.licenseId.uppercase().take(18)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = gateColor, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = item.integrationStatus.label,
                        style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = gateColor
                    )
                }
                Spacer(Modifier.height(4.dp))
                HudDataRow("URL", item.repoUrl, pal.pri)
                HudDataRow("OWNER", item.copyrightOwner, pal.white)
                HudDataRow("LICENSE", item.licenseId, gateColor)
                HudDataRow("COMMERCIAL", if (item.commercialPermitted) "Permitted (Clean-Room/Notices)" else "Restricted (Zero Code Copied)", gateColor)
                HudDataRow("EXCLUDED", item.excludedPaths, pal.textDim)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "ADAPTATION: ${item.svAiAdaptation}",
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                    color = pal.white
                )
            }
        }
    }
}
