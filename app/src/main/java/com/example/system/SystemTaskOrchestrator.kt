package com.example.system

import com.example.data.local.PairedDeviceEntity

data class SystemIntentPlan(
    val rawCommand: String,
    val targetDevice: String, // "Android" | "Paired Desktop" | "SV Core"
    val actionTag: String,
    val requiredLevel: PermissionLevel,
    val targetPackageOrArg: String,
    val steps: List<String>
)

/**
 * Natural-Language System Intent Parser & Task Planner supporting English, Urdu,
 * and Roman Urdu voice/text directives through SV AI Core.
 */
object SystemTaskOrchestrator {

    fun planFromNaturalLanguage(
        rawCommand: String,
        pairedDevices: List<PairedDeviceEntity>
    ): SystemIntentPlan {
        val text = rawCommand.trim()
        val low = text.lowercase()
        val firstDesktop = pairedDevices.firstOrNull { it.deviceType.equals("desktop", ignoreCase = true) }?.name
            ?: "Ubuntu Desktop (Unpaired)"

        // 1. Phone battery, storage & Android diagnostics ("Phone ki battery aur storage check karo")
        if (listOf("phone ki battery", "battery", "storage check", "phone storage", "device health", "daily system health", "health report").any { it in low }) {
            return SystemIntentPlan(
                rawCommand = text,
                targetDevice = "Android",
                actionTag = "android.health_report",
                requiredLevel = PermissionLevel.LEVEL_1_OBSERVE,
                targetPackageOrArg = "health",
                steps = listOf(
                    "Read Android BatteryManager, ActivityManager RAM & Storage stats",
                    "Inspect hardware-aware AI model budget",
                    "Generate verified health report"
                )
            )
        }

        // 1.5 ADB / Safe Shell Executor ("adb shell ...", "getprop ...", "uname -a")
        if (low.startsWith("adb ") || low.startsWith("getprop") || low.startsWith("uname") || "adb shell" in low) {
            val validation = AdbShellExecutor.validateCommand(text)
            return SystemIntentPlan(
                rawCommand = text,
                targetDevice = if (validation.disposition == AdbCommandDisposition.REQUIRES_PAIRED_ADB_HOST) firstDesktop else "Android",
                actionTag = "adb.shell",
                requiredLevel = validation.requiredLevel,
                targetPackageOrArg = validation.normalizedCommand,
                steps = listOf(
                    "Validate command & block shell metacharacters",
                    "Check SecurityPermissionManager Level ${validation.requiredLevel.rank}",
                    validation.reason
                )
            )
        }

        // 2. Desktop performance & analysis ("Desktop ka performance analyze karo")
        if ("desktop" in low && listOf("performance", "analyze", "cpu", "ram", "status", "check").any { it in low }) {
            return SystemIntentPlan(
                rawCommand = text,
                targetDevice = firstDesktop,
                actionTag = "desktop.performance",
                requiredLevel = PermissionLevel.LEVEL_1_OBSERVE,
                targetPackageOrArg = "telemetry",
                steps = listOf(
                    "Check pairing & authorization for $firstDesktop",
                    "Probe desktop CPU/RAM/Disk/Temp telemetry",
                    "Report verified status or offline notice"
                )
            )
        }

        // 3. Organize Downloads & Duplicate report ("Downloads folder organize karo aur duplicate files ki report do")
        if (listOf("downloads", "organize", "duplicate").any { it in low }) {
            return SystemIntentPlan(
                rawCommand = text,
                targetDevice = "Android",
                actionTag = "files.organize_dedup",
                requiredLevel = PermissionLevel.LEVEL_2_NORMAL,
                targetPackageOrArg = "sv_shared_downloads",
                steps = listOf(
                    "Verify Level 2 permission & protected-folder exclusions",
                    "Categorize authorized workspace files",
                    "Compute SHA-256 hashes & report duplicates"
                )
            )
        }

        // 4. Open browser & check website ("SV AI, browser kholo aur meri website check karo")
        if (listOf("browser", "website").any { it in low }) {
            return SystemIntentPlan(
                rawCommand = text,
                targetDevice = "Android",
                actionTag = "browser.check_site",
                requiredLevel = PermissionLevel.LEVEL_2_NORMAL,
                targetPackageOrArg = extractUrlOrDefault(text),
                steps = listOf(
                    "Validate http/https URL scheme via AndroidIntentManager",
                    "Open Android Browser safely",
                    "Verify rendered output"
                )
            )
        }

        // 5. Open / Launch an Android App or Device Settings ("Chrome kholo", "open wifi settings", "developer options kholo")
        if (listOf("open ", "launch ", "kholo").any { it in low } && "flutter" !in low && "project" !in low) {
            val targetApp = text
                .replace(Regex("(?i)(sv ai[,:]?|please|kholo|open|launch|app|karo)"), "")
                .trim()
                .ifEmpty { "settings" }
            val isSettings = listOf(
                "setting", "wifi", "wi-fi", "bluetooth", "accessibility",
                "display", "sound", "location", "developer", "security", "battery", "storage"
            ).any { it in low }
            return SystemIntentPlan(
                rawCommand = text,
                targetDevice = "Android",
                actionTag = if (isSettings) "android.open_settings" else "android.launch_app",
                requiredLevel = if (isSettings) PermissionLevel.LEVEL_3_ADVANCED else PermissionLevel.LEVEL_2_NORMAL,
                targetPackageOrArg = targetApp,
                steps = listOf(
                    "Verify Level ${if (isSettings) 3 else 2} permission",
                    "Resolve installed app / system settings Intent via AndroidIntentManager",
                    "Launch authorized target cleanly"
                )
            )
        }

        // 6. Media control ("play music", "pause media", "next track", "volume")
        if (listOf("play", "pause", "next track", "previous track", "volume", "music").any { it in low }) {
            val action = when {
                "next" in low -> "next"
                "prev" in low -> "prev"
                "volume up" in low || "awaz barhao" in low -> "vol_up"
                "volume down" in low || "awaz kam" in low -> "vol_down"
                else -> "play_pause"
            }
            return SystemIntentPlan(
                rawCommand = text,
                targetDevice = "Android",
                actionTag = "android.media",
                requiredLevel = PermissionLevel.LEVEL_2_NORMAL,
                targetPackageOrArg = action,
                steps = listOf("Verify Level 2 permission", "Dispatch Android AudioManager media KeyEvent")
            )
        }

        // 7. Install / Privileged / Sudo / Delete ("Is application ko install karo", "sudo ...", "delete ...")
        if (listOf("install", "sudo", "uninstall", "delete", "firewall", "apt ", "systemctl").any { it in low }) {
            val targetHost = if ("sudo" in low || "apt" in low || "systemctl" in low || "firewall" in low) firstDesktop else "Android / Desktop"
            return SystemIntentPlan(
                rawCommand = text,
                targetDevice = targetHost,
                actionTag = "privileged.operation",
                requiredLevel = PermissionLevel.LEVEL_4_CRITICAL,
                targetPackageOrArg = text,
                steps = listOf(
                    "Classify as LEVEL 4 CRITICAL OPERATION",
                    "Pause execution & request explicit human confirmation",
                    "Log approval decision & dispatch only if authorized"
                )
            )
        }

        // 8. Background monitor / download completion alert
        if ("background" in low || "inform karna" in low || "notify" in low || "monitor" in low) {
            return SystemIntentPlan(
                rawCommand = text,
                targetDevice = "SV Core",
                actionTag = "background.watch",
                requiredLevel = PermissionLevel.LEVEL_1_OBSERVE,
                targetPackageOrArg = text,
                steps = listOf(
                    "Queue persistent BackgroundJobEntity",
                    "Monitor telemetry / notification bridge",
                    "Trigger voice & dashboard alert on completion"
                )
            )
        }

        // Fallback: safe observe telemetry or engineering/general command
        return SystemIntentPlan(
            rawCommand = text,
            targetDevice = "SV Core",
            actionTag = "general.ai",
            requiredLevel = PermissionLevel.LEVEL_1_OBSERVE,
            targetPackageOrArg = text,
            steps = listOf("Route through SV Brain & Local Model Router")
        )
    }

    private fun extractUrlOrDefault(text: String): String {
        val m = Regex("https?://\\S+|[a-zA-Z0-9.-]+\\.(?:com|org|net|io|dev|pk)\\S*").find(text)
        return m?.value ?: "https://localhost/"
    }
}
