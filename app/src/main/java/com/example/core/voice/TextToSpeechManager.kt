package com.example.core.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.core.model.TtsEngineState
import com.example.core.model.VoiceOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

enum class TtsSpeakResult {
    STARTED,
    QUEUED_INITIALIZING,
    LANGUAGE_MISSING,
    ENGINE_UNAVAILABLE,
    EMPTY_TEXT
}

data class TextToSpeechUiState(
    val engineState: TtsEngineState = TtsEngineState.INITIALIZING,
    val isSpeaking: Boolean = false,
    val activeMessageId: String? = null,
    val availableVoices: List<VoiceOption> = emptyList(),
    val activeEnginePackage: String? = null,
    val mediaVolumePercent: Int = 100,
    val isMediaMuted: Boolean = false,
    val lastError: TtsSpeakResult? = null
)

private data class PendingUtterance(
    val text: String,
    val utteranceId: String,
    val bcp47LocaleTag: String,
    val rate: Float,
    val pitch: Float,
    val voiceName: String?
)

class TextToSpeechManager(private val context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var tts: TextToSpeech? = null
    private var cachedVoices: List<Voice> = emptyList()
    private var activeLocaleTag: String = "en-US"
    private var initialized = false
    private var pendingUtterance: PendingUtterance? = null
    private var triedFallbackEngine = false

    private val _state = MutableStateFlow(TextToSpeechUiState())
    val state: StateFlow<TextToSpeechUiState> = _state.asStateFlow()

    init {
        refreshMediaVolume()
        initEngine(enginePackage = null)
    }

    private fun initEngine(enginePackage: String?) {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
            // Safe ignore
        }
        initialized = false
        _state.value = _state.value.copy(
            engineState = TtsEngineState.INITIALIZING,
            lastError = null
        )
        try {
            tts = if (enginePackage != null) {
                TextToSpeech(appContext, this, enginePackage)
            } else {
                TextToSpeech(appContext, this)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to construct TextToSpeech", e)
            _state.value = _state.value.copy(engineState = TtsEngineState.ERROR)
        }
    }

    fun reinitializeIfNeeded() {
        refreshMediaVolume()
        if (!initialized && _state.value.engineState == TtsEngineState.ERROR) {
            triedFallbackEngine = false
            initEngine(enginePackage = null)
        } else if (initialized) {
            refreshVoicesAndLanguage(activeLocaleTag, null)
        }
    }

    fun refreshMediaVolume() {
        val am = audioManager ?: return
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(0)
        val percent = ((current.toFloat() / max.toFloat()) * 100f).toInt().coerceIn(0, 100)
        _state.value = _state.value.copy(
            mediaVolumePercent = percent,
            isMediaMuted = current == 0
        )
    }

    override fun onInit(status: Int) {
        mainHandler.post {
            handleInitResult(status)
        }
    }

    private fun handleInitResult(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            initialized = true
            val engine = tts
            if (engine != null) {
                try {
                    engine.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "Could not set AudioAttributes on TTS", e)
                }

                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        mainHandler.post {
                            _state.value = _state.value.copy(
                                isSpeaking = true,
                                activeMessageId = utteranceId,
                                lastError = null
                            )
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post {
                            if (_state.value.activeMessageId == utteranceId) {
                                _state.value = _state.value.copy(
                                    isSpeaking = false,
                                    activeMessageId = null
                                )
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        Log.w(TAG, "TTS utterance error (legacy) id=$utteranceId")
                        mainHandler.post {
                            _state.value = _state.value.copy(
                                isSpeaking = false,
                                activeMessageId = null,
                                lastError = TtsSpeakResult.ENGINE_UNAVAILABLE
                            )
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        Log.w(TAG, "TTS utterance error id=$utteranceId code=$errorCode")
                        mainHandler.post {
                            _state.value = _state.value.copy(
                                isSpeaking = false,
                                activeMessageId = null,
                                lastError = when (errorCode) {
                                    TextToSpeech.ERROR_NOT_INSTALLED_YET -> TtsSpeakResult.LANGUAGE_MISSING
                                    else -> TtsSpeakResult.ENGINE_UNAVAILABLE
                                }
                            )
                        }
                    }
                })

                val defaultEngine = try {
                    engine.defaultEngine
                } catch (_: Exception) {
                    null
                }
                _state.value = _state.value.copy(activeEnginePackage = defaultEngine)
            }

            refreshVoicesAndLanguage(activeLocaleTag, null)

            // Play any utterance requested while TTS was still initializing
            pendingUtterance?.let { queued ->
                pendingUtterance = null
                mainHandler.post {
                    speakInternal(queued)
                }
            }
        } else {
            Log.w(TAG, "TTS onInit failed with status=$status")
            if (!triedFallbackEngine) {
                val fallbackPackage = try {
                    tts?.engines?.firstOrNull()?.name
                } catch (_: Exception) {
                    null
                }
                if (fallbackPackage != null) {
                    triedFallbackEngine = true
                    Log.i(TAG, "Retrying TTS init with fallback engine=$fallbackPackage")
                    initEngine(enginePackage = fallbackPackage)
                    return
                }
            }
            initialized = false
            pendingUtterance = null
            _state.value = _state.value.copy(
                engineState = TtsEngineState.ERROR,
                lastError = TtsSpeakResult.ENGINE_UNAVAILABLE
            )
        }
    }

    fun refreshVoicesAndLanguage(bcp47LocaleTag: String, preferredVoiceName: String?) {
        activeLocaleTag = bcp47LocaleTag
        if (!initialized) return
        val engine = tts ?: return

        val allVoices = try {
            engine.voices.orEmpty().toList()
        } catch (_: Exception) {
            emptyList()
        }

        val locale = Locale.forLanguageTag(bcp47LocaleTag)
        val langPrefix = locale.language.lowercase(Locale.ROOT)
        cachedVoices = allVoices
            .filter { it.locale.language.lowercase(Locale.ROOT) == langPrefix }
            .sortedWith(compareBy({ it.isNetworkConnectionRequired }, { it.name }))

        val resolvedState = resolveLanguageOnEngine(engine, locale, cachedVoices, preferredVoiceName)

        val voiceOptions = cachedVoices.take(12).mapIndexed { index, voice ->
            VoiceOption(
                name = voice.name,
                displayName = formatVoiceLabel(voice, index + 1),
                localeTag = voice.locale.toLanguageTag(),
                isNetworkRequired = voice.isNetworkConnectionRequired
            )
        }

        _state.value = _state.value.copy(
            engineState = resolvedState,
            availableVoices = voiceOptions,
            lastError = if (resolvedState == TtsEngineState.READY) null else _state.value.lastError
        )
    }

    private fun resolveLanguageOnEngine(
        engine: TextToSpeech,
        requestedLocale: Locale,
        matchingVoices: List<Voice>,
        preferredVoiceName: String?
    ): TtsEngineState {
        // 1. Honor explicit user-picked voice if still valid for this language
        if (preferredVoiceName != null) {
            val matched = matchingVoices.firstOrNull { it.name == preferredVoiceName }
            if (matched != null) {
                try {
                    engine.voice = matched
                    return TtsEngineState.READY
                } catch (_: Exception) {
                    // Fall through to locale fallback
                }
            }
        }

        // 2. Try exact locale (e.g., en-US, ar-SA)
        val exactResult = safeSetLanguage(engine, requestedLocale)
        if (isLangAvailable(exactResult)) {
            preferLocalVoiceIfAvailable(engine, matchingVoices, requestedLocale)
            return TtsEngineState.READY
        }

        // 3. Try base language only (e.g., en, ar)
        val baseLocale = Locale.forLanguageTag(requestedLocale.language)
        val baseResult = safeSetLanguage(engine, baseLocale)
        if (isLangAvailable(baseResult)) {
            preferLocalVoiceIfAvailable(engine, matchingVoices, baseLocale)
            return TtsEngineState.READY
        }

        // 4. Try any installed voice with matching language prefix (prefer offline/local)
        val bestVoice = matchingVoices.firstOrNull { !it.isNetworkConnectionRequired }
            ?: matchingVoices.firstOrNull()
        if (bestVoice != null) {
            try {
                engine.voice = bestVoice
                return TtsEngineState.READY
            } catch (_: Exception) {
                // Fall through
            }
        }

        return TtsEngineState.LANGUAGE_MISSING
    }

    private fun preferLocalVoiceIfAvailable(
        engine: TextToSpeech,
        matchingVoices: List<Voice>,
        locale: Locale
    ) {
        val localExact = matchingVoices.firstOrNull {
            !it.isNetworkConnectionRequired &&
                it.locale.country.equals(locale.country, ignoreCase = true)
        } ?: matchingVoices.firstOrNull { !it.isNetworkConnectionRequired }

        if (localExact != null) {
            try {
                engine.voice = localExact
            } catch (_: Exception) {
                // Keep engine default
            }
        }
    }

    private fun safeSetLanguage(engine: TextToSpeech, locale: Locale): Int {
        return try {
            engine.setLanguage(locale)
        } catch (_: Exception) {
            TextToSpeech.LANG_NOT_SUPPORTED
        }
    }

    private fun isLangAvailable(result: Int): Boolean {
        return result != TextToSpeech.LANG_MISSING_DATA &&
            result != TextToSpeech.LANG_NOT_SUPPORTED
    }

    private fun formatVoiceLabel(voice: Voice, index: Int): String {
        val region = voice.locale.displayCountry.takeIf { it.isNotBlank() } ?: voice.locale.toLanguageTag()
        val quality = when {
            voice.quality >= Voice.QUALITY_HIGH -> "HD"
            voice.quality >= Voice.QUALITY_NORMAL -> "Std"
            else -> "Lite"
        }
        val mode = if (voice.isNetworkConnectionRequired) "Net" else "Local"
        return "Voice $index · $region ($quality · $mode)"
    }

    fun speak(
        text: String,
        utteranceId: String = UUID.randomUUID().toString(),
        bcp47LocaleTag: String,
        rate: Float,
        pitch: Float,
        voiceName: String?
    ): TtsSpeakResult {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return TtsSpeakResult.EMPTY_TEXT

        refreshMediaVolume()

        val request = PendingUtterance(
            text = cleanText,
            utteranceId = utteranceId,
            bcp47LocaleTag = bcp47LocaleTag,
            rate = rate,
            pitch = pitch,
            voiceName = voiceName
        )

        if (!initialized) {
            if (_state.value.engineState == TtsEngineState.ERROR) {
                pendingUtterance = request
                initEngine(enginePackage = null)
                return TtsSpeakResult.QUEUED_INITIALIZING
            }
            pendingUtterance = request
            return TtsSpeakResult.QUEUED_INITIALIZING
        }

        return speakInternal(request)
    }

    private fun speakInternal(request: PendingUtterance): TtsSpeakResult {
        val engine = tts ?: return TtsSpeakResult.ENGINE_UNAVAILABLE
        val locale = Locale.forLanguageTag(request.bcp47LocaleTag)
        val langPrefix = locale.language.lowercase(Locale.ROOT)
        val allVoices = try {
            engine.voices.orEmpty().toList()
        } catch (_: Exception) {
            emptyList()
        }
        val matchingVoices = allVoices
            .filter { it.locale.language.lowercase(Locale.ROOT) == langPrefix }
            .sortedWith(compareBy({ it.isNetworkConnectionRequired }, { it.name }))

        val resolvedState = resolveLanguageOnEngine(engine, locale, matchingVoices, request.voiceName)
        if (resolvedState == TtsEngineState.LANGUAGE_MISSING) {
            Log.w(TAG, "TTS language missing for locale=${request.bcp47LocaleTag}")
            _state.value = _state.value.copy(
                engineState = TtsEngineState.LANGUAGE_MISSING,
                lastError = TtsSpeakResult.LANGUAGE_MISSING
            )
            return TtsSpeakResult.LANGUAGE_MISSING
        }

        engine.setSpeechRate(request.rate.coerceIn(0.6f, 1.6f))
        engine.setPitch(request.pitch.coerceIn(0.6f, 1.5f))

        val params = Bundle().apply {
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }

        val result = try {
            engine.speak(request.text, TextToSpeech.QUEUE_FLUSH, params, request.utteranceId)
        } catch (e: Exception) {
            Log.w(TAG, "engine.speak threw exception", e)
            TextToSpeech.ERROR
        }

        return if (result == TextToSpeech.SUCCESS) {
            _state.value = _state.value.copy(
                engineState = TtsEngineState.READY,
                isSpeaking = true,
                activeMessageId = request.utteranceId,
                lastError = null
            )
            TtsSpeakResult.STARTED
        } else {
            _state.value = _state.value.copy(
                isSpeaking = false,
                activeMessageId = null,
                lastError = TtsSpeakResult.ENGINE_UNAVAILABLE
            )
            TtsSpeakResult.ENGINE_UNAVAILABLE
        }
    }

    fun stop() {
        pendingUtterance = null
        try {
            tts?.stop()
        } catch (_: Exception) {
            // Safe ignore
        }
        _state.value = _state.value.copy(
            isSpeaking = false,
            activeMessageId = null
        )
    }

    fun clearError() {
        _state.value = _state.value.copy(lastError = null)
    }

    fun shutdown() {
        pendingUtterance = null
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
            // Safe ignore
        } finally {
            tts = null
            initialized = false
        }
    }

    companion object {
        private const val TAG = "JarvisTTS"
    }
}
