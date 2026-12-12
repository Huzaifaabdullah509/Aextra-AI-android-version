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
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.local.AuditLogEntity
import com.example.data.local.BackgroundJobEntity
import com.example.data.local.PairedDeviceEntity
import com.example.data.local.SvPreferences
import com.example.data.local.VoiceCommandLogEntity
import com.example.system.AccessibilitySnapshot
import com.example.system.AdbExecutionOutcome
import com.example.system.AndroidIntentManager
import com.example.system.AppAdapterKind
import com.example.system.BridgedNotification
import com.example.system.CapabilityStatus
import com.example.system.ComputerUseStepResult
import com.example.system.DesktopHostSnapshot
import com.example.system.FileOrganizerReport
import com.example.system.GamingDiagnosticsReport
import com.example.system.HardwareResourceProfile
import com.example.system.InstalledAppEntry
import com.example.system.MediaCaptureState
import com.example.system.PendingPrivilegedOperation
import com.example.system.PermissionLevel
import com.example.ui.components.HoloPanel
import com.example.ui.components.HudDataRow
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalSvPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SvWarning
import com.example.voice.AudioDeviceSummary
import com.example.voice.JarvisVoiceState
import com.example.voice.VoiceLanguageProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SystemOpsUiState(
    val hardwareProfile: HardwareResourceProfile? = null,
    val capabilities: List<CapabilityStatus> = emptyList(),
    val installedApps: List<InstalledAppEntry> = emptyList(),
    val fileReport: FileOrganizerReport? = null,
    val desktopSnapshots: List<DesktopHostSnapshot> = emptyList(),
    val pendingPrivilegedOp: PendingPrivilegedOperation? = null,
    val lastActionStatus: String = "System & Multi-Device Controller Armed",
    val automationLog: List<String> = emptyList(),
    val adbHistory: List<AdbExecutionOutcome> = emptyList()
)

@Composable
fun DeviceOpsScreen(
    preferences: SvPreferences,
    opsState: SystemOpsUiState,
    voiceState: JarvisVoiceState,
    accessibilitySnapshot: AccessibilitySnapshot,
    bridgedNotifications: List<BridgedNotification>,
    pairedDevices: List<PairedDeviceEntity>,
    backgroundJobs: List<BackgroundJobEntity>,
    voiceLogs: List<VoiceCommandLogEntity>,
    auditLogs: List<AuditLogEntity>,
    onRefreshOps: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenSettings: (String) -> Unit,
    onMediaControl: (String) -> Unit,
    onInspectFiles: () -> Unit,
    onOrganizeFiles: () -> Unit,
    onPairDevice: (String, String, String, String, String, Int) -> Unit,
    onToggleDeviceAuth: (PairedDeviceEntity) -> Unit,
    onDeleteDevice: (Long) -> Unit,
    onProbeDevice: (PairedDeviceEntity) -> Unit,
    onApprovePrivilegedOp: () -> Unit,
    onDenyPrivilegedOp: () -> Unit,
    onToggleJobPause: (BackgroundJobEntity) -> Unit,
    onRetryJob: (BackgroundJobEntity) -> Unit,
    onCancelJob: (BackgroundJobEntity) -> Unit,
    onSetVoiceOpsConfig: (String, String, Boolean, Boolean, Float) -> Unit,
    onSetSecurityConfig: (Int, Boolean, Boolean) -> Unit,
    onSelectAudioInput: (AudioDeviceSummary) -> Unit,
    onSelectAudioOutput: (AudioDeviceSummary) -> Unit,
    onAccessibilityGlobalAction: (String) -> Unit,
    onRunMobileAutomationTap: (String) -> Unit = {},
    onRunMobileAutomationTapById: (String) -> Unit = {},
    onRunMobileAutomationInput: (String, String) -> Unit = { _, _ -> },
    onRunMobileAutomationMacro: () -> Unit = {},
    onSyncCompanionContext: (PairedDeviceEntity) -> Unit = {},
    onExecuteAdbShell: (String) -> Unit = {},
    onOpenValidatedUrl: (String) -> Unit = {},
    captureState: MediaCaptureState = MediaCaptureState(),
    lastComputerUseResult: ComputerUseStepResult? = null,
    gamingReport: GamingDiagnosticsReport? = null,
    onExecuteComputerUse: (AppAdapterKind, String, String) -> Unit = { _, _, _ -> },
    onCaptureScreenSnapshot: (Activity?) -> Unit = {},
    onRunGamingDiagnostics: (Int) -> Unit = {},
    onSendCaptureToEditor: (String) -> Unit = {},
    onSetFloatingInterfaceSettings: (Boolean?, Int?, Float?, Boolean?, Boolean?, Boolean?, String?) -> Unit = { _, _, _, _, _, _, _ -> },
    onSyncDesktopOverlay: (PairedDeviceEntity) -> Unit = {},
    onExportDesktopScript: () -> Unit = {}
) {
    val pal = LocalSvPalette.current
    val activity = LocalActivity.current
    var subTab by remember { mutableIntStateOf(0) }
    var showPairDialog by remember { mutableStateOf(false) }

    val subTabs = listOf("DASHBOARD", "APPS & FILES", "JOBS & VOICE", "SECURITY & LOGS", "APP & GAMING")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.bg)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Sub-tab bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            subTabs.forEachIndexed { idx, label ->
                val selected = subTab == idx
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (selected) pal.pri.copy(alpha = 0.16f) else pal.panel)
                        .border(1.dp, if (selected) pal.pri else pal.border, RoundedCornerShape(5.dp))
                        .clickable { subTab = idx }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("ops_subtab_$idx")
                ) {
                    Text(
                        text = label,
                        style = TextStyle(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp
                        ),
                        color = if (selected) pal.pri else pal.textMed
                    )
                }
            }
            IconButton(
                onClick = onRefreshOps,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("ops_refresh_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh System Ops", tint = pal.pri, modifier = Modifier.size(18.dp))
            }
        }

        // Status strip
        Text(
            text = "SYS // ${opsState.lastActionStatus}",
            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
            color = pal.pri,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        // Human Approval Gate Banner (shown globally across sub-tabs when pending)
        opsState.pendingPrivilegedOp?.let { pending ->
            PrivilegedApprovalBanner(
                op = pending,
                onApprove = onApprovePrivilegedOp,
                onDeny = onDenyPrivilegedOp
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (subTab) {
                0 -> OpsDashboardTab(
                    preferences = preferences,
                    opsState = opsState,
                    accessibilitySnapshot = accessibilitySnapshot,
                    bridgedNotifications = bridgedNotifications,
                    pairedDevices = pairedDevices,
                    onOpenSettings = onOpenSettings,
                    onOpenPairDialog = { showPairDialog = true },
                    onToggleDeviceAuth = onToggleDeviceAuth,
                    onDeleteDevice = onDeleteDevice,
                    onProbeDevice = onProbeDevice,
                    onAccessibilityGlobalAction = onAccessibilityGlobalAction,
                    onRunMobileAutomationTap = onRunMobileAutomationTap,
                    onRunMobileAutomationTapById = onRunMobileAutomationTapById,
                    onRunMobileAutomationInput = onRunMobileAutomationInput,
                    onRunMobileAutomationMacro = onRunMobileAutomationMacro,
                    onSyncCompanionContext = onSyncCompanionContext,
                    onSetFloatingInterfaceSettings = onSetFloatingInterfaceSettings,
                    onSyncDesktopOverlay = onSyncDesktopOverlay,
                    onExportDesktopScript = onExportDesktopScript
                )
                1 -> AppsAndFilesTab(
                    opsState = opsState,
                    onLaunchApp = onLaunchApp,
                    onOpenSettings = onOpenSettings,
                    onMediaControl = onMediaControl,
                    onInspectFiles = onInspectFiles,
                    onOrganizeFiles = onOrganizeFiles,
                    onExecuteAdbShell = onExecuteAdbShell,
                    onOpenValidatedUrl = onOpenValidatedUrl
                )
                2 -> JobsAndVoiceTab(
                    backgroundJobs = backgroundJobs,
                    voiceLogs = voiceLogs,
                    onToggleJobPause = onToggleJobPause,
                    onRetryJob = onRetryJob,
                    onCancelJob = onCancelJob
                )
                3 -> SecurityAndLogsTab(
                    preferences = preferences,
                    voiceState = voiceState,
                    auditLogs = auditLogs,
                    onSetVoiceOpsConfig = onSetVoiceOpsConfig,
                    onSetSecurityConfig = onSetSecurityConfig,
                    onSelectAudioInput = onSelectAudioInput,
                    onSelectAudioOutput = onSelectAudioOutput,
                    onRefreshAudio = onRefreshOps
                )
                else -> {
                    ComputerUseAndCapturePanel(
                        captureState = captureState,
                        lastComputerUseResult = lastComputerUseResult,
                        onExecuteComputerUse = onExecuteComputerUse,
                        onCaptureScreenSnapshot = { onCaptureScreenSnapshot(activity) },
                        accessibilitySnapshot = accessibilitySnapshot,
                        onSendCaptureToEditor = onSendCaptureToEditor
                    )
                    GamingAssistantPanel(
                        gamingReport = gamingReport,
                        onRunGamingDiagnostics = onRunGamingDiagnostics
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showPairDialog) {
        PairDeviceDialog(
            onDismiss = { showPairDialog = false },
            onConfirm = { name, type, url, token, env, maxLvl ->
                onPairDevice(name, type, url, token, env, maxLvl)
                showPairDialog = false
            }
        )
    }
}

@Composable
private fun PrivilegedApprovalBanner(
    op: PendingPrivilegedOperation,
    onApprove: () -> Unit,
    onDeny: () -> Unit
) {
    val pal = LocalSvPalette.current
    HoloPanel(title = "CRITICAL PRIVILEGED APPROVAL GATE", code = op.requiredLevel.label) {
        Text(
            text = op.title,
            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
            color = SvWarning
        )
        Spacer(Modifier.height(4.dp))
        HudDataRow("TARGET", op.targetDevice, pal.pri)
        HudDataRow("COMMAND", op.commandPreview, pal.white)
        Text(
            text = op.riskReason,
            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
            color = pal.textMed
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onApprove,
                colors = ButtonDefaults.buttonColors(containerColor = pal.green, contentColor = pal.bg),
                modifier = Modifier
                    .weight(1f)
                    .testTag("approve_privileged_button")
            ) {
                Text("APPROVE & EXECUTE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onDeny,
                modifier = Modifier
                    .weight(1f)
                    .testTag("deny_privileged_button")
            ) {
                Text("DENY", color = pal.red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun OpsDashboardTab(
    preferences: SvPreferences,
    opsState: SystemOpsUiState,
    accessibilitySnapshot: AccessibilitySnapshot,
    bridgedNotifications: List<BridgedNotification>,
    pairedDevices: List<PairedDeviceEntity>,
    onOpenSettings: (String) -> Unit,
    onOpenPairDialog: () -> Unit,
    onToggleDeviceAuth: (PairedDeviceEntity) -> Unit,
    onDeleteDevice: (Long) -> Unit,
    onProbeDevice: (PairedDeviceEntity) -> Unit,
    onAccessibilityGlobalAction: (String) -> Unit,
    onRunMobileAutomationTap: (String) -> Unit,
    onRunMobileAutomationTapById: (String) -> Unit,
    onRunMobileAutomationInput: (String, String) -> Unit,
    onRunMobileAutomationMacro: () -> Unit,
    onSyncCompanionContext: (PairedDeviceEntity) -> Unit,
    onSetFloatingInterfaceSettings: (Boolean?, Int?, Float?, Boolean?, Boolean?, Boolean?, String?) -> Unit,
    onSyncDesktopOverlay: (PairedDeviceEntity) -> Unit,
    onExportDesktopScript: () -> Unit
) {
    val pal = LocalSvPalette.current
    val context = LocalContext.current
    val hw = opsState.hardwareProfile

    HoloPanel(
        title = "HARDWARE & AI RESOURCE ADVISOR",
        code = if (preferences.lowResourceMode) "LOW-RES MODE" else "LOCAL"
    ) {
        if (hw == null) {
            Text("Collecting device telemetry...", color = pal.textDim, fontSize = 11.sp)
        } else {
            HudDataRow("CPU CORES", "${hw.cpuCores} cores")
            HudDataRow(
                "MEMORY (FREE / TOTAL)",
                String.format(Locale.US, "%.2f / %.2f GB", hw.availRamGb, hw.totalRamGb),
                if (hw.availRamGb < 1.5f) SvWarning else pal.green
            )
            HudDataRow("FREE STORAGE", String.format(Locale.US, "%.2f GB", hw.freeStorageGb))
            HudDataRow(
                "BATTERY",
                "${hw.batteryPct}% ${if (hw.isCharging) "(CHARGING)" else ""}",
                if (hw.batteryPct < 20 && !hw.isCharging) pal.red else pal.green
            )
            HudDataRow("NETWORK", hw.networkKind, pal.pri)
            HudDataRow("QUANTIZATION", hw.recommendedQuant, pal.acc2)
            HudDataRow("MAX CONCURRENT MODELS", "${if (preferences.lowResourceMode) 1 else hw.maxConcurrentModels}")
            Spacer(Modifier.height(4.dp))
            Text(
                text = hw.advisoryText,
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                color = pal.textMed
            )
        }
    }

    HoloPanel(
        title = "PAIRED MULTI-DEVICE REGISTRY",
        code = "${pairedDevices.size} HOST(S)",
        headerAction = {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(pal.pri.copy(alpha = 0.16f))
                    .clickable { onOpenPairDialog() }
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                    .testTag("pair_device_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Add, contentDescription = "Pair Device", tint = pal.pri, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(3.dp))
                Text("PAIR", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold), color = pal.pri)
            }
        }
    ) {
        if (pairedDevices.isEmpty()) {
            Text("No external desktop or mobile companion hosts paired.", color = pal.textDim, fontSize = 11.sp)
        } else {
            pairedDevices.forEach { dev ->
                val snap = opsState.desktopSnapshots.firstOrNull { it.deviceName == dev.name }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(pal.panel2)
                        .border(
                            1.dp,
                            if (!dev.authorized) pal.red.copy(alpha = 0.5f) else if (snap?.online == true) pal.green else pal.border,
                            RoundedCornerShape(6.dp)
                        )
                        .padding(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Devices, contentDescription = null, tint = if (dev.authorized) pal.pri else pal.red, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dev.name, color = pal.white, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(
                                "${dev.environmentLabel} · Cap L${dev.maxAllowedLevel}",
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                                color = pal.textDim
                            )
                        }
                        Text(
                            text = if (!dev.authorized) "REVOKED" else if (snap?.online == true) "ONLINE" else "OFFLINE",
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = if (!dev.authorized) pal.red else if (snap?.online == true) pal.green else SvWarning
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = snap?.statusDetail ?: dev.lastStatus,
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                        color = pal.textMed
                    )
                    if (snap?.online == true) {
                        Spacer(Modifier.height(4.dp))
                        HudDataRow(
                            "REMOTE TELEMETRY",
                            "CPU ${snap.cpuPct.toInt()}% · RAM ${snap.ramPct.toInt()}% · DISK ${snap.diskPct.toInt()}%",
                            pal.green
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { onProbeDevice(dev) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("PROBE", fontSize = 10.sp, color = pal.pri)
                        }
                        OutlinedButton(
                            onClick = { onSyncCompanionContext(dev) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("SYNC CTX", fontSize = 10.sp, color = pal.acc2)
                        }
                        OutlinedButton(
                            onClick = { onToggleDeviceAuth(dev) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                if (dev.authorized) "REVOKE" else "ALLOW",
                                fontSize = 10.sp,
                                color = if (dev.authorized) SvWarning else pal.green
                            )
                        }
                        IconButton(onClick = { onDeleteDevice(dev.id) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Remove Device", tint = pal.red, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

    HoloPanel(title = "OS CAPABILITY & HONEST BOUNDARY MATRIX", code = "ANDROID API") {
        opsState.capabilities.forEach { cap ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(cap.title, color = pal.white, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Text(cap.statusText, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp), color = pal.textDim)
                }
                Text(
                    text = if (cap.available) "ACTIVE" else "UNAVAILABLE",
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = if (cap.available) pal.green else SvWarning
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { onOpenSettings("accessibility") }, modifier = Modifier.weight(1f)) {
                Text("ACCESSIBILITY", fontSize = 10.sp, color = pal.pri)
            }
            OutlinedButton(onClick = { onOpenSettings("notifications") }, modifier = Modifier.weight(1f)) {
                Text("NOTIFICATIONS", fontSize = 10.sp, color = pal.pri)
            }
        }
    }

    HoloPanel(
        title = "FLOATING OVERLAY & DESKTOP SHELL",
        code = if (com.example.system.SvFloatingOverlayController.canDrawOverlays(context)) "OVERLAY READY" else "PERM NEEDED"
    ) {
        val overlayPermGranted = com.example.system.SvFloatingOverlayController.canDrawOverlays(context)
        var overlayRunning by remember { mutableStateOf(com.example.ui.SvLiveStateBus.snapshot.value.serviceRunning) }
        var hotkeyDraft by remember(preferences.desktopHotkey) { mutableStateOf(preferences.desktopHotkey) }

        val notifLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { }

        HudDataRow(
            "ANDROID SYSTEM OVERLAY",
            if (overlayPermGranted) "GRANTED" else "REQUIRES SYSTEM_ALERT_WINDOW",
            if (overlayPermGranted) pal.green else SvWarning
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = { com.example.system.SvFloatingOverlayController.openOverlayPermissionSettings(context) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("grant_overlay_permission_button")
            ) {
                Text("OVERLAY SETTINGS", fontSize = 10.sp, color = pal.pri)
            }
            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                        if (!granted) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    if (!overlayPermGranted) {
                        com.example.system.SvFloatingOverlayController.openOverlayPermissionSettings(context)
                    } else if (overlayRunning) {
                        com.example.system.SvFloatingOverlayController.stopOverlay(context)
                        overlayRunning = false
                    } else {
                        overlayRunning = com.example.system.SvFloatingOverlayController.startOverlay(context)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("toggle_system_bubble_button")
            ) {
                Text(
                    text = if (overlayRunning) "STOP BUBBLE" else "START BUBBLE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Desktop Always-on-Top Orb", color = pal.white, fontSize = 11.sp)
            Switch(
                checked = preferences.alwaysOnTopOverlay,
                onCheckedChange = { onSetFloatingInterfaceSettings(null, null, null, null, it, null, null) }
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Click-Through Idle Desktop Orb", color = pal.white, fontSize = 11.sp)
            Switch(
                checked = preferences.clickThroughIdleOrb,
                onCheckedChange = { onSetFloatingInterfaceSettings(null, null, null, null, null, it, null) }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = hotkeyDraft,
                onValueChange = { hotkeyDraft = it },
                label = { Text("Desktop Global Hotkey") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = {
                onSetFloatingInterfaceSettings(null, null, null, null, null, null, hotkeyDraft)
            }) {
                Text("SAVE", fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val firstAuthorizedHost = pairedDevices.firstOrNull { it.authorized }
            OutlinedButton(
                onClick = { firstAuthorizedHost?.let(onSyncDesktopOverlay) },
                enabled = firstAuthorizedHost != null,
                modifier = Modifier.weight(1f)
            ) {
                Text("SYNC DESKTOP TRAY", fontSize = 9.sp, color = pal.pri)
            }
            OutlinedButton(
                onClick = onExportDesktopScript,
                modifier = Modifier
                    .weight(1f)
                    .testTag("export_desktop_companion_button")
            ) {
                Text("EXPORT DESKTOP ORB", fontSize = 9.sp, color = pal.green)
            }
        }
    }

    HoloPanel(
        title = "ANDROID COMPANION & ACCESSIBILITY AUTOMATION",
        code = if (accessibilitySnapshot.connected) "SERVICE LIVE" else "OPT-IN OFF"
    ) {
        var tapQuery by remember { mutableStateOf("") }
        var inputTarget by remember { mutableStateOf("") }
        var inputTextVal by remember { mutableStateOf("") }

        HudDataRow("ACTIVE WINDOW", accessibilitySnapshot.activePackage)
        HudDataRow("INTERACTIVE NODES", "${accessibilitySnapshot.interactiveNodes.size} captured")
        if (accessibilitySnapshot.redactedFieldCount > 0) {
            HudDataRow("PRIVACY REDACTION", "${accessibilitySnapshot.redactedFieldCount} sensitive field(s) hidden", pal.green)
        }
        Text(
            text = "Play-compliant opt-in service: only inspects & automates UI after manual user enablement in Android Settings. Password/OTP fields are redacted automatically.",
            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
            color = pal.textDim
        )
        if (accessibilitySnapshot.interactiveNodes.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            accessibilitySnapshot.interactiveNodes.take(5).forEach { node ->
                val flags = buildList {
                    if (node.clickable) add("TAP")
                    if (node.editable) add("INPUT")
                    if (node.scrollable) add("SCROLL")
                }.joinToString("/")
                val idTag = if (node.viewId.isNotEmpty()) " #${node.viewId}" else ""
                HudDataRow("${node.className} [$flags]$idTag", "${node.label} ${node.boundsSummary}")
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { onAccessibilityGlobalAction("back") }, modifier = Modifier.weight(1f)) { Text("BACK", fontSize = 9.sp) }
            OutlinedButton(onClick = { onAccessibilityGlobalAction("home") }, modifier = Modifier.weight(1f)) { Text("HOME", fontSize = 9.sp) }
            OutlinedButton(onClick = { onAccessibilityGlobalAction("scroll_down") }, modifier = Modifier.weight(1f)) { Text("SCROLL", fontSize = 9.sp) }
            OutlinedButton(onClick = { onAccessibilityGlobalAction("notifications") }, modifier = Modifier.weight(1f)) { Text("SHADE", fontSize = 9.sp) }
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { onAccessibilityGlobalAction("refresh") }, modifier = Modifier.weight(1f)) { Text("REFRESH NODES", fontSize = 9.sp, color = pal.pri) }
            OutlinedButton(onClick = { onAccessibilityGlobalAction("clear") }, modifier = Modifier.weight(1f)) { Text("CLEAR SNAPSHOT", fontSize = 9.sp, color = SvWarning) }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = tapQuery,
                onValueChange = { tapQuery = it },
                label = { Text("Tap node by label or #viewId") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = {
                val q = tapQuery.trim()
                if (q.startsWith("#")) onRunMobileAutomationTapById(q.removePrefix("#"))
                else if (q.isNotEmpty()) onRunMobileAutomationTap(q)
            }) {
                Text("TAP", fontSize = 10.sp, color = pal.pri)
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = inputTarget,
                onValueChange = { inputTarget = it },
                label = { Text("Field hint") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = inputTextVal,
                onValueChange = { inputTextVal = it },
                label = { Text("Text") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = { if (inputTextVal.isNotBlank()) onRunMobileAutomationInput(inputTarget, inputTextVal) }) {
                Text("SET", fontSize = 10.sp, color = pal.green)
            }
        }
        Spacer(Modifier.height(6.dp))
        Button(
            onClick = onRunMobileAutomationMacro,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("run_mobile_automation_button")
        ) {
            Text("VERIFY & RUN SAMPLE MOBILE AUTOMATION SEQUENCE", fontSize = 10.sp)
        }
        if (opsState.automationLog.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            opsState.automationLog.takeLast(4).forEach { line ->
                Text(line, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp), color = pal.green)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "BRIDGED NOTIFICATIONS (${bridgedNotifications.size})",
            style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 10.sp, letterSpacing = 1.sp),
            color = pal.pri
        )
        if (bridgedNotifications.isEmpty()) {
            Text("Enable Notification Listener in Settings to inspect live alerts.", color = pal.textDim, fontSize = 10.sp)
        } else {
            bridgedNotifications.take(4).forEach { n ->
                Text(
                    text = "• [${n.packageName}] ${n.title}: ${n.text}",
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                    color = pal.textMed,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AppsAndFilesTab(
    opsState: SystemOpsUiState,
    onLaunchApp: (String) -> Unit,
    onOpenSettings: (String) -> Unit,
    onMediaControl: (String) -> Unit,
    onInspectFiles: () -> Unit,
    onOrganizeFiles: () -> Unit,
    onExecuteAdbShell: (String) -> Unit,
    onOpenValidatedUrl: (String) -> Unit
) {
    val pal = LocalSvPalette.current
    var appFilter by remember { mutableStateOf("") }
    var adbCmd by remember { mutableStateOf("getprop ro.product.model") }
    var webUrlInput by remember { mutableStateOf("https://developer.android.com") }

    HoloPanel(title = "ADB & SAFE SHELL EXECUTOR", code = "SECURITY GATED") {
        Text(
            text = "Blocks shell metacharacters & protected paths. Runs safe POSIX diagnostics locally; routes privileged ADB commands (`pm`, `dumpsys`, `settings`, `am`) through explicit approval + paired ADB host.",
            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
            color = pal.textDim
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "getprop ro.product.model",
                "uname -a",
                "uptime",
                "cat /proc/meminfo",
                "adb shell pm list packages",
                "adb shell dumpsys battery"
            ).forEach { preset ->
                Text(
                    text = preset,
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                    color = pal.pri,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(pal.panel2)
                        .border(1.dp, pal.border, RoundedCornerShape(4.dp))
                        .clickable { adbCmd = preset }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = adbCmd,
                onValueChange = { adbCmd = it },
                label = { Text("ADB / Shell command") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("adb_shell_input")
            )
            Button(
                onClick = { if (adbCmd.isNotBlank()) onExecuteAdbShell(adbCmd) },
                modifier = Modifier.testTag("execute_adb_shell_button")
            ) {
                Text("RUN", fontSize = 10.sp)
            }
        }
        opsState.adbHistory.firstOrNull()?.let { latest ->
            Spacer(Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.panel2)
                    .border(1.dp, if (latest.success) pal.green.copy(alpha = 0.5f) else pal.red.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .padding(8.dp)
            ) {
                Text(
                    text = "${latest.executionChannel} · exit=${latest.exitCode}",
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = if (latest.success) pal.green else SvWarning
                )
                if (latest.stdout.isNotBlank()) {
                    Text(
                        text = latest.stdout.take(600),
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                        color = pal.white
                    )
                }
                if (latest.stderr.isNotBlank()) {
                    Text(
                        text = latest.stderr.take(300),
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                        color = pal.red
                    )
                }
            }
        }
    }

    HoloPanel(title = "MEDIA PLAYBACK & AUDIO HUD", code = "AUDIOMANAGER") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onMediaControl("prev") }) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "Previous Track", tint = pal.pri)
            }
            IconButton(onClick = { onMediaControl("play_pause") }) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Play/Pause Media", tint = pal.green)
            }
            IconButton(onClick = { onMediaControl("next") }) {
                Icon(Icons.Default.SkipNext, contentDescription = "Next Track", tint = pal.pri)
            }
            IconButton(onClick = { onMediaControl("vol_down") }) {
                Icon(Icons.AutoMirrored.Filled.VolumeDown, contentDescription = "Volume Down", tint = pal.acc2)
            }
            IconButton(onClick = { onMediaControl("vol_up") }) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Volume Up", tint = pal.acc2)
            }
        }
    }

    HoloPanel(title = "ANDROID INTENT & SETTINGS MANAGER", code = "INTENTS") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AndroidIntentManager.supportedSettingsTargets.forEach { target ->
                OutlinedButton(onClick = { onOpenSettings(target.id) }) {
                    Text(target.label, fontSize = 10.sp, color = pal.pri)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = webUrlInput,
                onValueChange = { webUrlInput = it },
                label = { Text("Validated URL (https:// only)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = { if (webUrlInput.isNotBlank()) onOpenValidatedUrl(webUrlInput) }) {
                Text("OPEN", fontSize = 10.sp, color = pal.green)
            }
        }
    }

    HoloPanel(
        title = "AUTHORIZED STORAGE & DUPLICATE SCANNER",
        code = "${opsState.fileReport?.totalFiles ?: 0} FILES"
    ) {
        val report = opsState.fileReport
        if (report != null) {
            Text(
                text = report.summaryText,
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                color = pal.white
            )
            if (report.duplicates.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                report.duplicates.forEach { dup ->
                    Text(
                        text = "DUP [${dup.sha256}] (${dup.sizeBytes}B): ${dup.paths.joinToString(" == ")}",
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                        color = SvWarning
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            report.files.take(8).forEach { f ->
                HudDataRow("${f.category.uppercase()} · ${f.relativePath}", "${f.sizeBytes}B #${f.sha256Short.take(6)}")
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onInspectFiles, modifier = Modifier.weight(1f)) {
                Text("RESCAN", fontSize = 11.sp, color = pal.pri)
            }
            Button(
                onClick = onOrganizeFiles,
                modifier = Modifier
                    .weight(1f)
                    .testTag("organize_files_button")
            ) {
                Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("ORGANIZE & DEDUP", fontSize = 11.sp)
            }
        }
    }

    HoloPanel(title = "INSTALLED APPS LAUNCHER", code = "${opsState.installedApps.size} APPS") {
        OutlinedTextField(
            value = appFilter,
            onValueChange = { appFilter = it },
            label = { Text("Search installed apps...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        val filtered = opsState.installedApps.filter {
            appFilter.isBlank() ||
                appFilter.lowercase() in it.label.lowercase() ||
                appFilter.lowercase() in it.packageName.lowercase()
        }.take(16)
        filtered.forEach { app ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(app.label, color = pal.white, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(app.packageName, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp), color = pal.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(onClick = { onLaunchApp(app.packageName) }) {
                    Text("LAUNCH", fontSize = 10.sp, color = pal.pri)
                }
            }
        }
    }
}

@Composable
private fun JobsAndVoiceTab(
    backgroundJobs: List<BackgroundJobEntity>,
    voiceLogs: List<VoiceCommandLogEntity>,
    onToggleJobPause: (BackgroundJobEntity) -> Unit,
    onRetryJob: (BackgroundJobEntity) -> Unit,
    onCancelJob: (BackgroundJobEntity) -> Unit
) {
    val pal = LocalSvPalette.current
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    HoloPanel(title = "PERSISTENT BACKGROUND TASK QUEUE", code = "${backgroundJobs.size} JOBS") {
        if (backgroundJobs.isEmpty()) {
            Text("No background jobs queued.", color = pal.textDim, fontSize = 11.sp)
        } else {
            backgroundJobs.forEach { job ->
                val stateCol = when (job.state) {
                    "COMPLETED" -> pal.green
                    "RUNNING" -> pal.pri
                    "PAUSED" -> SvWarning
                    "FAILED", "CANCELLED" -> pal.red
                    else -> pal.acc2
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(pal.panel2)
                        .border(1.dp, pal.border, RoundedCornerShape(6.dp))
                        .padding(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(job.title, color = pal.white, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${job.targetDevice} · ${job.priority} · Retries: ${job.retryCount}",
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                                color = pal.textDim
                            )
                        }
                        Text(
                            text = job.state,
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = stateCol
                        )
                    }
                    if (job.state == "RUNNING" || job.state == "PAUSED") {
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { job.progress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (job.errorDetail.isNotBlank()) {
                        Text(job.errorDetail, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp), color = pal.textMed)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (job.state == "RUNNING" || job.state == "PAUSED") {
                            OutlinedButton(onClick = { onToggleJobPause(job) }, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (job.state == "PAUSED") Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (job.state == "PAUSED") "RESUME" else "PAUSE", fontSize = 10.sp)
                            }
                        }
                        if (job.state == "FAILED" || job.state == "CANCELLED") {
                            OutlinedButton(onClick = { onRetryJob(job) }, modifier = Modifier.weight(1f)) {
                                Text("RETRY", fontSize = 10.sp, color = pal.pri)
                            }
                        }
                        if (job.state != "CANCELLED" && job.state != "COMPLETED") {
                            OutlinedButton(onClick = { onCancelJob(job) }, modifier = Modifier.weight(1f)) {
                                Text("CANCEL", fontSize = 10.sp, color = pal.red)
                            }
                        }
                    }
                }
            }
        }
    }

    HoloPanel(title = "VOICE COMMAND LOGS", code = "${voiceLogs.size} ENTRIES") {
        if (voiceLogs.isEmpty()) {
            Text("No voice transcripts logged yet.", color = pal.textDim, fontSize = 11.sp)
        } else {
            voiceLogs.take(20).forEach { log ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .border(1.dp, pal.border.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${log.languageProfile.uppercase()} · ${if (log.wakeMatched) "WAKE OK" else "DIRECT"}",
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = if (log.wakeMatched) pal.green else pal.pri
                        )
                        Text(
                            text = timeFmt.format(Date(log.createdAt)),
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                            color = pal.textDim
                        )
                    }
                    Text("\"${log.transcript}\"", color = pal.white, fontSize = 11.sp)
                    Text("${log.intentTag} -> ${log.outcome}", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp), color = pal.textMed)
                }
            }
        }
    }
}

@Composable
private fun SecurityAndLogsTab(
    preferences: SvPreferences,
    voiceState: JarvisVoiceState,
    auditLogs: List<AuditLogEntity>,
    onSetVoiceOpsConfig: (String, String, Boolean, Boolean, Float) -> Unit,
    onSetSecurityConfig: (Int, Boolean, Boolean) -> Unit,
    onSelectAudioInput: (AudioDeviceSummary) -> Unit,
    onSelectAudioOutput: (AudioDeviceSummary) -> Unit,
    onRefreshAudio: () -> Unit
) {
    val pal = LocalSvPalette.current
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    var wakeInput by remember(preferences.wakeWordPhrase) { mutableStateOf(preferences.wakeWordPhrase) }
    var micSens by remember(preferences.micSensitivity) { mutableFloatStateOf(preferences.micSensitivity) }

    HoloPanel(title = "4-LEVEL PERMISSION CEILING & SAFETY POLICY", code = "L${preferences.maxPermissionLevel}") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Security, contentDescription = null, tint = pal.pri, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("SELECT GLOBAL PERMISSION CAP", style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 10.sp), color = pal.pri)
        }
        Spacer(Modifier.height(6.dp))
        PermissionLevel.entries.forEach { lvl ->
            val selected = preferences.maxPermissionLevel == lvl.rank
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (selected) pal.pri.copy(alpha = 0.14f) else pal.panel2)
                    .border(1.dp, if (selected) pal.pri else pal.border, RoundedCornerShape(5.dp))
                    .clickable {
                        onSetSecurityConfig(lvl.rank, preferences.lowResourceMode, preferences.offlineOnlyMode)
                    }
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("perm_level_${lvl.rank}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(lvl.label, color = if (selected) pal.pri else pal.white, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(lvl.summary, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp), color = pal.textDim)
                }
                if (selected) {
                    Text("ACTIVE", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold), color = pal.green)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Low Resource Optimization Mode", color = pal.white, fontSize = 12.sp)
                Text("Restrict concurrency & favor deterministic offline routing", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp), color = pal.textDim)
            }
            Switch(
                checked = preferences.lowResourceMode,
                onCheckedChange = {
                    onSetSecurityConfig(preferences.maxPermissionLevel, it, preferences.offlineOnlyMode)
                }
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Offline-Only Operation Mode", color = pal.white, fontSize = 12.sp)
                Text("Keep System Ops & Speech offline without cloud chat calls", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp), color = pal.textDim)
            }
            Switch(
                checked = preferences.offlineOnlyMode,
                onCheckedChange = {
                    onSetSecurityConfig(preferences.maxPermissionLevel, preferences.lowResourceMode, it)
                }
            )
        }
    }

    HoloPanel(title = "VOICE ENGINE, LANGUAGES & AUDIO HARDWARE", code = voiceState.languageProfile.id.uppercase()) {
        Text("LANGUAGE RECOGNITION PROFILE (EN / URDU / ROMAN URDU)", style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 9.sp), color = pal.pri)
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VoiceLanguageProfile.entries.forEach { prof ->
                val selected = preferences.voiceLanguageProfile == prof.id
                OutlinedButton(
                    onClick = {
                        onSetVoiceOpsConfig(
                            prof.id,
                            wakeInput,
                            preferences.preferOfflineSpeech,
                            preferences.noiseSuppression,
                            micSens
                        )
                    }
                ) {
                    Text(prof.label, fontSize = 10.sp, color = if (selected) pal.green else pal.textMed)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = wakeInput,
            onValueChange = { wakeInput = it },
            label = { Text("Wake Word Phrase (e.g. hey sv, sv ai)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Prefer Offline On-Device Recognition", color = pal.white, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Switch(
                checked = preferences.preferOfflineSpeech,
                onCheckedChange = {
                    onSetVoiceOpsConfig(preferences.voiceLanguageProfile, wakeInput, it, preferences.noiseSuppression, micSens)
                }
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Noise Gate Suppression", color = pal.white, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Switch(
                checked = preferences.noiseSuppression,
                onCheckedChange = {
                    onSetVoiceOpsConfig(preferences.voiceLanguageProfile, wakeInput, preferences.preferOfflineSpeech, it, micSens)
                }
            )
        }
        Text(
            text = "MIC SENSITIVITY (${String.format(Locale.US, "%.2f", micSens)})",
            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
            color = pal.pri
        )
        Slider(
            value = micSens,
            onValueChange = { micSens = it },
            valueRange = 0.2f..1.0f
        )
        Button(
            onClick = {
                onSetVoiceOpsConfig(
                    preferences.voiceLanguageProfile,
                    wakeInput,
                    preferences.preferOfflineSpeech,
                    preferences.noiseSuppression,
                    micSens
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("APPLY VOICE CONFIGURATION")
        }

        Spacer(Modifier.height(8.dp))
        HudDataRow("ON-DEVICE STT SUPPORT", if (voiceState.onDeviceRecognizerAvailable) "AVAILABLE" else "SYSTEM FALLBACK")
        HudDataRow("ACTIVE INPUT MIC", voiceState.activeInputLabel, pal.pri)
        HudDataRow("ACTIVE SPEAKER", voiceState.activeOutputLabel, pal.acc2)

        if (voiceState.inputDevices.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                voiceState.inputDevices.forEach { dev ->
                    OutlinedButton(onClick = { onSelectAudioInput(dev) }) {
                        Text("MIC: ${dev.name}", fontSize = 9.sp)
                    }
                }
            }
        }
        if (voiceState.outputDevices.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                voiceState.outputDevices.forEach { dev ->
                    OutlinedButton(onClick = { onSelectAudioOutput(dev) }) {
                        Text("OUT: ${dev.name}", fontSize = 9.sp)
                    }
                }
            }
        }
        TextButton(onClick = onRefreshAudio) {
            Text("REFRESH AUDIO HARDWARE LIST", fontSize = 10.sp, color = pal.pri)
        }
    }

    HoloPanel(title = "SECURITY & ACTION AUDIT LOGS", code = "${auditLogs.size} EVENTS") {
        if (auditLogs.isEmpty()) {
            Text("No security or execution events recorded.", color = pal.textDim, fontSize = 11.sp)
        } else {
            auditLogs.take(25).forEach { log ->
                val decCol = when (log.decision) {
                    "ALLOWED" -> pal.green
                    "APPROVED" -> pal.pri
                    "BLOCKED", "DENIED" -> pal.red
                    else -> SvWarning
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .border(1.dp, pal.border.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${log.decision} · L${log.permissionLevel} · ${log.targetDevice}",
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = decCol
                        )
                        Text(
                            text = timeFmt.format(Date(log.createdAt)),
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                            color = pal.textDim
                        )
                    }
                    Text(log.commandSummary, color = pal.white, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    Text("${log.actor}: ${log.detail}", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp), color = pal.textMed)
                }
            }
        }
    }
}

@Composable
private fun PairDeviceDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, Int) -> Unit
) {
    var name by remember { mutableStateOf("Linux Workstation") }
    var deviceType by remember { mutableStateOf("desktop") }
    var url by remember { mutableStateOf("http://127.0.0.1:8765") }
    var token by remember { mutableStateOf("") }
    var env by remember { mutableStateOf("Ubuntu 24.04 · Wayland / X11") }
    var maxLvl by remember { mutableIntStateOf(3) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pair Authorized Device") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Device Name") }, singleLine = true)
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Companion Endpoint URL") }, singleLine = true)
                OutlinedTextField(value = token, onValueChange = { token = it }, label = { Text("Bearer Token (Optional)") }, singleLine = true)
                OutlinedTextField(value = env, onValueChange = { env = it }, label = { Text("OS Environment") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { deviceType = "desktop" }) {
                        Text(if (deviceType == "desktop") "[Desktop]" else "Desktop")
                    }
                    OutlinedButton(onClick = { deviceType = "android" }) {
                        Text(if (deviceType == "android") "[Android]" else "Android")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..4).forEach { lvl ->
                        OutlinedButton(onClick = { maxLvl = lvl }) {
                            Text(if (maxLvl == lvl) "[L$lvl]" else "L$lvl", fontSize = 10.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(name, deviceType, url, token, env, maxLvl) }) {
                Text("PAIR HOST")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL") }
        }
    )
}
