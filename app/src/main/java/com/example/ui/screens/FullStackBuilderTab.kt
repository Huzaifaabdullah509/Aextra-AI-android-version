package com.example.ui.screens

import android.content.Intent
import java.util.Locale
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.SvOfflineTools
import com.example.ui.CodeGenUiState
import com.example.ui.components.HoloPanel
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalSvPalette
import com.example.ui.theme.MonoFontFamily

@Composable
fun FullStackBuilderTab(
    codeGenState: CodeGenUiState,
    onGenerateCode: (String, String, String, Boolean) -> Unit,
    onSaveProjectFiles: (String, Map<String, String>) -> Result<String> = { _, _ -> Result.failure(IllegalStateException("Save unavailable")) }
) {
    val pal = LocalSvPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var appName by remember { mutableStateOf("Aextra Inventory Pro") }
    var entityName by remember { mutableStateOf("Product") }
    var selectedStack by remember { mutableStateOf("FastAPI + SQLite") }
    val stacks = listOf("FastAPI + SQLite", "Node Express", "Kotlin Compose", "React + Vite")

    val projectFiles = remember {
        mutableStateListOf<SvOfflineTools.ScaffoldProjectFile>().apply {
            addAll(SvOfflineTools.generateOfflineScaffoldFiles("Aextra Inventory Pro", "FastAPI + SQLite", "Product"))
        }
    }
    var activeFileIndex by remember { mutableIntStateOf(0) }
    var isEditingCode by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var engineBadge by remember { mutableStateOf("OFFLINE READY") }

    var showNewFileDialog by remember { mutableStateOf(false) }
    var newFilePathInput by remember { mutableStateOf("") }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renamePathInput by remember { mutableStateOf("") }

    var selectedSnippetIndex by remember { mutableIntStateOf(0) }
    val snippets = remember(selectedStack, entityName) {
        SvOfflineTools.getStackSnippets(selectedStack, entityName)
    }
    val activeSnippet = snippets.getOrNull(selectedSnippetIndex.coerceIn(0, (snippets.size - 1).coerceAtLeast(0)))

    // Sync AI or offline synthesized scaffolds into editable virtual project files
    LaunchedEffect(codeGenState) {
        if (codeGenState is CodeGenUiState.Success) {
            val parsed = SvOfflineTools.parseMarkdownCodeBlocksToFiles(
                markdown = codeGenState.code,
                appName = appName,
                stack = selectedStack,
                entity = entityName
            )
            if (parsed.isNotEmpty()) {
                projectFiles.clear()
                projectFiles.addAll(parsed)
                activeFileIndex = 0
                isEditingCode = false
                engineBadge = codeGenState.engineLabel.uppercase()
                statusBanner = "Loaded ${parsed.size} project file(s) from ${codeGenState.engineLabel}."
            }
        }
    }

    val safeIndex = activeFileIndex.coerceIn(0, (projectFiles.size - 1).coerceAtLeast(0))
    val activeFile = projectFiles.getOrNull(safeIndex)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            HoloPanel(title = "FULL-STACK APP STUDIO", code = "SCAFFOLD") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = appName,
                        onValueChange = { appName = it },
                        label = { Text("Project Name") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.25f)
                            .testTag("fullstack_app_name_input")
                    )
                    OutlinedTextField(
                        value = entityName,
                        onValueChange = { entityName = it },
                        label = { Text("CRUD Entity") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(0.95f)
                            .testTag("fullstack_entity_input")
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "TARGET STACK",
                    style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 9.sp, letterSpacing = 1.sp),
                    color = pal.textDim
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    stacks.forEach { st ->
                        HudChip(
                            label = st,
                            selected = selectedStack == st,
                            onClick = {
                                selectedStack = st
                                val nextFiles = SvOfflineTools.generateOfflineScaffoldFiles(appName, st, entityName)
                                projectFiles.clear()
                                projectFiles.addAll(nextFiles)
                                activeFileIndex = 0
                                engineBadge = "OFFLINE TEMPLATE"
                                statusBanner = "Switched workspace template to $st (${nextFiles.size} files)."
                            }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onGenerateCode(appName, selectedStack, entityName, false) },
                        enabled = codeGenState !is CodeGenUiState.Loading && codeGenState !is CodeGenUiState.Streaming,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("ai_generate_code_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("AI SCAFFOLD", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            onGenerateCode(appName, selectedStack, entityName, true)
                            val files = SvOfflineTools.generateOfflineScaffoldFiles(appName, selectedStack, entityName)
                            projectFiles.clear()
                            projectFiles.addAll(files)
                            activeFileIndex = 0
                            engineBadge = "OFFLINE DETERMINISTIC"
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("offline_generate_code_button")
                    ) {
                        Text("OFFLINE TEMPLATE", maxLines = 1)
                    }
                }
            }
        }

        if (codeGenState is CodeGenUiState.Loading || codeGenState is CodeGenUiState.Streaming || codeGenState is CodeGenUiState.Error) {
            item {
                when (codeGenState) {
                    is CodeGenUiState.Loading -> {
                        HoloPanel(title = "SYNTHESIS ENGINE", code = "ACTIVE") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(12.dp))
                                Text("Scaffolding multi-file $selectedStack project...", color = pal.pri)
                            }
                        }
                    }
                    is CodeGenUiState.Streaming -> {
                        HoloPanel(title = "LIVE STREAM PREVIEW", code = "STREAM") {
                            Surface(
                                color = pal.bg,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, pal.border, MaterialTheme.shapes.small)
                            ) {
                                Text(
                                    text = codeGenState.code,
                                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp, lineHeight = 16.sp),
                                    color = pal.white,
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .horizontalScroll(rememberScrollState())
                                )
                            }
                        }
                    }
                    is CodeGenUiState.Error -> {
                        HoloPanel(title = "SYNTHESIS WARNING", code = "ERR") {
                            Text(codeGenState.message, color = pal.red, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp))
                        }
                    }
                    else -> Unit
                }
            }
        }

        // ── Project File Manager & Editor/Preview ────────────────────────────
        item {
            HoloPanel(
                title = "PROJECT FILES (${projectFiles.size})",
                code = engineBadge.take(14),
                headerAction = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        HudBadgeButton(
                            label = "+ FILE",
                            color = pal.green,
                            onClick = {
                                newFilePathInput = when (selectedStack) {
                                    "FastAPI + SQLite" -> "app/routes.py"
                                    "Node Express" -> "src/middleware.js"
                                    "Kotlin Compose" -> "ui/Theme.kt"
                                    else -> "src/components/Card.tsx"
                                }
                                showNewFileDialog = true
                            },
                            modifier = Modifier.testTag("fullstack_add_file_button")
                        )
                        if (activeFile != null) {
                            HudBadgeButton(
                                label = if (isEditingCode) "PREVIEW" else "EDIT",
                                color = if (isEditingCode) pal.acc2 else pal.pri,
                                onClick = { isEditingCode = !isEditingCode },
                                modifier = Modifier.testTag("fullstack_toggle_edit_button")
                            )
                        }
                    }
                }
            ) {
                // File Tabs Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    projectFiles.forEachIndexed { idx, file ->
                        val isSel = idx == safeIndex
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (isSel) pal.pri.copy(alpha = 0.18f) else pal.panel2)
                                .border(1.dp, if (isSel) pal.pri else pal.border, RoundedCornerShape(5.dp))
                                .clickable { activeFileIndex = idx }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                                .testTag("fullstack_file_tab_$idx"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isSel) Icons.Default.FolderOpen else Icons.Default.Code,
                                contentDescription = null,
                                tint = if (isSel) pal.pri else pal.textDim,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = file.path,
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                color = if (isSel) pal.white else pal.textMed,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (activeFile != null) {
                    Spacer(Modifier.height(8.dp))
                    // Active File Toolbar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${activeFile.path} · ${activeFile.content.lines().size} lines · ${activeFile.language.uppercase()}",
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                            color = pal.textDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row {
                            IconButton(
                                onClick = {
                                    renamePathInput = activeFile.path
                                    showRenameDialog = true
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("fullstack_rename_file_button")
                            ) {
                                Icon(Icons.Default.DriveFileRenameOutline, contentDescription = "Rename File", tint = pal.pri, modifier = Modifier.size(16.dp))
                            }
                            if (projectFiles.size > 1) {
                                IconButton(
                                    onClick = {
                                        val removedName = activeFile.path
                                        projectFiles.removeAt(safeIndex)
                                        activeFileIndex = (safeIndex - 1).coerceAtLeast(0)
                                        statusBanner = "Removed $removedName from workspace."
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("fullstack_delete_file_button")
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete File", tint = pal.red, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    if (isEditingCode) {
                        OutlinedTextField(
                            value = activeFile.content,
                            onValueChange = { updated ->
                                projectFiles[safeIndex] = activeFile.copy(content = updated)
                            },
                            textStyle = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp, lineHeight = 16.sp, color = pal.white),
                            label = { Text("Editing ${activeFile.path}") },
                            minLines = 8,
                            maxLines = 16,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fullstack_code_editor")
                        )
                    } else {
                        Surface(
                            color = pal.bg,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, pal.border, MaterialTheme.shapes.small)
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(10.dp)
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                activeFile.content.lines().forEachIndexed { lineIdx, lineText ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Text(
                                            text = String.format(Locale.US, "%2d │ ", lineIdx + 1),
                                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp, lineHeight = 16.sp),
                                            color = pal.textDim
                                        )
                                        Text(
                                            text = lineText.ifEmpty { " " },
                                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp, lineHeight = 16.sp),
                                            color = pal.white
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Export Actions Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            activeFile?.let {
                                clipboard.setText(AnnotatedString(it.content))
                                statusBanner = "Copied ${it.path} to clipboard."
                            }
                        },
                        enabled = activeFile != null,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("fullstack_copy_file_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("COPY FILE")
                    }

                    OutlinedButton(
                        onClick = {
                            val bundle = SvOfflineTools.exportProjectBundleAsMarkdown(appName, selectedStack, projectFiles)
                            clipboard.setText(AnnotatedString(bundle))
                            statusBanner = "Copied full ${projectFiles.size}-file bundle to clipboard."
                        },
                        enabled = projectFiles.isNotEmpty(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("fullstack_copy_bundle_button")
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("COPY BUNDLE")
                    }

                    Button(
                        onClick = {
                            val fileMap = projectFiles.associate { it.path to it.content }
                            onSaveProjectFiles(appName, fileMap)
                                .onSuccess { savedInfo ->
                                    statusBanner = "Saved template to $savedInfo"
                                }
                                .onFailure { err ->
                                    statusBanner = "Save failed: ${err.localizedMessage}"
                                }
                        },
                        enabled = projectFiles.isNotEmpty(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("fullstack_save_device_button")
                    ) {
                        Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("SAVE TEMPLATE")
                    }

                    OutlinedButton(
                        onClick = {
                            val bundle = SvOfflineTools.exportProjectBundleAsMarkdown(appName, selectedStack, projectFiles)
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "$appName ($selectedStack) Template")
                                putExtra(Intent.EXTRA_TEXT, bundle)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Export Project Bundle"))
                        },
                        enabled = projectFiles.isNotEmpty(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("fullstack_share_export_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("SHARE")
                    }
                }

                if (statusBanner != null) {
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(pal.green.copy(alpha = 0.10f), RoundedCornerShape(4.dp))
                            .border(1.dp, pal.green.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = statusBanner!!,
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                            color = pal.green
                        )
                    }
                }
            }
        }

        // ── Code Snippet Preview Deck ────────────────────────────────────────
        item {
            HoloPanel(
                title = "CODE SNIPPET LIBRARY",
                code = selectedStack.uppercase().take(12)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    snippets.forEachIndexed { idx, snippet ->
                        HudChip(
                            label = snippet.title,
                            selected = idx == selectedSnippetIndex,
                            onClick = { selectedSnippetIndex = idx },
                            accent = pal.acc2,
                            modifier = Modifier.testTag("fullstack_snippet_chip_$idx")
                        )
                    }
                }

                if (activeSnippet != null) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = pal.bg,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, pal.border, MaterialTheme.shapes.small)
                    ) {
                        Text(
                            text = activeSnippet.code,
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp, lineHeight = 16.sp),
                            color = pal.acc2,
                            modifier = Modifier
                                .padding(10.dp)
                                .horizontalScroll(rememberScrollState())
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(activeSnippet.code))
                                statusBanner = "Copied '${activeSnippet.title}' snippet."
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("fullstack_copy_snippet_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("COPY SNIPPET")
                        }
                        Button(
                            onClick = {
                                if (activeFile != null) {
                                    val updatedContent = activeFile.content.trimEnd() + "\n\n" + activeSnippet.code
                                    projectFiles[safeIndex] = activeFile.copy(content = updatedContent)
                                    statusBanner = "Inserted '${activeSnippet.title}' into ${activeFile.path}."
                                }
                            },
                            enabled = activeFile != null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("fullstack_insert_snippet_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("INSERT INTO FILE")
                        }
                    }
                }
            }
        }
    }

    if (showNewFileDialog) {
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            containerColor = pal.panel,
            title = { Text("Create Project File", color = pal.white) },
            text = {
                OutlinedTextField(
                    value = newFilePathInput,
                    onValueChange = { newFilePathInput = it },
                    label = { Text("Relative File Path (e.g. app/models.py)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleanPath = newFilePathInput.trim().trimStart('/').replace("..", "")
                        if (cleanPath.isNotEmpty() && projectFiles.none { it.path == cleanPath }) {
                            val ext = cleanPath.substringAfterLast('.', "txt").lowercase()
                            projectFiles.add(
                                SvOfflineTools.ScaffoldProjectFile(
                                    path = cleanPath,
                                    language = ext,
                                    content = "// $cleanPath\n"
                                )
                            )
                            activeFileIndex = projectFiles.lastIndex
                            isEditingCode = true
                            statusBanner = "Created $cleanPath"
                        }
                        showNewFileDialog = false
                    }
                ) { Text("CREATE") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) { Text("CANCEL") }
            }
        )
    }

    if (showRenameDialog && activeFile != null) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = pal.panel,
            title = { Text("Rename File", color = pal.white) },
            text = {
                OutlinedTextField(
                    value = renamePathInput,
                    onValueChange = { renamePathInput = it },
                    label = { Text("New Path") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = renamePathInput.trim().trimStart('/').replace("..", "")
                        if (clean.isNotEmpty()) {
                            projectFiles[safeIndex] = activeFile.copy(path = clean)
                            statusBanner = "Renamed to $clean"
                        }
                        showRenameDialog = false
                    }
                ) { Text("RENAME") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("CANCEL") }
            }
        )
    }
}
