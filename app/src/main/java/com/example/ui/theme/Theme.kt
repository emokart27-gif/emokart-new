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
 * Semantic extended color tokens that adapt between Day Mode (Warm Cream & Royal Maroon)
 * and Night Mode (Deep Espresso-Burgundy & Glowing Sunset Amber) for food delivery elements.
 */
@Immutable
data class EmoKartExtendedColors(
    val isDark: Boolean,
    val vegGreen: Color,
    val onVegGreen: Color,
    val vegToggleBg: Color,
    val vegToggleBorder: Color,
    val vegSwitchTrack: Color,
    val nonVegRed: Color,
    val nonVegToggleBg: Color,
    val nonVegToggleBorder: Color,
    val nonVegSwitchTrack: Color,
    val sosRed: Color,
    val starGold: Color,
    val ratingBadgeBg: Color,
    val onRatingBadge: Color,
    val priceHighlight: Color,
    val legalLink: Color,
    val cardGlowBorder: Color,
    val chipBorder: Color,
    val categoryTileBgStart: Color,
    val categoryTileBgEnd: Color,
    val categorySelectedStart: Color,
    val categorySelectedEnd: Color,
    val addButtonStart: Color,
    val addButtonEnd: Color,
    val onAddButton: Color,
    val bannerScrimStart: Color,
    val bannerScrimEnd: Color,
    val bannerBorder: Color,
    val mapCanvasBg: Color,
    val mapGridLine: Color,
    val subtleCardBorder: Color
)

val DayExtendedColors = EmoKartExtendedColors(
    isDark = false,
    vegGreen = Color(0xFF2E7D32),
    onVegGreen = Color(0xFFFFFFFF),
    vegToggleBg = Color(0xFFF3F4E8),
    vegToggleBorder = Color(0xFFC8D6B9),
    vegSwitchTrack = Color(0xFF2E7D32),
    nonVegRed = Color(0xFF9B1B26),
    nonVegToggleBg = Color(0xFFFCEEE6),
    nonVegToggleBorder = Color(0xFFE6C2B0),
    nonVegSwitchTrack = Color(0xFF8E1420),
    sosRed = Color(0xFFA61B26),
    starGold = Color(0xFFF59E0B),
    ratingBadgeBg = Color(0xFF3D9A40),
    onRatingBadge = Color(0xFFFFFFFF),
    priceHighlight = DayPrimary,
    legalLink = DayPrimary,
    cardGlowBorder = Color(0xFFE4CDBA),
    chipBorder = Color(0xFFE0C5B0),
    categoryTileBgStart = Color(0xFFFAF1E7),
    categoryTileBgEnd = Color(0xFFF2E2D2),
    categorySelectedStart = Color(0xFF9E1926),
    categorySelectedEnd = Color(0xFF6F0D17),
    addButtonStart = Color(0xFF9A1624),
    addButtonEnd = Color(0xFF6D0D17),
    onAddButton = Color(0xFFFFFFFF),
    bannerScrimStart = Color(0xD96E0D17),
    bannerScrimEnd = Color(0x4DD97706),
    bannerBorder = Color(0xFFE3B785),
    mapCanvasBg = Color(0xFFF5EBE1),
    mapGridLine = Color(0xFFE4D2C1),
    subtleCardBorder = DayOutlineVariant
)

val NightExtendedColors = EmoKartExtendedColors(
    isDark = true,
    vegGreen = Color(0xFF4ADE80),
    onVegGreen = Color(0xFF062310),
    vegToggleBg = Color(0xFF24130A),
    vegToggleBorder = Color(0xFFD96B27),
    vegSwitchTrack = Color(0xFFF97316),
    nonVegRed = Color(0xFFFB7185),
    nonVegToggleBg = Color(0xFF2D0E0A),
    nonVegToggleBorder = Color(0xFFE25525),
    nonVegSwitchTrack = Color(0xFFF97316),
    sosRed = Color(0xFFD92626),
    starGold = Color(0xFFFBBF24),
    ratingBadgeBg = Color(0xFFB48A18),
    onRatingBadge = Color(0xFF1A1002),
    priceHighlight = Color(0xFFFBB03B),
    legalLink = NightPrimary,
    cardGlowBorder = Color(0xB8E66E22),
    chipBorder = Color(0xB8E06B22),
    categoryTileBgStart = Color(0xFF2E170E),
    categoryTileBgEnd = Color(0xFF1A0C07),
    categorySelectedStart = Color(0xFFFFA524),
    categorySelectedEnd = Color(0xFFEA580C),
    addButtonStart = Color(0xFFFFB02E),
    addButtonEnd = Color(0xFFF26B1D),
    onAddButton = Color(0xFF1D0B04),
    bannerScrimStart = Color(0xE0A8240E),
    bannerScrimEnd = Color(0x5CE67E17),
    bannerBorder = Color(0xCCF58220),
    mapCanvasBg = Color(0xFF1D0F0A),
    mapGridLine = Color(0xFF3A1F14),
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
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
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
