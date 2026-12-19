package com.example.core.engine

import android.content.Context
import com.example.R
import com.example.core.model.MessageSource
import com.example.core.model.ModuleAvailability
import com.example.core.model.TtsEngineState
import com.example.util.LocaleHelper
import java.util.Locale

/**
 * Honest Version 1 local voice interface engine.
 * Reports real voice/TTS diagnostics and logs transcripts transparently
 * without simulating AI intelligence or claiming unexecuted actions ran.
 */
class LocalVoiceCoreEngine(
    private val baseContext: Context,
    private val automationBridge: DeviceAutomationBridge
) : AssistantEngine {

    override val engineId: String = "local_voice_core_v1"
    override val availability: ModuleAvailability = ModuleAvailability.STANDBY

    override suspend fun processInput(request: AssistantRequest): AssistantResponse {
        val locale = if (request.isArabic) Locale.forLanguageTag("ar") else Locale.forLanguageTag("en")
        val ctx = LocaleHelper.createLocalizedContext(baseContext, locale)
        val trimmed = request.userText.trim()
        val normalized = trimmed.lowercase(Locale.ROOT)

        // 1. Echo test mode explicitly returns the user's exact text for TTS testing
        if (request.echoMode) {
            return AssistantResponse(
                text = ctx.getString(R.string.reply_echo_prefix, trimmed),
                source = MessageSource.VOICE_ECHO,
                isArabic = request.isArabic,
                shouldSpeakText = trimmed
            )
        }

        // 2. Real local diagnostics check
        if (matchesStatusQuery(normalized)) {
            val sttLabel = when {
                !request.diagnostics.sttAvailable -> ctx.getString(R.string.diag_unavailable)
                !request.diagnostics.hasMicPermission -> ctx.getString(R.string.diag_perm_needed)
                else -> ctx.getString(R.string.diag_ready)
            }
            val ttsLabel = when (request.diagnostics.ttsState) {
                TtsEngineState.READY -> ctx.getString(R.string.diag_ready)
                TtsEngineState.INITIALIZING -> ctx.getString(R.string.settings_tts_initializing)
                TtsEngineState.LANGUAGE_MISSING -> ctx.getString(R.string.settings_tts_missing_lang)
                TtsEngineState.ERROR -> ctx.getString(R.string.diag_unavailable)
            }
            val body = ctx.getString(
                R.string.reply_status_format,
                sttLabel,
                ttsLabel,
                request.diagnostics.activeLocaleTag
            )
            return AssistantResponse(
                text = body,
                source = MessageSource.DIAGNOSTIC,
                isArabic = request.isArabic
            )
        }

        // 3. Honest capabilities inquiry
        if (matchesCapabilitiesQuery(normalized)) {
            return AssistantResponse(
                text = ctx.getString(R.string.reply_capabilities),
                source = MessageSource.DIAGNOSTIC,
                isArabic = request.isArabic
            )
        }

        // 4. Simple greeting acknowledgement
        if (matchesGreeting(normalized)) {
            return AssistantResponse(
                text = ctx.getString(R.string.reply_greeting),
                source = MessageSource.LOCAL_NOTICE,
                isArabic = request.isArabic
            )
        }

        // 5. Device command phrasing: pass through automation bridge honestly (never fake execution)
        if (looksLikeCommand(normalized)) {
            val autoResult = automationBridge.tryExecute(trimmed)
            if (autoResult is AutomationResult.NotConnected) {
                return AssistantResponse(
                    text = ctx.getString(R.string.reply_command_blocked_format, trimmed),
                    source = MessageSource.LOCAL_NOTICE,
                    isArabic = request.isArabic
                )
            }
        }

        // 6. General message: transparently note no AI reasoning module is connected in v1
        return AssistantResponse(
            text = ctx.getString(R.string.reply_unconnected_format, trimmed),
            source = MessageSource.LOCAL_NOTICE,
            isArabic = request.isArabic
        )
    }

    private fun matchesStatusQuery(text: String): Boolean {
        val keywords = listOf(
            "status", "diagnostic", "system status", "health", "check",
            "الحالة", "حالة", "حالة النظام", "تشخيص", "فحص"
        )
        return keywords.any { text == it || text.contains(it) }
    }

    private fun matchesCapabilitiesQuery(text: String): Boolean {
        val keywords = listOf(
            "what can you do", "help", "capabilities", "commands", "features",
            "مساعدة", "ماذا تستطيع", "امكانيات", "إمكانيات", "قدراتك", "الاوامر", "الأوامر"
        )
        return keywords.any { text.contains(it) }
    }

    private fun matchesGreeting(text: String): Boolean {
        val greetings = listOf(
            "hi", "hello", "hey", "jarvis", "good morning", "good evening", "test voice",
            "hello, test voice output",
            "مرحبا", "مرحباً", "اهلا", "أهلا", "أهلاً", "السلام عليكم", "جارفيس",
            "اختبار الصوت", "مرحبا، اختبار الإخراج الصوتي"
        )
        return greetings.any { text == it || text.startsWith("$it ") }
    }

    private fun looksLikeCommand(text: String): Boolean {
        val commandPrefixes = listOf(
            "turn on", "turn off", "switch on", "switch off", "open ", "launch ",
            "call ", "text ", "send ", "set alarm", "set timer", "remind me",
            "play ", "volume", "brightness", "wifi", "wi-fi", "bluetooth", "flashlight",
            "شغل", "شغّل", "اطفئ", "أطفئ", "افتح", "اتصل", "ارسل", "أرسل",
            "اضبط", "المنبه", "مؤقت", "تذكير", "واي فاي", "بلوتوث", "الصوت", "السطوع", "الكشاف"
        )
        return commandPrefixes.any { text.contains(it) }
    }
}
