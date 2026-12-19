package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.core.model.OrbMode
import com.example.ui.theme.JarvisThemeTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun JarvisOrb(
    mode: OrbMode,
    rmsLevel: Float,
    contentDescriptionText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = JarvisThemeTokens.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val primaryColor by animateColorAsState(
        targetValue = when (mode) {
            OrbMode.IDLE -> ext.cyanGlow
            OrbMode.LISTENING -> ext.cyanBright
            OrbMode.PROCESSING -> ext.azure
            OrbMode.SPEAKING -> ext.statusActive
            OrbMode.PERMISSION_REQUIRED -> ext.statusStandby
            OrbMode.ERROR -> ext.statusAlert
        },
        animationSpec = tween(380),
        label = "orb_primary_color"
    )

    val secondaryColor by animateColorAsState(
        targetValue = when (mode) {
            OrbMode.IDLE -> ext.azure
            OrbMode.LISTENING -> ext.cyanGlow
            OrbMode.PROCESSING -> ext.cyanBright
            OrbMode.SPEAKING -> ext.cyanGlow
            OrbMode.PERMISSION_REQUIRED -> ext.statusStandby.copy(alpha = 0.6f)
            OrbMode.ERROR -> ext.statusAlert.copy(alpha = 0.6f)
        },
        animationSpec = tween(380),
        label = "orb_secondary_color"
    )

    val smoothRms by animateFloatAsState(
        targetValue = when (mode) {
            OrbMode.LISTENING -> rmsLevel.coerceIn(0f, 1f)
            OrbMode.SPEAKING -> 0.52f
            OrbMode.PROCESSING -> 0.28f
            else -> 0.05f
        },
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 260f),
        label = "orb_rms"
    )

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 420f),
        label = "orb_press_scale"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "jarvis_orb_loop")

    val slowRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "slow_rot"
    )

    val fastRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fast_rot"
    )

    val breathe by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val speedFactor = when (mode) {
        OrbMode.PROCESSING -> 2.8f
        OrbMode.LISTENING -> 1.8f
        OrbMode.SPEAKING -> 1.5f
        else -> 1f
    }

    Box(
        modifier = modifier
            .sizeIn(minWidth = 200.dp, minHeight = 200.dp, maxWidth = 310.dp, maxHeight = 310.dp)
            .aspectRatio(1f)
            .scale(pressScale)
            .clip(CircleShape)
            .semantics {
                contentDescription = contentDescriptionText
            }
            .testTag("jarvis_core_orb")
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = minDim / 2f

            // 1. Deep outer atmospheric bloom
            val bloomRadius = maxR * (0.86f + breathe * 0.08f + smoothRms * 0.09f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.30f + smoothRms * 0.22f),
                        secondaryColor.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = bloomRadius
                ),
                radius = bloomRadius,
                center = center
            )

            // 2. Outermost calibrated tick compass ring
            rotate(degrees = slowRotation * 0.55f, pivot = center) {
                val tickOuter = maxR * 0.90f
                val tickCount = 60
                for (i in 0 until tickCount) {
                    val angleRad = (i * (360f / tickCount)) * (PI / 180f)
                    val isMajor = i % 5 == 0
                    val inner = if (isMajor) tickOuter - 9.dp.toPx() else tickOuter - 4.5.dp.toPx()
                    val start = Offset(
                        center.x + (inner * cos(angleRad)).toFloat(),
                        center.y + (inner * sin(angleRad)).toFloat()
                    )
                    val end = Offset(
                        center.x + (tickOuter * cos(angleRad)).toFloat(),
                        center.y + (tickOuter * sin(angleRad)).toFloat()
                    )
                    drawLine(
                        color = primaryColor.copy(alpha = if (isMajor) 0.72f else 0.25f),
                        start = start,
                        end = end,
                        strokeWidth = if (isMajor) 1.5.dp.toPx() else 0.85.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // 3. Outer segmented arc-reactor ring
            rotate(degrees = slowRotation * speedFactor, pivot = center) {
                val r = maxR * 0.78f
                val topLeft = Offset(center.x - r, center.y - r)
                val arcSize = Size(r * 2f, r * 2f)
                val segments = listOf(
                    0f to 68f,
                    92f to 42f,
                    160f to 76f,
                    264f to 58f
                )
                segments.forEach { (startAngle, sweep) ->
                    drawArc(
                        color = primaryColor.copy(alpha = 0.72f),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // 4. Counter-rotating azure technical ring
            rotate(degrees = fastRotation * speedFactor, pivot = center) {
                val r = maxR * 0.67f
                val topLeft = Offset(center.x - r, center.y - r)
                val arcSize = Size(r * 2f, r * 2f)
                val arcs = listOf(20f to 95f, 145f to 85f, 265f to 70f)
                arcs.forEach { (startAngle, sweep) ->
                    drawArc(
                        color = secondaryColor.copy(alpha = 0.85f),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Butt)
                    )
                }
            }

            // 5. Audio-reactive harmonic wave ring
            drawHarmonicRing(
                center = center,
                baseRadius = maxR * 0.56f,
                amplitude = (2.dp.toPx() + smoothRms * 13.dp.toPx()) *
                    if (mode == OrbMode.SPEAKING) (0.75f + 0.35f * sin(wavePhase)) else 1f,
                phase = wavePhase,
                color = primaryColor.copy(alpha = if (mode == OrbMode.IDLE) 0.45f else 0.92f),
                lobes = if (mode == OrbMode.LISTENING) 8 else 6
            )

            // 6. Subtle inner dark chamber ring
            val chamberR = maxR * 0.46f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.14f),
                        ext.voidBackground.copy(alpha = 0.92f)
                    ),
                    center = center,
                    radius = chamberR
                ),
                radius = chamberR,
                center = center
            )
            drawCircle(
                color = primaryColor.copy(alpha = 0.45f),
                radius = chamberR,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // 7. Rotating inner hexagonal lattice
            rotate(degrees = slowRotation * -1.4f, pivot = center) {
                val hexR = maxR * 0.34f
                val path = Path()
                for (i in 0 until 6) {
                    val angle = (i * 60f) * (PI / 180f)
                    val px = center.x + (hexR * cos(angle)).toFloat()
                    val py = center.y + (hexR * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                drawPath(
                    path = path,
                    color = primaryColor.copy(alpha = 0.60f),
                    style = Stroke(width = 1.25.dp.toPx())
                )
            }

            // 8. Luminous crystalline core nucleus
            val coreScale = 0.92f + breathe * 0.12f + smoothRms * 0.20f
            val coreRadius = maxR * 0.23f * coreScale
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.96f),
                        primaryColor.copy(alpha = 0.90f),
                        secondaryColor.copy(alpha = 0.38f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = coreRadius * 1.45f
                ),
                radius = coreRadius * 1.45f,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.92f),
                radius = maxR * 0.085f * coreScale,
                center = center
            )

            // 9. Crisp reticle crosshairs
            val crossOuter = maxR * 0.21f
            val crossInner = maxR * 0.13f
            val crossColor = primaryColor.copy(alpha = 0.72f)
            drawLine(crossColor, Offset(center.x - crossOuter, center.y), Offset(center.x - crossInner, center.y), 1.dp.toPx())
            drawLine(crossColor, Offset(center.x + crossInner, center.y), Offset(center.x + crossOuter, center.y), 1.dp.toPx())
            drawLine(crossColor, Offset(center.x, center.y - crossOuter), Offset(center.x, center.y - crossInner), 1.dp.toPx())
            drawLine(crossColor, Offset(center.x, center.y + crossInner), Offset(center.x, center.y + crossOuter), 1.dp.toPx())
        }
    }
}

private fun DrawScope.drawHarmonicRing(
    center: Offset,
    baseRadius: Float,
    amplitude: Float,
    phase: Float,
    color: Color,
    lobes: Int
) {
    val steps = 96
    val path = Path()
    for (i in 0..steps) {
        val theta = (i.toFloat() / steps) * (2f * PI).toFloat()
        val wave = sin(theta * lobes + phase) * 0.65f +
            cos(theta * (lobes / 2f) - phase * 1.5f) * 0.35f
        val r = baseRadius + wave * amplitude
        val x = center.x + r * cos(theta)
        val y = center.y + r * sin(theta)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 1.6.dp.toPx())
    )
}
