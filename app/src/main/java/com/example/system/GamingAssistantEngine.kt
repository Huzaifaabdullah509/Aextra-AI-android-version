package com.example.system

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Locale

data class ControllerPreset(
    val id: String,
    val title: String,
    val summary: String,
    val bindings: Map<String, String>
)

data class GamingDiagnosticsReport(
    val targetFps: Int,
    val estimatedHeadroomPct: Int,
    val thermalAdvisory: String,
    val memoryHeadroomGb: Float,
    val latencyMs: Long,
    val latencyQuality: String,
    val recommendedSettings: List<String>,
    val fairPlayComplianceNote: String
)

/**
 * Legitimate Gaming Assistant Engine:
 * - Real hardware/RAM/thermal/latency diagnostics
 * - Graphics & background hygiene advisories
 * - Controller & keyboard ergonomic presets
 * - Strictly complies with anti-cheat and fair-play rules (zero memory hooks/automation exploits).
 */
object GamingAssistantEngine {

    val presets: List<ControllerPreset> = listOf(
        ControllerPreset(
            id = "fps_tactical",
            title = "FPS Tactical",
            summary = "Low-deadzone aim + instant tactical crouch/ping layout",
            bindings = mapOf(
                "L2 / Right-Click" to "Aim Down Sights (Hold)",
                "R2 / Left-Click" to "Fire",
                "R3 / C" to "Crouch / Slide",
                "D-Pad Up / G" to "Tactical Ping"
            )
        ),
        ControllerPreset(
            id = "moba_precision",
            title = "MOBA Quick-Cast",
            summary = "Clean QWER/Ability bumper layout + camera recenter",
            bindings = mapOf(
                "X / Q" to "Primary Skill",
                "Y / W" to "Utility Skill",
                "B / E" to "Dash / Mobility",
                "RB / R" to "Ultimate Ability"
            )
        ),
        ControllerPreset(
            id = "racing_analog",
            title = "Racing Analog",
            summary = "Linear throttle/brake curves + paddle shift ergonomics",
            bindings = mapOf(
                "RT / Up" to "Progressive Throttle",
                "LT / Down" to "ABS Brake",
                "LB / A" to "Downshift",
                "RB / D" to "Upshift"
            )
        ),
        ControllerPreset(
            id = "handheld_battery",
            title = "Handheld Eco",
            summary = "60 FPS cap preset to minimize battery heat & thermal throttling",
            bindings = mapOf(
                "Frame Cap" to "60 FPS V-Sync",
                "Render Scale" to "85% Native",
                "Shadow Quality" to "Medium",
                "Audio" to "Low-Latency Stereo"
            )
        )
    )

    suspend fun measureNetworkLatencyMs(host: String = "1.1.1.1", port: Int = 443): Long =
        withContext(Dispatchers.IO) {
            runCatching {
                val start = System.nanoTime()
                Socket().use { sock ->
                    sock.connect(InetSocketAddress(host, port), 1800)
                }
                ((System.nanoTime() - start) / 1_000_000L).coerceAtLeast(1L)
            }.getOrDefault(-1L)
        }

    fun analyzePerformance(
        hw: HardwareResourceProfile,
        latencyMs: Long,
        targetFps: Int = 60
    ): GamingDiagnosticsReport {
        val ramRatio = if (hw.totalRamGb > 0f) (hw.availRamGb / hw.totalRamGb).coerceIn(0f, 1f) else 0.5f
        val baseScore = (ramRatio * 65f + (hw.cpuCores.coerceAtMost(8) / 8f) * 35f).toInt().coerceIn(10, 100)
        val effectiveHeadroom = if (hw.batteryPct in 1..15 && !hw.isCharging) (baseScore - 20).coerceAtLeast(10) else baseScore

        val latencyQuality = when {
            latencyMs < 0L -> "Offline / Unreachable"
            latencyMs <= 35L -> "Tournament Low (${latencyMs} ms)"
            latencyMs <= 80L -> "Good (${latencyMs} ms)"
            latencyMs <= 140L -> "Moderate Jitter Risk (${latencyMs} ms)"
            else -> "High Latency (${latencyMs} ms)"
        }

        val thermalAdvisory = when {
            hw.batteryPct < 20 && !hw.isCharging -> "Low battery (${hw.batteryPct}%): plug in or switch to 60 FPS Eco to avoid power-limit throttling."
            hw.availRamGb < 1.5f -> "Tight RAM (${String.format(Locale.US, "%.2f", hw.availRamGb)} GB free): close heavy background apps before launching."
            else -> "Nominal headroom (${String.format(Locale.US, "%.2f", hw.availRamGb)} GB free · ${hw.cpuCores} cores ready for $targetFps FPS)."
        }

        val recommendations = buildList {
            if (hw.availRamGb < 2.0f) add("Close idle background tabs/apps to free RAM headroom.")
            if (targetFps >= 90 && hw.availRamGb < 3.0f) add("Drop Shadows & Volumetric Fog to Medium for stable 90 FPS frame pacing.")
            else add("Keep Textures on High and lock Frame Pacing to $targetFps FPS for consistent frametimes.")
            if (latencyMs > 80L || latencyMs < 0L) add("Prefer 5 GHz Wi-Fi or wired Ethernet and pause cloud sync downloads during match.")
            if (!hw.isCharging && hw.batteryPct < 30) add("Enable Balanced Thermal preset to prevent mid-session clock drops.")
        }

        return GamingDiagnosticsReport(
            targetFps = targetFps,
            estimatedHeadroomPct = effectiveHeadroom,
            thermalAdvisory = thermalAdvisory,
            memoryHeadroomGb = hw.availRamGb,
            latencyMs = latencyMs,
            latencyQuality = latencyQuality,
            recommendedSettings = recommendations,
            fairPlayComplianceNote = "Fair-Play Safe: Diagnostics, telemetry, legitimate controller presets, and coaching only. No anti-cheat bypass or automated competitive play."
        )
    }
}
