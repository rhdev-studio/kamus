package com.example.ai

import android.util.Log
import android.util.LruCache
import androidx.compose.runtime.Immutable
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "OnlineTranslator"
private const val PRIMARY_TIMEOUT_MS = 12_000L
private const val FALLBACK_TIMEOUT_MS = 25_000L
private const val CACHE_MAX_ENTRIES = 128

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

@Immutable
data class OnlineTranslationResult(
    val query: String,
    val detectedLanguage: String,
    val targetLanguage: String,
    val translation: String,
    val pronunciation: String,
    val exampleSource: String,
    val exampleTranslation: String,
    val note: String,
)

sealed interface TranslationUiState {
    data object Idle : TranslationUiState
    data object Loading : TranslationUiState
    data class Success(val result: OnlineTranslationResult) : TranslationUiState
    data class UnsupportedLanguage(val query: String) : TranslationUiState
    data class Error(val message: String) : TranslationUiState
}

/**
 * Fast bidirectional online translator restricted strictly to English <-> Bahasa Indonesia,
 * backed by Firebase AI Logic (`gemini-3.5-flash-lite` primary with MINIMAL thinking and
 * `gemini-4-hydrogen` LOW-thinking fallback) plus an in-memory LRU cache for instant repeats.
 */
class OnlineTranslator {

    private val cacheLock = Any()
    private val resultCache = LruCache<String, TranslationUiState>(CACHE_MAX_ENTRIES)

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "detectedLanguage" to Schema.enumeration(
                values = listOf("EN", "ID", "OTHER"),
                description = "Source language: EN, ID, or OTHER.",
            ),
            "targetLanguage" to Schema.enumeration(
                values = listOf("ID", "EN"),
                description = "ID if source EN, EN if source ID.",
            ),
            "translation" to Schema.string(
                description = "Concise translation; empty if OTHER.",
            ),
            "pronunciation" to Schema.string(
                description = "Short IPA for target.",
            ),
            "exampleSource" to Schema.string(
                description = "One short example sentence in source language.",
            ),
            "exampleTranslation" to Schema.string(
                description = "Translation of exampleSource.",
            ),
            "note" to Schema.string(
                description = "Short POS or register note.",
            ),
        ),
        optionalProperties = listOf("pronunciation", "exampleSource", "exampleTranslation", "note"),
    )

    private val systemInstructionContent = content {
        text(
            "Bilingual EN<->ID dictionary translator only. Detect source language: " +
                "EN->ID, ID->EN, or OTHER (empty translation). Be concise and dictionary-grade " +
                "with one short natural example pair.",
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = translationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    // Ultra-fast primary for latency-sensitive single-word/phrase dictionary lookups
    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemInstructionContent,
        )
    }

    // Resilient fallback (gemini-4-hydrogen requires LOW or higher; MINIMAL throws HTTP 400)
    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemInstructionContent,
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
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    /**
     * Auto-detects EN/ID and translates online with in-memory caching. Caller should handle
     * [TimeoutCancellationException], [CancellationException], and general [Exception].
     */
    suspend fun translate(query: String): TranslationUiState {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return TranslationUiState.Idle

        val cacheKey = trimmed.lowercase()
        synchronized(cacheLock) {
            resultCache.get(cacheKey)?.let { return it }
        }

        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(trimmed).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            return TranslationUiState.Error("Translation service returned an empty response.")
        }

        val json = JSONObject(jsonString)
        val detected = json.optString("detectedLanguage", "OTHER").uppercase()
        if (detected != "EN" && detected != "ID") {
            val unsupported = TranslationUiState.UnsupportedLanguage(trimmed)
            synchronized(cacheLock) { resultCache.put(cacheKey, unsupported) }
            return unsupported
        }

        val target = if (detected == "EN") "ID" else "EN"
        val translation = json.optString("translation").trim()
        if (translation.isEmpty()) {
            return TranslationUiState.Error("Could not produce a translation for \"$trimmed\".")
        }

        val success = TranslationUiState.Success(
            OnlineTranslationResult(
                query = trimmed,
                detectedLanguage = detected,
                targetLanguage = target,
                translation = translation,
                pronunciation = json.optString("pronunciation").trim(),
                exampleSource = json.optString("exampleSource").trim(),
                exampleTranslation = json.optString("exampleTranslation").trim(),
                note = json.optString("note").trim(),
            ),
        )
        synchronized(cacheLock) { resultCache.put(cacheKey, success) }
        return success
    }
}
