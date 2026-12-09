package com.example.ui.components

import androidx.annotation.RawRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CyberMuxThemeTokens
import com.example.ui.theme.CyberOrange
import com.example.ui.theme.DeepEmber
import com.example.ui.theme.SuccessEmerald
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Custom Canvas liquid-fill + glowing radial arc progress indicator with JetBrains Mono percentage.
 */
@Composable
fun CyberRadialProgressIndicator(
    progressPercent: Float,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    strokeWidth: Dp = 5.dp,
    isIndeterminate: Boolean = false
) {
    val clamped = progressPercent.coerceIn(0f, 100f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = CyberMuxMotion.snappySpring(),
        label = "radial_progress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "liquid_wave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "indeterminate_spin"
    )

    val trackColor = CyberMuxThemeTokens.colors.subtleDivider

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val innerRadius = (minOf(this.size.width, this.size.height) / 2f) - strokePx * 1.3f

            // Subtle liquid fill inside the ring
            if (innerRadius > 0f && animatedProgress > 1f) {
                val circleClip = Path().apply {
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            center.x - innerRadius,
                            center.y - innerRadius,
                            center.x + innerRadius,
                            center.y + innerRadius
                        )
                    )
                }
                clipPath(circleClip) {
                    val fillRatio = (animatedProgress / 100f).coerceIn(0.05f, 1f)
                    val waterY = (center.y + innerRadius) - (innerRadius * 2f * fillRatio)
                    val waveAmp = 3.dp.toPx()
                    val wavePath = Path().apply {
                        moveTo(center.x - innerRadius, center.y + innerRadius)
                        lineTo(center.x - innerRadius, waterY)
                        val steps = 20
                        val stepWidth = (innerRadius * 2f) / steps
                        for (i in 0..steps) {
                            val x = (center.x - innerRadius) + i * stepWidth
                            val y = waterY + sin((i.toFloat() / steps) * 2f * PI.toFloat() + wavePhase) * waveAmp
                            lineTo(x, y)
                        }
                        lineTo(center.x + innerRadius, center.y + innerRadius)
                        close()
                    }
                    drawPath(
                        path = wavePath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                CyberOrange.copy(alpha = 0.28f),
                                DeepEmber.copy(alpha = 0.12f)
                            )
                        )
                    )
                }
            }

            // Background track
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active glowing orange sweep arc
            val sweep = if (isIndeterminate) 95f else (animatedProgress / 100f) * 360f
            val startAngle = if (isIndeterminate) spinAngle - 90f else -90f
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(DeepEmber, CyberOrange, AmberGlow, CyberOrange)
                ),
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        TechnicalMetricText(
            text = if (isIndeterminate) "..." else "${animatedProgress.toInt()}%",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Real-time Canvas speed sparkline graph with glowing Cyber Orange stroke and gradient area fill.
 */
@Composable
fun SpeedSparklineGraph(
    speedSamples: List<Long>,
    modifier: Modifier = Modifier
) {
    val gridColor = CyberMuxThemeTokens.colors.subtleDivider

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        val width = size.width
        val height = size.height
        if (width <= 0f || height <= 0f) return@Canvas

        // Subtle horizontal baseline
        drawLine(
            color = gridColor.copy(alpha = 0.55f),
            start = Offset(0f, height - 2f),
            end = Offset(width, height - 2f),
            strokeWidth = 1.dp.toPx()
        )

        val points = if (speedSamples.size >= 2) {
            speedSamples
        } else {
            listOf(0L, speedSamples.firstOrNull() ?: 0L)
        }
        val maxSpeed = (points.maxOrNull() ?: 1L).coerceAtLeast(1L).toFloat()
        val paddingY = 6.dp.toPx()
        val usableHeight = (height - paddingY * 2f).coerceAtLeast(1f)
        val stepX = width / (points.size - 1).coerceAtLeast(1)

        val coords = points.mapIndexed { index, value ->
            val x = index * stepX
            val normalized = (value.toFloat() / maxSpeed).coerceIn(0f, 1f)
            val y = (height - paddingY) - (normalized * usableHeight)
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 0 until coords.lastIndex) {
                val current = coords[i]
                val next = coords[i + 1]
                val midX = (current.x + next.x) / 2f
                cubicTo(midX, current.y, midX, next.y, next.x, next.y)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(coords.last().x, height)
            lineTo(coords.first().x, height)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    CyberOrange.copy(alpha = 0.34f),
                    CyberOrange.copy(alpha = 0.02f)
                )
            )
        )

        drawPath(
            path = linePath,
            brush = Brush.horizontalGradient(
                colors = listOf(DeepEmber, CyberOrange, AmberGlow)
            ),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )

        val latest = coords.last()
        drawCircle(
            color = CyberOrange.copy(alpha = 0.32f),
            radius = 6.dp.toPx(),
            center = latest
        )
        drawCircle(
            color = AmberGlow,
            radius = 3.dp.toPx(),
            center = latest
        )
    }
}

/**
 * Animated metallic-orange shimmer placeholder block for metadata skeleton loading.
 */
@Composable
fun CyberShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp
) {
    val extended = CyberMuxThemeTokens.colors
    val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
    val translate by infiniteTransition.animateFloat(
        initialValue = -400f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_translate"
    )

    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            extended.cardElevated,
            CyberOrange.copy(alpha = 0.16f),
            extended.cardElevated
        ),
        start = Offset(translate, 0f),
        end = Offset(translate + 260f, 180f)
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(shimmerBrush)
    )
}

@Composable
fun MediaMetadataShimmerCard(modifier: Modifier = Modifier) {
    CyberGlassCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CyberShimmerBox(
                modifier = Modifier
                    .width(104.dp)
                    .height(68.dp),
                cornerRadius = 14.dp
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CyberShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .height(16.dp),
                    cornerRadius = 6.dp
                )
                CyberShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.64f)
                        .height(13.dp),
                    cornerRadius = 6.dp
                )
                CyberShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.45f)
                        .height(11.dp),
                    cornerRadius = 6.dp
                )
            }
        }
    }
}

private data class BurstParticle(
    val angleRad: Float,
    val speed: Float,
    val radius: Float,
    val color: Color
)

/**
 * Celebratory Cyber Orange & Emerald particle burst Canvas played when the Soft-Gate unlocks.
 */
@Composable
fun CyberParticleBurst(
    trigger: Boolean,
    modifier: Modifier = Modifier
) {
    val particles = remember {
        val rng = Random(42)
        val palette = listOf(CyberOrange, AmberGlow, SuccessEmerald, Color.White, DeepEmber)
        List(36) {
            BurstParticle(
                angleRad = rng.nextFloat() * (2f * PI.toFloat()),
                speed = 90f + rng.nextFloat() * 210f,
                radius = 3.5f + rng.nextFloat() * 5.5f,
                color = palette[it % palette.size]
            )
        }
    }

    var targetProgress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(trigger) {
        if (trigger) targetProgress = 1f
    }

    val animProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing),
        label = "particle_burst"
    )

    if (animProgress > 0.01f && animProgress < 0.99f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val origin = Offset(size.width / 2f, size.height / 2f)
            val alpha = (1f - animProgress).coerceIn(0f, 1f)
            particles.forEach { p ->
                val dist = p.speed * animProgress
                val gravity = 65f * animProgress * animProgress
                val x = origin.x + cos(p.angleRad) * dist
                val y = origin.y + sin(p.angleRad) * dist + gravity
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = p.radius * (1f - animProgress * 0.45f),
                    center = Offset(x, y)
                )
            }
        }
    }
}

@Composable
fun CyberLottieBadge(
    @RawRes rawRes: Int,
    modifier: Modifier = Modifier,
    iterations: Int = LottieConstants.IterateForever
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(rawRes))
    val progress by animateLottieCompositionAsState(
        composition = composition,
        iterations = iterations
    )
    LottieAnimation(
        composition = composition,
        progress = { progress },
        modifier = modifier
    )
}
