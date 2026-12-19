package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.ChatMessage
import com.example.ui.JarvisUiState
import com.example.ui.components.ComposerBar
import com.example.ui.components.HudPanel
import com.example.ui.components.MessageBubble
import com.example.ui.components.StatusPill
import com.example.ui.theme.JarvisThemeTokens

@Composable
fun ChatScreen(
    uiState: JarvisUiState,
    onInputChanged: (String) -> Unit,
    onSendClick: () -> Unit,
    onMicClick: () -> Unit,
    onToggleSpeak: (ChatMessage) -> Unit,
    onClearConversation: () -> Unit,
    onDismissBanner: () -> Unit,
    onUseSystemMic: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = JarvisThemeTokens.colors
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var showClearDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    val copiedText = stringResource(R.string.copied_feedback)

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
                .widthIn(max = 680.dp)
                .fillMaxWidth()
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.comms_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = uiState.activeSpeechLocale.displayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.cyanGlow.copy(alpha = 0.8f)
                    )
                }

                if (uiState.isSpeaking) {
                    StatusPill(
                        label = stringResource(R.string.status_speaking),
                        accentColor = ext.statusActive,
                        pulse = true
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                } else if (uiState.isListening) {
                    StatusPill(
                        label = stringResource(R.string.status_listening),
                        accentColor = ext.cyanBright,
                        pulse = true
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }

                IconButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier.testTag("comms_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.comms_clear),
                        tint = ext.textMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Honest transparent Local Voice Core notice
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ext.surfaceGlassElevated.copy(alpha = 0.72f))
                    .border(0.75.dp, ext.borderSubtle, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = ext.statusStandby,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.comms_notice_banner),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Dismissible speech/permission error banner
            AnimatedVisibility(
                visible = uiState.bannerMessageRes != null,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(150))
            ) {
                uiState.bannerMessageRes?.let { resId ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ext.statusAlert.copy(alpha = 0.14f))
                            .border(0.8.dp, ext.statusAlert.copy(alpha = 0.50f), RoundedCornerShape(10.dp))
                            .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(resId),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismissBanner) {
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
                                modifier = Modifier.padding(bottom = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (uiState.showSystemMicFallbackAction) {
                                    TextButton(
                                        onClick = onUseSystemMic,
                                        modifier = Modifier.testTag("comms_use_system_mic")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_system_mic),
                                            color = ext.cyanGlow
                                        )
                                    }
                                }
                                if (uiState.showTtsSettingsAction) {
                                    TextButton(
                                        onClick = onOpenTtsSettings,
                                        modifier = Modifier.testTag("comms_open_tts_settings")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_tts_settings),
                                            color = ext.cyanGlow
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Message stream
            if (uiState.messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    HudPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = ext.cyanGlow,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = stringResource(R.string.comms_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.comms_empty_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("comms_message_list"),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = uiState.messages,
                        key = { it.id }
                    ) { message ->
                        MessageBubble(
                            message = message,
                            isSpeakingThis = uiState.isSpeaking &&
                                uiState.activeSpeakingMessageId == message.id,
                            onToggleSpeak = onToggleSpeak,
                            onCopy = { msg ->
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("J.A.R.V.I.S.", msg.text))
                                Toast.makeText(context, copiedText, Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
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
                .widthIn(max = 680.dp)
                .padding(top = 6.dp, bottom = 10.dp)
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = ext.surfaceGlassElevated,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = {
                Text(
                    text = stringResource(R.string.comms_clear_title),
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.comms_clear_body),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearConversation()
                    },
                    modifier = Modifier.testTag("comms_confirm_clear_button")
                ) {
                    Text(
                        text = stringResource(R.string.comms_confirm_clear),
                        color = ext.statusAlert
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(
                        text = stringResource(R.string.comms_cancel),
                        color = ext.cyanGlow
                    )
                }
            }
        )
    }
}
