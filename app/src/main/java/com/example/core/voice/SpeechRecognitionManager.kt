package com.example.core.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class SpeechError {
    data object Unavailable : SpeechError()
    data object PermissionDenied : SpeechError()
    data object NoMatch : SpeechError()
    data object Timeout : SpeechError()
    data object Network : SpeechError()
    data object Audio : SpeechError()
    data object Busy : SpeechError()
    data object Client : SpeechError()
    data object Server : SpeechError()
    data object LanguageNotSupported : SpeechError()
    data object TooManyRequests : SpeechError()
    data object Generic : SpeechError()

    val suggestsSystemDialogFallback: Boolean
        get() = this == Unavailable ||
            this == Client ||
            this == Server ||
            this == Busy ||
            this == LanguageNotSupported ||
            this == Audio
}

data class SpeechRecognitionState(
    val isAvailable: Boolean = false,
    val systemDialogAvailable: Boolean = false,
    val isListening: Boolean = false,
    val isRecognizingFinal: Boolean = false,
    val partialText: String = "",
    val rmsDb: Float = 0f,
    val error: SpeechError? = null
)

class SpeechRecognitionManager(
    private val context: Context,
    private val onFinalResult: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var lastRequestedLocale: String = "en-US"
    private var retriedWithoutStrictLocale = false

    private val _state = MutableStateFlow(
        SpeechRecognitionState(
            isAvailable = checkInlineAvailability(),
            systemDialogAvailable = checkSystemDialogAvailability()
        )
    )
    val state: StateFlow<SpeechRecognitionState> = _state.asStateFlow()

    fun refreshAvailability(): Boolean {
        val inlineAvailable = checkInlineAvailability()
        val dialogAvailable = checkSystemDialogAvailability()
        _state.value = _state.value.copy(
            isAvailable = inlineAvailable,
            systemDialogAvailable = dialogAvailable
        )
        return inlineAvailable
    }

    private fun checkInlineAvailability(): Boolean {
        return try {
            SpeechRecognizer.isRecognitionAvailable(appContext)
        } catch (_: Exception) {
            false
        }
    }

    private fun checkSystemDialogAvailability(): Boolean {
        return try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            intent.resolveActivity(appContext.packageManager) != null
        } catch (_: Exception) {
            false
        }
    }

    fun buildRecognitionIntent(
        bcp47LocaleTag: String?,
        promptText: String? = null
    ): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1500L)
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                1800L
            )
            if (!bcp47LocaleTag.isNullOrBlank()) {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, bcp47LocaleTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, bcp47LocaleTag)
            }
            if (!promptText.isNullOrBlank()) {
                putExtra(RecognizerIntent.EXTRA_PROMPT, promptText)
            }
        }
    }

    fun startListening(bcp47LocaleTag: String) {
        lastRequestedLocale = bcp47LocaleTag
        retriedWithoutStrictLocale = false
        startListeningInternal(bcp47LocaleTag)
    }

    private fun startListeningInternal(bcp47LocaleTag: String?) {
        mainHandler.post {
            val inlineOk = checkInlineAvailability()
            val dialogOk = checkSystemDialogAvailability()
            if (!inlineOk) {
                Log.w(TAG, "Inline SpeechRecognizer unavailable (systemDialogOk=$dialogOk)")
                _state.value = _state.value.copy(
                    isAvailable = false,
                    systemDialogAvailable = dialogOk,
                    isListening = false,
                    isRecognizingFinal = false,
                    error = SpeechError.Unavailable
                )
                return@post
            }

            try {
                recognizer?.cancel()
                recognizer?.destroy()
            } catch (_: Exception) {
                // Safe cleanup before recreating
            }

            try {
                recognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                    setRecognitionListener(createListener())
                }
                val intent = buildRecognitionIntent(bcp47LocaleTag)
                _state.value = _state.value.copy(
                    isAvailable = true,
                    systemDialogAvailable = dialogOk,
                    isListening = true,
                    isRecognizingFinal = false,
                    partialText = "",
                    rmsDb = 0f,
                    error = null
                )
                recognizer?.startListening(intent)
            } catch (e: SecurityException) {
                Log.w(TAG, "SecurityException starting speech recognizer", e)
                _state.value = _state.value.copy(
                    isListening = false,
                    isRecognizingFinal = false,
                    error = SpeechError.PermissionDenied
                )
            } catch (e: Exception) {
                Log.w(TAG, "Exception starting speech recognizer", e)
                _state.value = _state.value.copy(
                    isListening = false,
                    isRecognizingFinal = false,
                    error = SpeechError.Client
                )
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                recognizer?.stopListening()
            } catch (_: Exception) {
                // Safe ignore on stop race
            }
            _state.value = _state.value.copy(
                isListening = false,
                rmsDb = 0f
            )
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    private fun createListener(): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.value = _state.value.copy(
                isListening = true,
                isRecognizingFinal = false,
                error = null
            )
        }

        override fun onBeginningOfSpeech() {
            _state.value = _state.value.copy(isListening = true)
        }

        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _state.value = _state.value.copy(rmsDb = normalized)
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            // Keep UI in processing state until onResults/onError arrives
            _state.value = _state.value.copy(
                isListening = false,
                isRecognizingFinal = true,
                rmsDb = 0f
            )
        }

        override fun onError(errorCode: Int) {
            Log.w(TAG, "SpeechRecognizer onError code=$errorCode locale=$lastRequestedLocale")

            // Automatic one-time retry without strict regional locale when language isn't installed
            if ((errorCode == ERROR_LANGUAGE_NOT_SUPPORTED || errorCode == ERROR_LANGUAGE_UNAVAILABLE) &&
                !retriedWithoutStrictLocale
            ) {
                retriedWithoutStrictLocale = true
                val baseLang = lastRequestedLocale.substringBefore('-').takeIf { it.isNotBlank() }
                Log.i(TAG, "Retrying speech recognition with relaxed locale=$baseLang")
                startListeningInternal(null)
                return
            }

            val mapped = when (errorCode) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> SpeechError.PermissionDenied
                SpeechRecognizer.ERROR_NO_MATCH -> SpeechError.NoMatch
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> SpeechError.Timeout
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> SpeechError.Network
                SpeechRecognizer.ERROR_AUDIO -> SpeechError.Audio
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> SpeechError.Busy
                SpeechRecognizer.ERROR_CLIENT -> SpeechError.Client
                SpeechRecognizer.ERROR_SERVER -> SpeechError.Server
                ERROR_LANGUAGE_NOT_SUPPORTED, ERROR_LANGUAGE_UNAVAILABLE -> SpeechError.LanguageNotSupported
                ERROR_TOO_MANY_REQUESTS -> SpeechError.TooManyRequests
                else -> SpeechError.Generic
            }
            _state.value = _state.value.copy(
                isListening = false,
                isRecognizingFinal = false,
                rmsDb = 0f,
                partialText = "",
                error = mapped
            )
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val transcript = matches?.firstOrNull { !it.isNullOrBlank() }?.trim().orEmpty()
            _state.value = _state.value.copy(
                isListening = false,
                isRecognizingFinal = false,
                rmsDb = 0f,
                partialText = ""
            )
            if (transcript.isNotEmpty()) {
                onFinalResult(transcript)
            } else {
                _state.value = _state.value.copy(error = SpeechError.NoMatch)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull { !it.isNullOrBlank() }
                ?.trim()
                .orEmpty()
            if (partial.isNotEmpty()) {
                _state.value = _state.value.copy(partialText = partial)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    fun destroy() {
        mainHandler.post {
            try {
                recognizer?.cancel()
                recognizer?.destroy()
            } catch (_: Exception) {
                // Safe ignore on teardown
            } finally {
                recognizer = null
            }
        }
    }

    companion object {
        private const val TAG = "JarvisSTT"
        private const val ERROR_TOO_MANY_REQUESTS = 10
        private const val ERROR_LANGUAGE_NOT_SUPPORTED = 12
        private const val ERROR_LANGUAGE_UNAVAILABLE = 13
    }
}
