package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.JarvisThemeTokens

@Composable
fun JarvisBackdrop(
    showHudGrid: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val ext = JarvisThemeTokens.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ext.voidBackground)
    ) {
        // Generated obsidian atmospheric nebula artwork
        Image(
            painter = painterResource(id = R.drawable.img_hud_backdrop_1797722055660),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.72f,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle cyan-azure radial vignette + optional geometric blueprint grid
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            if (showHudGrid) {
                val step = 36.dp.toPx()
                val gridColor = ext.cyanGlow.copy(alpha = 0.032f)
                var x = step
                while (x < w) {
                    drawLine(
                        color = gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 0.75.dp.toPx()
                    )
                    x += step
                }
                var y = step
                while (y < h) {
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 0.75.dp.toPx()
                    )
                    y += step
                }
            }

            // Soft top ambient light leak
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        ext.azure.copy(alpha = 0.12f),
                        Color.Transparent,
                        ext.voidBackground.copy(alpha = 0.85f)
                    )
                )
            )
        }

        content()
    }
}

@Composable
fun HudPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    borderColor: Color = JarvisThemeTokens.colors.borderSubtle,
    cornerAccentColor: Color = JarvisThemeTokens.colors.cyanGlow.copy(alpha = 0.78f),
    backgroundColor: Color = JarvisThemeTokens.colors.surfaceGlass.copy(alpha = 0.80f),
    showCornerBrackets: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .border(width = 0.9.dp, color = borderColor, shape = shape)
            .drawBehind {
                if (showCornerBrackets) {
                    val bracketLen = 12.dp.toPx()
                    val stroke = 1.6.dp.toPx()
                    val inset = 1.dp.toPx()
                    val w = size.width
                    val h = size.height

                    // Top-left bracket
                    drawLine(cornerAccentColor, Offset(inset, inset + bracketLen), Offset(inset, inset), stroke, StrokeCap.Round)
                    drawLine(cornerAccentColor, Offset(inset, inset), Offset(inset + bracketLen, inset), stroke, StrokeCap.Round)

                    // Top-right bracket
                    drawLine(cornerAccentColor, Offset(w - inset - bracketLen, inset), Offset(w - inset, inset), stroke, StrokeCap.Round)
                    drawLine(cornerAccentColor, Offset(w - inset, inset), Offset(w - inset, inset + bracketLen), stroke, StrokeCap.Round)

                    // Bottom-left bracket
                    drawLine(cornerAccentColor, Offset(inset, h - inset - bracketLen), Offset(inset, h - inset), stroke, StrokeCap.Round)
                    drawLine(cornerAccentColor, Offset(inset, h - inset), Offset(inset + bracketLen, h - inset), stroke, StrokeCap.Round)

                    // Bottom-right bracket
                    drawLine(cornerAccentColor, Offset(w - inset - bracketLen, h - inset), Offset(w - inset, h - inset), stroke, StrokeCap.Round)
                    drawLine(cornerAccentColor, Offset(w - inset, h - inset), Offset(w - inset, h - inset - bracketLen), stroke, StrokeCap.Round)
                }
            },
        content = content
    )
}

@Composable
fun StatusPill(
    label: String,
    accentColor: Color,
    pulse: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ext = JarvisThemeTokens.colors
    val infiniteTransition = rememberInfiniteTransition(label = "pill_pulse")
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = if (pulse) 0.35f else 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pill_alpha"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50.dp))
            .background(ext.surfaceGlassElevated.copy(alpha = 0.85f))
            .border(0.85.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(50.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = if (pulse) dotAlpha else 1f))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = accentColor,
            maxLines = 1
        )
    }
}

@Composable
fun HudSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null
) {
    val ext = JarvisThemeTokens.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(13.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(ext.cyanGlow)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(0.75.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(ext.borderActive.copy(alpha = 0.55f), Color.Transparent)
                    )
                )
        )
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelSmall,
                color = ext.textMuted
            )
        }
    }
}
