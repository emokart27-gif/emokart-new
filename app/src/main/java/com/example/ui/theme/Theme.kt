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
 * Semantic extended color tokens for Fresh Emerald Green & Warm Appetite Amber styling
 * with WCAG AA accessible contrast ratios across Day and Night modes.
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
    val amberAccent: Color,
    val onAmberAccent: Color,
    val amberText: Color,
    val statusSuccess: Color,
    val statusSuccessBg: Color,
    val onStatusSuccessBg: Color,
    val statusWarning: Color,
    val statusWarningBg: Color,
    val onStatusWarningBg: Color,
    val statusError: Color,
    val statusErrorBg: Color,
    val onStatusErrorBg: Color,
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
    vegGreen = StatusSuccessGreen,              // #15803D (5.02:1 on #FFFFFF)
    onVegGreen = Color(0xFFFFFFFF),
    vegToggleBg = StatusSuccessBgDay,           // #DCFCE7
    vegToggleBorder = Color(0xFF16A34A),        // #16A34A Fresh Emerald
    vegSwitchTrack = DayPrimary,                // #16A34A
    nonVegRed = StatusErrorRed,                 // #DC2626 (4.83:1 on #FFFFFF)
    nonVegToggleBg = StatusErrorBgDay,          // #FEE2E2
    nonVegToggleBorder = StatusErrorRed,        // #DC2626
    nonVegSwitchTrack = StatusErrorRed,
    sosRed = StatusErrorRed,                    // #DC2626
    starGold = DaySecondary,                    // #F59E0B Warm Appetite Amber
    ratingBadgeBg = DaySecondary,               // #F59E0B badge
    onRatingBadge = DayOnSecondary,             // #0F172A Deep Charcoal (8.72:1 AAA)
    amberAccent = DaySecondary,                 // #F59E0B
    onAmberAccent = DayOnSecondary,             // #0F172A
    amberText = StatusWarningAmber,             // #B45309 (5.02:1 on #FFFFFF)
    statusSuccess = StatusSuccessGreen,         // #15803D In Stock / Delivered
    statusSuccessBg = StatusSuccessBgDay,       // #DCFCE7
    onStatusSuccessBg = StatusOnSuccessBgDay,   // #14532D
    statusWarning = StatusWarningAmber,         // #B45309 Preparing / Low Stock
    statusWarningBg = StatusWarningBgDay,       // #FEF3C7
    onStatusWarningBg = StatusOnWarningBgDay,   // #78350F
    statusError = StatusErrorRed,               // #DC2626 Out of Stock / Errors
    statusErrorBg = StatusErrorBgDay,           // #FEE2E2
    onStatusErrorBg = StatusOnErrorBgDay,       // #7F1D1D
    priceHighlight = DayOnSurface,              // #0F172A Deep Charcoal for prices & headings
    legalLink = StatusSuccessGreen,             // #15803D (5.02:1 WCAG AA link)
    cardGlowBorder = DayOutline,                // #E2E8F0 subtle light-gray card border
    chipBorder = DayOutline,                    // #E2E8F0 subtle light-gray chip border
    categoryTileBgStart = Color(0xFFFFFFFF),
    categoryTileBgEnd = Color(0xFFF8FAFC),
    categorySelectedStart = DayPrimary,         // #16A34A
    categorySelectedEnd = StatusSuccessGreen,   // #15803D
    addButtonStart = DayPrimary,                // #16A34A primary action button
    addButtonEnd = DayPrimary,                  // #16A34A crisp solid emerald
    onAddButton = DayOnPrimary,                 // #FFFFFF Pure White text
    bannerScrimStart = Color(0xD90F172A),       // Deep Charcoal scrim for crisp white banner copy
    bannerScrimEnd = Color(0x52F59E0B),         // Warm Appetite Amber highlight glow
    bannerBorder = DayOutline,                  // #E2E8F0
    mapCanvasBg = Color(0xFFF1F5F9),
    mapGridLine = Color(0xFFE2E8F0),
    subtleCardBorder = DayOutline               // #E2E8F0
)

val NightExtendedColors = EmoKartExtendedColors(
    isDark = true,
    vegGreen = Color(0xFF4ADE80),
    onVegGreen = Color(0xFF052E16),
    vegToggleBg = Color(0xFF052E16),
    vegToggleBorder = Color(0xFF22C55E),
    vegSwitchTrack = Color(0xFF22C55E),
    nonVegRed = Color(0xFFF87171),
    nonVegToggleBg = Color(0xFF450A0A),
    nonVegToggleBorder = Color(0xFFEF4444),
    nonVegSwitchTrack = Color(0xFFEF4444),
    sosRed = Color(0xFFDC2626),
    starGold = Color(0xFFF59E0B),
    ratingBadgeBg = Color(0xFFF59E0B),
    onRatingBadge = Color(0xFF0F172A),
    amberAccent = Color(0xFFF59E0B),
    onAmberAccent = Color(0xFF0F172A),
    amberText = Color(0xFFFBBF24),
    statusSuccess = Color(0xFF4ADE80),
    statusSuccessBg = Color(0xFF052E16),
    onStatusSuccessBg = Color(0xFFDCFCE7),
    statusWarning = Color(0xFFFBBF24),
    statusWarningBg = Color(0xFF451A03),
    onStatusWarningBg = Color(0xFFFEF3C7),
    statusError = Color(0xFFF87171),
    statusErrorBg = Color(0xFF450A0A),
    onStatusErrorBg = Color(0xFFFEE2E2),
    priceHighlight = NightOnSurface,
    legalLink = NightPrimary,
    cardGlowBorder = NightOutline,
    chipBorder = NightOutline,
    categoryTileBgStart = Color(0xFF1E293B),
    categoryTileBgEnd = Color(0xFF0F172A),
    categorySelectedStart = Color(0xFF22C55E),
    categorySelectedEnd = Color(0xFF16A34A),
    addButtonStart = Color(0xFF16A34A),
    addButtonEnd = Color(0xFF16A34A),
    onAddButton = Color(0xFFFFFFFF),
    bannerScrimStart = Color(0xE00F172A),
    bannerScrimEnd = Color(0x59F59E0B),
    bannerBorder = NightOutline,
    mapCanvasBg = Color(0xFF0F172A),
    mapGridLine = Color(0xFF1E293B),
    subtleCardBorder = NightOutlineVariant
)

val LocalEmoKartExtendedColors = staticCompositionLocalOf { DayExtendedColors }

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

/**
 * Consistent corner radii per design guidelines:
 * - 8.dp for buttons & compact badges (small)
 * - 12.dp for cards, category tiles & containers (medium / large)
 * - 16.dp for modal bottom sheets & dialogs (extraLarge)
 */
private val EmoKartShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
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
