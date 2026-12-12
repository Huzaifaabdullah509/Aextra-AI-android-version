package com.example.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.system.AccessibilitySnapshot
import com.example.system.AppAdapterKind
import com.example.system.ComputerUseStepResult
import com.example.system.GamingAssistantEngine
import com.example.system.GamingDiagnosticsReport
import com.example.system.MediaCaptureState
import com.example.ui.components.HoloPanel
import com.example.ui.components.HudDataRow
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalSvPalette
import com.example.ui.theme.MonoFontFamily
import java.io.File
import java.util.Locale

@Composable
fun ComputerUseAndCapturePanel(
    captureState: MediaCaptureState,
    lastComputerUseResult: ComputerUseStepResult?,
    onExecuteComputerUse: (AppAdapterKind, String, String) -> Unit,
    onCaptureScreenSnapshot: () -> Unit,
    accessibilitySnapshot: AccessibilitySnapshot = AccessibilitySnapshot(),
    onSendCaptureToEditor: (String) -> Unit = {}
) {
    val pal = LocalSvPalette.current
    var selectedAdapter by remember { mutableStateOf(AppAdapterKind.ANDROID_UI) }
    var selectedAction by remember(selectedAdapter) {
        mutableStateOf(selectedAdapter.sampleActions.first())
    }
    var targetNodeOrArg by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HoloPanel(title = "APPLICATION ADAPTERS & COMPUTER USE", code = "FALLBACK ENGINE") {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppAdapterKind.entries.forEach { adapter ->
                    val sel = selectedAdapter == adapter
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (sel) pal.pri.copy(alpha = 0.16f) else pal.panel2)
                            .border(1.dp, if (sel) pal.pri else pal.border, RoundedCornerShape(4.dp))
                            .clickable { selectedAdapter = adapter }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = adapter.label,
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                            color = if (sel) pal.pri else pal.textMed
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Method: ${selectedAdapter.preferredMethod}",
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                color = pal.textDim
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                selectedAdapter.sampleActions.forEach { act ->
                    val sel = selectedAction == act
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (sel) pal.acc2.copy(alpha = 0.16f) else pal.panel2)
                            .border(1.dp, if (sel) pal.acc2 else pal.border, RoundedCornerShape(4.dp))
                            .clickable { selectedAction = act }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = act,
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                            color = if (sel) pal.acc2 else pal.textMed
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = targetNodeOrArg,
                onValueChange = { targetNodeOrArg = it },
                label = { Text("Target Node Text, ViewId, or URL (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { onExecuteComputerUse(selectedAdapter, selectedAction, targetNodeOrArg) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("execute_computer_use_button")
            ) {
                Icon(Icons.Default.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("RUN ADAPTER WITH FALLBACK")
            }

            if (lastComputerUseResult != null) {
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pal.panel2, RoundedCornerShape(5.dp))
                        .border(1.dp, if (lastComputerUseResult.success) pal.green else pal.red, RoundedCornerShape(5.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "${lastComputerUseResult.methodUsed} · ${if (lastComputerUseResult.success) "VERIFIED" else "FALLBACK NEEDED"}",
                        style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp),
                        color = if (lastComputerUseResult.success) pal.green else pal.red
                    )
                    Text(
                        text = "Chain: ${lastComputerUseResult.fallbackChain.joinToString(" -> ")}",
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                        color = pal.textDim
                    )
                    Text(lastComputerUseResult.detail, style = TextStyle(fontSize = 11.sp), color = pal.white)
                    if (lastComputerUseResult.detectedDialogOrError != null) {
                        Text(
                            text = "ALERT: ${lastComputerUseResult.detectedDialogOrError}",
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                            color = pal.red
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.panel2, RoundedCornerShape(5.dp))
                    .border(1.dp, pal.border, RoundedCornerShape(5.dp))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "LIVE SCREEN TREE · ${if (accessibilitySnapshot.connected) accessibilitySnapshot.activePackage else "OPT-IN STANDBY"}",
                    style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp),
                    color = if (accessibilitySnapshot.connected) pal.green else pal.textDim
                )
                Text(
                    text = "Interactive Nodes: ${accessibilitySnapshot.interactiveNodes.size} · Visible Labels: ${accessibilitySnapshot.visibleLabels.take(5).joinToString(", ").ifEmpty { "Enable Accessibility in Dashboard" }}",
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                    color = pal.textMed,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        HoloPanel(
            title = "MEDIA & SCREEN CAPTURE (VISIBLE CONSENT)",
            code = if (captureState.isCapturingScreenshot || captureState.isRecordingMic || captureState.isRecordingScreen) "LIVE REC" else "STANDBY"
        ) {
            Text(
                text = "Captures respect OS permissions with visible indicators—sensors are never activated silently.",
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                color = pal.textDim
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onCaptureScreenSnapshot,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("capture_screen_snapshot_button")
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("CAPTURE HUD SCREENSHOT PNG")
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = captureState.lastCaptureStatus,
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                color = pal.pri
            )
            if (captureState.savedCaptures.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "CAPTURE GALLERY (${captureState.savedCaptures.size})",
                    style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp),
                    color = pal.green
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    captureState.savedCaptures.take(6).forEach { path ->
                        val file = File(path)
                        Column(
                            modifier = Modifier
                                .width(126.dp)
                                .background(pal.panel2, RoundedCornerShape(6.dp))
                                .border(1.dp, pal.border, RoundedCornerShape(6.dp))
                                .padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            AsyncImage(
                                model = file,
                                contentDescription = "Captured HUD screenshot ${file.name}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Text(
                                text = file.name,
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 8.sp),
                                color = pal.textMed,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            OutlinedButton(
                                onClick = { onSendCaptureToEditor(path) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("ENHANCE", fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GamingAssistantPanel(
    gamingReport: GamingDiagnosticsReport?,
    onRunGamingDiagnostics: (Int) -> Unit
) {
    val pal = LocalSvPalette.current
    var targetFps by remember { mutableIntStateOf(60) }
    var selectedPresetIdx by remember { mutableIntStateOf(0) }
    val preset = GamingAssistantEngine.presets.getOrElse(selectedPresetIdx) { GamingAssistantEngine.presets.first() }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HoloPanel(title = "GAMING PERFORMANCE & LATENCY ASSISTANT", code = "$targetFps FPS") {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(60, 90, 120).forEach { fps ->
                    val sel = targetFps == fps
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (sel) pal.pri.copy(alpha = 0.16f) else pal.panel2)
                            .border(1.dp, if (sel) pal.pri else pal.border, RoundedCornerShape(4.dp))
                            .clickable { targetFps = fps }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("$fps FPS", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = if (sel) pal.pri else pal.textMed)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { onRunGamingDiagnostics(targetFps) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("run_gaming_diagnostics_button")
            ) {
                Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("DIAGNOSE FPS, RAM & NETWORK PING")
            }

            if (gamingReport != null) {
                Spacer(Modifier.height(10.dp))
                HudDataRow("Headroom Score", "${gamingReport.estimatedHeadroomPct}%")
                LinearProgressIndicator(
                    progress = { (gamingReport.estimatedHeadroomPct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp)
                )
                Spacer(Modifier.height(6.dp))
                HudDataRow("Network Latency", gamingReport.latencyQuality)
                HudDataRow("Free RAM", String.format(Locale.US, "%.2f GB", gamingReport.memoryHeadroomGb))
                Spacer(Modifier.height(4.dp))
                Text(gamingReport.thermalAdvisory, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.pri)
                Spacer(Modifier.height(6.dp))
                gamingReport.recommendedSettings.forEach { rec ->
                    Text("• $rec", style = TextStyle(fontSize = 11.sp), color = pal.white)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = gamingReport.fairPlayComplianceNote,
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                    color = pal.green
                )
            }
        }

        HoloPanel(title = "CONTROLLER & INPUT PROFILES", code = "FAIR PLAY") {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GamingAssistantEngine.presets.forEachIndexed { idx, p ->
                    val sel = selectedPresetIdx == idx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (sel) pal.acc2.copy(alpha = 0.16f) else pal.panel2)
                            .border(1.dp, if (sel) pal.acc2 else pal.border, RoundedCornerShape(4.dp))
                            .clickable { selectedPresetIdx = idx }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Gamepad, contentDescription = null, tint = if (sel) pal.acc2 else pal.textDim, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(p.title, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = if (sel) pal.acc2 else pal.textMed)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(preset.summary, style = TextStyle(fontSize = 11.sp), color = pal.textMed)
            Spacer(Modifier.height(6.dp))
            preset.bindings.forEach { (key, action) ->
                HudDataRow(key, action)
            }
        }
    }
}
