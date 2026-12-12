package com.example.system

import android.os.Build
import com.example.data.local.PairedDeviceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

enum class AdbCommandDisposition {
    SAFE_LOCAL_SANDBOX,
    REQUIRES_PAIRED_ADB_HOST,
    BLOCKED_UNSAFE
}

data class AdbValidationResult(
    val normalizedCommand: String,
    val tokens: List<String>,
    val disposition: AdbCommandDisposition,
    val requiredLevel: PermissionLevel,
    val reason: String
)

data class AdbExecutionOutcome(
    val command: String,
    val success: Boolean,
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
    val executionChannel: String
)

/**
 * Safe ADB & Android Shell Command Executor.
 * - Rejects shell metacharacters (`;`, `&&`, `||`, `|`, backticks, subshells, redirects) to prevent injection.
 * - Blocks protected paths (`/etc`, `/system`, `.ssh`, `.env`, `keystore`) and destructive commands.
 * - Executes strictly read-only, non-root POSIX/Android inspection binaries in the app sandbox via ProcessBuilder
 *   with a bounded timeout and output cap.
 * - Routes privileged cross-app ADB commands (`pm`, `dumpsys`, `settings`, `am`, `wm`) through explicit
 *   SecurityPermissionManager approval + an authorized paired ADB/Desktop host bridge (never simulating root/ADB).
 */
class AdbShellExecutor {

    companion object {
        private val forbiddenMetacharacters = listOf(";", "&&", "||", "|", "`", "$(", ">", "<", "\n", "\r")

        private val blockedKeywords = listOf(
            "rm -rf", "mkfs", "fdisk", "dd ", "chmod 777", "su ", "sudo ",
            "reboot", "shutdown", "flash", "format ", "factory", "pm uninstall", "pm clear"
        )

        private val safeLocalSandboxBinaries = setOf(
            "getprop", "uname", "id", "whoami", "uptime", "df", "free", "ps", "date", "echo", "pwd"
        )

        private val safeLocalCatPaths = setOf(
            "/proc/meminfo", "/proc/cpuinfo", "/proc/version", "/proc/uptime", "/proc/loadavg"
        )

        private val adbBridgeBinaries = setOf(
            "pm", "dumpsys", "settings", "am", "wm", "cmd", "input", "service", "logcat"
        )

        fun validateCommand(rawInput: String): AdbValidationResult {
            val trimmed = rawInput.trim()
            val stripped = trimmed
                .replace(Regex("^(?i)adb\\s+shell\\s+"), "")
                .replace(Regex("^(?i)adb\\s+"), "")
                .trim()

            if (stripped.isEmpty()) {
                return AdbValidationResult(
                    normalizedCommand = "",
                    tokens = emptyList(),
                    disposition = AdbCommandDisposition.BLOCKED_UNSAFE,
                    requiredLevel = PermissionLevel.LEVEL_1_OBSERVE,
                    reason = "Command cannot be empty."
                )
            }

            if (forbiddenMetacharacters.any { it in stripped }) {
                return AdbValidationResult(
                    normalizedCommand = stripped,
                    tokens = emptyList(),
                    disposition = AdbCommandDisposition.BLOCKED_UNSAFE,
                    requiredLevel = PermissionLevel.LEVEL_4_CRITICAL,
                    reason = "Shell metacharacters (;, &&, |, `, $(), >, <) are blocked to prevent command injection."
                )
            }

            val lower = stripped.lowercase()
            if (SecurityPermissionManager.isProtectedPath(lower) || blockedKeywords.any { it == lower || it in lower }) {
                return AdbValidationResult(
                    normalizedCommand = stripped,
                    tokens = emptyList(),
                    disposition = AdbCommandDisposition.BLOCKED_UNSAFE,
                    requiredLevel = PermissionLevel.LEVEL_4_CRITICAL,
                    reason = "Destructive or protected-path shell command blocked by SV Security Policy."
                )
            }

            val tokens = tokenizeCommand(stripped)
            val binary = tokens.firstOrNull()?.lowercase().orEmpty()

            if (binary == "cat") {
                val arg = tokens.getOrNull(1).orEmpty()
                return if (arg in safeLocalCatPaths) {
                    AdbValidationResult(
                        normalizedCommand = stripped,
                        tokens = tokens,
                        disposition = AdbCommandDisposition.SAFE_LOCAL_SANDBOX,
                        requiredLevel = PermissionLevel.LEVEL_1_OBSERVE,
                        reason = "Safe read-only kernel proc inspection ($arg)."
                    )
                } else {
                    AdbValidationResult(
                        normalizedCommand = stripped,
                        tokens = tokens,
                        disposition = AdbCommandDisposition.BLOCKED_UNSAFE,
                        requiredLevel = PermissionLevel.LEVEL_3_ADVANCED,
                        reason = "Local 'cat' is restricted to allowlisted /proc diagnostic files."
                    )
                }
            }

            if (binary in safeLocalSandboxBinaries) {
                return AdbValidationResult(
                    normalizedCommand = stripped,
                    tokens = tokens,
                    disposition = AdbCommandDisposition.SAFE_LOCAL_SANDBOX,
                    requiredLevel = PermissionLevel.LEVEL_1_OBSERVE,
                    reason = "Allowlisted non-root Android diagnostic command."
                )
            }

            if (binary in adbBridgeBinaries) {
                val isStateMutating = (binary == "settings" && tokens.getOrNull(1)?.lowercase() in setOf("put", "delete")) ||
                    binary in setOf("am", "wm", "input", "pm") && tokens.getOrNull(1)?.lowercase() !in setOf("list", "path")
                return AdbValidationResult(
                    normalizedCommand = stripped,
                    tokens = tokens,
                    disposition = AdbCommandDisposition.REQUIRES_PAIRED_ADB_HOST,
                    requiredLevel = if (isStateMutating) PermissionLevel.LEVEL_4_CRITICAL else PermissionLevel.LEVEL_3_ADVANCED,
                    reason = "Privileged ADB command requires an authorized paired ADB/Desktop host bridge."
                )
            }

            return AdbValidationResult(
                normalizedCommand = stripped,
                tokens = tokens,
                disposition = AdbCommandDisposition.BLOCKED_UNSAFE,
                requiredLevel = PermissionLevel.LEVEL_3_ADVANCED,
                reason = "Command '$binary' is not in the SV safe shell or ADB allowlist."
            )
        }

        private fun tokenizeCommand(input: String): List<String> {
            val out = mutableListOf<String>()
            val cur = StringBuilder()
            var inQuotes = false
            var quoteChar = '"'
            for (ch in input) {
                if ((ch == '"' || ch == '\'') && (!inQuotes || ch == quoteChar)) {
                    if (inQuotes) {
                        inQuotes = false
                    } else {
                        inQuotes = true
                        quoteChar = ch
                    }
                } else if (ch.isWhitespace() && !inQuotes) {
                    if (cur.isNotEmpty()) {
                        out += cur.toString()
                        cur.clear()
                    }
                } else {
                    cur.append(ch)
                }
            }
            if (cur.isNotEmpty()) out += cur.toString()
            return out
        }
    }

    suspend fun executeLocalSandbox(validation: AdbValidationResult): AdbExecutionOutcome = withContext(Dispatchers.IO) {
        if (validation.disposition != AdbCommandDisposition.SAFE_LOCAL_SANDBOX || validation.tokens.isEmpty()) {
            return@withContext AdbExecutionOutcome(
                command = validation.normalizedCommand,
                success = false,
                exitCode = -1,
                stdout = "",
                stderr = validation.reason,
                executionChannel = "Blocked"
            )
        }
        runCatching {
            val process = ProcessBuilder(validation.tokens)
                .redirectErrorStream(false)
                .start()
            val finished = waitForProcessCompat(process, 3_000L)
            if (!finished) {
                terminateProcessCompat(process)
                return@withContext AdbExecutionOutcome(
                    command = validation.normalizedCommand,
                    success = false,
                    exitCode = -1,
                    stdout = "",
                    stderr = "Command timed out after 3 seconds.",
                    executionChannel = "Android Local Sandbox"
                )
            }
            val stdout = process.inputStream.bufferedReader().use { it.readText() }.take(16_384).trim()
            val stderr = process.errorStream.bufferedReader().use { it.readText() }.take(4_096).trim()
            val code = process.exitValue()
            AdbExecutionOutcome(
                command = validation.normalizedCommand,
                success = code == 0,
                exitCode = code,
                stdout = stdout.ifEmpty { "(no stdout)" },
                stderr = stderr,
                executionChannel = "Android Local Sandbox"
            )
        }.getOrElse { err ->
            AdbExecutionOutcome(
                command = validation.normalizedCommand,
                success = false,
                exitCode = -1,
                stdout = "",
                stderr = err.localizedMessage ?: "Sandbox execution error.",
                executionChannel = "Android Local Sandbox"
            )
        }
    }

    suspend fun dispatchToPairedAdbHost(
        device: PairedDeviceEntity,
        validation: AdbValidationResult
    ): AdbExecutionOutcome = withContext(Dispatchers.IO) {
        if (!device.authorized) {
            return@withContext AdbExecutionOutcome(
                command = validation.normalizedCommand,
                success = false,
                exitCode = -1,
                stdout = "",
                stderr = "Host '${device.name}' authorization is revoked.",
                executionChannel = "Paired ADB Bridge"
            )
        }
        val base = device.endpointUrl.trim().trimEnd('/')
        if (base.isEmpty()) {
            return@withContext AdbExecutionOutcome(
                command = validation.normalizedCommand,
                success = false,
                exitCode = -1,
                stdout = "",
                stderr = "No endpoint URL configured for '${device.name}'.",
                executionChannel = "Paired ADB Bridge"
            )
        }
        runCatching {
            val payload = JSONObject()
                .put("command", validation.normalizedCommand)
                .put("tokens", org.json.JSONArray(validation.tokens))
                .toString()
            val conn = (URL("$base/v1/adb").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                if (device.authToken.isNotBlank()) setRequestProperty("Authorization", "Bearer ${device.authToken}")
                doOutput = true
                connectTimeout = 2000
                readTimeout = 8000
            }
            OutputStreamWriter(conn.outputStream).use { it.write(payload) }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
            conn.disconnect()
            if (code in 200..299) {
                AdbExecutionOutcome(
                    command = validation.normalizedCommand,
                    success = true,
                    exitCode = 0,
                    stdout = body.ifBlank { "ADB command executed on ${device.name}." },
                    stderr = "",
                    executionChannel = "Paired ADB Bridge (${device.name})"
                )
            } else {
                AdbExecutionOutcome(
                    command = validation.normalizedCommand,
                    success = false,
                    exitCode = code,
                    stdout = "",
                    stderr = "ADB Host returned HTTP $code: ${body.take(240)}",
                    executionChannel = "Paired ADB Bridge (${device.name})"
                )
            }
        }.getOrElse { err ->
            AdbExecutionOutcome(
                command = validation.normalizedCommand,
                success = false,
                exitCode = -1,
                stdout = "",
                stderr = "ADB Host unreachable (${err.javaClass.simpleName}). Connect an authorized ADB/Desktop daemon at $base.",
                executionChannel = "Paired ADB Bridge (${device.name})"
            )
        }
    }

    private fun waitForProcessCompat(process: Process, timeoutMs: Long): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
        }
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            try {
                process.exitValue()
                return true
            } catch (_: IllegalThreadStateException) {
                Thread.sleep(40L)
            }
        }
        return try {
            process.exitValue()
            true
        } catch (_: IllegalThreadStateException) {
            false
        }
    }

    private fun terminateProcessCompat(process: Process) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            process.destroyForcibly()
        } else {
            process.destroy()
        }
    }
}
