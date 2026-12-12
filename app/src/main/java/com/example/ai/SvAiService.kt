package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "SvAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface StreamChunk {
    data class Delta(val accumulated: String) : StreamChunk
    data class Completed(val text: String, val modelUsed: String) : StreamChunk
}

class SvAiService {

    private fun createTextModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String? = null
    ): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt?.let {
                content { text(it) }
            }
        )
    }

    private val defaultPrimaryModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val defaultFallbackModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val imageGenModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = defaultPrimaryModel,
        fallback: GenerativeModel = defaultFallbackModel,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, "gemini-4-hydrogen") }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, "gemini-3.5-flash-lite") }
    }

    fun streamChat(
        userMessage: String,
        history: List<Pair<String, String>>,
        systemInstruction: String
    ): Flow<StreamChunk> = flow {
        val primary = createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemInstruction)
        val fallback = createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemInstruction)

        val chatHistory: List<Content> = history.map { (role, text) ->
            content(role) { text(text) }
        }

        var usedModel = "gemini-4-hydrogen"
        val finalBuffer = StringBuilder()

        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val chat = primary.startChat(history = chatHistory)
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        finalBuffer.append(delta)
                        emit(StreamChunk.Delta(finalBuffer.toString()))
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary chat timed out; failing over to flash-lite", e)
            finalBuffer.clear()
            usedModel = "gemini-3.5-flash-lite"
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val chat = fallback.startChat(history = chatHistory)
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        finalBuffer.append(delta)
                        emit(StreamChunk.Delta(finalBuffer.toString()))
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary chat transient failure; failing over to flash-lite", e)
            finalBuffer.clear()
            usedModel = "gemini-3.5-flash-lite"
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val chat = fallback.startChat(history = chatHistory)
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        finalBuffer.append(delta)
                        emit(StreamChunk.Delta(finalBuffer.toString()))
                    }
                }
            }
        }

        val full = finalBuffer.toString()
        if (full.isBlank()) {
            throw IllegalStateException("Model returned an empty response.")
        }
        emit(StreamChunk.Completed(full, usedModel))
    }

    fun streamGenerate(prompt: String, systemInstruction: String? = null): Flow<StreamChunk> = flow {
        val primary = if (systemInstruction != null) {
            createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemInstruction)
        } else defaultPrimaryModel

        val fallback = if (systemInstruction != null) {
            createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemInstruction)
        } else defaultFallbackModel

        var usedModel = "gemini-4-hydrogen"
        val finalBuffer = StringBuilder()

        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                primary.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        finalBuffer.append(delta)
                        emit(StreamChunk.Delta(finalBuffer.toString()))
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary streamGenerate timed out; falling back", e)
            finalBuffer.clear()
            usedModel = "gemini-3.5-flash-lite"
            withTimeout(FALLBACK_TIMEOUT_MS) {
                fallback.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        finalBuffer.append(delta)
                        emit(StreamChunk.Delta(finalBuffer.toString()))
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary streamGenerate transient error; falling back", e)
            finalBuffer.clear()
            usedModel = "gemini-3.5-flash-lite"
            withTimeout(FALLBACK_TIMEOUT_MS) {
                fallback.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        finalBuffer.append(delta)
                        emit(StreamChunk.Delta(finalBuffer.toString()))
                    }
                }
            }
        }

        val full = finalBuffer.toString()
        if (full.isBlank()) {
            throw IllegalStateException("Model returned an empty response.")
        }
        emit(StreamChunk.Completed(full, usedModel))
    }

    suspend fun generateTextOnce(prompt: String, systemInstruction: String? = null): String {
        val primary = if (systemInstruction != null) {
            createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemInstruction)
        } else defaultPrimaryModel

        val fallback = if (systemInstruction != null) {
            createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemInstruction)
        } else defaultFallbackModel

        return runWithFallback(primary, fallback) { model, _ ->
            val response = model.generateContent(prompt)
            response.text?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Model returned an empty response.")
        }
    }

    suspend fun generateImage(promptText: String): Bitmap {
        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = imageGenModel.generateContent(promptText)
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: throw IllegalStateException("No image was returned by the model.")
        }
    }
}
