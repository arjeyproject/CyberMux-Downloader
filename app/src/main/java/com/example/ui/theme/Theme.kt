package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.model.AppLanguage
import com.example.domain.model.ThemeMode

private val AmoledColorScheme = darkColorScheme(
    primary = CyberOrange,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF331500),
    onPrimaryContainer = AmberGlow,
    secondary = AmberGlow,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF26160A),
    onSecondaryContainer = Color(0xFFFFD8B5),
    tertiary = DeepEmber,
    onTertiary = Color.White,
    background = ObsidianBlack,
    onBackground = AmoledOnSurface,
    surface = DarkGraphite,
    onSurface = AmoledOnSurface,
    surfaceVariant = AmoledElevated,
    onSurfaceVariant = AmoledOnSurfaceVariant,
    outline = CyberOrangeSoft,
    outlineVariant = Color(0xFF1F1F27),
    error = ErrorCrimson,
    onError = Color.White
)

private val DarkModeColorScheme = darkColorScheme(
    primary = CyberOrange,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF3D1900),
    onPrimaryContainer = AmberGlow,
    secondary = AmberGlow,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF2E1B0E),
    onSecondaryContainer = Color(0xFFFFD8B5),
    tertiary = DeepEmber,
    onTertiary = Color.White,
    background = DeepCharcoal,
    onBackground = DarkOnSurface,
    surface = ElevatedSlate,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = CyberOrangeSoft,
    outlineVariant = Color(0xFF2E2E3A),
    error = ErrorCrimson,
    onError = Color.White
)

private val LightModeColorScheme = lightColorScheme(
    primary = CyberOrange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5D1),
    onPrimaryContainer = DeepEmber,
    secondary = DeepEmber,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEFE2),
    onSecondaryContainer = Color(0xFF662700),
    tertiary = AmberGlow,
    onTertiary = CarbonText,
    background = WarmAlabaster,
    onBackground = CarbonText,
    surface = CrispWhite,
    onSurface = CarbonText,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightMutedText,
    outline = LightGlassBorder,
    outlineVariant = Color(0xFFE2E2EA),
    error = Color(0xFFDC2626),
    onError = Color.White
)

val CyberMuxShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
private fun animateScheme(target: ColorScheme): ColorScheme {
    val spec = tween<Color>(durationMillis = 320)
    return target.copy(
        primary = animateColorAsState(target.primary, spec, label = "primary").value,
        onPrimary = animateColorAsState(target.onPrimary, spec, label = "onPrimary").value,
        primaryContainer = animateColorAsState(target.primaryContainer, spec, label = "primaryContainer").value,
        secondary = animateColorAsState(target.secondary, spec, label = "secondary").value,
        background = animateColorAsState(target.background, spec, label = "background").value,
        onBackground = animateColorAsState(target.onBackground, spec, label = "onBackground").value,
        surface = animateColorAsState(target.surface, spec, label = "surface").value,
        onSurface = animateColorAsState(target.onSurface, spec, label = "onSurface").value,
        surfaceVariant = animateColorAsState(target.surfaceVariant, spec, label = "surfaceVariant").value,
        onSurfaceVariant = animateColorAsState(target.onSurfaceVariant, spec, label = "onSurfaceVariant").value,
        outline = animateColorAsState(target.outline, spec, label = "outline").value
    )
}

@Composable
fun CyberMuxTheme(
    themeMode: ThemeMode = ThemeMode.AMOLED,
    language: AppLanguage = AppLanguage.ENGLISH,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveDark = when (themeMode) {
        ThemeMode.AMOLED, ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }

    val targetScheme = when (themeMode) {
        ThemeMode.AMOLED -> AmoledColorScheme
        ThemeMode.DARK -> DarkModeColorScheme
        ThemeMode.LIGHT -> LightModeColorScheme
        ThemeMode.SYSTEM -> if (systemDark) AmoledColorScheme else LightModeColorScheme
    }

    val extendedColors = when (themeMode) {
        ThemeMode.AMOLED -> AmoledExtendedColors
        ThemeMode.DARK -> DarkExtendedColors
        ThemeMode.LIGHT -> LightExtendedColors
        ThemeMode.SYSTEM -> if (systemDark) AmoledExtendedColors else LightExtendedColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !effectiveDark
                controller.isAppearanceLightNavigationBars = !effectiveDark
            }
        }
    }

    val animatedScheme = animateScheme(targetScheme)
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalCyberMuxColors provides extendedColors
    ) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = cyberMuxTypography(language),
            shapes = CyberMuxShapes,
            content = content
        )
    }
}

object CyberMuxThemeTokens {
    val colors: CyberMuxExtendedColors
        @Composable
        get() = LocalCyberMuxColors.current
}
