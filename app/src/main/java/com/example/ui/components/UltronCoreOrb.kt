package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.BackgroundStyle
import com.example.model.CentrepieceStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private data class SpherePoint(val x: Float, val y: Float, val z: Float)

@Composable
fun UltronBackgroundCanvas(
    style: BackgroundStyle,
    glowIntensity: Float,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val bg = MaterialTheme.colorScheme.background
    val glow = glowIntensity.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val glowBrush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.22f * glow),
                        primary.copy(alpha = 0f)
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.30f),
                    radius = (size.minDimension * 0.72f).coerceAtLeast(1f)
                )
                val auroraBrush1 = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.20f * glow),
                        primary.copy(alpha = 0f)
                    ),
                    center = Offset(size.width * 0.25f, size.height * 0.22f),
                    radius = (size.minDimension * 0.65f).coerceAtLeast(1f)
                )
                val auroraBrush2 = Brush.radialGradient(
                    colors = listOf(
                        secondary.copy(alpha = 0.16f * glow),
                        secondary.copy(alpha = 0f)
                    ),
                    center = Offset(size.width * 0.78f, size.height * 0.36f),
                    radius = (size.minDimension * 0.58f).coerceAtLeast(1f)
                )
                val depthCenter = Offset(size.width * 0.5f, size.height * 0.29f)
                val depthBrush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.20f * glow),
                        primary.copy(alpha = 0.05f * glow),
                        primary.copy(alpha = 0f)
                    ),
                    center = depthCenter,
                    radius = (size.minDimension * 0.7f).coerceAtLeast(1f)
                )
                val step = 28.dp.toPx()
                val ringStroke = Stroke(width = 1.dp.toPx())

                onDrawBehind {
                    drawRect(color = bg)
                    when (style) {
                        BackgroundStyle.MINIMAL -> Unit
                        BackgroundStyle.GRID -> {
                            var x = 0f
                            while (x < size.width) {
                                drawLine(
                                    color = primary.copy(alpha = 0.08f * glow + 0.03f),
                                    start = Offset(x, 0f),
                                    end = Offset(x, size.height),
                                    strokeWidth = 1f
                                )
                                x += step
                            }
                            var y = 0f
                            while (y < size.height) {
                                drawLine(
                                    color = primary.copy(alpha = 0.08f * glow + 0.03f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1f
                                )
                                y += step
                            }
                        }
                        BackgroundStyle.GLOW -> {
                            drawCircle(
                                brush = glowBrush,
                                radius = size.minDimension * 0.72f,
                                center = Offset(size.width * 0.5f, size.height * 0.30f)
                            )
                        }
                        BackgroundStyle.AURORA -> {
                            drawCircle(
                                brush = auroraBrush1,
                                radius = size.minDimension * 0.65f,
                                center = Offset(size.width * 0.25f, size.height * 0.22f)
                            )
                            drawCircle(
                                brush = auroraBrush2,
                                radius = size.minDimension * 0.58f,
                                center = Offset(size.width * 0.78f, size.height * 0.36f)
                            )
                        }
                        BackgroundStyle.DEPTH_3D -> {
                            drawCircle(
                                brush = depthBrush,
                                radius = size.minDimension * 0.7f,
                                center = depthCenter
                            )
                            for (i in 1..4) {
                                val r = size.minDimension * (0.28f + i * 0.11f)
                                drawCircle(
                                    color = primary.copy(alpha = (0.08f - i * 0.015f).coerceAtLeast(0.02f)),
                                    radius = r,
                                    center = depthCenter,
                                    style = ringStroke
                                )
                            }
                        }
                    }
                }
            }
    )
}

@Composable
fun UltronCoreOrb(
    isListening: Boolean,
    isProcessing: Boolean,
    isSpeaking: Boolean,
    rmsDb: Float,
    centrepieceStyle: CentrepieceStyle = CentrepieceStyle.PARTICLE_ORB,
    glowIntensity: Float = 0.65f,
    orbSize: Dp = 188.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    val transition = rememberInfiniteTransition(label = "ultron_orb")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isProcessing) 2600 else if (isListening) 3400 else 16000,
                easing = LinearEasing
            )
        ),
        label = "orb_rotation"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isListening || isSpeaking) 650 else 2800,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val rmsBoost = if (isListening) (rmsDb.coerceIn(0f, 12f) / 12f) * 0.16f else 0f
    val activeScale = pulse + rmsBoost
    val glow = glowIntensity.coerceIn(0.15f, 1f)

    // Precompute 68 Fibonacci lattice points on unit sphere for smooth 60fps rendering even on software GPUs
    val spherePoints = remember {
        val count = 68
        val goldenAngle = (PI * (3.0 - sqrt(5.0))).toFloat()
        List(count) { i ->
            val y = 1f - (i / (count - 1f)) * 2f
            val radiusAtY = sqrt((1f - y * y).coerceAtLeast(0f))
            val theta = goldenAngle * i
            SpherePoint(
                x = cos(theta) * radiusAtY,
                y = y,
                z = sin(theta) * radiusAtY
            )
        }
    }

    Box(
        modifier = modifier
            .size(orbSize)
            .clip(CircleShape)
            .testTag("ultron_core_orb")
            .semantics {
                contentDescription = if (isListening) {
                    "Stop voice listening"
                } else {
                    "Activate Ultron voice command"
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.38f

            // Lightweight ambient glow layers without per-frame shader reallocation
            val outerGlowR = baseRadius * 1.32f * activeScale
            drawCircle(
                color = primaryColor.copy(alpha = (if (isListening || isProcessing) 0.14f else 0.08f) * glow),
                radius = outerGlowR,
                center = center
            )
            drawCircle(
                color = secondaryColor.copy(alpha = (if (isListening || isProcessing) 0.12f else 0.06f) * glow),
                radius = baseRadius * 0.96f * activeScale,
                center = center
            )

            if (centrepieceStyle == CentrepieceStyle.PARTICLE_ORB) {
                val yaw = Math.toRadians(rotation.toDouble()).toFloat()
                val pitch = 0.35f
                val cosY = cos(yaw)
                val sinY = sin(yaw)
                val cosP = cos(pitch)
                val sinP = sin(pitch)

                val sphereRadius = baseRadius * 0.88f * activeScale
                val scaleFactor = size.minDimension / 188.dp.toPx()
                spherePoints.forEach { pt ->
                    val rx = pt.x * cosY - pt.z * sinY
                    val rz0 = pt.x * sinY + pt.z * cosY
                    val ry = pt.y * cosP - rz0 * sinP
                    val rz = pt.y * sinP + rz0 * cosP

                    val depthNorm = ((rz + 1f) * 0.5f).coerceIn(0f, 1f)
                    val dotAlpha = (0.20f + depthNorm * 0.78f).coerceIn(0.15f, 0.98f)
                    val dotRadius = (1.5f + depthNorm * 2.1f).dp.toPx() * scaleFactor
                    val dotColor = if (isSpeaking && depthNorm > 0.7f) tertiaryColor else primaryColor

                    drawCircle(
                        color = dotColor.copy(alpha = dotAlpha),
                        radius = dotRadius,
                        center = Offset(
                            x = center.x + rx * sphereRadius,
                            y = center.y + ry * sphereRadius
                        )
                    )
                }

                // Subtle outer HUD arc accents around the 3D particle sphere
                val arcR = baseRadius * 1.08f
                drawArc(
                    color = primaryColor.copy(alpha = 0.38f * glow),
                    startAngle = rotation * 0.6f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(center.x - arcR, center.y - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = secondaryColor.copy(alpha = 0.32f * glow),
                    startAngle = rotation * 0.6f + 180f,
                    sweepAngle = 60f,
                    useCenter = false,
                    topLeft = Offset(center.x - arcR, center.y - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
            } else {
                // Arc Reactor HUD Rings
                val outerRadius = baseRadius * 1.05f
                drawArc(
                    color = primaryColor.copy(alpha = 0.90f),
                    startAngle = rotation,
                    sweepAngle = 115f,
                    useCenter = false,
                    topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                    size = Size(outerRadius * 2f, outerRadius * 2f),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = secondaryColor.copy(alpha = 0.80f),
                    startAngle = rotation + 180f,
                    sweepAngle = 95f,
                    useCenter = false,
                    topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                    size = Size(outerRadius * 2f, outerRadius * 2f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
                val innerRadius = baseRadius * 0.78f
                drawArc(
                    color = (if (isSpeaking) tertiaryColor else primaryColor).copy(alpha = 0.72f),
                    startAngle = -rotation * 1.4f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                    size = Size(innerRadius * 2f, innerRadius * 2f),
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawCircle(
                    color = primaryColor.copy(alpha = 0.22f * glow),
                    radius = baseRadius * 0.56f,
                    center = center
                )
                drawCircle(
                    color = primaryColor.copy(alpha = 0.80f),
                    radius = baseRadius * 0.56f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }

        // Show subtle center icon only when actively listening/speaking/Arc Reactor so the 3D sphere shines
        if (centrepieceStyle == CentrepieceStyle.ARC_REACTOR || isListening || isSpeaking) {
            Icon(
                imageVector = when {
                    isListening -> Icons.Filled.GraphicEq
                    isSpeaking -> Icons.Filled.VolumeUp
                    else -> Icons.Filled.Mic
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
