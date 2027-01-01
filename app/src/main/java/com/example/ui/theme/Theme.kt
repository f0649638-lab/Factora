package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val FactoraLightColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = Color.White,
    primaryContainer = LightSurfaceVariant,
    onPrimaryContainer = DeepNavy,
    secondary = DeepNavy,
    onSecondary = Color.White,
    secondaryContainer = InfoBgLight,
    onSecondaryContainer = DeepNavy,
    tertiary = CyanAccent,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerBgLight,
    onErrorContainer = DangerRed,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9FBFF),
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = Color(0xFFE1EAFA),
    surfaceContainerHighest = Color(0xFFD6E3F8),
)

private val FactoraDarkColorScheme = darkColorScheme(
    primary = RoyalBlueBright,
    onPrimary = Color(0xFF061633),
    primaryContainer = Color(0xFF1A376E),
    onPrimaryContainer = DarkOnSurface,
    secondary = Color(0xFF8FB5FF),
    onSecondary = Color(0xFF0B1E42),
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkOnSurface,
    tertiary = CyanAccent,
    onTertiary = Color(0xFF04242D),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = Color(0xFFFF6B61),
    onError = Color(0xFF410E0B),
    errorContainer = DangerBgDark,
    onErrorContainer = Color(0xFFFFB4AB),
    surfaceContainerLowest = Color(0xFF080E1A),
    surfaceContainerLow = Color(0xFF111B2E),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceContainerHighest = Color(0xFF263A5C),
)

val FactoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Immutable
data class FactoraSemanticColors(
    val success: Color,
    val successContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val purple: Color,
    val purpleContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val headerGradientStart: Color,
    val headerGradientEnd: Color,
    val isDark: Boolean,
)

private val LightSemanticColors = FactoraSemanticColors(
    success = SuccessGreen,
    successContainer = SuccessBgLight,
    info = InfoBlue,
    infoContainer = InfoBgLight,
    purple = PurpleAccent,
    purpleContainer = PurpleBgLight,
    warning = WarningOrange,
    warningContainer = WarningBgLight,
    danger = DangerRed,
    dangerContainer = DangerBgLight,
    headerGradientStart = RoyalBlue,
    headerGradientEnd = Color(0xFF1E4FD0),
    isDark = false,
)

private val DarkSemanticColors = FactoraSemanticColors(
    success = Color(0xFF47D18C),
    successContainer = SuccessBgDark,
    info = RoyalBlueBright,
    infoContainer = InfoBgDark,
    purple = Color(0xFFA78BFA),
    purpleContainer = PurpleBgDark,
    warning = Color(0xFFF5A158),
    warningContainer = WarningBgDark,
    danger = Color(0xFFFF7A70),
    dangerContainer = DangerBgDark,
    headerGradientStart = Color(0xFF122C5E),
    headerGradientEnd = Color(0xFF0E2044),
    isDark = true,
)

val LocalFactoraColors = staticCompositionLocalOf { LightSemanticColors }

object FactoraThemeTokens {
    val semantic: FactoraSemanticColors
        @Composable get() = LocalFactoraColors.current
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun FactoraTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    isRtl: Boolean = true,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) FactoraDarkColorScheme else FactoraLightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors
    val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalFactoraColors provides semanticColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FactoraTypography,
            shapes = FactoraShapes,
            content = content,
        )
    }
}
