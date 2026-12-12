package com.example.system

import com.example.data.local.PairedDeviceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

enum class AutomationActionKind(val label: String) {
    LAUNCH_APP("Launch App"),
    OPEN_SETTINGS("Open Settings"),
    CLICK_TEXT("Tap UI Element"),
    INPUT_TEXT("Enter Text"),
    SCROLL_DOWN("Scroll Forward"),
    SCROLL_UP("Scroll Backward"),
    GLOBAL_BACK("System Back"),
    GLOBAL_HOME("System Home"),
    GLOBAL_RECENTS("Recents"),
    GLOBAL_NOTIFICATIONS("Notification Shade")
}

data class AutomationStep(
    val action: AutomationActionKind,
    val target: String = "",
    val inputValue: String = ""
)

data class AutomationRunResult(
    val completedSteps: Int,
    val totalSteps: Int,
    val success: Boolean,
    val stepLogs: List<String>,
    val summary: String
)

data class CompanionContextSyncPayload(
    val activeModeId: String,
    val activeProject: String,
    val taskCount: Int,
    val emotionalDataIncluded: Boolean = false // Strictly false unless explicitly authorized
)

/**
 * Android Companion Integration Layer & Accessibility Service Manager for Mobile Automation.
 * - Strictly requires user opt-in AccessibilityService + SecurityPermissionManager Level checks.
 * - Provides transparent UI action macros, interactive node inspection, and paired cross-device
 *   task/project context sync (explicitly excluding private emotional records by default).
 */
class AndroidCompanionManager(
    private val deviceController: AndroidDeviceController
) {

    fun inspectMobileUiReadiness(): AccessibilitySnapshot = SvAccessibilityBridge.snapshot.value

    suspend fun executeSingleAutomationStep(
        step: AutomationStep,
        configuredMaxLevel: PermissionLevel
    ): Result<String> = withContext(Dispatchers.Main) {
        val reqLevel = when (step.action) {
            AutomationActionKind.OPEN_SETTINGS -> PermissionLevel.LEVEL_3_ADVANCED
            AutomationActionKind.LAUNCH_APP,
            AutomationActionKind.CLICK_TEXT,
            AutomationActionKind.INPUT_TEXT,
            AutomationActionKind.SCROLL_DOWN,
            AutomationActionKind.SCROLL_UP,
            AutomationActionKind.GLOBAL_BACK,
            AutomationActionKind.GLOBAL_HOME,
            AutomationActionKind.GLOBAL_RECENTS,
            AutomationActionKind.GLOBAL_NOTIFICATIONS -> PermissionLevel.LEVEL_2_NORMAL
        }
        val check = SecurityPermissionManager.evaluate(
            configuredMaxLevel = configuredMaxLevel,
            requiredLevel = reqLevel,
            actionTitle = "Mobile Automation: ${step.action.label}",
            commandPreview = "${step.action.name} ${step.target}".trim()
        )
        if (check is PermissionCheckOutcome.DeniedRevoked) {
            return@withContext Result.failure(IllegalStateException(check.reason))
        }
        if (check is PermissionCheckOutcome.NeedsExplicitApproval) {
            return@withContext Result.failure(IllegalStateException(check.riskReason))
        }

        val requiresAcc = step.action !in setOf(AutomationActionKind.LAUNCH_APP, AutomationActionKind.OPEN_SETTINGS)
        if (requiresAcc && !SvAccessibilityBridge.snapshot.value.connected) {
            return@withContext Result.failure(
                IllegalStateException("SV Accessibility Service is not enabled. Enable it manually in Android Settings > Accessibility.")
            )
        }

        when (step.action) {
            AutomationActionKind.LAUNCH_APP -> deviceController.launchAppByQuery(step.target)
            AutomationActionKind.OPEN_SETTINGS -> deviceController.openSystemSettings(step.target)
            AutomationActionKind.CLICK_TEXT -> {
                val ok = SvAccessibilityBridge.clickNodeByText(step.target)
                if (ok) Result.success("Tapped UI node matching '${step.target}'.")
                else Result.failure(IllegalStateException("No clickable node matching '${step.target}' visible on screen."))
            }
            AutomationActionKind.INPUT_TEXT -> {
                val ok = SvAccessibilityBridge.inputTextIntoNode(step.target, step.inputValue)
                if (ok) Result.success("Entered text into '${step.target.ifBlank { "active field" }}'.")
                else Result.failure(IllegalStateException("No editable input field matching '${step.target}' found."))
            }
            AutomationActionKind.SCROLL_DOWN -> {
                if (SvAccessibilityBridge.scrollWindow(true)) Result.success("Scrolled forward.")
                else Result.failure(IllegalStateException("Current screen has no scrollable container."))
            }
            AutomationActionKind.SCROLL_UP -> {
                if (SvAccessibilityBridge.scrollWindow(false)) Result.success("Scrolled backward.")
                else Result.failure(IllegalStateException("Current screen has no scrollable container."))
            }
            AutomationActionKind.GLOBAL_BACK -> {
                if (SvAccessibilityBridge.performBack()) Result.success("Executed System Back.")
                else Result.failure(IllegalStateException("Global Back failed."))
            }
            AutomationActionKind.GLOBAL_HOME -> {
                if (SvAccessibilityBridge.performHome()) Result.success("Executed System Home.")
                else Result.failure(IllegalStateException("Global Home failed."))
            }
            AutomationActionKind.GLOBAL_RECENTS -> {
                if (SvAccessibilityBridge.performRecents()) Result.success("Opened Recents.")
                else Result.failure(IllegalStateException("Global Recents failed."))
            }
            AutomationActionKind.GLOBAL_NOTIFICATIONS -> {
                if (SvAccessibilityBridge.performNotifications()) Result.success("Expanded Notification Shade.")
                else Result.failure(IllegalStateException("Notification shade global action failed."))
            }
        }
    }

    suspend fun runAutomationSequence(
        steps: List<AutomationStep>,
        configuredMaxLevel: PermissionLevel
    ): AutomationRunResult {
        if (steps.isEmpty()) {
            return AutomationRunResult(0, 0, true, emptyList(), "No automation steps queued.")
        }
        val logs = mutableListOf<String>()
        var done = 0
        for ((idx, step) in steps.withIndex()) {
            val res = executeSingleAutomationStep(step, configuredMaxLevel)
            if (res.isSuccess) {
                done++
                logs += "[${idx + 1}/${steps.size}] OK: ${res.getOrNull()}"
                delay(280L)
            } else {
                val err = res.exceptionOrNull()?.localizedMessage ?: "Step failed"
                logs += "[${idx + 1}/${steps.size}] HALTED: $err"
                return AutomationRunResult(
                    completedSteps = done,
                    totalSteps = steps.size,
                    success = false,
                    stepLogs = logs,
                    summary = "Mobile automation stopped at step ${idx + 1}: $err"
                )
            }
        }
        SvAccessibilityBridge.refreshNow()
        return AutomationRunResult(
            completedSteps = done,
            totalSteps = steps.size,
            success = true,
            stepLogs = logs,
            summary = "Completed $done/${steps.size} mobile automation step(s)."
        )
    }

    /**
     * Synchronizes ONLY non-sensitive project/mode/task context with authorized paired companion hosts.
     * Private emotional disclosures and journals are NEVER included unless explicitly unlocked.
     */
    suspend fun syncProjectContextToAuthorizedCompanion(
        device: PairedDeviceEntity,
        payload: CompanionContextSyncPayload
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(device.authorized) { "Device '${device.name}' authorization is revoked." }
            val cleanBase = device.endpointUrl.trim().trimEnd('/')
            require(cleanBase.isNotEmpty()) { "No companion endpoint configured for '${device.name}'." }
            val json = JSONObject()
                .put("active_mode", payload.activeModeId)
                .put("active_project", payload.activeProject)
                .put("active_task_count", payload.taskCount)
                .put("emotional_records_shared", false) // Hard privacy boundary
                .toString()

            val conn = (URL("$cleanBase/v1/companion/context").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                if (device.authToken.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${device.authToken}")
                }
                doOutput = true
                connectTimeout = 1500
                readTimeout = 3000
            }
            OutputStreamWriter(conn.outputStream).use { it.write(json) }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
            conn.disconnect()
            check(code in 200..299) { "Companion returned HTTP $code" }
            "Synced mode '${payload.activeModeId}' & project '${payload.activeProject}' to ${device.name}. ${body.take(80)}".trim()
        }
    }
}
