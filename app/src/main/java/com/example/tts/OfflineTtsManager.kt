package com.example.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

enum class TtsState {
    IDLE,
    LOADING,
    SPEAKING,
    VOICE_MISSING,
}

/**
 * Lazy singleton wrapper for Android built-in TextToSpeech (0 KB audio assets in APK).
 * Never initializes during cold start—only spins up on first user tap.
 */
class OfflineTtsManager(private val appContext: Context) {
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var pendingText: String? = null
    private var pendingIsEnglish: Boolean = true

    private val _state = MutableStateFlow(TtsState.IDLE)
    val state: StateFlow<TtsState> = _state.asStateFlow()

    fun speak(text: String, isEnglish: Boolean) {
        pendingText = text
        pendingIsEnglish = isEnglish
        if (tts == null) {
            _state.value = TtsState.LOADING
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isInitialized = true
                    attachListener()
                    pendingText?.let { queued ->
                        executeSpeak(queued, pendingIsEnglish)
                    }
                } else {
                    _state.value = TtsState.VOICE_MISSING
                }
            }
        } else if (isInitialized) {
            executeSpeak(text, isEnglish)
        } else {
            _state.value = TtsState.LOADING
        }
    }

    fun stop() {
        tts?.stop()
        if (_state.value == TtsState.SPEAKING || _state.value == TtsState.LOADING) {
            _state.value = TtsState.IDLE
        }
    }

    fun clearMissingNotice() {
        if (_state.value == TtsState.VOICE_MISSING) {
            _state.value = TtsState.IDLE
        }
    }

    private fun attachListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _state.value = TtsState.SPEAKING
            }

            override fun onDone(utteranceId: String?) {
                _state.value = TtsState.IDLE
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _state.value = TtsState.VOICE_MISSING
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                _state.value = TtsState.VOICE_MISSING
            }
        })
    }

    private fun executeSpeak(text: String, isEnglish: Boolean) {
        val engine = tts ?: run {
            _state.value = TtsState.VOICE_MISSING
            return
        }
        val locale = if (isEnglish) Locale.US else Locale.forLanguageTag("id-ID")
        val availability = engine.isLanguageAvailable(locale)
        if (availability == TextToSpeech.LANG_MISSING_DATA ||
            availability == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            // Try generic English UK/US fallback if US is absent
            val fallback = if (isEnglish) Locale.UK else Locale.forLanguageTag("in-ID")
            val fbAvail = engine.isLanguageAvailable(fallback)
            if (fbAvail == TextToSpeech.LANG_MISSING_DATA ||
                fbAvail == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                _state.value = TtsState.VOICE_MISSING
                return
            }
            engine.language = fallback
        } else {
            engine.language = locale
        }

        _state.value = TtsState.SPEAKING
        val utteranceId = UUID.randomUUID().toString()
        val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (result != TextToSpeech.SUCCESS) {
            _state.value = TtsState.VOICE_MISSING
        }
    }
}
