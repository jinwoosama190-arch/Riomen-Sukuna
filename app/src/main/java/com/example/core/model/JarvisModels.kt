package com.example.core.model

import androidx.compose.runtime.Immutable

enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    ENGLISH("en"),
    ARABIC("ar");

    companion object {
        fun fromStorage(value: String?): AppLanguage =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

enum class SpeechLocaleOption(val bcp47Tag: String, val displayLabel: String, val isArabic: Boolean) {
    EN_US("en-US", "English (US)", false),
    EN_GB("en-GB", "English (UK)", false),
    AR_SA("ar-SA", "العربية (السعودية)", true),
    AR_EG("ar-EG", "العربية (مصر)", true),
    AR_AE("ar-AE", "العربية (الإمارات)", true);

    companion object {
        fun fromTag(tag: String?): SpeechLocaleOption =
            entries.firstOrNull { it.bcp47Tag == tag } ?: EN_US

        fun defaultForArabic(isArabic: Boolean): SpeechLocaleOption =
            if (isArabic) AR_SA else EN_US
    }
}

enum class OrbMode {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING,
    PERMISSION_REQUIRED,
    ERROR
}

enum class MessageRole {
    USER,
    ASSISTANT
}

enum class MessageSource {
    VOICE_INPUT,
    TEXT_INPUT,
    SYSTEM_WELCOME,
    DIAGNOSTIC,
    VOICE_ECHO,
    LOCAL_NOTICE
}

@Immutable
data class ChatMessage(
    val id: String,
    val role: MessageRole,
    val text: String,
    val source: MessageSource,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isArabicText: Boolean = false
)

enum class ModuleAvailability {
    ACTIVE,
    PARTIAL,
    STANDBY,
    UNAVAILABLE
}

@Immutable
data class ModuleStatusInfo(
    val id: String,
    val availability: ModuleAvailability
)

enum class TtsEngineState {
    INITIALIZING,
    READY,
    LANGUAGE_MISSING,
    ERROR
}

@Immutable
data class VoiceOption(
    val name: String,
    val displayName: String,
    val localeTag: String,
    val isNetworkRequired: Boolean
)

@Immutable
data class UserPreferences(
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val speechLocaleTag: String? = null, // null = follow appLanguage automatically
    val autoSpeak: Boolean = true,
    val echoMode: Boolean = false,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val selectedVoiceName: String? = null,
    val hapticsEnabled: Boolean = true,
    val showHudGrid: Boolean = true
)
