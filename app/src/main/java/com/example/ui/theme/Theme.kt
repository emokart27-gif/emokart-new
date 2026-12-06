package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Semantic extended color tokens that adapt between Day Mode and Night Mode for food delivery
 * domain elements (veg/non-veg dietary badges, ratings, banners, route map canvas, and legal links).
 */
@Immutable
data class EmoKartExtendedColors(
    val isDark: Boolean,
    val vegGreen: Color,
    val onVegGreen: Color,
    val nonVegRed: Color,
    val ratingBadgeBg: Color,
    val onRatingBadge: Color,
    val priceHighlight: Color,
    val legalLink: Color,
    val bannerScrimStart: Color,
    val bannerScrimEnd: Color,
    val mapCanvasBg: Color,
    val mapGridLine: Color,
    val subtleCardBorder: Color
)

val DayExtendedColors = EmoKartExtendedColors(
    isDark = false,
    vegGreen = DaySecondary,
    onVegGreen = DayOnSecondary,
    nonVegRed = DayError,
    ratingBadgeBg = DaySecondary,
    onRatingBadge = DayOnSecondary,
    priceHighlight = DayPrimary,
    legalLink = DayPrimary,
    bannerScrimStart = Color(0xCC5E0E17),
    bannerScrimEnd = Color(0x5218181B),
    mapCanvasBg = Color(0xFFECEAE8),
    mapGridLine = Color(0xFFD5D1CE),
    subtleCardBorder = DayOutlineVariant
)

val NightExtendedColors = EmoKartExtendedColors(
    isDark = true,
    vegGreen = NightSecondary,
    onVegGreen = NightOnSecondary,
    nonVegRed = NightError,
    ratingBadgeBg = NightSecondaryContainer,
    onRatingBadge = NightOnSecondaryContainer,
    priceHighlight = NightPrimary,
    legalLink = NightPrimary,
    bannerScrimStart = Color(0xDE4A1219),
    bannerScrimEnd = Color(0x59121212),
    mapCanvasBg = Color(0xFF1A1A20),
    mapGridLine = Color(0xFF2B2B35),
    subtleCardBorder = NightOutlineVariant
)

val LocalEmoKartExtendedColors = staticCompositionLocalOf { NightExtendedColors }

val EmoKartDayColorScheme = lightColorScheme(
    primary = DayPrimary,
    onPrimary = DayOnPrimary,
    primaryContainer = DayPrimaryContainer,
    onPrimaryContainer = DayOnPrimaryContainer,
    secondary = DaySecondary,
    onSecondary = DayOnSecondary,
    secondaryContainer = DaySecondaryContainer,
    onSecondaryContainer = DayOnSecondaryContainer,
    tertiary = DayTertiary,
    onTertiary = DayOnTertiary,
    tertiaryContainer = DayTertiaryContainer,
    onTertiaryContainer = DayOnTertiaryContainer,
    background = DayBackground,
    onBackground = DayOnBackground,
    surface = DaySurface,
    onSurface = DayOnSurface,
    surfaceVariant = DaySurfaceVariant,
    onSurfaceVariant = DayOnSurfaceVariant,
    surfaceContainerLowest = DaySurfaceContainerLowest,
    surfaceContainerLow = DaySurfaceContainerLow,
    surfaceContainer = DaySurfaceContainer,
    surfaceContainerHigh = DaySurfaceContainerHigh,
    surfaceContainerHighest = DaySurfaceContainerHighest,
    outline = DayOutline,
    outlineVariant = DayOutlineVariant,
    inverseSurface = DayInverseSurface,
    inverseOnSurface = DayInverseOnSurface,
    inversePrimary = NightPrimary,
    error = DayError,
    onError = DayOnError,
    errorContainer = DayErrorContainer,
    onErrorContainer = DayOnErrorContainer
)

val EmoKartNightColorScheme = darkColorScheme(
    primary = NightPrimary,
    onPrimary = NightOnPrimary,
    primaryContainer = NightPrimaryContainer,
    onPrimaryContainer = NightOnPrimaryContainer,
    secondary = NightSecondary,
    onSecondary = NightOnSecondary,
    secondaryContainer = NightSecondaryContainer,
    onSecondaryContainer = NightOnSecondaryContainer,
    tertiary = NightTertiary,
    onTertiary = NightOnTertiary,
    tertiaryContainer = NightTertiaryContainer,
    onTertiaryContainer = NightOnTertiaryContainer,
    background = NightBackground,
    onBackground = NightOnBackground,
    surface = NightSurface,
    onSurface = NightOnSurface,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightOnSurfaceVariant,
    surfaceContainerLowest = NightSurfaceContainerLowest,
    surfaceContainerLow = NightSurfaceContainerLow,
    surfaceContainer = NightSurfaceContainer,
    surfaceContainerHigh = NightSurfaceContainerHigh,
    surfaceContainerHighest = NightSurfaceContainerHighest,
    outline = NightOutline,
    outlineVariant = NightOutlineVariant,
    inverseSurface = NightInverseSurface,
    inverseOnSurface = NightInverseOnSurface,
    inversePrimary = DayPrimary,
    error = NightError,
    onError = NightOnError,
    errorContainer = NightErrorContainer,
    onErrorContainer = NightOnErrorContainer
)

private val EmoKartShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun resolveUseDarkTheme(themeMode: AppThemeMode): Boolean {
    return when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.DAY -> false
        AppThemeMode.NIGHT -> true
    }
}

@Composable
fun EmoKartTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    darkTheme: Boolean = resolveUseDarkTheme(themeMode),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) EmoKartNightColorScheme else EmoKartDayColorScheme
    val extendedColors = if (darkTheme) NightExtendedColors else DayExtendedColors

    CompositionLocalProvider(LocalEmoKartExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EmoKartTypography,
            shapes = EmoKartShapes,
            content = content
        )
    }
}
