package com.example.system

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import java.util.Locale
import kotlin.math.roundToInt

data class InstalledAppEntry(
    val label: String,
    val packageName: String
)

data class HardwareResourceProfile(
    val cpuCores: Int,
    val totalRamGb: Float,
    val availRamGb: Float,
    val freeStorageGb: Float,
    val batteryPct: Int,
    val isCharging: Boolean,
    val networkKind: String,
    val recommendedQuant: String,
    val maxConcurrentModels: Int,
    val cpuOnlyFallback: Boolean,
    val advisoryText: String
)

data class CapabilityStatus(
    val title: String,
    val available: Boolean,
    val statusText: String
)

/**
 * Authorized Android Device & OS Controller using strictly standard Android APIs,
 * explicit user-granted permissions, and Play-compliant Intents.
 */
class AndroidDeviceController(private val context: Context) {

    private val appContext = context.applicationContext
    val intentManager = AndroidIntentManager(appContext)

    fun queryInstalledApps(): List<InstalledAppEntry> = intentManager.queryInstalledApps()

    fun launchAppByQuery(query: String): Result<String> = intentManager.launchAppByQuery(query)

    fun openWebsiteUrl(rawUrl: String): Result<String> = intentManager.openValidatedWebsiteUrl(rawUrl)

    fun openSystemSettings(target: String): Result<String> = intentManager.openSystemSettings(target)

    fun dispatchMediaCommand(action: String): String {
        val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return "AudioManager unavailable."
        return when (action.lowercase()) {
            "play_pause" -> {
                sendMediaKey(am, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                "Dispatched Media Play/Pause."
            }
            "next" -> {
                sendMediaKey(am, KeyEvent.KEYCODE_MEDIA_NEXT)
                "Dispatched Media Next Track."
            }
            "prev", "previous" -> {
                sendMediaKey(am, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                "Dispatched Media Previous Track."
            }
            "vol_up" -> {
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                "Raised media volume."
            }
            "vol_down" -> {
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                "Lowered media volume."
            }
            else -> "Unknown media command: $action"
        }
    }

    private fun sendMediaKey(am: AudioManager, keyCode: Int) {
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    fun collectHardwareProfile(): HardwareResourceProfile {
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamGb = (memInfo.totalMem / (1024f * 1024f * 1024f))
        val availRamGb = (memInfo.availMem / (1024f * 1024f * 1024f))
        val freeStorageGb = (appContext.filesDir.usableSpace / (1024f * 1024f * 1024f))
        val cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)

        val batIntent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
        val batteryPct = if (level >= 0) ((level * 100f) / scale).roundToInt().coerceIn(0, 100) else 100
        val status = batIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val netKind = detectNetworkKind()

        val lowMemory = totalRamGb < 5.5f || availRamGb < 1.5f
        val lowBattery = batteryPct < 20 && !isCharging
        val quant = when {
            lowMemory -> "Q4_K_M / Deterministic AST (Low RAM)"
            totalRamGb >= 10f -> "Q5_K_M or Q8_0 (Remote GPU / High RAM)"
            else -> "Q4_K_M (Balanced)"
        }
        val maxConcurrent = if (lowMemory || lowBattery) 1 else 2
        val advisory = when {
            lowBattery -> "Battery low ($batteryPct%); heavy tasks throttled & single-model concurrency enforced."
            lowMemory -> "Compact RAM (${String.format(Locale.US, "%.1f", totalRamGb)} GB); keeping single-model budget & deterministic fallback."
            else -> "Hardware nominal ($cpuCores cores, ${String.format(Locale.US, "%.1f", availRamGb)} GB free RAM)."
        }

        return HardwareResourceProfile(
            cpuCores = cpuCores,
            totalRamGb = totalRamGb,
            availRamGb = availRamGb,
            freeStorageGb = freeStorageGb,
            batteryPct = batteryPct,
            isCharging = isCharging,
            networkKind = netKind,
            recommendedQuant = quant,
            maxConcurrentModels = maxConcurrent,
            cpuOnlyFallback = true,
            advisoryText = advisory
        )
    }

    fun inspectCapabilityMatrix(): List<CapabilityStatus> {
        val micGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val accConnected = SvAccessibilityBridge.snapshot.value.connected
        val notifConnected = SvNotificationBridge.connected.value

        return listOf(
            CapabilityStatus("Microphone Voice Listener", micGranted, if (micGranted) "Granted" else "Tap Mic to Grant"),
            CapabilityStatus("Android Accessibility UI Control", accConnected, if (accConnected) "Enabled by User" else "Disabled (Manual Opt-in in Settings)"),
            CapabilityStatus("Notification Bridge", notifConnected, if (notifConnected) "Enabled by User" else "Disabled (Manual Opt-in in Settings)"),
            CapabilityStatus("App Launching & Settings Intents", true, "Available (Android PackageManager)"),
            CapabilityStatus("Media Playback Controls", true, "Available (AudioManager KeyEvents)"),
            CapabilityStatus("Authorized Storage Organizer", true, "Available (App Workspace + Picker)"),
            CapabilityStatus("Linux Desktop D-Bus / Terminal / X11", false, "Requires Paired Ubuntu/Linux Companion"),
            CapabilityStatus("Silent Screen Capture / Unrestricted Root / iOS", false, "Unavailable by Android & iOS Security Policy")
        )
    }

    private fun detectNetworkKind(): String {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return "Unknown"
        val net = cm.activeNetwork ?: return "Offline"
        val caps = cm.getNetworkCapabilities(net) ?: return "Offline"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }
    }
}
