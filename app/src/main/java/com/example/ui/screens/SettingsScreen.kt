package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.AppLanguage
import com.example.core.model.ModuleAvailability
import com.example.core.model.SpeechLocaleOption
import com.example.core.model.TtsEngineState
import com.example.ui.JarvisUiState
import com.example.ui.JarvisViewModel
import com.example.ui.components.HudPanel
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JarvisThemeTokens
import java.util.Locale

@Composable
fun SettingsScreen(
    uiState: JarvisUiState,
    onSetAppLanguage: (AppLanguage) -> Unit,
    onSetSpeechLocale: (SpeechLocaleOption) -> Unit,
    onRequestMicPermission: () -> Unit,
    onLaunchSystemMic: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onInstallTtsVoices: () -> Unit,
    onSetAutoSpeak: (Boolean) -> Unit,
    onSetEchoMode: (Boolean) -> Unit,
    onSetSpeechRate: (Float) -> Unit,
    onSetSpeechPitch: (Float) -> Unit,
    onSetSelectedVoice: (String?) -> Unit,
    onTestVoice: () -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetShowHudGrid: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = JarvisThemeTokens.colors
    val context = LocalContext.current
    val prefs = uiState.preferences
    val isTestingVoice = uiState.isSpeaking &&
        uiState.activeSpeakingMessageId == JarvisViewModel.TEST_UTTERANCE_ID
    var voiceDropdownExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                StatusPill(
                    label = stringResource(R.string.core_mode_badge),
                    accentColor = ext.cyanGlow
                )
            }

            // 1. Language & RTL Direction
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HudSectionHeader(title = stringResource(R.string.settings_section_language))
                HudPanel(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = ext.cyanGlow,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.settings_language_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LanguageSegmentChip(
                                label = stringResource(R.string.settings_language_system),
                                selected = prefs.appLanguage == AppLanguage.SYSTEM,
                                testTag = "lang_option_system",
                                onClick = { onSetAppLanguage(AppLanguage.SYSTEM) },
                                modifier = Modifier.weight(1f)
                            )
                            LanguageSegmentChip(
                                label = stringResource(R.string.settings_language_en),
                                selected = prefs.appLanguage == AppLanguage.ENGLISH,
                                testTag = "lang_option_en",
                                onClick = { onSetAppLanguage(AppLanguage.ENGLISH) },
                                modifier = Modifier.weight(1f)
                            )
                            LanguageSegmentChip(
                                label = stringResource(R.string.settings_language_ar),
                                selected = prefs.appLanguage == AppLanguage.ARABIC,
                                testTag = "lang_option_ar",
                                onClick = { onSetAppLanguage(AppLanguage.ARABIC) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 2. Speech Recognition (STT)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HudSectionHeader(title = stringResource(R.string.settings_section_stt))
                HudPanel(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Mic permission row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = if (uiState.hasMicPermission) ext.statusActive else ext.statusStandby,
                                    modifier = Modifier.size(19.dp)
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.settings_mic_permission),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(
                                            if (uiState.hasMicPermission) R.string.settings_permission_granted
                                            else R.string.settings_permission_missing
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (uiState.hasMicPermission) ext.statusActive else ext.statusStandby
                                    )
                                }
                            }

                            if (!uiState.hasMicPermission) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = onRequestMicPermission,
                                        modifier = Modifier.testTag("settings_grant_mic_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.settings_grant_permission),
                                            color = ext.cyanGlow
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val intent = Intent(
                                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                Uri.fromParts("package", context.packageName, null)
                                            ).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(intent)
                                        },
                                        modifier = Modifier.testTag("settings_open_app_settings_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.settings_open_app_settings),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = ext.borderSubtle.copy(alpha = 0.7f))

                        // Recognizer service availability
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.settings_stt_engine),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (uiState.sttAvailable) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (uiState.sttAvailable) ext.statusActive else ext.statusAlert,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(
                                        if (uiState.sttAvailable) R.string.settings_stt_available
                                        else R.string.settings_stt_unavailable
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (uiState.sttAvailable) ext.statusActive else ext.statusAlert
                                )
                            }
                        }

                        HorizontalDivider(color = ext.borderSubtle.copy(alpha = 0.7f))

                        // Speech locale selector
                        Text(
                            text = stringResource(R.string.settings_stt_locale),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SpeechLocaleOption.entries.forEach { option ->
                                LanguageSegmentChip(
                                    label = option.displayLabel,
                                    selected = uiState.activeSpeechLocale == option,
                                    testTag = "stt_locale_${option.bcp47Tag}",
                                    onClick = { onSetSpeechLocale(option) }
                                )
                            }
                        }

                        if (uiState.systemDialogAvailable) {
                            OutlinedButton(
                                onClick = onLaunchSystemMic,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_launch_system_mic")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = ext.cyanGlow,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.settings_stt_system_dialog),
                                    color = ext.cyanGlow
                                )
                            }
                        }
                    }
                }
            }

            // 3. Voice Output (TTS)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HudSectionHeader(title = stringResource(R.string.settings_section_tts))
                HudPanel(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val (ttsLabelRes, ttsColor) = when (uiState.ttsState) {
                            TtsEngineState.READY -> R.string.settings_tts_ready to ext.statusActive
                            TtsEngineState.INITIALIZING -> R.string.settings_tts_initializing to ext.cyanGlow
                            TtsEngineState.LANGUAGE_MISSING -> R.string.settings_tts_missing_lang to ext.statusStandby
                            TtsEngineState.ERROR -> R.string.settings_tts_error to ext.statusAlert
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = ttsColor,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = stringResource(R.string.settings_tts_status),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            StatusPill(
                                label = stringResource(ttsLabelRes),
                                accentColor = ttsColor
                            )
                        }

                        // Real engine package & media volume diagnostics
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.settings_tts_engine_name),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = uiState.ttsEnginePackage ?: "—",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.settings_media_volume),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (uiState.isMediaMuted) {
                                    stringResource(R.string.settings_media_muted)
                                } else {
                                    "${uiState.mediaVolumePercent}%"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (uiState.isMediaMuted) ext.statusStandby else ext.statusActive
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenTtsSettings,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_open_tts_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.action_tts_settings),
                                    color = ext.cyanGlow,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = onInstallTtsVoices,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_install_voices_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.action_install_voices),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        HorizontalDivider(color = ext.borderSubtle.copy(alpha = 0.7f))

                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_auto_speak),
                            subtitle = stringResource(R.string.settings_auto_speak_desc),
                            checked = prefs.autoSpeak,
                            testTag = "switch_auto_speak",
                            onCheckedChange = onSetAutoSpeak
                        )

                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_echo_mode),
                            subtitle = stringResource(R.string.settings_echo_mode_desc),
                            checked = prefs.echoMode,
                            testTag = "switch_echo_mode",
                            onCheckedChange = onSetEchoMode
                        )

                        HorizontalDivider(color = ext.borderSubtle.copy(alpha = 0.7f))

                        // Speech Rate Slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_speech_rate),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = String.format(Locale.US, "%.2fx", prefs.speechRate),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ext.cyanGlow
                                )
                            }
                            Slider(
                                value = prefs.speechRate,
                                onValueChange = onSetSpeechRate,
                                valueRange = 0.6f..1.6f,
                                modifier = Modifier.testTag("slider_speech_rate"),
                                colors = SliderDefaults.colors(
                                    thumbColor = ext.cyanGlow,
                                    activeTrackColor = ext.cyanGlow,
                                    inactiveTrackColor = ext.borderSubtle
                                )
                            )
                        }

                        // Speech Pitch Slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_speech_pitch),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = String.format(Locale.US, "%.2fx", prefs.speechPitch),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ext.cyanGlow
                                )
                            }
                            Slider(
                                value = prefs.speechPitch,
                                onValueChange = onSetSpeechPitch,
                                valueRange = 0.6f..1.5f,
                                modifier = Modifier.testTag("slider_speech_pitch"),
                                colors = SliderDefaults.colors(
                                    thumbColor = ext.cyanGlow,
                                    activeTrackColor = ext.azure,
                                    inactiveTrackColor = ext.borderSubtle
                                )
                            )
                        }

                        // Installed Voice Picker
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.settings_voice_select),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (uiState.availableVoices.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.settings_voice_none),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.textMuted
                                )
                            } else {
                                val currentVoiceLabel = uiState.availableVoices
                                    .firstOrNull { it.name == prefs.selectedVoiceName }
                                    ?.displayName
                                    ?: stringResource(R.string.settings_voice_default)
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(ext.surfaceGlassElevated)
                                            .border(0.85.dp, ext.borderActive.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                            .clickable { voiceDropdownExpanded = true }
                                            .padding(horizontal = 12.dp, vertical = 12.dp)
                                            .testTag("voice_picker_button"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = currentVoiceLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = null,
                                            tint = ext.cyanGlow,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = voiceDropdownExpanded,
                                        onDismissRequest = { voiceDropdownExpanded = false },
                                        modifier = Modifier.background(ext.surfaceGlassElevated)
                                    ) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = stringResource(R.string.settings_voice_default),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            onClick = {
                                                onSetSelectedVoice(null)
                                                voiceDropdownExpanded = false
                                            }
                                        )
                                        uiState.availableVoices.forEach { voice ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = voice.displayName,
                                                        color = if (voice.name == prefs.selectedVoiceName) {
                                                            ext.cyanGlow
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        }
                                                    )
                                                },
                                                onClick = {
                                                    onSetSelectedVoice(voice.name)
                                                    voiceDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Test Voice button
                        Button(
                            onClick = onTestVoice,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isTestingVoice) ext.statusAlert else ext.cyanGlow,
                                contentColor = ext.voidBackground
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_test_voice_button")
                        ) {
                            Icon(
                                imageVector = if (isTestingVoice) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    if (isTestingVoice) R.string.settings_stop_voice
                                    else R.string.settings_test_voice
                                ),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }

            // 4. Interface preferences
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HudSectionHeader(title = stringResource(R.string.settings_section_interface))
                HudPanel(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_haptics),
                            subtitle = stringResource(R.string.settings_haptics_desc),
                            checked = prefs.hapticsEnabled,
                            testTag = "switch_haptics",
                            onCheckedChange = onSetHaptics
                        )
                        HorizontalDivider(color = ext.borderSubtle.copy(alpha = 0.7f))
                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_grid),
                            subtitle = stringResource(R.string.settings_grid_desc),
                            checked = prefs.showHudGrid,
                            testTag = "switch_hud_grid",
                            onCheckedChange = onSetShowHudGrid
                        )
                    }
                }
            }

            // 5. Modular Architecture transparency card
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HudSectionHeader(title = stringResource(R.string.settings_section_modules))
                HudPanel(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        uiState.modules.forEachIndexed { index, module ->
                            val (titleRes, descRes) = when (module.id) {
                                "voice" -> R.string.module_voice to R.string.settings_module_voice_desc
                                "ai" -> R.string.module_ai to R.string.settings_module_ai_desc
                                "memory" -> R.string.module_memory to R.string.settings_module_memory_desc
                                else -> R.string.module_automation to R.string.settings_module_automation_desc
                            }
                            val (badgeRes, color) = when (module.availability) {
                                ModuleAvailability.ACTIVE -> R.string.module_state_active to ext.statusActive
                                ModuleAvailability.PARTIAL -> R.string.module_state_partial to ext.cyanGlow
                                ModuleAvailability.STANDBY -> R.string.module_state_standby to ext.statusStandby
                                ModuleAvailability.UNAVAILABLE -> R.string.module_state_offline to ext.statusAlert
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = stringResource(titleRes),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(badgeRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = color
                                        )
                                    }
                                    Text(
                                        text = stringResource(descRes),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (index < uiState.modules.lastIndex) {
                                HorizontalDivider(color = ext.borderSubtle.copy(alpha = 0.5f))
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.settings_modules_footer),
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.textMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun LanguageSegmentChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = JarvisThemeTokens.colors
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) ext.cyanGlow.copy(alpha = 0.16f)
                else ext.surfaceGlassElevated.copy(alpha = 0.7f)
            )
            .border(
                width = if (selected) 1.1.dp else 0.75.dp,
                color = if (selected) ext.cyanGlow else ext.borderSubtle,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) ext.cyanGlow else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val ext = JarvisThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = ext.voidBackground,
                checkedTrackColor = ext.cyanGlow,
                uncheckedThumbColor = ext.textMuted,
                uncheckedTrackColor = ext.surfaceGlassElevated,
                uncheckedBorderColor = ext.borderSubtle
            )
        )
    }
}
