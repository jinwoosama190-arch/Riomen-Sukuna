package com.example.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AppLanguage
import com.example.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jarvisDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "jarvis_preferences"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val SPEECH_LOCALE = stringPreferencesKey("speech_locale")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val ECHO_MODE = booleanPreferencesKey("echo_mode")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val SELECTED_VOICE = stringPreferencesKey("selected_voice")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SHOW_HUD_GRID = booleanPreferencesKey("show_hud_grid")
    }

    val preferencesFlow: Flow<UserPreferences> = context.jarvisDataStore.data.map { prefs ->
        UserPreferences(
            appLanguage = AppLanguage.fromStorage(prefs[Keys.APP_LANGUAGE]),
            speechLocaleTag = prefs[Keys.SPEECH_LOCALE],
            autoSpeak = prefs[Keys.AUTO_SPEAK] ?: true,
            echoMode = prefs[Keys.ECHO_MODE] ?: false,
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.6f, 1.6f),
            speechPitch = (prefs[Keys.SPEECH_PITCH] ?: 1.0f).coerceIn(0.6f, 1.5f),
            selectedVoiceName = prefs[Keys.SELECTED_VOICE],
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            showHudGrid = prefs[Keys.SHOW_HUD_GRID] ?: true
        )
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.jarvisDataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.name
            // Clear manual speech locale override when switching main language family so STT/TTS stay aligned
            prefs.remove(Keys.SPEECH_LOCALE)
            prefs.remove(Keys.SELECTED_VOICE)
        }
    }

    suspend fun setSpeechLocale(bcp47Tag: String) {
        context.jarvisDataStore.edit { prefs ->
            prefs[Keys.SPEECH_LOCALE] = bcp47Tag
            prefs.remove(Keys.SELECTED_VOICE)
        }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setEchoMode(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.ECHO_MODE] = enabled }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.jarvisDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.6f) }
    }

    suspend fun setSpeechPitch(pitch: Float) {
        context.jarvisDataStore.edit { it[Keys.SPEECH_PITCH] = pitch.coerceIn(0.6f, 1.5f) }
    }

    suspend fun setSelectedVoiceName(voiceName: String?) {
        context.jarvisDataStore.edit { prefs ->
            if (voiceName == null) {
                prefs.remove(Keys.SELECTED_VOICE)
            } else {
                prefs[Keys.SELECTED_VOICE] = voiceName
            }
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setShowHudGrid(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.SHOW_HUD_GRID] = enabled }
    }
}
