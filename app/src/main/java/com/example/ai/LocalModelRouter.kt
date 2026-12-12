package com.example.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

enum class LocalRuntimeKind(
    val id: String,
    val displayName: String,
    val defaultUrl: String,
    val apiStyle: String,
    val license: String
) {
    OLLAMA("ollama", "Ollama", "http://127.0.0.1:11434", "ollama", "MIT"),
    LLAMA_CPP("llama_cpp", "llama.cpp Server", "http://127.0.0.1:8080", "openai", "MIT"),
    VLLM("vllm", "vLLM Engine", "http://127.0.0.1:8000", "openai", "Apache-2.0"),
    TABBY("tabby", "Tabby Server", "http://127.0.0.1:8080", "openai", "Apache-2.0 (core)"),
    TRANSFORMERS("transformers", "HF Transformers Serve", "http://127.0.0.1:8001", "openai", "Apache-2.0"),
    TGI("tgi", "Hugging Face TGI", "http://127.0.0.1:3000", "openai", "Apache-2.0"),
    NATIVE_OFFLINE("native_offline", "SV Native Offline Engine", "local://sv-core", "deterministic", "Proprietary Clean-Room")
}

enum class ModelRoutingRole {
    CODING,
    REASONING
}

data class DiscoveredLocalModel(
    val id: String,
    val runtime: LocalRuntimeKind,
    val endpointUrl: String,
    val quantization: String = "Q4_K_M",
    val contextWindow: Int = 32768,
    val roleHint: ModelRoutingRole = ModelRoutingRole.CODING,
    val computeDevice: String = "CPU / Local Server"
)

data class RuntimeHealthReport(
    val runtime: LocalRuntimeKind,
    val endpointUrl: String,
    val healthy: Boolean,
    val latencyMs: Long,
    val modelCount: Int,
    val detail: String
)

data class LocalRouterState(
    val activeRuntime: LocalRuntimeKind = LocalRuntimeKind.OLLAMA,
    val endpointUrl: String = LocalRuntimeKind.OLLAMA.defaultUrl,
    val codingModelId: String = "sv-offline-coder",
    val reasoningModelId: String = "sv-offline-reasoner",
    val quantizationTarget: String = "Q4_K_M",
    val contextBudgetTokens: Int = 16384,
    val executionPreference: String = "AUTO (GPU/NPU if available, else CPU)",
    val optionalCloudEnabled: Boolean = false, // Disabled by default per Requirement G
    val healthReports: List<RuntimeHealthReport> = emptyList(),
    val discoveredModels: List<DiscoveredLocalModel> = defaultBuiltinModels(),
    val lastRouteUsed: String = "SV Native Offline Engine (0-API)"
)

fun defaultBuiltinModels(): List<DiscoveredLocalModel> = listOf(
    DiscoveredLocalModel(
        id = "sv-offline-coder",
        runtime = LocalRuntimeKind.NATIVE_OFFLINE,
        endpointUrl = "local://sv-core",
        quantization = "Deterministic AST",
        contextWindow = 131072,
        roleHint = ModelRoutingRole.CODING,
        computeDevice = "On-Device ARM64 CPU"
    ),
    DiscoveredLocalModel(
        id = "sv-offline-reasoner",
        runtime = LocalRuntimeKind.NATIVE_OFFLINE,
        endpointUrl = "local://sv-core",
        quantization = "Deterministic Planner",
        contextWindow = 131072,
        roleHint = ModelRoutingRole.REASONING,
        computeDevice = "On-Device ARM64 CPU"
    )
)

/**
 * Clean-room Local Model Router supporting Ollama, llama.cpp, vLLM, Tabby,
 * HF Transformers, and HF TGI over local HTTP endpoints, with zero-key
 * automatic fallback to SV AI's native offline deterministic engineering engine.
 */
class LocalModelRouter {

    suspend fun probeLocalRuntimes(
        customEndpoint: String,
        preferredRuntime: LocalRuntimeKind
    ): Pair<List<RuntimeHealthReport>, List<DiscoveredLocalModel>> = withContext(Dispatchers.IO) {
        val reports = mutableListOf<RuntimeHealthReport>()
        val foundModels = defaultBuiltinModels().toMutableList()

        val probeTargets = buildList {
            add(preferredRuntime to customEndpoint.trim().ifEmpty { preferredRuntime.defaultUrl })
            // Also probe standard Android emulator loopback alias for Ollama if on 127.0.0.1
            if (customEndpoint.contains("127.0.0.1:11434")) {
                add(LocalRuntimeKind.OLLAMA to "http://10.0.2.2:11434")
            }
            LocalRuntimeKind.entries
                .filter { it != LocalRuntimeKind.NATIVE_OFFLINE && it != preferredRuntime }
                .forEach { add(it to it.defaultUrl) }
        }.distinctBy { "${it.first.id}:${it.second}" }

        for ((runtime, baseUrl) in probeTargets) {
            val start = System.currentTimeMillis()
            val probe = probeSingleRuntime(runtime, baseUrl)
            val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            reports.add(probe.first.copy(latencyMs = elapsed))
            foundModels.addAll(probe.second)
        }

        // Native offline engine is always healthy & 0ms API overhead
        reports.add(
            0,
            RuntimeHealthReport(
                runtime = LocalRuntimeKind.NATIVE_OFFLINE,
                endpointUrl = "local://sv-core",
                healthy = true,
                latencyMs = 1L,
                modelCount = 2,
                detail = "Always available offline (no API key required)"
            )
        )

        reports to foundModels.distinctBy { "${it.runtime.id}:${it.id}@${it.endpointUrl}" }
    }

    private fun probeSingleRuntime(
        runtime: LocalRuntimeKind,
        baseUrl: String
    ): Pair<RuntimeHealthReport, List<DiscoveredLocalModel>> {
        val cleanBase = baseUrl.trimEnd('/')
        if (!isLocalLoopbackOrPrivate(cleanBase)) {
            return RuntimeHealthReport(
                runtime = runtime,
                endpointUrl = cleanBase,
                healthy = false,
                latencyMs = 0,
                modelCount = 0,
                detail = "Blocked non-local endpoint (configure local host e.g. 127.0.0.1 or 10.0.2.2)"
            ) to emptyList()
        }

        return try {
            val path = if (runtime == LocalRuntimeKind.OLLAMA) "/api/tags" else "/v1/models"
            val conn = (URL("$cleanBase$path").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 900
                readTimeout = 1200
            }
            val code = conn.responseCode
            val body = conn.inputStream.bufferedReader().use(BufferedReader::readText)
            conn.disconnect()

            if (code in 200..299) {
                val models = parseDiscoveredModels(runtime, cleanBase, body)
                RuntimeHealthReport(
                    runtime = runtime,
                    endpointUrl = cleanBase,
                    healthy = true,
                    latencyMs = 0,
                    modelCount = models.size,
                    detail = if (models.isEmpty()) "Online (no models pulled yet)" else "Online · ${models.size} model(s)"
                ) to models
            } else {
                RuntimeHealthReport(runtime, cleanBase, false, 0, 0, "HTTP $code") to emptyList()
            }
        } catch (e: Exception) {
            RuntimeHealthReport(
                runtime = runtime,
                endpointUrl = cleanBase,
                healthy = false,
                latencyMs = 0,
                modelCount = 0,
                detail = "Not running on $cleanBase"
            ) to emptyList()
        }
    }

    private fun parseDiscoveredModels(
        runtime: LocalRuntimeKind,
        endpoint: String,
        jsonBody: String
    ): List<DiscoveredLocalModel> {
        val out = mutableListOf<DiscoveredLocalModel>()
        val root = JSONObject(jsonBody)
        if (runtime == LocalRuntimeKind.OLLAMA) {
            val arr = root.optJSONArray("models") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optString("name").ifBlank { continue }
                val details = obj.optJSONObject("details")
                val quant = details?.optString("quantization_level").orEmpty().ifBlank { inferQuant(name) }
                out.add(
                    DiscoveredLocalModel(
                        id = name,
                        runtime = runtime,
                        endpointUrl = endpoint,
                        quantization = quant,
                        contextWindow = 32768,
                        roleHint = classifyModelRole(name),
                        computeDevice = "Local Ollama"
                    )
                )
            }
        } else {
            val arr = root.optJSONArray("data") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank { continue }
                out.add(
                    DiscoveredLocalModel(
                        id = id,
                        runtime = runtime,
                        endpointUrl = endpoint,
                        quantization = inferQuant(id),
                        contextWindow = obj.optInt("max_model_len", 32768),
                        roleHint = classifyModelRole(id),
                        computeDevice = runtime.displayName
                    )
                )
            }
        }
        return out
    }

    fun selectBestModel(
        state: LocalRouterState,
        role: ModelRoutingRole
    ): DiscoveredLocalModel {
        val preferredId = when (role) {
            ModelRoutingRole.CODING -> state.codingModelId
            ModelRoutingRole.REASONING -> state.reasoningModelId
        }
        val healthyLocal = state.discoveredModels.filter { model ->
            model.runtime == LocalRuntimeKind.NATIVE_OFFLINE ||
                state.healthReports.any { it.healthy && it.endpointUrl == model.endpointUrl && it.runtime == model.runtime }
        }
        return healthyLocal.firstOrNull { it.id == preferredId && it.runtime != LocalRuntimeKind.NATIVE_OFFLINE }
            ?: healthyLocal.firstOrNull { it.runtime != LocalRuntimeKind.NATIVE_OFFLINE && it.roleHint == role }
            ?: healthyLocal.firstOrNull { it.runtime != LocalRuntimeKind.NATIVE_OFFLINE }
            ?: state.discoveredModels.firstOrNull { it.id == preferredId }
            ?: defaultBuiltinModels().first { it.roleHint == role }
    }

    suspend fun chatWithLocalServer(
        model: DiscoveredLocalModel,
        systemPrompt: String,
        userPrompt: String,
        contextTokens: Int = 8192
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(model.runtime != LocalRuntimeKind.NATIVE_OFFLINE) {
                "Model is offline deterministic engine"
            }
            require(isLocalLoopbackOrPrivate(model.endpointUrl)) {
                "Refused non-local endpoint ${model.endpointUrl}"
            }
            if (model.runtime == LocalRuntimeKind.OLLAMA) {
                val payload = JSONObject().apply {
                    put("model", model.id)
                    put("stream", false)
                    put("options", JSONObject().apply {
                        put("num_ctx", contextTokens.coerceIn(2048, model.contextWindow))
                        put("temperature", 0.2)
                    })
                    put("messages", JSONArray().apply {
                        put(JSONObject().put("role", "system").put("content", systemPrompt))
                        put(JSONObject().put("role", "user").put("content", userPrompt))
                    })
                }
                val conn = (URL("${model.endpointUrl}/api/chat").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    doOutput = true
                    connectTimeout = 4000
                    readTimeout = 45000
                }
                OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
                conn.disconnect()
                check(code in 200..299) { "Ollama HTTP $code: $body" }
                JSONObject(body).getJSONObject("message").getString("content")
            } else {
                val payload = JSONObject().apply {
                    put("model", model.id)
                    put("temperature", 0.2)
                    put("max_tokens", 2048)
                    put("messages", JSONArray().apply {
                        put(JSONObject().put("role", "system").put("content", systemPrompt))
                        put(JSONObject().put("role", "user").put("content", userPrompt))
                    })
                }
                val conn = (URL("${model.endpointUrl}/v1/chat/completions").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    doOutput = true
                    connectTimeout = 4000
                    readTimeout = 45000
                }
                OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
                conn.disconnect()
                check(code in 200..299) { "${model.runtime.displayName} HTTP $code: $body" }
                JSONObject(body)
                    .getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
            }
        }
    }

    companion object {
        fun isLocalLoopbackOrPrivate(url: String): Boolean {
            val low = url.lowercase()
            return low.startsWith("http://127.0.0.1") ||
                low.startsWith("http://localhost") ||
                low.startsWith("http://10.0.2.2") ||
                low.startsWith("https://")
        }

        fun classifyModelRole(modelId: String): ModelRoutingRole {
            val low = modelId.lowercase()
            return if ("coder" in low || "codellama" in low || "starcoder" in low || "deepseek-code" in low || "qwen2.5-code" in low) {
                ModelRoutingRole.CODING
            } else {
                ModelRoutingRole.REASONING
            }
        }

        fun inferQuant(modelId: String): String {
            val upper = modelId.uppercase()
            return when {
                "Q4_K_M" in upper -> "Q4_K_M"
                "Q5_K_M" in upper -> "Q5_K_M"
                "Q8_0" in upper -> "Q8_0"
                "AWQ" in upper -> "AWQ-4bit"
                "GPTQ" in upper -> "GPTQ-4bit"
                "FP16" in upper -> "FP16"
                else -> "Default Quant"
            }
        }
    }
}
