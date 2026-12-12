package com.example.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings

data class SettingsTargetOption(
    val id: String,
    val label: String,
    val action: String
)

/**
 * Play-policy-compliant Android Intent Manager for safe app launching, device settings control,
 * and scheme-validated external Intents.
 */
class AndroidIntentManager(private val context: Context) {

    private val appContext = context.applicationContext

    companion object {
        val supportedSettingsTargets: List<SettingsTargetOption> = listOf(
            SettingsTargetOption("wifi", "Wi-Fi", Settings.ACTION_WIFI_SETTINGS),
            SettingsTargetOption("bluetooth", "Bluetooth", Settings.ACTION_BLUETOOTH_SETTINGS),
            SettingsTargetOption("battery", "Battery", Settings.ACTION_BATTERY_SAVER_SETTINGS),
            SettingsTargetOption("storage", "Storage", Settings.ACTION_INTERNAL_STORAGE_SETTINGS),
            SettingsTargetOption("display", "Display", Settings.ACTION_DISPLAY_SETTINGS),
            SettingsTargetOption("sound", "Sound", Settings.ACTION_SOUND_SETTINGS),
            SettingsTargetOption("location", "Location", Settings.ACTION_LOCATION_SOURCE_SETTINGS),
            SettingsTargetOption("security", "Security", Settings.ACTION_SECURITY_SETTINGS),
            SettingsTargetOption("developer", "Developer", Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS),
            SettingsTargetOption("accessibility", "Accessibility", Settings.ACTION_ACCESSIBILITY_SETTINGS),
            SettingsTargetOption("notifications", "Notifications", Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
            SettingsTargetOption("app", "App Details", Settings.ACTION_APPLICATION_DETAILS_SETTINGS),
            SettingsTargetOption("main", "All Settings", Settings.ACTION_SETTINGS)
        )

        /**
         * Validates web URLs and rejects unsafe schemes (`javascript:`, `file://`, `intent://`, `content://`).
         */
        fun validateWebUrl(rawUrl: String): Result<String> = runCatching {
            val trimmed = rawUrl.trim()
            require(trimmed.isNotEmpty()) { "URL cannot be blank." }
            val lower = trimmed.lowercase()
            val forbiddenSchemes = listOf("javascript:", "file:", "content:", "intent:", "data:", "vbscript:")
            require(forbiddenSchemes.none { lower.startsWith(it) }) {
                "Blocked unsafe URI scheme in '$trimmed'. Only http:// and https:// are allowed."
            }
            val normalized = if (lower.startsWith("http://") || lower.startsWith("https://")) trimmed else "https://$trimmed"
            require(!normalized.contains(' ') && !normalized.contains('\n')) {
                "Invalid whitespace in URL."
            }
            normalized
        }

        fun resolveSettingsAction(target: String): SettingsTargetOption {
            val clean = target.trim().lowercase()
            return when {
                "wifi" in clean || "wi-fi" in clean -> supportedSettingsTargets.first { it.id == "wifi" }
                "bluetooth" in clean || "bt" == clean -> supportedSettingsTargets.first { it.id == "bluetooth" }
                "battery" in clean -> supportedSettingsTargets.first { it.id == "battery" }
                "storage" in clean -> supportedSettingsTargets.first { it.id == "storage" }
                "display" in clean || "brightness" in clean -> supportedSettingsTargets.first { it.id == "display" }
                "sound" in clean || "volume" in clean || "audio" in clean -> supportedSettingsTargets.first { it.id == "sound" }
                "location" in clean || "gps" in clean -> supportedSettingsTargets.first { it.id == "location" }
                "security" in clean || "privacy" in clean -> supportedSettingsTargets.first { it.id == "security" }
                "developer" in clean || "adb" in clean || "usb debug" in clean -> supportedSettingsTargets.first { it.id == "developer" }
                "accessibility" in clean -> supportedSettingsTargets.first { it.id == "accessibility" }
                "notification" in clean -> supportedSettingsTargets.first { it.id == "notifications" }
                "app" == clean || "app_details" in clean || "perms" in clean -> supportedSettingsTargets.first { it.id == "app" }
                else -> supportedSettingsTargets.first { it.id == "main" }
            }
        }
    }

    fun queryInstalledApps(): List<InstalledAppEntry> {
        val pm = appContext.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return resolved
            .map { info ->
                InstalledAppEntry(
                    label = info.loadLabel(pm)?.toString().orEmpty().ifBlank { info.activityInfo.packageName },
                    packageName = info.activityInfo.packageName
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun launchAppByQuery(query: String): Result<String> = runCatching {
        val clean = query.trim().lowercase()
        require(clean.isNotEmpty()) { "Specify an app name or package name to launch." }
        val apps = queryInstalledApps()
        val match = apps.firstOrNull { it.label.lowercase() == clean || it.packageName.lowercase() == clean }
            ?: apps.firstOrNull { clean in it.label.lowercase() || clean in it.packageName.lowercase() }
            ?: error("No launchable app matching '$query' found.")
        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(match.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ?: error("Launch intent unavailable for ${match.packageName}.")
        appContext.startActivity(launchIntent)
        "Launched ${match.label} (${match.packageName})."
    }

    fun openSystemSettings(target: String): Result<String> = runCatching {
        val option = resolveSettingsAction(target)
        val intent = Intent(option.action).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (option.action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS) {
                data = Uri.fromParts("package", appContext.packageName, null)
            }
        }
        val handler = intent.resolveActivity(appContext.packageManager)
        require(handler != null) { "Settings screen '${option.label}' is unavailable on this device." }
        appContext.startActivity(intent)
        "Opened Android ${option.label} Settings."
    }

    fun openValidatedWebsiteUrl(rawUrl: String): Result<String> = runCatching {
        val validated = validateWebUrl(rawUrl).getOrThrow()
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(validated)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
        "Launched safe browser Intent for $validated."
    }

    fun dispatchSafeShareText(text: String, title: String = "Share from SV AI"): Result<String> = runCatching {
        val clean = text.trim()
        require(clean.isNotEmpty()) { "Share text cannot be empty." }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, clean)
        }
        val chooser = Intent.createChooser(sendIntent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(chooser)
        "Opened Android Share sheet safely."
    }

    fun openDeviceAlarms(): Result<String> = runCatching {
        val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val handler = intent.resolveActivity(appContext.packageManager)
        require(handler != null) { "No Clock / Alarms app available on this device." }
        appContext.startActivity(intent)
        "Opened Device Alarms via Android Intent."
    }
}
