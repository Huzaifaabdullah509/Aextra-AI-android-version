package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CollabMessageEntity
import com.example.data.local.CollabNoteEntity
import com.example.data.local.EnterpriseApprovalEntity
import com.example.data.local.EnterpriseSopEntity
import com.example.data.local.EnterpriseTaskEntity
import com.example.domain.EnterpriseRole
import com.example.ui.components.HudGlassCard
import com.example.ui.theme.SvCyan
import com.example.ui.theme.SvIndigo
import com.example.ui.theme.SvMagenta
import com.example.ui.theme.SvSuccess
import com.example.ui.theme.SvWarning

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnterpriseScreen(
    activeRole: EnterpriseRole,
    tasks: List<EnterpriseTaskEntity>,
    approvals: List<EnterpriseApprovalEntity>,
    sops: List<EnterpriseSopEntity>,
    collabMessages: List<CollabMessageEntity>,
    collabNote: CollabNoteEntity?,
    onRunWorkflow: (String) -> Unit,
    onAddTask: (String, EnterpriseRole, String, String) -> Unit,
    onAdvanceTask: (EnterpriseTaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onDecideApproval: (EnterpriseApprovalEntity, String) -> Unit,
    onToggleSopStep: (EnterpriseSopEntity, Int) -> Unit,
    onPostCollabMessage: (String, String) -> Unit,
    onSaveCollabNote: (String) -> Unit
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    val subTabs = listOf("Operations", "Approvals & SOPs", "Team Collab")

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .align(Alignment.Center)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedSubTab) {
                subTabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedSubTab == idx,
                        onClick = { selectedSubTab = idx },
                        text = { Text(label) }
                    )
                }
            }

            when (selectedSubTab) {
                0 -> OperationsTab(
                    activeRole = activeRole,
                    tasks = tasks,
                    approvals = approvals,
                    onRunWorkflow = onRunWorkflow,
                    onAddTask = onAddTask,
                    onAdvanceTask = onAdvanceTask,
                    onDeleteTask = onDeleteTask
                )
                1 -> ApprovalsAndSopsTab(
                    approvals = approvals,
                    sops = sops,
                    onDecideApproval = onDecideApproval,
                    onToggleSopStep = onToggleSopStep
                )
                else -> CollabWorkspaceTab(
                    activeRole = activeRole,
                    messages = collabMessages,
                    note = collabNote,
                    onPostMessage = onPostCollabMessage,
                    onSaveNote = onSaveCollabNote
                )
            }
        }
    }
}

@Composable
private fun OperationsTab(
    activeRole: EnterpriseRole,
    tasks: List<EnterpriseTaskEntity>,
    approvals: List<EnterpriseApprovalEntity>,
    onRunWorkflow: (String) -> Unit,
    onAddTask: (String, EnterpriseRole, String, String) -> Unit,
    onAdvanceTask: (EnterpriseTaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit
) {
    var projectTitle by remember { mutableStateOf("") }
    var newTaskTitle by remember { mutableStateOf("") }
    var assignRole by remember { mutableStateOf(activeRole) }

    val doneCount = tasks.count { it.state == "done" || it.state == "approved" }
    val pendingApprovals = approvals.count { it.decision == "pending" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiTile("Active Tasks", "${tasks.size}", SvCyan, Modifier.weight(1f))
                KpiTile("Approved/Done", "$doneCount", SvSuccess, Modifier.weight(1f))
                KpiTile("Pending Sign-off", "$pendingApprovals", SvMagenta, Modifier.weight(1f))
            }
        }

        item {
            HudGlassCard(accentBorder = SvIndigo.copy(alpha = 0.5f)) {
                Text("Multi-Role Workflow Pipeline", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Orchestrate Manager, Developer, Designer, and Editor deliverables with one click.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = projectTitle,
                        onValueChange = { projectTitle = it },
                        label = { Text("Initiative / Sprint Name") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("workflow_project_input")
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onRunWorkflow(projectTitle)
                            projectTitle = ""
                        },
                        modifier = Modifier.testTag("run_workflow_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Run")
                    }
                }
            }
        }

        item {
            HudGlassCard {
                Text("Assign Enterprise Task", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newTaskTitle,
                    onValueChange = { newTaskTitle = it },
                    label = { Text("Task Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(EnterpriseRole.MANAGER, EnterpriseRole.DEVELOPER, EnterpriseRole.DESIGNER, EnterpriseRole.EDITOR).forEach { r ->
                        FilterChip(
                            selected = assignRole == r,
                            onClick = { assignRole = r },
                            label = { Text(r.id.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        onAddTask(newTaskTitle, assignRole, "normal", "")
                        newTaskTitle = ""
                    },
                    enabled = newTaskTitle.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_enterprise_task_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Queue Task")
                }
            }
        }

        items(tasks, key = { it.id }) { task ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StateBadge(task.state)
                            Text(
                                text = task.assignedRole.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = SvIndigo
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(task.title, style = MaterialTheme.typography.titleMedium)
                        if (task.deliverable.isNotBlank()) {
                            Text(
                                text = "Deliverable: ${task.deliverable}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = { onAdvanceTask(task) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Advance Task State",
                            tint = SvCyan
                        )
                    }
                    IconButton(onClick = { onDeleteTask(task.id) }) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete Task",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ApprovalsAndSopsTab(
    approvals: List<EnterpriseApprovalEntity>,
    sops: List<EnterpriseSopEntity>,
    onDecideApproval: (EnterpriseApprovalEntity, String) -> Unit,
    onToggleSopStep: (EnterpriseSopEntity, Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Manager Sign-Off Queue", style = MaterialTheme.typography.titleLarge)
        }

        items(approvals, key = { it.id }) { item ->
            HudGlassCard(
                accentBorder = when (item.decision) {
                    "approved" -> SvSuccess.copy(0.5f)
                    "rejected" -> MaterialTheme.colorScheme.error.copy(0.5f)
                    else -> SvWarning.copy(0.5f)
                }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.subject, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Requested by ${item.requestedBy} • Status: ${item.decision.uppercase()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (item.decision == "pending") {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onDecideApproval(item, "approved") }) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Approve")
                        }
                        OutlinedButton(onClick = { onDecideApproval(item, "rejected") }) {
                            Text("Reject")
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text("Standard Operating Procedures (SOPs)", style = MaterialTheme.typography.titleLarge)
        }

        items(sops, key = { it.id }) { sop ->
            val steps = sop.stepsDelimited.lines().filter { it.isNotBlank() }
            val completedCount = steps.indices.count { (sop.completedMask and (1 shl it)) != 0 }
            val progress = if (steps.isEmpty()) 0f else completedCount.toFloat() / steps.size
            HudGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(sop.name, style = MaterialTheme.typography.titleMedium)
                    Text("$completedCount / ${steps.size}", style = MaterialTheme.typography.labelMedium, color = SvCyan)
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                steps.forEachIndexed { idx, stepText ->
                    val checked = (sop.completedMask and (1 shl idx)) != 0
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(checked = checked, onCheckedChange = { onToggleSopStep(sop, idx) })
                        Text(stepText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun CollabWorkspaceTab(
    activeRole: EnterpriseRole,
    messages: List<CollabMessageEntity>,
    note: CollabNoteEntity?,
    onPostMessage: (String, String) -> Unit,
    onSaveNote: (String) -> Unit
) {
    var msgText by remember { mutableStateOf("") }
    var mentionRole by remember { mutableStateOf("") }
    var noteDraft by remember(note?.version) { mutableStateOf(note?.content ?: "") }

    LaunchedEffect(note?.content) {
        if (note != null && noteDraft.isEmpty()) noteDraft = note.content
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HudGlassCard(accentBorder = SvCyan.copy(0.4f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Shared Live Spec Note", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "v${note?.version ?: 1} • ${note?.updatedBy ?: activeRole.id}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SvCyan
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = { onSaveNote(noteDraft) }, modifier = Modifier.align(Alignment.End)) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Save Spec Note")
                }
            }
        }

        item {
            Text("Handoff Room (#general)", style = MaterialTheme.typography.titleLarge)
        }

        items(messages, key = { it.id }) { m ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(m.sender, style = MaterialTheme.typography.labelLarge, color = SvCyan)
                        if (m.mentionRole.isNotBlank()) {
                            Text("@${m.mentionRole}", style = MaterialTheme.typography.labelMedium, color = SvMagenta)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(m.body, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        item {
            HudGlassCard {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("", "manager", "developer", "designer", "editor").forEach { m ->
                        AssistChip(
                            onClick = { mentionRole = m },
                            label = { Text(if (m.isEmpty()) "All" else "@$m") }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = msgText,
                        onValueChange = { msgText = it },
                        label = { Text("Post handoff update...") },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (msgText.isNotBlank()) {
                                onPostMessage(msgText, mentionRole)
                                msgText = ""
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Collab Message", tint = SvCyan)
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiTile(label: String, value: String, accent: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = accent, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StateBadge(state: String) {
    val color = when (state) {
        "done", "approved" -> SvSuccess
        "review" -> SvMagenta
        "in_progress" -> SvCyan
        else -> SvWarning
    }
    Surface(
        color = color.copy(alpha = 0.18f),
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = state.replace('_', ' ').uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
