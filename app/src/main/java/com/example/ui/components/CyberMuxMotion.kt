package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CyberMuxThemeTokens
import com.example.ui.theme.CyberOrange
import com.example.ui.theme.DeepEmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TechnicalMetricStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object CyberMuxMotion {
    fun <T> bouncySpring() = spring<T>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessLow
    )

    fun <T> snappySpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )
}

/**
 * Animated glowing Cyber Orange gradient border for focused URL input bars and active cards.
 */
fun Modifier.animatedOrangeGlowBorder(
    isActive: Boolean,
    cornerRadius: Dp = 20.dp,
    strokeWidth: Dp = 2.dp
): Modifier = composed {
    val extended = CyberMuxThemeTokens.colors
    val infiniteTransition = rememberInfiniteTransition(label = "orange_glow_border")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glow_angle"
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else 0.25f,
        animationSpec = CyberMuxMotion.bouncySpring(),
        label = "glow_alpha"
    )

    this.drawWithContent {
        drawContent()
        val rad = angle * (PI / 180.0)
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = maxOf(size.width, size.height) * 0.7f
        val start = Offset(
            x = cx + (cos(rad) * r).toFloat(),
            y = cy + (sin(rad) * r).toFloat()
        )
        val end = Offset(
            x = cx - (cos(rad) * r).toFloat(),
            y = cy - (sin(rad) * r).toFloat()
        )
        val brush = if (isActive) {
            Brush.linearGradient(
                colors = listOf(
                    CyberOrange.copy(alpha = glowAlpha),
                    AmberGlow.copy(alpha = glowAlpha),
                    DeepEmber.copy(alpha = glowAlpha * 0.55f),
                    CyberOrange.copy(alpha = glowAlpha)
                ),
                start = start,
                end = end
            )
        } else {
            Brush.linearGradient(
                colors = listOf(extended.glassBorder, extended.glassBorder)
            )
        }

        val strokePx = if (isActive) strokeWidth.toPx() else 1.dp.toPx()
        val radiusPx = cornerRadius.toPx()
        drawRoundRect(
            brush = brush,
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            style = Stroke(width = strokePx)
        )
    }
}

/**
 * Forces technical telemetry metrics (speed, resolution, bitrate, ETA, file size) into LTR
 * JetBrains Mono even inside Persian RTL layouts so numbers never flip or reorder awkwardly.
 */
@Composable
fun TechnicalMetricText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    style: TextStyle = TechnicalMetricStyle,
    fontWeight: FontWeight = FontWeight.Medium,
    maxLines: Int = 1
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = text,
            modifier = modifier,
            color = color,
            style = style.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = fontWeight
            ),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Signature CyberMux Glassmorphic Surface Card with 1dp orange-tinted glass border.
 */
@Composable
fun CyberGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    containerColor: Color = CyberMuxThemeTokens.colors.cardSurface,
    borderColor: Color = CyberMuxThemeTokens.colors.glassBorder,
    borderWidth: Dp = 1.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.98f else 1f,
        animationSpec = CyberMuxMotion.bouncySpring(),
        label = "card_press_scale"
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(shape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(color = CyberOrange),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClick()
                            }
                        )
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/**
 * Glowing Cyber Orange primary button with physics-based press bounce and tactile haptic feedback.
 */
@Composable
fun CyberGradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(18.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1f,
        animationSpec = CyberMuxMotion.bouncySpring(),
        label = "btn_scale"
    )

    val gradientBrush = if (enabled) {
        Brush.horizontalGradient(
            colors = listOf(CyberOrange, AmberGlow)
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(Color(0xFF3A3A44), Color(0xFF2E2E36))
        )
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(gradientBrush)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                }
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}
