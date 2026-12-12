package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MiniWindowKind
import com.example.ui.NavRoutes
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalSvPalette
import com.example.ui.theme.MonoFontFamily

data class GlobalPaletteCommand(
    val id: String,
    val title: String,
    val category: String,
    val shortcutHint: String,
    val icon: ImageVector,
    val onExecute: () -> Unit
)

/**
 * Global Quick Command Palette (Ctrl+K / Top Bar / Orb menu) for instant voice,
 * workspace navigation, OS commands, coding agents, creative studio, and all 10 floating mini-windows.
 */
@Composable
fun QuickCommandPaletteOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    onStartVoice: () -> Unit,
    onEnterCompanion: () -> Unit,
    onNavigateToTab: (String) -> Unit,
    onOpenMiniWindow: (MiniWindowKind) -> Unit,
    onSendCommand: (String) -> Unit,
    onCaptureScreen: () -> Unit,
    onLaunchSystemOverlay: () -> Unit
) {
    if (!visible) return
    val pal = LocalSvPalette.current
    var query by remember { mutableStateOf("") }

    BackHandler { onDismiss() }

    val baseCommands = remember(
        onStartVoice, onEnterCompanion, onNavigateToTab, onOpenMiniWindow, onSendCommand, onCaptureScreen, onLaunchSystemOverlay
    ) {
        buildList {
            add(GlobalPaletteCommand("voice", "Start Voice Assistant", "Voice", "Alt+V", Icons.Default.Mic) {
                onDismiss()
                onStartVoice()
            })
            add(GlobalPaletteCommand("companion", "Enter Full-Screen Companion Mode", "Interface", "Ctrl+Shift+C", Icons.Default.Fullscreen) {
                onDismiss()
                onEnterCompanion()
            })
            add(GlobalPaletteCommand("gen_image", "Generate Image Concept", "Creative", "Art", Icons.Default.Brush) {
                onDismiss()
                onNavigateToTab(NavRoutes.CREATIVE)
                onSendCommand("Generate a futuristic glowing hologram crest image")
            })
            add(GlobalPaletteCommand("video_edit", "Start Video Editing & Storyboard", "Studio", "Studio", Icons.Default.Videocam) {
                onDismiss()
                onNavigateToTab(NavRoutes.STUDIO)
                onSendCommand("Build a 16:9 product showcase video storyboard")
            })
            add(GlobalPaletteCommand("create_app", "Create Full-Stack Application", "Engineering", "Build", Icons.Default.AutoAwesome) {
                onDismiss()
                onNavigateToTab(NavRoutes.STUDIO)
                onSendCommand("Build a FastAPI + SQLite REST app with CRUD endpoints and tests")
            })
            add(GlobalPaletteCommand("coding_agent", "Run Coding Agent Workspace Scan", "Engineering", "Dev", Icons.Default.Build) {
                onDismiss()
                onNavigateToTab(NavRoutes.STUDIO)
                onSendCommand("Aextra AI, analyze this entire repository")
            })
            add(GlobalPaletteCommand("capture_ss", "Capture HUD Screenshot & Inspect UI", "Capture", "Ops", Icons.Default.CameraAlt) {
                onDismiss()
                onCaptureScreen()
            })
            add(GlobalPaletteCommand("sys_perf", "Check System & Gaming Performance", "System", "Ops", Icons.Default.Devices) {
                onDismiss()
                onSendCommand("Check 90 FPS gaming headroom and phone battery storage status")
            })
            add(GlobalPaletteCommand("sys_overlay", "Toggle Android System Floating Bubble", "Android", "Overlay", Icons.Default.Bolt) {
                onDismiss()
                onLaunchSystemOverlay()
            })
            MiniWindowKind.entries.forEach { winKind ->
                add(
                    GlobalPaletteCommand(
                        id = "win_${winKind.name.lowercase()}",
                        title = "Open Floating Window: ${winKind.title}",
                        category = "Mini-Window",
                        shortcutHint = winKind.shortTag,
                        icon = Icons.Default.Apps
                    ) {
                        onDismiss()
                        onOpenMiniWindow(winKind)
                    }
                )
            }
        }
    }

    val filtered = remember(query, baseCommands) {
        val q = query.trim().lowercase()
        if (q.isBlank()) baseCommands
        else baseCommands.filter {
            it.title.lowercase().contains(q) || it.category.lowercase().contains(q)
        }
    }

    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable { onDismiss() }
                .padding(horizontal = 16.dp, vertical = 48.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .clickable(enabled = false) { }
                    .testTag("quick_command_palette"),
                shape = RoundedCornerShape(16.dp),
                color = pal.panel,
                border = androidx.compose.foundation.BorderStroke(1.2.dp, pal.pri.copy(alpha = 0.7f)),
                tonalElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "QUICK COMMAND PALETTE  ·  CTRL+K",
                            style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.2.sp),
                            color = pal.pri
                        )
                        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close Palette", tint = pal.textMed, modifier = Modifier.size(18.dp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Search command or type AI directive...", fontSize = 11.sp) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    if (filtered.isNotEmpty() && query.isBlank()) {
                                        filtered.first().onExecute()
                                    } else if (query.isNotBlank()) {
                                        onDismiss()
                                        onSendCommand(query)
                                    }
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("palette_search_input")
                        )
                        IconButton(
                            onClick = {
                                onDismiss()
                                onStartVoice()
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(pal.green.copy(alpha = 0.16f))
                                .border(1.dp, pal.green, RoundedCornerShape(8.dp))
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = "Voice Search", tint = pal.green, modifier = Modifier.size(20.dp))
                        }
                    }

                    if (query.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(pal.pri.copy(alpha = 0.15f))
                                .border(1.dp, pal.pri, RoundedCornerShape(8.dp))
                                .clickable {
                                    onDismiss()
                                    onSendCommand(query)
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Execute prompt", tint = pal.pri, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Run Autonomous Directive: \"$query\"",
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                color = pal.white,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(filtered, key = { it.id }) { cmd ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(pal.panel2)
                                    .clickable { cmd.onExecute() }
                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                                    .testTag("palette_cmd_${cmd.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(cmd.icon, contentDescription = cmd.title, tint = pal.pri, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cmd.title,
                                        style = TextStyle(fontFamily = MonoFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp),
                                        color = pal.white,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = cmd.category,
                                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                                        color = pal.textDim
                                    )
                                }
                                Text(
                                    text = cmd.shortcutHint,
                                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                                    color = pal.acc2
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
