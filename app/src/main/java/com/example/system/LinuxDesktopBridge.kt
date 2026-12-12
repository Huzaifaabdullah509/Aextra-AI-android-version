package com.example.system

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class DesktopHostSnapshot(
    val deviceName: String,
    val endpointUrl: String,
    val online: Boolean,
    val environment: String, // e.g., "Ubuntu 24.04 · Wayland / D-Bus / systemd"
    val cpuPct: Float = 0f,
    val ramPct: Float = 0f,
    val diskPct: Float = 0f,
    val tempC: Float = 0f,
    val runningServices: List<String> = emptyList(),
    val statusDetail: String = ""
)

/**
 * Authorized Linux/Desktop Companion Bridge over local/paired HTTP(S).
 * Honestly reports offline/unpaired state when no desktop agent daemon is running;
 * never simulates fake remote shells or unverified screenshots.
 */
class LinuxDesktopBridge {

    suspend fun probeDesktopHost(
        deviceName: String,
        endpointUrl: String,
        authToken: String = ""
    ): DesktopHostSnapshot = withContext(Dispatchers.IO) {
        val cleanBase = endpointUrl.trim().trimEnd('/')
        if (cleanBase.isEmpty()) {
            return@withContext DesktopHostSnapshot(
                deviceName = deviceName,
                endpointUrl = cleanBase,
                online = false,
                environment = "Unconfigured",
                statusDetail = "No companion host URL configured."
            )
        }
        runCatching {
            val conn = (URL("$cleanBase/v1/health").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 1000
                readTimeout = 1500
                if (authToken.isNotBlank()) setRequestProperty("Authorization", "Bearer $authToken")
            }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
            conn.disconnect()
            check(code in 200..299) { "HTTP $code" }
            val json = JSONObject(body)
            val svcArr = json.optJSONArray("services")
            val services = buildList {
                if (svcArr != null) {
                    for (i in 0 until svcArr.length()) add(svcArr.optString(i))
                }
            }
            DesktopHostSnapshot(
                deviceName = deviceName,
                endpointUrl = cleanBase,
                online = true,
                environment = json.optString("environment", "Linux Companion"),
                cpuPct = json.optDouble("cpu_pct", 0.0).toFloat(),
                ramPct = json.optDouble("ram_pct", 0.0).toFloat(),
                diskPct = json.optDouble("disk_pct", 0.0).toFloat(),
                tempC = json.optDouble("temp_c", 0.0).toFloat(),
                runningServices = services,
                statusDetail = "Paired & Online (${json.optString("display_server", "X11/Wayland")})"
            )
        }.getOrElse { err ->
            DesktopHostSnapshot(
                deviceName = deviceName,
                endpointUrl = cleanBase,
                online = false,
                environment = "Ubuntu / Linux Companion Required",
                statusDetail = "Host offline (${err.javaClass.simpleName}). Start authorized SV Desktop Daemon at $cleanBase."
            )
        }
    }

    suspend fun dispatchRemoteCommand(
        endpointUrl: String,
        authToken: String,
        action: String,
        payload: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = endpointUrl.trim().trimEnd('/')
            require(cleanBase.isNotEmpty()) { "Pair an authorized Linux host URL first." }
            val bodyJson = JSONObject()
                .put("action", action)
                .put("payload", payload)
                .toString()
            val conn = (URL("$cleanBase/v1/execute").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                if (authToken.isNotBlank()) setRequestProperty("Authorization", "Bearer $authToken")
                doOutput = true
                connectTimeout = 2000
                readTimeout = 10000
            }
            OutputStreamWriter(conn.outputStream).use { it.write(bodyJson) }
            val code = conn.responseCode
            val resp = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
            conn.disconnect()
            check(code in 200..299) { "Desktop host returned HTTP $code: $resp" }
            resp.ifBlank { "Executed '$action' on $cleanBase." }
        }
    }
}
