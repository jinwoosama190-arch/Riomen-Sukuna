package com.example.util

import android.content.Context
import android.content.res.Configuration
import com.example.core.model.AppLanguage
import java.util.Locale

object LocaleHelper {

    fun resolveEffectiveLocale(appLanguage: AppLanguage): Locale {
        return when (appLanguage) {
            AppLanguage.ENGLISH -> Locale.forLanguageTag("en")
            AppLanguage.ARABIC -> Locale.forLanguageTag("ar")
            AppLanguage.SYSTEM -> {
                val system = Locale.getDefault()
                if (system.language.startsWith("ar", ignoreCase = true)) {
                    Locale.forLanguageTag("ar")
                } else {
                    Locale.forLanguageTag("en")
                }
            }
        }
    }

    fun isArabicLocale(locale: Locale): Boolean =
        locale.language.startsWith("ar", ignoreCase = true)

    fun isArabicText(text: String): Boolean {
        val arabicCount = text.count { ch -> ch in '\u0600'..'\u06FF' || ch in '\u0750'..'\u077F' || ch in '\u08A0'..'\u08FF' }
        val latinCount = text.count { ch -> ch in 'A'..'Z' || ch in 'a'..'z' }
        return arabicCount > 0 && arabicCount >= latinCount
    }

    fun createLocalizedContext(baseContext: Context, locale: Locale): Context {
        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return baseContext.createConfigurationContext(config)
    }
}
