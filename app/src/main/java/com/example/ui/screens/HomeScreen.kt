package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.ChatMessage
import com.example.core.model.MessageRole
import com.example.core.model.ModuleAvailability
import com.example.core.model.ModuleStatusInfo
import com.example.core.model.OrbMode
import com.example.ui.JarvisUiState
import com.example.ui.components.ComposerBar
import com.example.ui.components.HudPanel
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.JarvisOrb
import com.example.ui.components.StatusPill
import com.example.ui.theme.JarvisThemeTokens

@Composable
fun HomeScreen(
    uiState: JarvisUiState,
    onOrbClick: () -> Unit,
    onMicClick: () -> Unit,
    onInputChanged: (String) -> Unit,
    onSendClick: () -> Unit,
    onQuickPrompt: (String) -> Unit,
    onOpenComms: () -> Unit,
    onToggleSpeakLatest: (ChatMessage) -> Unit,
    onQuickToggleLanguage: () -> Unit,
    onDismissBanner: () -> Unit,
    onUseSystemMic: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = JarvisThemeTokens.colors
    val scrollState = rememberScrollState()
    val latestAssistant = uiState.messages.lastOrNull { it.role == MessageRole.ASSISTANT }
    val statusAccent = when (uiState.orbMode) {
        OrbMode.IDLE -> ext.cyanGlow
        OrbMode.LISTENING -> ext.cyanBright
        OrbMode.PROCESSING -> ext.azure
        OrbMode.SPEAKING -> ext.statusActive
        OrbMode.PERMISSION_REQUIRED -> ext.statusStandby
        OrbMode.ERROR -> ext.statusAlert
    }
    val statusLabelRes = when (uiState.orbMode) {
        OrbMode.IDLE -> R.string.status_idle
        OrbMode.LISTENING -> R.string.status_listening
        OrbMode.PROCESSING -> R.string.status_processing
        OrbMode.SPEAKING -> R.string.status_speaking
        OrbMode.PERMISSION_REQUIRED -> R.string.status_permission_needed
        OrbMode.ERROR -> R.string.status_error
    }
    val statusSubtitleRes = when (uiState.orbMode) {
        OrbMode.IDLE -> R.string.core_subtitle_idle
        OrbMode.LISTENING -> R.string.core_subtitle_listening
        OrbMode.PROCESSING -> R.string.core_subtitle_processing
        OrbMode.SPEAKING -> R.string.core_subtitle_speaking
        OrbMode.PERMISSION_REQUIRED -> R.string.core_subtitle_permission
        OrbMode.ERROR -> uiState.bannerMessageRes ?: R.string.core_subtitle_idle
    }
    val orbCdRes = when {
        uiState.isSpeaking -> R.string.orb_cd_speaking
        uiState.isListening -> R.string.orb_cd_listening
        else -> R.string.orb_cd_idle
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Top holographic command header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.app_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.cyanGlow.copy(alpha = 0.85f)
                    )
                }

                // Instant EN / AR toggle button (48dp min touch target)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50.dp))
                        .background(ext.surfaceGlassElevated.copy(alpha = 0.90f))
                        .border(0.9.dp, ext.borderActive.copy(alpha = 0.45f), RoundedCornerShape(50.dp))
                        .clickable(onClick = onQuickToggleLanguage)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("home_language_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = stringResource(R.string.settings_section_language),
                            tint = ext.cyanGlow,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (uiState.isArabicUi) "EN" else "عربي",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Subtle v1 mode badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                StatusPill(
                    label = stringResource(R.string.core_mode_badge),
                    accentColor = ext.cyanGlow.copy(alpha = 0.9f),
                    pulse = false
                )
            }

            // Dismissible alert banner if permission/error occurred
            AnimatedVisibility(
                visible = uiState.bannerMessageRes != null,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(150))
            ) {
                uiState.bannerMessageRes?.let { resId ->
                    Spacer(modifier = Modifier.height(10.dp))
                    HudPanel(
                        borderColor = ext.statusAlert.copy(alpha = 0.55f),
                        cornerAccentColor = ext.statusAlert,
                        backgroundColor = ext.surfaceGlassElevated.copy(alpha = 0.92f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MicOff,
                                    contentDescription = null,
                                    tint = if (uiState.bannerMessageRes == R.string.error_tts_muted ||
                                        uiState.bannerMessageRes == R.string.error_tts_initializing
                                    ) ext.statusStandby else ext.statusAlert,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(resId),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = onDismissBanner,
                                    modifier = Modifier.testTag("home_dismiss_banner")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.comms_cancel),
                                        tint = ext.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (uiState.showSystemMicFallbackAction || uiState.showTtsSettingsAction) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(end = 8.dp, bottom = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (uiState.showSystemMicFallbackAction) {
                                        QuickHudChip(
                                            label = stringResource(R.string.action_system_mic),
                                            testTag = "home_use_system_mic",
                                            onClick = onUseSystemMic
                                        )
                                    }
                                    if (uiState.showTtsSettingsAction) {
                                        QuickHudChip(
                                            label = stringResource(R.string.action_tts_settings),
                                            testTag = "home_open_tts_settings",
                                            onClick = onOpenTtsSettings
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Central Animated Holographic Orb
            JarvisOrb(
                mode = uiState.orbMode,
                rmsLevel = uiState.rmsDb,
                contentDescriptionText = stringResource(orbCdRes),
                onClick = onOrbClick,
                modifier = Modifier
                    .fillMaxWidth(0.76f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Live State Readout
            StatusPill(
                label = stringResource(statusLabelRes),
                accentColor = statusAccent,
                pulse = uiState.isListening || uiState.isProcessing || uiState.isSpeaking
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (uiState.isListening && uiState.partialTranscript.isNotBlank()) {
                    uiState.partialTranscript
                } else {
                    stringResource(statusSubtitleRes)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (uiState.isListening && uiState.partialTranscript.isNotBlank()) {
                    ext.cyanBright
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Quick Diagnostic Chips
            val statusPrompt = stringResource(R.string.quick_status_prompt)
            val testPrompt = stringResource(R.string.quick_voice_test_prompt)
            val capsPrompt = stringResource(R.string.quick_capabilities_prompt)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                QuickHudChip(
                    label = stringResource(R.string.quick_status),
                    testTag = "quick_chip_status",
                    onClick = { onQuickPrompt(statusPrompt) }
                )
                QuickHudChip(
                    label = stringResource(R.string.quick_voice_test),
                    testTag = "quick_chip_voice_test",
                    onClick = { onQuickPrompt(testPrompt) }
                )
                QuickHudChip(
                    label = stringResource(R.string.quick_capabilities),
                    testTag = "quick_chip_capabilities",
                    onClick = { onQuickPrompt(capsPrompt) }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Modular Architecture Status Strip
            HudSectionHeader(title = stringResource(R.string.home_modules_title))
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.modules.forEach { module ->
                    ModuleNodeCard(
                        module = module,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Latest Transmission Preview Card
            HudSectionHeader(title = stringResource(R.string.home_latest_exchange))
            Spacer(modifier = Modifier.height(10.dp))

            HudPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenComms)
                    .testTag("home_latest_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 10.dp)
                ) {
                    Text(
                        text = latestAssistant?.text ?: stringResource(R.string.home_empty_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenComms)
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                .testTag("home_open_comms_link")
                        ) {
                            Text(
                                text = stringResource(R.string.home_open_comms),
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.cyanGlow
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = ext.cyanGlow,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        if (latestAssistant != null) {
                            val speakingLatest = uiState.isSpeaking &&
                                uiState.activeSpeakingMessageId == latestAssistant.id
                            IconButton(
                                onClick = { onToggleSpeakLatest(latestAssistant) },
                                modifier = Modifier.testTag("home_speak_latest_button")
                            ) {
                                Icon(
                                    imageVector = if (speakingLatest) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = stringResource(
                                        if (speakingLatest) R.string.action_stop_speaking else R.string.action_speak
                                    ),
                                    tint = if (speakingLatest) ext.statusActive else ext.cyanGlow,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }

        // Fixed bottom voice + text composer
        ComposerBar(
            inputText = uiState.inputText,
            isListening = uiState.isListening,
            partialTranscript = uiState.partialTranscript,
            onInputChanged = onInputChanged,
            onSendClick = onSendClick,
            onMicClick = onMicClick,
            modifier = Modifier
                .widthIn(max = 600.dp)
                .padding(top = 6.dp, bottom = 10.dp)
        )
    }
}

@Composable
private fun QuickHudChip(
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    val ext = JarvisThemeTokens.colors
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(ext.surfaceGlassElevated.copy(alpha = 0.85f))
            .border(0.8.dp, ext.borderActive.copy(alpha = 0.36f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun ModuleNodeCard(
    module: ModuleStatusInfo,
    modifier: Modifier = Modifier
) {
    val ext = JarvisThemeTokens.colors
    val labelRes = when (module.id) {
        "voice" -> R.string.module_voice
        "ai" -> R.string.module_ai
        "memory" -> R.string.module_memory
        else -> R.string.module_automation
    }
    val (stateLabelRes, dotColor) = when (module.availability) {
        ModuleAvailability.ACTIVE -> R.string.module_state_active to ext.statusActive
        ModuleAvailability.PARTIAL -> R.string.module_state_partial to ext.cyanGlow
        ModuleAvailability.STANDBY -> R.string.module_state_standby to ext.statusStandby
        ModuleAvailability.UNAVAILABLE -> R.string.module_state_offline to ext.statusAlert
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ext.surfaceGlass.copy(alpha = 0.85f))
            .border(0.75.dp, dotColor.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(stateLabelRes),
            style = MaterialTheme.typography.labelSmall,
            color = dotColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
