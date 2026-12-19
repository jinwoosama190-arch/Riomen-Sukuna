package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.data.UserPreferencesRepository
import com.example.core.engine.AssistantEngine
import com.example.core.engine.AssistantRequest
import com.example.core.engine.DeviceAutomationBridge
import com.example.core.engine.InMemorySessionStore
import com.example.core.engine.LocalVoiceCoreEngine
import com.example.core.engine.MemoryStore
import com.example.core.engine.NoOpAutomationBridge
import com.example.core.engine.VoiceDiagnostics
import com.example.core.model.AppLanguage
import com.example.core.model.ChatMessage
import com.example.core.model.MessageRole
import com.example.core.model.MessageSource
import com.example.core.model.ModuleAvailability
import com.example.core.model.ModuleStatusInfo
import com.example.core.model.OrbMode
import com.example.core.model.SpeechLocaleOption
import com.example.core.model.TtsEngineState
import com.example.core.model.UserPreferences
import com.example.core.model.VoiceOption
import com.example.core.voice.SpeechError
import com.example.core.voice.SpeechRecognitionManager
import com.example.core.voice.TextToSpeechManager
import com.example.core.voice.TtsSpeakResult
import com.example.util.LocaleHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

data class JarvisUiState(
    val preferences: UserPreferences = UserPreferences(),
    val effectiveLocale: Locale = Locale.forLanguageTag("en"),
    val isArabicUi: Boolean = false,
    val activeSpeechLocale: SpeechLocaleOption = SpeechLocaleOption.EN_US,
    val messages: List<ChatMessage> = emptyList(),
    val inputText: String = "",
    val hasMicPermission: Boolean = false,
    val sttAvailable: Boolean = false,
    val systemDialogAvailable: Boolean = false,
    val isListening: Boolean = false,
    val isProcessing: Boolean = false,
    val partialTranscript: String = "",
    val rmsDb: Float = 0f,
    val ttsState: TtsEngineState = TtsEngineState.INITIALIZING,
    val ttsEnginePackage: String? = null,
    val mediaVolumePercent: Int = 100,
    val isMediaMuted: Boolean = false,
    val isSpeaking: Boolean = false,
    val activeSpeakingMessageId: String? = null,
    val availableVoices: List<VoiceOption> = emptyList(),
    val bannerMessageRes: Int? = null,
    val showSystemMicFallbackAction: Boolean = false,
    val showTtsSettingsAction: Boolean = false,
    val orbMode: OrbMode = OrbMode.IDLE,
    val modules: List<ModuleStatusInfo> = emptyList()
)

class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = UserPreferencesRepository(application)
    private val memoryStore: MemoryStore = InMemorySessionStore()
    private val automationBridge: DeviceAutomationBridge = NoOpAutomationBridge()
    private val assistantEngine: AssistantEngine = LocalVoiceCoreEngine(application, automationBridge)

    private val ttsManager = TextToSpeechManager(application)
    private val speechManager = SpeechRecognitionManager(application) { finalTranscript ->
        submitMessage(rawText = finalTranscript, fromVoice = true)
    }

    private val _uiState = MutableStateFlow(JarvisUiState())
    val uiState: StateFlow<JarvisUiState> = _uiState.asStateFlow()

    private var welcomeInitialized = false
    private var sttProcessingActive = false

    init {
        observePreferences()
        observeSpeechState()
        observeTtsState()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                val effectiveLocale = LocaleHelper.resolveEffectiveLocale(prefs.appLanguage)
                val isArabicUi = LocaleHelper.isArabicLocale(effectiveLocale)
                val speechLocale = if (prefs.speechLocaleTag != null) {
                    SpeechLocaleOption.fromTag(prefs.speechLocaleTag)
                } else {
                    SpeechLocaleOption.defaultForArabic(isArabicUi)
                }

                ttsManager.refreshVoicesAndLanguage(
                    bcp47LocaleTag = speechLocale.bcp47Tag,
                    preferredVoiceName = prefs.selectedVoiceName
                )

                _uiState.update { current ->
                    val next = current.copy(
                        preferences = prefs,
                        effectiveLocale = effectiveLocale,
                        isArabicUi = isArabicUi,
                        activeSpeechLocale = speechLocale
                    )
                    recomputeDerived(next)
                }

                if (!welcomeInitialized) {
                    welcomeInitialized = true
                    seedWelcomeMessage(effectiveLocale, isArabicUi)
                }
            }
        }
    }

    private fun seedWelcomeMessage(locale: Locale, isArabic: Boolean) {
        val localizedCtx = LocaleHelper.createLocalizedContext(getApplication(), locale)
        val welcome = ChatMessage(
            id = "welcome_${UUID.randomUUID()}",
            role = MessageRole.ASSISTANT,
            text = localizedCtx.getString(R.string.welcome_message),
            source = MessageSource.SYSTEM_WELCOME,
            isArabicText = isArabic
        )
        memoryStore.append(welcome)
        _uiState.update { it.copy(messages = memoryStore.getMessages()) }
    }

    private fun observeSpeechState() {
        viewModelScope.launch {
            speechManager.state.collect { stt ->
                sttProcessingActive = stt.isRecognizingFinal
                val errorRes = stt.error?.let { mapSpeechError(it) }
                val offerDialogFallback = stt.error?.suggestsSystemDialogFallback == true &&
                    stt.systemDialogAvailable
                _uiState.update { current ->
                    val next = current.copy(
                        sttAvailable = stt.isAvailable,
                        systemDialogAvailable = stt.systemDialogAvailable,
                        isListening = stt.isListening,
                        isProcessing = current.isProcessing || stt.isRecognizingFinal,
                        partialTranscript = stt.partialText,
                        rmsDb = stt.rmsDb,
                        bannerMessageRes = errorRes ?: current.bannerMessageRes,
                        showSystemMicFallbackAction = if (errorRes != null) offerDialogFallback else current.showSystemMicFallbackAction,
                        showTtsSettingsAction = if (errorRes != null) false else current.showTtsSettingsAction
                    )
                    recomputeDerived(next)
                }
            }
        }
    }

    private fun observeTtsState() {
        viewModelScope.launch {
            ttsManager.state.collect { tts ->
                val ttsErrRes = when (tts.lastError) {
                    TtsSpeakResult.LANGUAGE_MISSING -> R.string.error_tts_language_missing
                    TtsSpeakResult.ENGINE_UNAVAILABLE -> R.string.error_tts_unavailable
                    TtsSpeakResult.EMPTY_TEXT -> R.string.error_tts_empty
                    else -> null
                }
                val isStaleTtsBanner = tts.engineState == TtsEngineState.READY &&
                    tts.lastError == null &&
                    (_uiState.value.bannerMessageRes == R.string.error_tts_unavailable ||
                        _uiState.value.bannerMessageRes == R.string.error_tts_language_missing ||
                        _uiState.value.bannerMessageRes == R.string.error_tts_initializing)

                _uiState.update { current ->
                    val nextBanner = when {
                        ttsErrRes != null -> ttsErrRes
                        isStaleTtsBanner -> null
                        else -> current.bannerMessageRes
                    }
                    val next = current.copy(
                        ttsState = tts.engineState,
                        ttsEnginePackage = tts.activeEnginePackage,
                        mediaVolumePercent = tts.mediaVolumePercent,
                        isMediaMuted = tts.isMediaMuted,
                        isSpeaking = tts.isSpeaking,
                        activeSpeakingMessageId = tts.activeMessageId,
                        availableVoices = tts.availableVoices,
                        bannerMessageRes = nextBanner,
                        showTtsSettingsAction = when {
                            ttsErrRes == R.string.error_tts_unavailable ||
                                ttsErrRes == R.string.error_tts_language_missing -> true
                            isStaleTtsBanner -> false
                            else -> current.showTtsSettingsAction
                        },
                        showSystemMicFallbackAction = if (ttsErrRes != null) false else current.showSystemMicFallbackAction
                    )
                    recomputeDerived(next)
                }
            }
        }
    }

    private fun recomputeDerived(state: JarvisUiState): JarvisUiState {
        val sttOperational = (state.sttAvailable || state.systemDialogAvailable) && state.hasMicPermission
        val voiceAvailability = when {
            sttOperational && state.ttsState == TtsEngineState.READY -> ModuleAvailability.ACTIVE
            sttOperational || state.ttsState == TtsEngineState.READY -> ModuleAvailability.PARTIAL
            else -> ModuleAvailability.UNAVAILABLE
        }
        val modules = listOf(
            ModuleStatusInfo(id = "voice", availability = voiceAvailability),
            ModuleStatusInfo(id = "ai", availability = assistantEngine.availability),
            ModuleStatusInfo(id = "memory", availability = memoryStore.availability),
            ModuleStatusInfo(id = "automation", availability = automationBridge.availability)
        )
        val orbMode = when {
            state.isListening -> OrbMode.LISTENING
            state.isProcessing -> OrbMode.PROCESSING
            state.isSpeaking -> OrbMode.SPEAKING
            state.bannerMessageRes != null && state.bannerMessageRes != R.string.error_tts_initializing &&
                state.bannerMessageRes != R.string.error_tts_muted -> OrbMode.ERROR
            !state.hasMicPermission -> OrbMode.PERMISSION_REQUIRED
            else -> OrbMode.IDLE
        }
        return state.copy(modules = modules, orbMode = orbMode)
    }

    fun onAppResumed(micPermissionGranted: Boolean) {
        val inlineAvailable = speechManager.refreshAvailability()
        ttsManager.reinitializeIfNeeded()
        _uiState.update { current ->
            val next = current.copy(
                hasMicPermission = micPermissionGranted,
                sttAvailable = inlineAvailable,
                bannerMessageRes = if (micPermissionGranted && current.bannerMessageRes == R.string.error_mic_denied) {
                    null
                } else {
                    current.bannerMessageRes
                }
            )
            recomputeDerived(next)
        }
    }

    fun onMicPermissionDenied() {
        _uiState.update { current ->
            val next = current.copy(
                hasMicPermission = false,
                bannerMessageRes = R.string.error_mic_denied,
                showSystemMicFallbackAction = false,
                showTtsSettingsAction = false
            )
            recomputeDerived(next)
        }
    }

    fun onInputTextChanged(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun dismissBanner() {
        speechManager.clearError()
        ttsManager.clearError()
        _uiState.update { current ->
            recomputeDerived(
                current.copy(
                    bannerMessageRes = null,
                    showSystemMicFallbackAction = false,
                    showTtsSettingsAction = false
                )
            )
        }
    }

    fun buildSystemSpeechIntent(promptText: String): Intent {
        return speechManager.buildRecognitionIntent(
            bcp47LocaleTag = _uiState.value.activeSpeechLocale.bcp47Tag,
            promptText = promptText
        )
    }

    fun onSystemSpeechResult(transcript: String) {
        dismissBanner()
        submitMessage(rawText = transcript, fromVoice = true)
    }

    fun startListeningOrSuggestFallback(onLaunchSystemDialog: () -> Unit) {
        val current = _uiState.value
        if (!current.hasMicPermission) {
            _uiState.update {
                recomputeDerived(it.copy(bannerMessageRes = R.string.error_mic_denied))
            }
            return
        }
        if (current.isSpeaking) {
            ttsManager.stop()
        }
        dismissBanner()

        val inlineAvailable = speechManager.refreshAvailability()
        if (!inlineAvailable && _uiState.value.systemDialogAvailable) {
            onLaunchSystemDialog()
            return
        }
        speechManager.startListening(current.activeSpeechLocale.bcp47Tag)
    }

    fun stopListening() {
        speechManager.stopListening()
    }

    fun submitTypedMessage() {
        val text = _uiState.value.inputText.trim()
        if (text.isEmpty()) return
        _uiState.update { it.copy(inputText = "") }
        submitMessage(rawText = text, fromVoice = false)
    }

    fun submitQuickPrompt(text: String) {
        submitMessage(rawText = text, fromVoice = false)
    }

    private fun submitMessage(rawText: String, fromVoice: Boolean) {
        val clean = rawText.trim()
        if (clean.isEmpty()) return

        if (_uiState.value.isSpeaking) {
            ttsManager.stop()
        }

        val current = _uiState.value
        val arabicInput = LocaleHelper.isArabicText(clean) || current.isArabicUi

        val userMessage = ChatMessage(
            id = "user_${UUID.randomUUID()}",
            role = MessageRole.USER,
            text = clean,
            source = if (fromVoice) MessageSource.VOICE_INPUT else MessageSource.TEXT_INPUT,
            isArabicText = arabicInput
        )
        memoryStore.append(userMessage)
        _uiState.update { state ->
            recomputeDerived(
                state.copy(
                    messages = memoryStore.getMessages(),
                    isProcessing = true,
                    partialTranscript = "",
                    bannerMessageRes = null,
                    showSystemMicFallbackAction = false,
                    showTtsSettingsAction = false
                )
            )
        }

        viewModelScope.launch {
            delay(220)
            val snapshot = _uiState.value
            val response = assistantEngine.processInput(
                AssistantRequest(
                    userText = clean,
                    fromVoice = fromVoice,
                    isArabic = snapshot.isArabicUi || LocaleHelper.isArabicText(clean),
                    echoMode = snapshot.preferences.echoMode,
                    diagnostics = VoiceDiagnostics(
                        sttAvailable = snapshot.sttAvailable || snapshot.systemDialogAvailable,
                        hasMicPermission = snapshot.hasMicPermission,
                        ttsState = snapshot.ttsState,
                        activeLocaleTag = snapshot.activeSpeechLocale.bcp47Tag
                    )
                )
            )

            val assistantMsg = ChatMessage(
                id = "asst_${UUID.randomUUID()}",
                role = MessageRole.ASSISTANT,
                text = response.text,
                source = response.source,
                isArabicText = response.isArabic
            )
            memoryStore.append(assistantMsg)
            _uiState.update { state ->
                recomputeDerived(
                    state.copy(
                        messages = memoryStore.getMessages(),
                        isProcessing = sttProcessingActive
                    )
                )
            }

            if (snapshot.preferences.autoSpeak) {
                speakMessage(assistantMsg.copy(text = response.shouldSpeakText))
            }
        }
    }

    fun toggleSpeakMessage(message: ChatMessage) {
        val current = _uiState.value
        if (current.isSpeaking && current.activeSpeakingMessageId == message.id) {
            stopSpeaking()
        } else {
            speakMessage(message)
        }
    }

    private fun speakMessage(message: ChatMessage) {
        val current = _uiState.value
        if (current.isListening) {
            speechManager.stopListening()
        }
        val speechTag = when {
            message.isArabicText && !current.activeSpeechLocale.isArabic -> SpeechLocaleOption.AR_SA.bcp47Tag
            !message.isArabicText && current.activeSpeechLocale.isArabic -> SpeechLocaleOption.EN_US.bcp47Tag
            else -> current.activeSpeechLocale.bcp47Tag
        }
        val result = ttsManager.speak(
            text = message.text,
            utteranceId = message.id,
            bcp47LocaleTag = speechTag,
            rate = current.preferences.speechRate,
            pitch = current.preferences.speechPitch,
            voiceName = current.preferences.selectedVoiceName
        )
        handleSpeakResult(result)
    }

    fun testVoice(localizedContext: Context) {
        val current = _uiState.value
        if (current.isSpeaking && current.activeSpeakingMessageId == TEST_UTTERANCE_ID) {
            stopSpeaking()
            return
        }
        if (current.isListening) {
            speechManager.stopListening()
        }
        val sampleText = localizedContext.getString(R.string.settings_test_sample)
        val result = ttsManager.speak(
            text = sampleText,
            utteranceId = TEST_UTTERANCE_ID,
            bcp47LocaleTag = current.activeSpeechLocale.bcp47Tag,
            rate = current.preferences.speechRate,
            pitch = current.preferences.speechPitch,
            voiceName = current.preferences.selectedVoiceName
        )
        handleSpeakResult(result)
    }

    private fun handleSpeakResult(result: TtsSpeakResult) {
        ttsManager.refreshMediaVolume()
        val muted = ttsManager.state.value.isMediaMuted
        when (result) {
            TtsSpeakResult.STARTED -> {
                if (muted) {
                    _uiState.update {
                        recomputeDerived(
                            it.copy(
                                bannerMessageRes = R.string.error_tts_muted,
                                showTtsSettingsAction = false,
                                showSystemMicFallbackAction = false
                            )
                        )
                    }
                }
            }
            TtsSpeakResult.QUEUED_INITIALIZING -> {
                _uiState.update {
                    recomputeDerived(
                        it.copy(
                            bannerMessageRes = R.string.error_tts_initializing,
                            showTtsSettingsAction = false,
                            showSystemMicFallbackAction = false
                        )
                    )
                }
            }
            TtsSpeakResult.LANGUAGE_MISSING -> {
                _uiState.update {
                    recomputeDerived(
                        it.copy(
                            bannerMessageRes = R.string.error_tts_language_missing,
                            showTtsSettingsAction = true,
                            showSystemMicFallbackAction = false
                        )
                    )
                }
            }
            TtsSpeakResult.ENGINE_UNAVAILABLE -> {
                _uiState.update {
                    recomputeDerived(
                        it.copy(
                            bannerMessageRes = R.string.error_tts_unavailable,
                            showTtsSettingsAction = true,
                            showSystemMicFallbackAction = false
                        )
                    )
                }
            }
            TtsSpeakResult.EMPTY_TEXT -> {
                _uiState.update {
                    recomputeDerived(it.copy(bannerMessageRes = R.string.error_tts_empty))
                }
            }
        }
    }

    fun stopSpeaking() {
        ttsManager.stop()
    }

    fun clearConversation() {
        stopSpeaking()
        memoryStore.clear()
        val state = _uiState.value
        seedWelcomeMessage(state.effectiveLocale, state.isArabicUi)
    }

    // Preference updates
    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsRepo.setAppLanguage(language) }
    }

    fun setSpeechLocale(option: SpeechLocaleOption) {
        viewModelScope.launch { prefsRepo.setSpeechLocale(option.bcp47Tag) }
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoSpeak(enabled) }
    }

    fun setEchoMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setEchoMode(enabled) }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch { prefsRepo.setSpeechRate(rate) }
    }

    fun setSpeechPitch(pitch: Float) {
        viewModelScope.launch { prefsRepo.setSpeechPitch(pitch) }
    }

    fun setSelectedVoice(voiceName: String?) {
        viewModelScope.launch { prefsRepo.setSelectedVoiceName(voiceName) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHapticsEnabled(enabled) }
    }

    fun setShowHudGrid(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShowHudGrid(enabled) }
    }

    private fun mapSpeechError(error: SpeechError): Int = when (error) {
        SpeechError.Unavailable -> R.string.error_stt_unavailable
        SpeechError.PermissionDenied -> R.string.error_mic_denied
        SpeechError.NoMatch -> R.string.error_stt_no_match
        SpeechError.Timeout -> R.string.error_stt_timeout
        SpeechError.Network -> R.string.error_stt_network
        SpeechError.Audio -> R.string.error_stt_audio
        SpeechError.Busy -> R.string.error_stt_busy
        SpeechError.Client -> R.string.error_stt_client
        SpeechError.Server -> R.string.error_stt_server
        SpeechError.LanguageNotSupported -> R.string.error_stt_language
        SpeechError.TooManyRequests -> R.string.error_stt_rate_limit
        SpeechError.Generic -> R.string.error_stt_generic
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.destroy()
        ttsManager.shutdown()
    }

    companion object {
        const val TEST_UTTERANCE_ID = "settings_voice_test"
    }
}
