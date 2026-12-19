package com.example.core.engine

import com.example.core.model.ChatMessage
import com.example.core.model.ModuleAvailability

class InMemorySessionStore : MemoryStore {
    override val availability: ModuleAvailability = ModuleAvailability.STANDBY
    private val messages = mutableListOf<ChatMessage>()

    override fun getMessages(): List<ChatMessage> = messages.toList()

    override fun append(message: ChatMessage) {
        messages.add(message)
    }

    override fun clear() {
        messages.clear()
    }
}

class NoOpAutomationBridge : DeviceAutomationBridge {
    override val availability: ModuleAvailability = ModuleAvailability.STANDBY

    override suspend fun tryExecute(intentPhrase: String): AutomationResult {
        return AutomationResult.NotConnected
    }
}
