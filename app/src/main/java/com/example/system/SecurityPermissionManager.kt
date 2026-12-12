package com.example.system

enum class PermissionLevel(val rank: Int, val label: String, val summary: String) {
    LEVEL_1_OBSERVE(1, "LEVEL 1 · OBSERVE", "Read telemetry, status, logs & authorized files"),
    LEVEL_2_NORMAL(2, "LEVEL 2 · NORMAL CONTROL", "Launch apps, UI nav, edit workspace files, media"),
    LEVEL_3_ADVANCED(3, "LEVEL 3 · ADVANCED CONTROL", "Settings, package install/audit, services, desktop tasks"),
    LEVEL_4_CRITICAL(4, "LEVEL 4 · CRITICAL APPROVAL", "Privileged/sudo, delete, firewall, external publish");

    companion object {
        fun fromRank(rank: Int): PermissionLevel = entries.firstOrNull { it.rank == rank } ?: LEVEL_2_NORMAL
    }
}

sealed interface PermissionCheckOutcome {
    data class Allowed(val requiredLevel: PermissionLevel) : PermissionCheckOutcome
    data class NeedsExplicitApproval(
        val requiredLevel: PermissionLevel,
        val actionTitle: String,
        val commandPreview: String,
        val riskReason: String
    ) : PermissionCheckOutcome
    data class DeniedRevoked(val reason: String) : PermissionCheckOutcome
}

data class PendingPrivilegedOperation(
    val id: String,
    val title: String,
    val targetDevice: String,
    val requiredLevel: PermissionLevel,
    val commandPreview: String,
    val riskReason: String,
    val actionTag: String,
    val payload: String
)

/**
 * Central Security & Permission Gatekeeper through which ALL agents and device commands pass.
 * Enforces configured ceiling levels, device revocation, protected directories, and Level 4 human sign-off.
 */
object SecurityPermissionManager {

    private val protectedPrefixes = listOf("/system", "/etc", "/boot", "/root", "/sbin", "/proc", "~/.ssh")
    private val criticalKeywords = listOf(
        "sudo", "su ", "rm -rf", "mkfs", "fdisk", "parted", "dd ", "iptables",
        "ufw disable", "chmod 777", "apt remove", "apt purge", "systemctl disable",
        "format ", "factory reset", "shutdown", "reboot", "install app", "uninstall"
    )

    fun requiredLevelForAction(actionTag: String, rawCommand: String): PermissionLevel {
        val low = "${actionTag.lowercase()} ${rawCommand.lowercase()}"
        return when {
            criticalKeywords.any { it in low } || "delete" in low || "publish" in low -> PermissionLevel.LEVEL_4_CRITICAL
            listOf("install", "service", "systemctl", "apt ", "settings", "adb ", "firewall", "network config", "deploy").any { it in low } ->
                PermissionLevel.LEVEL_3_ADVANCED
            listOf("launch", "open", "organize", "create", "edit", "write", "click", "media", "transfer", "fix").any { it in low } ->
                PermissionLevel.LEVEL_2_NORMAL
            else -> PermissionLevel.LEVEL_1_OBSERVE
        }
    }

    fun isProtectedPath(path: String): Boolean {
        val clean = path.trim().lowercase()
        return protectedPrefixes.any { clean.startsWith(it) } ||
            ".ssh" in clean || ".env" in clean || "keystore" in clean
    }

    fun evaluate(
        configuredMaxLevel: PermissionLevel,
        requiredLevel: PermissionLevel,
        actionTitle: String,
        commandPreview: String,
        targetDeviceAuthorized: Boolean = true,
        deviceMaxLevel: PermissionLevel = PermissionLevel.LEVEL_4_CRITICAL
    ): PermissionCheckOutcome {
        if (!targetDeviceAuthorized) {
            return PermissionCheckOutcome.DeniedRevoked(
                "Target device authorization is revoked or disconnected. Re-authorize in Ops > Security."
            )
        }
        if (isProtectedPath(commandPreview)) {
            return PermissionCheckOutcome.DeniedRevoked(
                "Protected folder or credential path blocked by SV Security Policy ($commandPreview)."
            )
        }
        if (requiredLevel.rank > configuredMaxLevel.rank) {
            return PermissionCheckOutcome.DeniedRevoked(
                "Action requires ${requiredLevel.label}, but system cap is ${configuredMaxLevel.label}."
            )
        }
        if (requiredLevel.rank > deviceMaxLevel.rank) {
            return PermissionCheckOutcome.DeniedRevoked(
                "Paired device limit is ${deviceMaxLevel.label}; requested ${requiredLevel.label} is denied."
            )
        }
        if (requiredLevel == PermissionLevel.LEVEL_4_CRITICAL || requiredLevel == PermissionLevel.LEVEL_3_ADVANCED && "install" in actionTitle.lowercase()) {
            return PermissionCheckOutcome.NeedsExplicitApproval(
                requiredLevel = requiredLevel,
                actionTitle = actionTitle,
                commandPreview = commandPreview,
                riskReason = "Privileged or state-altering operation requires explicit user approval."
            )
        }
        return PermissionCheckOutcome.Allowed(requiredLevel)
    }
}
