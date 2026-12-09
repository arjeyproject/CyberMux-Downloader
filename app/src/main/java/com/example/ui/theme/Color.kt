package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// CyberMux Signature Accents
val CyberOrange = Color(0xFFFF6B00)
val AmberGlow = Color(0xFFFF9100)
val DeepEmber = Color(0xFFCC4E00)
val CyberOrangeSoft = Color(0x2EFF6B00) // ~18% alpha glassmorphic stroke
val CyberOrangeTint = Color(0x1AFF6B00)

// AMOLED Night Mode (Default)
val ObsidianBlack = Color(0xFF000000)
val DarkGraphite = Color(0xFF0D0D10)
val AmoledElevated = Color(0xFF15151A)
val AmoledOnSurface = Color(0xFFF5F5F7)
val AmoledOnSurfaceVariant = Color(0xFFA0A0AE)

// Dark Mode
val DeepCharcoal = Color(0xFF121216)
val ElevatedSlate = Color(0xFF1C1C22)
val DarkSurfaceHigh = Color(0xFF25252E)
val DarkOnSurface = Color(0xFFF2F2F6)
val DarkOnSurfaceVariant = Color(0xFFA6A6B4)

// Light Mode
val WarmAlabaster = Color(0xFFFAFAFC)
val CrispWhite = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF0F0F5)
val CarbonText = Color(0xFF111114)
val LightMutedText = Color(0xFF5A5A66)
val LightGlassBorder = Color(0x26FF6B00)

// Semantic Status Tokens
val SuccessEmerald = Color(0xFF10B981)
val WarningAmber = Color(0xFFF59E0B)
val ErrorCrimson = Color(0xFFEF4444)
val InfoCyan = Color(0xFF06B6D4)

@Immutable
data class CyberMuxExtendedColors(
    val cyberOrange: Color,
    val amberGlow: Color,
    val deepEmber: Color,
    val cardSurface: Color,
    val cardElevated: Color,
    val glassBorder: Color,
    val subtleDivider: Color,
    val mutedText: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val isAmoled: Boolean
)

val AmoledExtendedColors = CyberMuxExtendedColors(
    cyberOrange = CyberOrange,
    amberGlow = AmberGlow,
    deepEmber = DeepEmber,
    cardSurface = DarkGraphite,
    cardElevated = AmoledElevated,
    glassBorder = CyberOrangeSoft,
    subtleDivider = Color(0xFF1D1D24),
    mutedText = AmoledOnSurfaceVariant,
    success = SuccessEmerald,
    warning = WarningAmber,
    error = ErrorCrimson,
    isAmoled = true
)

val DarkExtendedColors = CyberMuxExtendedColors(
    cyberOrange = CyberOrange,
    amberGlow = AmberGlow,
    deepEmber = DeepEmber,
    cardSurface = ElevatedSlate,
    cardElevated = DarkSurfaceHigh,
    glassBorder = CyberOrangeSoft,
    subtleDivider = Color(0xFF2B2B36),
    mutedText = DarkOnSurfaceVariant,
    success = SuccessEmerald,
    warning = WarningAmber,
    error = ErrorCrimson,
    isAmoled = false
)

val LightExtendedColors = CyberMuxExtendedColors(
    cyberOrange = CyberOrange,
    amberGlow = AmberGlow,
    deepEmber = DeepEmber,
    cardSurface = CrispWhite,
    cardElevated = LightSurfaceVariant,
    glassBorder = LightGlassBorder,
    subtleDivider = Color(0xFFE4E4EC),
    mutedText = LightMutedText,
    success = Color(0xFF059669),
    warning = Color(0xFFD97706),
    error = Color(0xFFDC2626),
    isAmoled = false
)

val LocalCyberMuxColors = staticCompositionLocalOf { AmoledExtendedColors }
