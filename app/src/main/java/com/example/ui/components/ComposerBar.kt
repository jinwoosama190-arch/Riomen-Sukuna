package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.JarvisThemeTokens

@Composable
fun ComposerBar(
    inputText: String,
    isListening: Boolean,
    partialTranscript: String,
    onInputChanged: (String) -> Unit,
    onSendClick: () -> Unit,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = JarvisThemeTokens.colors
    val hasText = inputText.isNotBlank()

    val borderColor by animateColorAsState(
        targetValue = if (isListening) ext.statusAlert.copy(alpha = 0.72f) else ext.borderActive.copy(alpha = 0.42f),
        animationSpec = tween(250),
        label = "composer_border"
    )
    val micBgColor by animateColorAsState(
        targetValue = if (isListening) ext.statusAlert else ext.cyanGlow,
        animationSpec = tween(250),
        label = "mic_bg"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimatedVisibility(
            visible = isListening && partialTranscript.isNotBlank(),
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ext.surfaceGlassElevated.copy(alpha = 0.90f))
                    .border(0.75.dp, ext.cyanGlow.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(ext.statusAlert)
                )
                Text(
                    text = partialTranscript,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(ext.surfaceGlass.copy(alpha = 0.94f))
                .border(1.dp, borderColor, RoundedCornerShape(28.dp))
                .padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Microphone button (48dp touch target)
            IconButton(
                onClick = onMicClick,
                modifier = Modifier.testTag("composer_mic_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(micBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = stringResource(
                            if (isListening) R.string.composer_mic_stop_cd else R.string.composer_mic_cd
                        ),
                        tint = ext.voidBackground,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Text input field
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp, max = 110.dp)
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (inputText.isEmpty()) {
                    Text(
                        text = stringResource(
                            if (isListening) R.string.composer_hint_listening else R.string.composer_hint
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isListening) ext.cyanBright.copy(alpha = 0.78f) else ext.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = inputText,
                    onValueChange = onInputChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("composer_text_input"),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(ext.cyanGlow),
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (hasText) onSendClick()
                        }
                    )
                )
            }

            // Send button (48dp touch target)
            IconButton(
                onClick = onSendClick,
                enabled = hasText,
                modifier = Modifier.testTag("composer_send_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (hasText) ext.azure.copy(alpha = 0.95f)
                            else ext.surfaceGlassElevated.copy(alpha = 0.65f)
                        )
                        .border(
                            width = 0.8.dp,
                            color = if (hasText) ext.cyanGlow.copy(alpha = 0.75f) else ext.borderSubtle,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.composer_send_cd),
                        tint = if (hasText) ext.voidBackground else ext.textMuted,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}
