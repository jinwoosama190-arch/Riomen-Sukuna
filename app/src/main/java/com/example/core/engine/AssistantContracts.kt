package com.example.core.engine

import com.example.core.model.ChatMessage
import com.example.core.model.MessageSource
import com.example.core.model.ModuleAvailability
import com.example.core.model.TtsEngineState

/**
 * Contract for pluggable assistant reasoning engines.
 * Future cloud or on-device AI models can implement this interface
 * without changing the UI or voice layers.
 */
interface AssistantEngine {
    val engineId: String
    val availability: ModuleAvailability

    suspend fun processInput(request: AssistantRequest): AssistantResponse
}

data class AssistantRequest(
    val userText: String,
    val fromVoice: Boolean,
    val isArabic: Boolean,
    val echoMode: Boolean,
    val diagnostics: VoiceDiagnostics
)

data class VoiceDiagnostics(
    val sttAvailable: Boolean,
    val hasMicPermission: Boolean,
    val ttsState: TtsEngineState,
    val activeLocaleTag: String
)

data class AssistantResponse(
    val text: String,
    val source: MessageSource,
    val isArabic: Boolean,
    val shouldSpeakText: String = text
)

/**
 * Contract for pluggable conversation and long-term memory stores.
 * Version 1 uses an in-memory session-only store.
 */
interface MemoryStore {
    val availability: ModuleAvailability
    fun getMessages(): List<ChatMessage>
    fun append(message: ChatMessage)
    fun clear()
}

/**
 * Contract for future device automation plugins (alarms, media, smart home, intents).
 * Version 1 binds a strict no-op implementation that never claims actions ran.
 */
interface DeviceAutomationBridge {
    val availability: ModuleAvailability
    suspend fun tryExecute(intentPhrase: String): AutomationResult
}

sealed class AutomationResult {
    data object NotConnected : AutomationResult()
    data class Executed(val summary: String) : AutomationResult()
    data class Rejected(val reason: String) : AutomationResult()
}
