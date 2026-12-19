package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.ChatMessage
import com.example.core.model.MessageRole
import com.example.core.model.MessageSource
import com.example.ui.theme.JarvisThemeTokens
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MessageBubble(
    message: ChatMessage,
    isSpeakingThis: Boolean,
    onToggleSpeak: (ChatMessage) -> Unit,
    onCopy: (ChatMessage) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = JarvisThemeTokens.colors
    val isUser = message.role == MessageRole.USER
    val timeLabel = remember(message.timestampMillis) {
        DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault())
            .format(Date(message.timestampMillis))
    }

    val sourceTag = when (message.source) {
        MessageSource.VOICE_INPUT -> stringResource(R.string.tag_voice_input)
        MessageSource.TEXT_INPUT -> stringResource(R.string.tag_text_input)
        MessageSource.SYSTEM_WELCOME -> stringResource(R.string.tag_system)
        MessageSource.DIAGNOSTIC -> stringResource(R.string.tag_diagnostic)
        MessageSource.VOICE_ECHO -> stringResource(R.string.tag_echo)
        MessageSource.LOCAL_NOTICE -> stringResource(R.string.tag_local_core)
    }

    val bubbleShape = if (isUser) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
    } else {
        RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
    }

    val containerColor = if (isUser) {
        ext.azure.copy(alpha = 0.20f)
    } else {
        ext.surfaceGlass.copy(alpha = 0.88f)
    }

    val borderColor = when {
        isSpeakingThis -> ext.statusActive.copy(alpha = 0.80f)
        isUser -> ext.azure.copy(alpha = 0.50f)
        else -> ext.cyanGlow.copy(alpha = 0.34f)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 330.dp)
                .clip(bubbleShape)
                .background(containerColor)
                .border(0.9.dp, borderColor, bubbleShape)
                .padding(start = 14.dp, end = 14.dp, top = 11.dp, bottom = 6.dp)
                .testTag(if (isUser) "chat_bubble_user" else "chat_bubble_assistant")
        ) {
            // Header row: sender + honest source tag + timestamp
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isUser) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(ext.cyanGlow.copy(alpha = 0.16f))
                            .border(0.75.dp, ext.cyanGlow.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (isSpeakingThis) ext.statusActive else ext.cyanGlow,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(if (isUser) R.string.sender_user else R.string.sender_assistant),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isUser) ext.cyanBright else ext.cyanGlow
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(ext.surfaceGlassElevated.copy(alpha = 0.9f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = sourceTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted
                    )
                }
                Spacer(modifier = Modifier.weight(1f, fill = false))
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.textMuted
                )
            }

            Spacer(modifier = Modifier.height(7.dp))

            // Message content
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Action strip with full 48dp touch targets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onCopy(message) },
                    modifier = Modifier.testTag("message_copy_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.action_copy),
                        tint = ext.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = { onToggleSpeak(message) },
                    modifier = Modifier.testTag("message_speak_button")
                ) {
                    Icon(
                        imageVector = if (isSpeakingThis) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = stringResource(
                            if (isSpeakingThis) R.string.action_stop_speaking else R.string.action_speak
                        ),
                        tint = if (isSpeakingThis) ext.statusActive else ext.cyanGlow.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
