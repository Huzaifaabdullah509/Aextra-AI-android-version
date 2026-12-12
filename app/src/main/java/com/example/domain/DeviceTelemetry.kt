package com.example.domain

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.SystemClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.RandomAccessFile
import java.util.Locale
import kotlin.math.roundToInt

data class DeviceTelemetry(
    val cpuPct: Float = 18f,
    val memPct: Float = 42f,
    val storagePct: Float = 35f,
    val tempC: Float = 34f,
    val netKbps: Float = 0f,
    val netHistory: List<Float> = listOf(0.05f, 0.08f, 0.04f, 0.12f, 0.09f),
    val uptimeFormatted: String = "00:00",
    val activeThreads: Int = 12
)

/**
 * Live device telemetry collector modeled after sv-ai/gui/metrics.py (_SysMetrics).
 */
class DeviceTelemetryMonitor(private val context: Context) {

    private var lastRxBytes = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
    private var lastTxBytes = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
    private var lastSampleMs = SystemClock.elapsedRealtime()
    private val history = ArrayDeque<Float>(40)

    fun observeTelemetry(intervalMs: Long = 2000L): Flow<DeviceTelemetry> = flow {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        while (true) {
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            val memPct = if (memInfo.totalMem > 0) {
                ((memInfo.totalMem - memInfo.availMem).toFloat() / memInfo.totalMem * 100f).coerceIn(0f, 100f)
            } else 45f

            val totalSpace = context.filesDir.totalSpace.coerceAtLeast(1L)
            val freeSpace = context.filesDir.usableSpace.coerceAtLeast(0L)
            val storagePct = (((totalSpace - freeSpace).toFloat() / totalSpace) * 100f).coerceIn(0f, 100f)

            val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 320) ?: 320
            val tempC = (tempTenths / 10f).coerceIn(15f, 85f)

            val cpuPct = readCpuLoadFallback(memPct)

            val nowMs = SystemClock.elapsedRealtime()
            val dtSec = ((nowMs - lastSampleMs).coerceAtLeast(500L)) / 1000f
            val rx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
            val tx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
            val deltaBytes = ((rx - lastRxBytes) + (tx - lastTxBytes)).coerceAtLeast(0L)
            lastRxBytes = rx
            lastTxBytes = tx
            lastSampleMs = nowMs

            val kbps = (deltaBytes / 1024f) / dtSec
            val normNet = (kbps / 512f).coerceIn(0.02f, 1f)
            if (history.size >= 40) history.removeFirst()
            history.addLast(normNet)

            val upSec = SystemClock.elapsedRealtime() / 1000L
            val hrs = upSec / 3600L
            val mins = (upSec % 3600L) / 60L
            val uptimeStr = String.format(Locale.US, "%02d:%02d", hrs, mins)
            val threads = Thread.activeCount()

            emit(
                DeviceTelemetry(
                    cpuPct = cpuPct,
                    memPct = memPct,
                    storagePct = storagePct,
                    tempC = tempC,
                    netKbps = kbps,
                    netHistory = history.toList(),
                    uptimeFormatted = uptimeStr,
                    activeThreads = threads
                )
            )
            delay(intervalMs)
        }
    }

    private fun readCpuLoadFallback(memPct: Float): Float {
        return try {
            RandomAccessFile("/proc/loadavg", "r").use { raf ->
                val line = raf.readLine() ?: return (memPct * 0.65f).coerceIn(8f, 85f)
                val load1 = line.split(" ").firstOrNull()?.toFloatOrNull() ?: 0.5f
                val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
                ((load1 / cores) * 100f).coerceIn(4f, 99f)
            }
        } catch (_: Exception) {
            val runtime = Runtime.getRuntime()
            val heapRatio = ((runtime.totalMemory() - runtime.freeMemory()).toFloat() /
                runtime.maxMemory().coerceAtLeast(1L)) * 100f
            ((heapRatio * 0.7f) + (memPct * 0.25f)).roundToInt().toFloat().coerceIn(8f, 95f)
        }
    }
}
