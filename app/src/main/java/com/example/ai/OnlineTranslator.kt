package com.example.ai

import android.util.Log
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
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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
 * Bidirectional online translator restricted strictly to English <-> Bahasa Indonesia,
 * backed by Firebase AI Logic with automatic language detection and split-timeout failover.
 */
class OnlineTranslator {

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "detectedLanguage" to Schema.enumeration(
                values = listOf("EN", "ID", "OTHER"),
                description = "Detected source language of the input text: EN for English, ID for Bahasa Indonesia, or OTHER if neither.",
            ),
            "targetLanguage" to Schema.enumeration(
                values = listOf("ID", "EN"),
                description = "Target language: ID when source is EN, EN when source is ID. Default to EN if OTHER.",
            ),
            "translation" to Schema.string(
                description = "Concise, accurate translation in the target language. Empty string if detectedLanguage is OTHER.",
            ),
            "pronunciation" to Schema.string(
                description = "Optional IPA pronunciation guide for the translated word or short phrase.",
            ),
            "exampleSource" to Schema.string(
                description = "One natural short example sentence using the input word or phrase in the source language.",
            ),
            "exampleTranslation" to Schema.string(
                description = "Accurate translation of exampleSource into the target language.",
            ),
            "note" to Schema.string(
                description = "Brief usage nuance, part of speech, or register note (e.g. formal/informal).",
            ),
        ),
        optionalProperties = listOf("pronunciation", "exampleSource", "exampleTranslation", "note"),
    )

    private val systemInstructionContent = content {
        text(
            "You are a precise bilingual dictionary translator supporting ONLY English (EN) and Bahasa Indonesia (ID). " +
                "Automatically detect whether the user's input is English or Bahasa Indonesia. " +
                "If it is English, set detectedLanguage to EN, targetLanguage to ID, and translate into natural Bahasa Indonesia. " +
                "If it is Bahasa Indonesia, set detectedLanguage to ID, targetLanguage to EN, and translate into natural English. " +
                "If the input is clearly in another language (neither English nor Bahasa Indonesia) or meaningless gibberish, " +
                "set detectedLanguage to OTHER and leave translation empty. " +
                "Keep translations concise and dictionary-grade, and include one short natural example pair when helpful.",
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

    private val primaryModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW or higher (MINIMAL throws HTTP 400).
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemInstructionContent,
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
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
     * Auto-detects EN/ID and translates online. Caller should handle
     * [TimeoutCancellationException], [CancellationException], and general [Exception].
     */
    suspend fun translate(query: String): TranslationUiState {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return TranslationUiState.Idle

        val prompt = "Auto-detect whether this word or phrase is English or Bahasa Indonesia and translate it:\n$trimmed"
        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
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
            return TranslationUiState.UnsupportedLanguage(trimmed)
        }

        val target = if (detected == "EN") "ID" else "EN"
        val translation = json.optString("translation").trim()
        if (translation.isEmpty()) {
            return TranslationUiState.Error("Could not produce a translation for \"$trimmed\".")
        }

        return TranslationUiState.Success(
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
    }
}
