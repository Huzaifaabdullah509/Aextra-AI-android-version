package com.example.ui.screens

import android.content.Intent
import java.util.Locale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.TimelineClipEntity
import com.example.ui.CodeGenUiState
import com.example.ui.SqlStudioState
import com.example.ui.components.HoloPanel
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalSvPalette
import com.example.ui.theme.MonoFontFamily

@Composable
fun StudioScreen(
    sqlState: SqlStudioState,
    codeGenState: CodeGenUiState,
    timelineClips: List<TimelineClipEntity>,
    engState: EngineeringStudioState = EngineeringStudioState(),
    routerState: com.example.ai.LocalRouterState = com.example.ai.LocalRouterState(),
    projectMemory: List<com.example.data.local.ProjectMemoryEntity> = emptyList(),
    onSwitchDatabase: (String) -> Unit,
    onCreateDatabase: (String) -> Unit,
    onDeleteDatabase: (String) -> Unit = {},
    onSeedSqlPreset: (String) -> Unit,
    onSelectSqlTable: (String, String) -> Unit,
    onRunSqlQuery: (String) -> Unit,
    onCreateSqlTable: (String, String) -> Unit,
    onDropSelectedSqlTable: () -> Unit,
    onInsertSqlRow: (Map<String, String>) -> Unit,
    onUpdateSqlRow: (String, String, Map<String, String>) -> Unit,
    onDeleteSqlRow: (String, String) -> Unit,
    onGenerateErd: (String) -> Unit,
    onAiDraftSql: (String) -> Unit,
    onGenerateCode: (String, String, String, Boolean) -> Unit,
    onSaveProjectFiles: (String, Map<String, String>) -> Result<String> = { _, _ -> Result.failure(IllegalStateException("Save unavailable")) },
    onAddClip: (String, String, String) -> Unit,
    onUpdateClip: (TimelineClipEntity) -> Unit,
    onDeleteClip: (Long) -> Unit,
    onSelectEngProject: (String) -> Unit = {},
    onCreateEngProject: (String, String) -> Unit = { _, _ -> },
    onRescanEngWorkspace: () -> Unit = {},
    onOpenEngFile: (String) -> Unit = {},
    onRunEngDirective: (String, com.example.engineering.SpecializedCodingAgent?) -> Unit = { _, _ -> },
    onApproveEngPatches: () -> Unit = {},
    onRejectEngPatches: () -> Unit = {},
    onRollbackEngCheckpoint: (String) -> Unit = {},
    onRunEngShell: (String) -> Unit = {},
    onProbeLocalRuntimes: (com.example.ai.LocalRuntimeKind, String) -> Unit = { _, _ -> },
    onSaveRouterConfig: (com.example.ai.LocalRuntimeKind, String, String, String, String, Int, String, Boolean) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onAutoBuildStoryboard: (String, String) -> Unit = { _, _ -> },
    onExportEdl: (List<TimelineClipEntity>, String, String) -> Result<String> = { _, _, _ -> Result.failure(IllegalStateException("EDL unavailable")) },
    onSpeakVoiceOver: (String) -> Unit = {}
) {
    val pal = LocalSvPalette.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("SQLITE STUDIO", "AI DEV", "FULL-STACK", "MEDIA LAB")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.bg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp)
                .align(Alignment.Center)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            // HUD Sub-Navigation Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    val selected = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) pal.pri.copy(alpha = 0.16f) else pal.panel)
                            .border(
                                width = 1.dp,
                                color = if (selected) pal.pri else pal.border,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable { selectedTab = idx }
                            .testTag("studio_tab_${idx}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = TextStyle(
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp
                            ),
                            maxLines = 1,
                            color = if (selected) pal.pri else pal.textDim
                        )
                    }
                }
            }

            when (selectedTab) {
                0 -> SqliteStudioTab(
                    sqlState = sqlState,
                    onSwitchDatabase = onSwitchDatabase,
                    onCreateDatabase = onCreateDatabase,
                    onDeleteDatabase = onDeleteDatabase,
                    onSeedPreset = onSeedSqlPreset,
                    onSelectTable = onSelectSqlTable,
                    onRunQuery = onRunSqlQuery,
                    onCreateTable = onCreateSqlTable,
                    onDropTable = onDropSelectedSqlTable,
                    onInsertRow = onInsertSqlRow,
                    onUpdateRow = onUpdateSqlRow,
                    onDeleteRow = onDeleteSqlRow,
                    onGenerateErd = onGenerateErd,
                    onAiDraftSql = onAiDraftSql
                )
                1 -> EngineeringStudioPanel(
                    engState = engState,
                    routerState = routerState,
                    projectMemory = projectMemory,
                    onSelectProject = onSelectEngProject,
                    onCreateProject = onCreateEngProject,
                    onRescanWorkspace = onRescanEngWorkspace,
                    onOpenFile = onOpenEngFile,
                    onRunDirective = onRunEngDirective,
                    onApprovePatches = onApproveEngPatches,
                    onRejectPatches = onRejectEngPatches,
                    onRollbackCheckpoint = onRollbackEngCheckpoint,
                    onRunShellCommand = onRunEngShell,
                    onProbeLocalRuntimes = onProbeLocalRuntimes,
                    onSaveRouterConfig = onSaveRouterConfig
                )
                2 -> FullStackBuilderTab(
                    codeGenState = codeGenState,
                    onGenerateCode = onGenerateCode,
                    onSaveProjectFiles = onSaveProjectFiles
                )
                else -> MediaTimelineTab(
                    clips = timelineClips,
                    onAddClip = onAddClip,
                    onUpdateClip = onUpdateClip,
                    onDeleteClip = onDeleteClip,
                    onAutoBuildStoryboard = onAutoBuildStoryboard,
                    onExportEdl = onExportEdl,
                    onSpeakVoiceOver = onSpeakVoiceOver
                )
            }
        }
    }
}

@Composable
internal fun HudBadgeButton(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Text(
        text = label,
        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
        color = color,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(horizontal = 7.dp, vertical = 3.dp)
    )
}

@Composable
internal fun HudChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: androidx.compose.ui.graphics.Color? = null
) {
    val pal = LocalSvPalette.current
    val col = accent ?: pal.pri
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) col.copy(alpha = 0.18f) else pal.panel2)
            .border(1.dp, if (selected) col else pal.border, RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Medium),
            color = if (selected) col else pal.textMed,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MediaTimelineTab(
    clips: List<TimelineClipEntity>,
    onAddClip: (String, String, String) -> Unit,
    onUpdateClip: (TimelineClipEntity) -> Unit,
    onDeleteClip: (Long) -> Unit,
    onAutoBuildStoryboard: (String, String) -> Unit,
    onExportEdl: (List<TimelineClipEntity>, String, String) -> Result<String>,
    onSpeakVoiceOver: (String) -> Unit
) {
    val pal = LocalSvPalette.current
    var selectedAspect by remember { mutableStateOf("16:9") }
    var selectedTransition by remember { mutableStateOf("Crossfade") }
    var selectedGrade by remember { mutableStateOf("Obsidian Cyber") }
    var storyboardBrief by remember { mutableStateOf("30s Aextra AI autonomous studio reveal with voice narration") }
    var edlStatus by remember { mutableStateOf<String?>(null) }

    val aspectPresets = listOf("16:9", "9:16 Reels", "1:1 Square")
    val transitions = listOf("Crossfade", "Zoom Cut", "Glitch Swipe", "Clean Cut")
    val grades = listOf("Obsidian Cyber", "Teal & Orange", "Film Matte", "Natural")

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val label = "Clip #${clips.size + 1} (${uri.lastPathSegment?.takeLast(14) ?: "media"})"
            onAddClip(label, uri.toString(), selectedAspect)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            HoloPanel(title = "AUTONOMOUS STORYBOARD & VIDEO STUDIO", code = "${clips.size} CLIPS") {
                OutlinedTextField(
                    value = storyboardBrief,
                    onValueChange = { storyboardBrief = it },
                    label = { Text("Spoken / Text Video Brief") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_storyboard_brief_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    aspectPresets.forEach { preset ->
                        HudChip(
                            label = preset,
                            selected = selectedAspect == preset,
                            accent = pal.acc2,
                            onClick = { selectedAspect = preset }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    transitions.forEach { tr ->
                        HudChip(
                            label = "FX: $tr",
                            selected = selectedTransition == tr,
                            accent = pal.pri,
                            onClick = { selectedTransition = tr }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    grades.forEach { gr ->
                        HudChip(
                            label = "LUT: $gr",
                            selected = selectedGrade == gr,
                            accent = pal.green,
                            onClick = { selectedGrade = gr }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onAutoBuildStoryboard(storyboardBrief, selectedAspect) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("auto_build_storyboard_button")
                    ) {
                        Text("AUTO STORYBOARD")
                    }
                    OutlinedButton(
                        onClick = {
                            val script = clips.joinToString(". ") { it.captionOverlay.ifBlank { it.label } }
                                .ifBlank { storyboardBrief }
                            onSpeakVoiceOver(script)
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Voice-over cue", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("VO CUE")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            mediaPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        modifier = Modifier.testTag("pick_media_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PICK CLIP")
                    }
                    OutlinedButton(
                        onClick = { onAddClip("Title Card #${clips.size + 1}", "", selectedAspect) }
                    ) {
                        Text("+ TITLE")
                    }
                    OutlinedButton(
                        onClick = {
                            val res = onExportEdl(clips, selectedTransition, selectedGrade)
                            edlStatus = res.fold(
                                onSuccess = { "Exported EDL: $it" },
                                onFailure = { "Export error: ${it.localizedMessage}" }
                            )
                        },
                        modifier = Modifier.testTag("export_edl_button")
                    ) {
                        Text("EXPORT EDL")
                    }
                }
                if (edlStatus != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(edlStatus.orEmpty(), style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.green)
                }
            }
        }

        if (clips.isEmpty()) {
            item {
                HoloPanel(title = "TIMELINE TRACK", code = "EMPTY") {
                    Text(
                        text = "Timeline is empty. Pick media from your device or add a title card to start assembling cuts.",
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp),
                        color = pal.textDim
                    )
                }
            }
        }

        items(clips, key = { it.id }) { clip ->
            HoloPanel(title = clip.label.uppercase(), code = clip.aspectPreset) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (clip.uriString.isNotBlank()) {
                        AsyncImage(
                            model = clip.uriString,
                            contentDescription = clip.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(MaterialTheme.shapes.small)
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Speed: ${clip.speedFactor}x · Trim: ${clip.trimStartSec.toInt()}s-${clip.trimEndSec.toInt()}s",
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp),
                            color = pal.pri
                        )
                    }
                    IconButton(onClick = { onUpdateClip(clip.copy(muted = !clip.muted)) }) {
                        Icon(
                            imageVector = if (clip.muted) Icons.Default.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Toggle Clip Audio",
                            tint = if (clip.muted) pal.red else pal.pri
                        )
                    }
                    IconButton(onClick = { onDeleteClip(clip.id) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove Clip", tint = pal.red)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Playback Speed: ${String.format(Locale.US, "%.1fx", clip.speedFactor)}", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.textMed)
                Slider(
                    value = clip.speedFactor,
                    onValueChange = { onUpdateClip(clip.copy(speedFactor = (it * 2f).toInt() / 2f.coerceAtLeast(0.5f))) },
                    valueRange = 0.5f..2.0f,
                    steps = 2
                )
                OutlinedTextField(
                    value = clip.captionOverlay,
                    onValueChange = { onUpdateClip(clip.copy(captionOverlay = it)) },
                    label = { Text("Caption Overlay") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
